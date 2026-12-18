package com.example.data.repository

import com.example.data.db.IptvDao
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelGuideRefEntity
import com.example.data.model.CountryMeta
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistKind
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.stripTvgIdSuffix
import com.example.data.parser.IptvOrgApiClient
import com.example.data.parser.M3uParser
import com.example.data.parser.XmltvParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStreamReader
import java.util.UUID

class IptvRepository(
    private val dao: IptvDao,
    private val httpClient: OkHttpClient,
    private val apiClient: IptvOrgApiClient,
) {
    @Volatile
    private var countriesCache: Map<String, CountryMeta> = emptyMap()

    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val favorites: Flow<List<FavoriteEntity>> = dao.observeFavorites()
    val watchHistory: Flow<List<WatchHistoryEntity>> = dao.observeHistory()
    val epgSources: Flow<List<EpgSourceEntity>> = dao.observeEpgSources()
    val totalProgramCount: Flow<Int> = dao.observeTotalProgramCount()
    val guideRefs: Flow<List<ChannelGuideRefEntity>> = dao.observeGuideRefs()

    fun observeChannels(playlistId: String): Flow<List<ChannelEntity>> =
        dao.observeChannelsByPlaylist(playlistId)

    fun observeProgramsInWindow(fromMs: Long, toMs: Long): Flow<List<EpgProgramEntity>> =
        dao.observeProgramsInWindow(fromMs, toMs)

    suspend fun ensurePresetsSeeded() = withContext(Dispatchers.IO) {
        dao.insertPlaylistsIgnore(IptvPresets.builtInPlaylists)
        dao.insertEpgSourcesIgnore(IptvPresets.builtInEpgSources)
    }

    suspend fun getPlaylist(id: String): PlaylistEntity? = withContext(Dispatchers.IO) {
        dao.getPlaylistById(id)
    }

    suspend fun hasChannels(playlistId: String): Boolean = withContext(Dispatchers.IO) {
        dao.countChannelsInPlaylist(playlistId) > 0
    }

    suspend fun syncPlaylist(
        playlist: PlaylistEntity,
        enrichWithApi: Boolean = true,
        onStatus: (String) -> Unit = {},
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            onStatus("Connecting to ${playlist.name}…")
            val request = Request.Builder()
                .url(playlist.url.trim())
                .header("User-Agent", "SignalTV-Android/1.0 (IPTV Player)")
                .build()

            val parsedChannels = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Playlist returned HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Playlist response was empty")
                onStatus("Parsing M3U channels…")
                val defaultGroup = when {
                    playlist.name.contains("News", true) -> "News"
                    playlist.name.contains("Movie", true) -> "Movies"
                    playlist.name.contains("Sport", true) -> "Sports"
                    playlist.name.contains("Music", true) -> "Music"
                    playlist.name.contains("Doc", true) -> "Documentary"
                    playlist.name.contains("Science", true) -> "Science"
                    playlist.name.contains("Kids", true) -> "Kids"
                    playlist.name.contains("Entertainment", true) -> "Entertainment"
                    else -> "General"
                }
                val maxLimit = if (playlist.id == "iptv_org_world_index") 4500 else 3500
                InputStreamReader(body.byteStream(), Charsets.UTF_8).use { reader ->
                    M3uParser.parse(reader, playlist.id, defaultGroup, maxLimit)
                }
            }

            if (parsedChannels.isEmpty()) {
                throw IOException("No valid streams found in playlist")
            }

            val enriched = if (enrichWithApi) {
                onStatus("Enriching metadata from iptv-org…")
                enrichChannels(parsedChannels)
            } else {
                parsedChannels
            }

            onStatus("Caching ${enriched.size} channels…")
            dao.replacePlaylistChannels(playlist.id, enriched, System.currentTimeMillis())

            // Best-effort sync of iptv-org guide references for loaded channels
            if (enrichWithApi && playlist.url.contains("iptv-org.github.io", ignoreCase = true)) {
                runCatching {
                    onStatus("Indexing iptv-org EPG directory…")
                    val ids = HashSet<String>(enriched.size * 2)
                    enriched.forEach {
                        if (it.tvgId.isNotBlank()) {
                            ids.add(it.tvgId)
                            ids.add(it.tvgId.substringBefore('@'))
                        }
                    }
                    val refs = apiClient.fetchGuideRefs(ids)
                    if (refs.isNotEmpty()) dao.replaceGuideRefs(refs)
                }
            }

            enriched.size
        }
    }

    private fun enrichChannels(channels: List<ChannelEntity>): List<ChannelEntity> {
        if (countriesCache.isEmpty()) {
            runCatching { countriesCache = apiClient.fetchCountries() }
        }
        val countries = countriesCache

        val neededIds = channels.mapNotNull { ch ->
            ch.tvgId.substringBefore('@').takeIf { it.isNotBlank() }
        }.toSet()

        val metaMap = runCatching {
            if (neededIds.isNotEmpty()) apiClient.fetchChannelsMeta(neededIds) else emptyMap()
        }.getOrDefault(emptyMap())

        return channels.map { ch ->
            val baseId = ch.tvgId.substringBefore('@')
            val meta = metaMap[baseId] ?: metaMap[ch.tvgId]
            val code = (meta?.country ?: ch.countryCode)?.uppercase()
            val country = code?.let { countries[it] }
            ch.copy(
                countryCode = code,
                countryName = country?.name ?: code,
                countryFlag = country?.flag,
                network = meta?.network,
                website = meta?.website,
                isNsfw = meta?.isNsfw ?: ch.isNsfw,
            )
        }
    }

    suspend fun addCustomPlaylist(
        name: String,
        url: String,
        epgUrl: String?,
        onStatus: (String) -> Unit = {},
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val cleanEpg = epgUrl?.trim()?.takeIf { it.isNotBlank() }
        val playlist = PlaylistEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Custom Playlist" },
            url = cleanUrl,
            epgUrl = cleanEpg,
            description = cleanUrl,
            kind = PlaylistKind.CUSTOM.name,
            isBuiltIn = false,
        )
        dao.upsertPlaylist(playlist)
        val syncResult = syncPlaylist(playlist, enrichWithApi = false, onStatus = onStatus)
        if (syncResult.isSuccess) {
            if (cleanEpg != null) {
                runCatching {
                    val epgSource = EpgSourceEntity(
                        id = "epg_${playlist.id}",
                        name = "${playlist.name} Guide",
                        url = cleanEpg,
                        isBuiltIn = false,
                    )
                    dao.upsertEpgSource(epgSource)
                    syncEpgSource(epgSource, playlist.id, onStatus)
                }
            }
            Result.success(playlist.copy(channelCount = syncResult.getOrDefault(0)))
        } else {
            Result.failure(syncResult.exceptionOrNull() ?: IOException("Failed to load playlist"))
        }
    }

    suspend fun deleteCustomPlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        dao.deleteChannelsByPlaylist(playlistId)
        dao.deleteCustomPlaylist(playlistId)
    }

    suspend fun addCustomEpgSource(
        name: String,
        url: String,
        activePlaylistId: String,
        onStatus: (String) -> Unit = {},
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val source = EpgSourceEntity(
            id = "epg_custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "XMLTV Guide" },
            url = cleanUrl,
            isBuiltIn = false,
        )
        dao.upsertEpgSource(source)
        syncEpgSource(source, activePlaylistId, onStatus)
    }

    suspend fun syncEpgSource(
        source: EpgSourceEntity,
        activePlaylistId: String,
        onStatus: (String) -> Unit = {},
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val activeChannels = dao.getChannelsByPlaylistOnce(activePlaylistId)
            val targetIds = HashSet<String>(activeChannels.size * 2)
            val targetNames = HashSet<String>(activeChannels.size)
            activeChannels.forEach { ch ->
                if (ch.tvgId.isNotBlank()) {
                    targetIds.add(ch.tvgId.lowercase())
                    targetIds.add(stripTvgIdSuffix(ch.tvgId))
                }
                if (ch.normalizedName.length >= 3) {
                    targetNames.add(ch.normalizedName)
                }
            }

            onStatus("Downloading ${source.name}…")
            val request = Request.Builder()
                .url(source.url.trim())
                .header("User-Agent", "SignalTV-Android/1.0 (EPG Client)")
                .build()

            val parseResult = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("EPG returned HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("EPG response was empty")
                onStatus("Parsing XMLTV schedule…")
                XmltvParser.parse(
                    rawStream = body.byteStream(),
                    urlHint = source.url,
                    sourceId = source.id,
                    targetChannelIds = targetIds,
                    targetNormalizedNames = targetNames,
                )
            }

            // If strict channel filtering returned 0 matches (e.g., user loaded PlutoTV EPG while browsing News),
            // do a broad fallback parse limited to 4,000 upcoming shows so the TV Guide still shows real schedule data!
            val finalResult = if (parseResult.programs.isEmpty() && targetIds.isNotEmpty()) {
                onStatus("Broadening XMLTV match…")
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body ?: throw IOException("EPG response was empty")
                    XmltvParser.parse(
                        rawStream = body.byteStream(),
                        urlHint = source.url,
                        sourceId = source.id,
                        targetChannelIds = emptySet(),
                        targetNormalizedNames = emptySet(),
                        maxPrograms = 4_000,
                    )
                }
            } else {
                parseResult
            }

            onStatus("Saving ${finalResult.programs.size} programs…")
            dao.replaceEpgPrograms(
                sourceId = source.id,
                programs = finalResult.programs,
                channelCount = finalResult.channelCount,
                syncedAt = System.currentTimeMillis(),
            )
            finalResult.programs.size
        }
    }

    suspend fun deleteCustomEpgSource(sourceId: String) = withContext(Dispatchers.IO) {
        dao.deleteProgramsBySource(sourceId)
        dao.deleteCustomEpgSource(sourceId)
    }

    suspend fun clearEpgCache() = withContext(Dispatchers.IO) {
        dao.clearAllPrograms()
    }

    suspend fun toggleFavorite(channel: ChannelEntity, currentlyFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (currentlyFavorite) {
            dao.deleteFavorite(channel.streamUrl)
        } else {
            dao.upsertFavorite(
                FavoriteEntity(
                    streamUrl = channel.streamUrl,
                    channelId = channel.id,
                    tvgId = channel.tvgId,
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    groupTitle = channel.groupTitle,
                    quality = channel.quality,
                    countryFlag = channel.countryFlag,
                    userAgent = channel.userAgent,
                    referrer = channel.referrer,
                )
            )
        }
    }

    suspend fun recordWatchHistory(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        dao.upsertHistory(
            WatchHistoryEntity(
                streamUrl = channel.streamUrl,
                channelId = channel.id,
                tvgId = channel.tvgId,
                name = channel.name,
                logoUrl = channel.logoUrl,
                groupTitle = channel.groupTitle,
                quality = channel.quality,
                countryFlag = channel.countryFlag,
                userAgent = channel.userAgent,
                referrer = channel.referrer,
                watchedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        dao.clearHistory()
    }
}

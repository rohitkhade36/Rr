package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SignalTvApp
import com.example.data.model.AspectMode
import com.example.data.model.ChannelEpgRow
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelGuideRefEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.MainTab
import com.example.data.model.NowNextPrograms
import com.example.data.model.PlaylistEntity
import com.example.data.model.SyncProgress
import com.example.data.model.TrackOption
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.normalizeChannelKey
import com.example.data.model.stripTvgIdSuffix
import com.example.data.prefs.AppSettings
import com.example.data.repository.IptvPresets
import com.example.player.PlayerSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SignalTvApp
    private val repo = app.repository
    private val prefs = app.userPreferences
    val playerManager = app.playerManager

    private val _selectedTab = MutableStateFlow(MainTab.LIVE)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedCountry = MutableStateFlow<String?>(null)
    val selectedCountry: StateFlow<String?> = _selectedCountry.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _isGridMode = MutableStateFlow(false)
    val isGridMode: StateFlow<Boolean> = _isGridMode.asStateFlow()

    private val _currentChannel = MutableStateFlow<ChannelEntity?>(null)
    val currentChannel: StateFlow<ChannelEntity?> = _currentChannel.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _aspectMode = MutableStateFlow(AspectMode.FIT)
    val aspectMode: StateFlow<AspectMode> = _aspectMode.asStateFlow()

    private val _syncProgress = MutableStateFlow(SyncProgress())
    val syncProgress: StateFlow<SyncProgress> = _syncProgress.asStateFlow()

    private val _selectedEpgDayOffset = MutableStateFlow(0)
    val selectedEpgDayOffset: StateFlow<Int> = _selectedEpgDayOffset.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val settings: StateFlow<AppSettings> = prefs.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings(),
    )

    val playerSnapshot: StateFlow<PlayerSnapshot> = playerManager.snapshot

    val playlists: StateFlow<List<PlaylistEntity>> = repo.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val epgSources: StateFlow<List<EpgSourceEntity>> = repo.epgSources.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val totalProgramCount: StateFlow<Int> = repo.totalProgramCount.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0,
    )

    val favorites: StateFlow<List<FavoriteEntity>> = repo.favorites.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val favoriteUrls: StateFlow<Set<String>> = favorites
        .map { list -> list.map { it.streamUrl }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repo.watchHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val guideRefs: StateFlow<List<ChannelGuideRefEntity>> = repo.guideRefs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val activePlaylistId: StateFlow<String> = settings
        .map { it.activePlaylistId }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IptvPresets.DEFAULT_PLAYLIST_ID)

    val activePlaylist: StateFlow<PlaylistEntity?> = combine(playlists, activePlaylistId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allChannels: StateFlow<List<ChannelEntity>> = activePlaylistId
        .flatMapLatest { repo.observeChannels(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleChannelsBase: StateFlow<List<ChannelEntity>> = combine(allChannels, settings) { list, s ->
        list.filter { ch ->
            (!s.hideNsfw || !ch.isNsfw) &&
                (!s.hideGeoBlocked || !ch.isGeoBlocked) &&
                (!s.hideNot247 || !ch.isNot247)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Pair<String, Int>>> = visibleChannelsBase.map { list ->
        val counts = linkedMapOf<String, Int>()
        list.forEach { ch ->
            val key = ch.groupTitle.ifBlank { "General" }
            counts[key] = (counts[key] ?: 0) + 1
        }
        buildList {
            add("All" to list.size)
            counts.entries.sortedByDescending { it.value }.forEach { add(it.key to it.value) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All" to 0))

    val availableCountries: StateFlow<List<Triple<String, String, Int>>> = visibleChannelsBase.map { list ->
        val counts = mutableMapOf<String, Pair<String, Int>>()
        list.forEach { ch ->
            val code = ch.countryCode ?: return@forEach
            val label = "${ch.countryFlag.orEmpty()} ${ch.countryName ?: code}".trim()
            val prev = counts[code]
            counts[code] = label to ((prev?.second ?: 0) + 1)
        }
        counts.entries
            .map { Triple(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.third }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredChannels: StateFlow<List<ChannelEntity>> = combine(
        visibleChannelsBase,
        _searchQuery,
        _selectedCategory,
        _selectedCountry,
        combine(_favoritesOnly, favoriteUrls) { only, urls -> only to urls },
    ) { channels, query, category, country, (favOnly, favUrls) ->
        val q = query.trim().lowercase()
        channels.filter { ch ->
            (category == "All" || ch.groupTitle.equals(category, ignoreCase = true)) &&
                (country == null || ch.countryCode.equals(country, ignoreCase = true)) &&
                (!favOnly || ch.streamUrl in favUrls) &&
                (q.isEmpty() ||
                    ch.name.contains(q, ignoreCase = true) ||
                    ch.groupTitle.contains(q, ignoreCase = true) ||
                    (ch.countryName?.contains(q, ignoreCase = true) == true) ||
                    ch.tvgId.contains(q, ignoreCase = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val epgWindowBounds: StateFlow<Pair<Long, Long>> = _selectedEpgDayOffset.map { offset ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, offset)
        }
        val start = cal.timeInMillis
        val end = start + 24L * 3600_000L
        start to end
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        defaultDayBounds(),
    )

    val dayPrograms: StateFlow<List<EpgProgramEntity>> = epgWindowBounds
        .flatMapLatest { (start, end) -> repo.observeProgramsInWindow(start, end) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Fast lookup maps for Now/Next matching by tvg-id OR normalized display name
    private val programsByIdMap: StateFlow<Map<String, List<EpgProgramEntity>>> = dayPrograms.map { list ->
        val map = HashMap<String, MutableList<EpgProgramEntity>>()
        list.forEach { prog ->
            val key1 = prog.epgChannelId.lowercase()
            val key2 = stripTvgIdSuffix(prog.epgChannelId)
            map.getOrPut(key1) { mutableListOf() }.add(prog)
            if (key2 != key1) map.getOrPut(key2) { mutableListOf() }.add(prog)
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val programsByNameMap: StateFlow<Map<String, List<EpgProgramEntity>>> = dayPrograms.map { list ->
        val map = HashMap<String, MutableList<EpgProgramEntity>>()
        list.forEach { prog ->
            if (prog.normalizedChannelName.length >= 3) {
                map.getOrPut(prog.normalizedChannelName) { mutableListOf() }.add(prog)
            }
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val nowNextByChannelId: StateFlow<Map<String, NowNextPrograms>> = combine(
        visibleChannelsBase,
        programsByIdMap,
        programsByNameMap,
        _nowMillis,
    ) { channels, byId, byName, now ->
        if (byId.isEmpty() && byName.isEmpty()) return@combine emptyMap()
        val out = HashMap<String, NowNextPrograms>(channels.size)
        channels.forEach { ch ->
            val progs = lookupProgramsForChannel(ch, byId, byName)
            if (progs.isNotEmpty()) {
                val cur = progs.firstOrNull { now in it.startTimeMs until it.endTimeMs }
                val nxt = progs.firstOrNull { it.startTimeMs >= (cur?.endTimeMs ?: now) }
                if (cur != null || nxt != null) {
                    out[ch.id] = NowNextPrograms(cur, nxt)
                }
            }
        }
        out
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val epgRows: StateFlow<List<ChannelEpgRow>> = combine(
        visibleChannelsBase,
        programsByIdMap,
        programsByNameMap,
        _searchQuery,
    ) { channels, byId, byName, query ->
        if (byId.isEmpty() && byName.isEmpty()) return@combine emptyList()
        val q = query.trim().lowercase()
        val matchedRows = ArrayList<ChannelEpgRow>()
        val seenEpgKeys = HashSet<String>()

        channels.forEach { ch ->
            if (q.isNotEmpty() && !ch.name.contains(q, true) && !ch.groupTitle.contains(q, true)) {
                return@forEach
            }
            val progs = lookupProgramsForChannel(ch, byId, byName)
            if (progs.isNotEmpty()) {
                matchedRows.add(ChannelEpgRow(ch, progs))
                seenEpgKeys.add(progs.first().epgChannelId.lowercase())
            }
        }

        // If fewer than 10 active playlist channels matched, also display remaining real XMLTV guide rows
        if (matchedRows.size < 10) {
            val grouped = byId.entries
                .asSequence()
                .filter { it.key !in seenEpgKeys && !it.key.contains('@') && it.value.isNotEmpty() }
                .take(40 - matchedRows.size)
            grouped.forEach { (key, progs) ->
                val first = progs.first()
                if (q.isEmpty() || first.channelDisplayName.contains(q, true) || progs.any { it.title.contains(q, true) }) {
                    val synthetic = ChannelEntity(
                        id = "epg_$key",
                        playlistId = "epg_only",
                        tvgId = first.epgChannelId,
                        name = first.channelDisplayName,
                        normalizedName = normalizeChannelKey(first.channelDisplayName),
                        streamUrl = "",
                        groupTitle = first.category ?: "TV Guide",
                    )
                    matchedRows.add(ChannelEpgRow(synthetic, progs.sortedBy { it.startTimeMs }))
                }
            }
        }

        matchedRows
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentChannelGuideRefs: StateFlow<List<ChannelGuideRefEntity>> = combine(
        _currentChannel,
        guideRefs,
    ) { ch, refs ->
        if (ch == null || refs.isEmpty()) return@combine emptyList()
        val id = ch.tvgId
        val base = stripTvgIdSuffix(id)
        refs.filter {
            it.channelId.equals(id, true) ||
                it.channelId.substringBefore('@').equals(base, true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentChannelPrograms: StateFlow<List<EpgProgramEntity>> = combine(
        _currentChannel,
        programsByIdMap,
        programsByNameMap,
    ) { ch, byId, byName ->
        if (ch == null) return@combine emptyList()
        lookupProgramsForChannel(ch, byId, byName)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repo.ensurePresetsSeeded()
            val saved = prefs.settings.first()
            _aspectMode.value = saved.defaultAspectMode
            val targetId = saved.activePlaylistId
            val playlist = repo.getPlaylist(targetId) ?: IptvPresets.builtInPlaylists.first()
            if (!repo.hasChannels(playlist.id)) {
                syncPlaylistInternal(playlist, enrichWithApi = true)
            }
            if (saved.autoPlayLast && !saved.lastChannelUrl.isNullOrBlank()) {
                val found = allChannels.first { it.isNotEmpty() }
                    .firstOrNull { it.streamUrl == saved.lastChannelUrl }
                if (found != null) {
                    playChannel(found, expand = false)
                }
            }
        }

        // Tick clock every 30 seconds for accurate live EPG needle & progress bars
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    private fun lookupProgramsForChannel(
        ch: ChannelEntity,
        byId: Map<String, List<EpgProgramEntity>>,
        byName: Map<String, List<EpgProgramEntity>>,
    ): List<EpgProgramEntity> {
        if (ch.tvgId.isNotBlank()) {
            byId[ch.tvgId.lowercase()]?.let { return it }
            byId[stripTvgIdSuffix(ch.tvgId)]?.let { return it }
        }
        if (ch.normalizedName.length >= 3) {
            byName[ch.normalizedName]?.let { return it }
        }
        return emptyList()
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun selectCategory(cat: String) {
        _selectedCategory.value = cat
    }

    fun selectCountry(code: String?) {
        _selectedCountry.value = code
    }

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    fun toggleGridMode() {
        _isGridMode.value = !_isGridMode.value
    }

    fun setEpgDayOffset(offset: Int) {
        _selectedEpgDayOffset.value = offset
    }

    fun selectPlaylist(playlist: PlaylistEntity, forceSync: Boolean = false) {
        viewModelScope.launch {
            prefs.setActivePlaylistId(playlist.id)
            _selectedCategory.value = "All"
            _selectedCountry.value = null
            _favoritesOnly.value = false
            val cached = repo.hasChannels(playlist.id)
            if (!cached || forceSync) {
                syncPlaylistInternal(
                    playlist = playlist,
                    enrichWithApi = playlist.url.contains("iptv-org.github.io", ignoreCase = true),
                )
            }
        }
    }

    fun refreshActivePlaylist() {
        val current = activePlaylist.value ?: return
        selectPlaylist(current, forceSync = true)
    }

    private suspend fun syncPlaylistInternal(playlist: PlaylistEntity, enrichWithApi: Boolean) {
        if (_syncProgress.value.isActive) return
        _syncProgress.value = SyncProgress(isActive = true, label = "Loading ${playlist.name}", detail = "Connecting…")
        val result = repo.syncPlaylist(playlist, enrichWithApi) { status ->
            _syncProgress.value = SyncProgress(isActive = true, label = playlist.name, detail = status)
        }
        result.fold(
            onSuccess = { count ->
                _syncProgress.value = SyncProgress(isActive = false)
                _messages.tryEmit("Loaded $count channels from ${playlist.name}")
            },
            onFailure = { err ->
                _syncProgress.value = SyncProgress(isActive = false, error = err.message ?: "Failed to load playlist")
                _messages.tryEmit(err.message ?: "Could not load playlist")
            },
        )
    }

    fun addCustomPlaylist(name: String, url: String, epgUrl: String?) {
        if (_syncProgress.value.isActive) return
        viewModelScope.launch {
            _syncProgress.value = SyncProgress(isActive = true, label = name.ifBlank { "Custom Playlist" }, detail = "Fetching M3U…")
            val res = repo.addCustomPlaylist(name, url, epgUrl) { status ->
                _syncProgress.value = SyncProgress(isActive = true, label = name.ifBlank { "Custom Playlist" }, detail = status)
            }
            res.fold(
                onSuccess = { playlist ->
                    _syncProgress.value = SyncProgress(isActive = false)
                    prefs.setActivePlaylistId(playlist.id)
                    _selectedCategory.value = "All"
                    _selectedTab.value = MainTab.LIVE
                    _messages.tryEmit("Added ${playlist.name} (${playlist.channelCount} channels)")
                },
                onFailure = { err ->
                    _syncProgress.value = SyncProgress(isActive = false, error = err.message)
                    _messages.tryEmit("Playlist error: ${err.message ?: "Invalid URL"}")
                },
            )
        }
    }

    fun deleteCustomPlaylist(playlistId: String) {
        viewModelScope.launch {
            repo.deleteCustomPlaylist(playlistId)
            if (activePlaylistId.value == playlistId) {
                prefs.setActivePlaylistId(IptvPresets.DEFAULT_PLAYLIST_ID)
            }
            _messages.tryEmit("Playlist removed")
        }
    }

    fun syncEpgSource(source: EpgSourceEntity) {
        if (_syncProgress.value.isActive) return
        viewModelScope.launch {
            _syncProgress.value = SyncProgress(isActive = true, label = source.name, detail = "Connecting…")
            val res = repo.syncEpgSource(source, activePlaylistId.value) { status ->
                _syncProgress.value = SyncProgress(isActive = true, label = source.name, detail = status)
            }
            res.fold(
                onSuccess = { count ->
                    _syncProgress.value = SyncProgress(isActive = false)
                    _messages.tryEmit("Synced $count EPG programs")
                },
                onFailure = { err ->
                    _syncProgress.value = SyncProgress(isActive = false, error = err.message)
                    _messages.tryEmit("EPG error: ${err.message ?: "Download failed"}")
                },
            )
        }
    }

    fun addCustomEpgSource(name: String, url: String) {
        if (_syncProgress.value.isActive) return
        viewModelScope.launch {
            _syncProgress.value = SyncProgress(isActive = true, label = name.ifBlank { "XMLTV Guide" }, detail = "Downloading…")
            val res = repo.addCustomEpgSource(name, url, activePlaylistId.value) { status ->
                _syncProgress.value = SyncProgress(isActive = true, label = name.ifBlank { "XMLTV Guide" }, detail = status)
            }
            res.fold(
                onSuccess = { count ->
                    _syncProgress.value = SyncProgress(isActive = false)
                    _messages.tryEmit("Imported $count EPG programs")
                },
                onFailure = { err ->
                    _syncProgress.value = SyncProgress(isActive = false, error = err.message)
                    _messages.tryEmit("EPG error: ${err.message ?: "Invalid XMLTV URL"}")
                },
            )
        }
    }

    fun deleteCustomEpgSource(sourceId: String) {
        viewModelScope.launch {
            repo.deleteCustomEpgSource(sourceId)
            _messages.tryEmit("Guide source removed")
        }
    }

    fun clearEpgCache() {
        viewModelScope.launch {
            repo.clearEpgCache()
            _messages.tryEmit("EPG cache cleared")
        }
    }

    fun playChannel(channel: ChannelEntity, expand: Boolean = true) {
        if (channel.streamUrl.isBlank()) {
            _messages.tryEmit("No stream URL linked to ${channel.name}")
            return
        }
        _currentChannel.value = channel
        if (expand) _isPlayerExpanded.value = true
        playerManager.playChannel(channel)
        viewModelScope.launch {
            prefs.setLastChannelUrl(channel.streamUrl)
            repo.recordWatchHistory(channel)
        }
    }

    fun playFavorite(fav: FavoriteEntity) {
        playChannel(
            ChannelEntity(
                id = fav.channelId,
                playlistId = "favorite",
                tvgId = fav.tvgId,
                name = fav.name,
                normalizedName = normalizeChannelKey(fav.name),
                streamUrl = fav.streamUrl,
                logoUrl = fav.logoUrl,
                groupTitle = fav.groupTitle,
                countryFlag = fav.countryFlag,
                quality = fav.quality,
                userAgent = fav.userAgent,
                referrer = fav.referrer,
            )
        )
    }

    fun playHistoryItem(item: WatchHistoryEntity) {
        playChannel(
            ChannelEntity(
                id = item.channelId,
                playlistId = "history",
                tvgId = item.tvgId,
                name = item.name,
                normalizedName = normalizeChannelKey(item.name),
                streamUrl = item.streamUrl,
                logoUrl = item.logoUrl,
                groupTitle = item.groupTitle,
                countryFlag = item.countryFlag,
                quality = item.quality,
                userAgent = item.userAgent,
                referrer = item.referrer,
            )
        )
    }

    fun zapRelative(delta: Int) {
        val current = _currentChannel.value ?: return
        val list = filteredChannels.value.ifEmpty { visibleChannelsBase.value }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.streamUrl == current.streamUrl }
        val nextIdx = if (idx < 0) 0 else (idx + delta + list.size) % list.size
        playChannel(list[nextIdx], expand = _isPlayerExpanded.value)
    }

    fun expandPlayer() {
        if (_currentChannel.value != null) {
            _isPlayerExpanded.value = true
        }
    }

    fun minimizePlayer() {
        _isFullscreen.value = false
        _isPlayerExpanded.value = false
    }

    fun setFullscreen(enabled: Boolean) {
        _isFullscreen.value = enabled
    }

    fun closePlayer() {
        _isFullscreen.value = false
        _isPlayerExpanded.value = false
        _currentChannel.value = null
        playerManager.stop()
    }

    fun cycleAspectMode() {
        val modes = AspectMode.entries
        val next = modes[(modes.indexOf(_aspectMode.value) + 1) % modes.size]
        _aspectMode.value = next
    }

    fun selectTrack(option: TrackOption) {
        playerManager.selectTrack(option)
    }

    fun toggleFavorite(channel: ChannelEntity) {
        val isFav = channel.streamUrl in favoriteUrls.value
        viewModelScope.launch {
            repo.toggleFavorite(channel, isFav)
            _messages.tryEmit(if (isFav) "Removed from Favorites" else "Added to Favorites")
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repo.clearWatchHistory()
            _messages.tryEmit("Watch history cleared")
        }
    }

    // Settings mutations
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { prefs.setDarkTheme(enabled) }
    fun setHideGeoBlocked(enabled: Boolean) = viewModelScope.launch { prefs.setHideGeoBlocked(enabled) }
    fun setHideNot247(enabled: Boolean) = viewModelScope.launch { prefs.setHideNot247(enabled) }
    fun setHideNsfw(enabled: Boolean) = viewModelScope.launch { prefs.setHideNsfw(enabled) }
    fun setAutoPlayLast(enabled: Boolean) = viewModelScope.launch { prefs.setAutoPlayLast(enabled) }
    fun setDefaultAspectMode(mode: AspectMode) = viewModelScope.launch {
        prefs.setDefaultAspectMode(mode)
        _aspectMode.value = mode
    }

    fun dismissSyncError() {
        _syncProgress.value = _syncProgress.value.copy(error = null)
    }

    private fun defaultDayBounds(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis to (cal.timeInMillis + 24L * 3600_000L)
    }
}

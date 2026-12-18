package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelGuideRefEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY isBuiltIn DESC, lastSyncedAt DESC, name ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylistById(id: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistsIgnore(playlists: List<PlaylistEntity>)

    @Query("DELETE FROM playlists WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomPlaylist(id: String)

    // Channels
    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY channelNumber ASC, name ASC")
    fun observeChannelsByPlaylist(playlistId: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY channelNumber ASC, name ASC")
    suspend fun getChannelsByPlaylistOnce(playlistId: String): List<ChannelEntity>

    @Query("SELECT COUNT(*) FROM channels WHERE playlistId = :playlistId")
    suspend fun countChannelsInPlaylist(playlistId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsByPlaylist(playlistId: String)

    @Transaction
    suspend fun replacePlaylistChannels(playlistId: String, channels: List<ChannelEntity>, syncedAt: Long) {
        deleteChannelsByPlaylist(playlistId)
        channels.chunked(400).forEach { insertChannels(it) }
        updatePlaylistSyncMeta(playlistId, channels.size, syncedAt)
    }

    @Query("UPDATE playlists SET channelCount = :count, lastSyncedAt = :syncedAt WHERE id = :playlistId")
    suspend fun updatePlaylistSyncMeta(playlistId: String, count: Int, syncedAt: Long)

    // Favorites
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE streamUrl = :streamUrl")
    suspend fun deleteFavorite(streamUrl: String)

    // Watch History
    @Query("SELECT * FROM watch_history ORDER BY watchedAt DESC LIMIT 50")
    fun observeHistory(): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: WatchHistoryEntity)

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()

    // EPG Sources
    @Query("SELECT * FROM epg_sources ORDER BY isBuiltIn DESC, lastSyncedAt DESC, name ASC")
    fun observeEpgSources(): Flow<List<EpgSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpgSource(source: EpgSourceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEpgSourcesIgnore(sources: List<EpgSourceEntity>)

    @Query("DELETE FROM epg_sources WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomEpgSource(id: String)

    @Query("UPDATE epg_sources SET programCount = :programCount, channelCount = :channelCount, lastSyncedAt = :syncedAt WHERE id = :sourceId")
    suspend fun updateEpgSourceSyncMeta(sourceId: String, programCount: Int, channelCount: Int, syncedAt: Long)

    // EPG Programs
    @Query("SELECT * FROM epg_programs WHERE endTimeMs >= :fromMs AND startTimeMs <= :toMs ORDER BY startTimeMs ASC")
    fun observeProgramsInWindow(fromMs: Long, toMs: Long): Flow<List<EpgProgramEntity>>

    @Query("SELECT COUNT(*) FROM epg_programs")
    fun observeTotalProgramCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrograms(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE sourceId = :sourceId")
    suspend fun deleteProgramsBySource(sourceId: String)

    @Query("DELETE FROM epg_programs")
    suspend fun clearAllPrograms()

    @Transaction
    suspend fun replaceEpgPrograms(
        sourceId: String,
        programs: List<EpgProgramEntity>,
        channelCount: Int,
        syncedAt: Long,
    ) {
        deleteProgramsBySource(sourceId)
        programs.chunked(500).forEach { insertPrograms(it) }
        updateEpgSourceSyncMeta(sourceId, programs.size, channelCount, syncedAt)
    }

    // Channel Guide Refs from iptv-org/api/guides.json
    @Query("SELECT * FROM channel_guide_refs ORDER BY site ASC LIMIT 2000")
    fun observeGuideRefs(): Flow<List<ChannelGuideRefEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGuideRefs(refs: List<ChannelGuideRefEntity>)

    @Query("DELETE FROM channel_guide_refs")
    suspend fun clearGuideRefs()

    @Transaction
    suspend fun replaceGuideRefs(refs: List<ChannelGuideRefEntity>) {
        clearGuideRefs()
        refs.chunked(400).forEach { insertGuideRefs(it) }
    }
}

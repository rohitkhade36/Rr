package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MainTab(val label: String) {
    LIVE("Live"),
    GUIDE("Guide"),
    PLAYLISTS("Playlists"),
    LIBRARY("Library"),
}

enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
}

enum class PlaylistKind {
    IPTV_ORG_CATEGORY,
    IPTV_ORG_COUNTRY,
    CUSTOM,
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val epgUrl: String? = null,
    val description: String = "",
    val kind: String = PlaylistKind.CUSTOM.name,
    val channelCount: Int = 0,
    val lastSyncedAt: Long = 0L,
    val isBuiltIn: Boolean = false,
)

@Entity(
    tableName = "channels",
    indices = [
        Index("playlistId"),
        Index("tvgId"),
        Index("groupTitle"),
        Index("countryCode"),
        Index("normalizedName"),
    ],
)
data class ChannelEntity(
    @PrimaryKey val id: String,
    val playlistId: String,
    val tvgId: String,
    val name: String,
    val normalizedName: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val groupTitle: String = "General",
    val countryCode: String? = null,
    val countryName: String? = null,
    val countryFlag: String? = null,
    val network: String? = null,
    val website: String? = null,
    val quality: String? = null,
    val channelNumber: Int = 0,
    val userAgent: String? = null,
    val referrer: String? = null,
    val isGeoBlocked: Boolean = false,
    val isNot247: Boolean = false,
    val isNsfw: Boolean = false,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val streamUrl: String,
    val channelId: String,
    val tvgId: String,
    val name: String,
    val logoUrl: String?,
    val groupTitle: String,
    val quality: String?,
    val countryFlag: String?,
    val userAgent: String?,
    val referrer: String?,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val streamUrl: String,
    val channelId: String,
    val tvgId: String,
    val name: String,
    val logoUrl: String?,
    val groupTitle: String,
    val quality: String?,
    val countryFlag: String?,
    val userAgent: String?,
    val referrer: String?,
    val watchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "epg_sources")
data class EpgSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val lastSyncedAt: Long = 0L,
    val programCount: Int = 0,
    val channelCount: Int = 0,
    val isBuiltIn: Boolean = false,
)

@Entity(
    tableName = "epg_programs",
    indices = [
        Index("sourceId"),
        Index("epgChannelId"),
        Index("normalizedChannelName"),
        Index("startTimeMs"),
        Index("endTimeMs"),
    ],
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceId: String,
    val epgChannelId: String,
    val channelDisplayName: String,
    val normalizedChannelName: String,
    val title: String,
    val description: String? = null,
    val category: String? = null,
    val startTimeMs: Long,
    val endTimeMs: Long,
)

@Entity(
    tableName = "channel_guide_refs",
    indices = [Index("channelId")],
)
data class ChannelGuideRefEntity(
    @PrimaryKey val id: String,
    val channelId: String,
    val site: String,
    val siteId: String,
    val siteName: String,
    val lang: String,
)

data class CountryMeta(
    val code: String,
    val name: String,
    val flag: String,
)

data class CategoryMeta(
    val id: String,
    val name: String,
    val description: String,
)

data class ChannelMeta(
    val id: String,
    val name: String,
    val country: String?,
    val network: String?,
    val website: String?,
    val isNsfw: Boolean,
    val isClosed: Boolean,
)

data class NowNextPrograms(
    val current: EpgProgramEntity? = null,
    val next: EpgProgramEntity? = null,
)

data class ChannelEpgRow(
    val channel: ChannelEntity,
    val programs: List<EpgProgramEntity>,
)

data class TrackOption(
    val id: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean,
)

data class StreamTechnicalInfo(
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val bitrateKbps: Int = 0,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val isLive: Boolean = true,
    val liveOffsetMs: Long = 0L,
    val mimeType: String? = null,
)

data class SyncProgress(
    val isActive: Boolean = false,
    val label: String = "",
    val detail: String = "",
    val error: String? = null,
)

fun normalizeChannelKey(input: String): String {
    if (input.isBlank()) return ""
    var cleaned = input.lowercase()
    cleaned = cleaned.replace(Regex("""\([^)]*\)"""), " ")
    cleaned = cleaned.replace(Regex("""\[[^\]]*]"""), " ")
    cleaned = cleaned.replace(Regex("""\b(hd|fhd|uhd|4k|sd|hevc|raw|tv|channel|live)\b"""), " ")
    cleaned = cleaned.replace(Regex("""[^a-z0-9]"""), "")
    return cleaned
}

fun stripTvgIdSuffix(tvgId: String): String {
    return tvgId.substringBefore('@').lowercase().trim()
}

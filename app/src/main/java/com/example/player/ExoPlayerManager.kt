package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.model.ChannelEntity
import com.example.data.model.StreamTechnicalInfo
import com.example.data.model.TrackOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient

enum class PlaybackPhase {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    ERROR,
}

data class PlayerSnapshot(
    val phase: PlaybackPhase = PlaybackPhase.IDLE,
    val isMuted: Boolean = false,
    val errorMessage: String? = null,
    val videoTracks: List<TrackOption> = emptyList(),
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val techInfo: StreamTechnicalInfo = StreamTechnicalInfo(),
    val isAtLiveEdge: Boolean = true,
)

@OptIn(UnstableApi::class)
class ExoPlayerManager(
    context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private val appContext: Context = context.applicationContext ?: context
    private var currentChannel: ChannelEntity? = null

    private val _snapshot = MutableStateFlow(PlayerSnapshot())
    val snapshot: StateFlow<PlayerSnapshot> = _snapshot.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePhase()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePhase()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                player.seekToDefaultPosition()
                player.prepare()
                player.play()
                return
            }
            val friendly = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Network connection timed out"
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "Broadcast server rejected request (may be geo-blocked)"
                PlaybackException.ERROR_CODE_IO_CLEARTEXT_NOT_PERMITTED -> "Insecure HTTP stream blocked"
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED -> "Unsupported stream format"
                else -> error.errorCodeName.replace("ERROR_CODE_", "").replace('_', ' ').lowercase()
                    .replaceFirstChar { it.uppercase() }
            }
            _snapshot.update { it.copy(phase = PlaybackPhase.ERROR, errorMessage = friendly) }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val videos = mutableListOf<TrackOption>()
            val audios = mutableListOf<TrackOption>()
            val subs = mutableListOf<TrackOption>()
            var videoCodec: String? = null
            var audioCodec: String? = null
            var bitrateKbps = 0
            var mimeType: String? = null

            tracks.groups.forEachIndexed { gIdx, group ->
                for (tIdx in 0 until group.length) {
                    val format = group.getTrackFormat(tIdx)
                    val selected = group.isTrackSelected(tIdx)
                    when (group.type) {
                        C.TRACK_TYPE_VIDEO -> {
                            val label = buildVideoLabel(format)
                            videos.add(TrackOption("v_${gIdx}_$tIdx", gIdx, tIdx, label, selected))
                            if (selected) {
                                videoCodec = format.codecs ?: format.sampleMimeType
                                if (format.bitrate > 0) bitrateKbps = format.bitrate / 1000
                                mimeType = format.containerMimeType ?: format.sampleMimeType
                            }
                        }

                        C.TRACK_TYPE_AUDIO -> {
                            val label = buildAudioLabel(format)
                            audios.add(TrackOption("a_${gIdx}_$tIdx", gIdx, tIdx, label, selected))
                            if (selected) audioCodec = format.codecs ?: format.sampleMimeType
                        }

                        C.TRACK_TYPE_TEXT -> {
                            val label = format.label ?: format.language?.uppercase() ?: "Subtitles ${tIdx + 1}"
                            subs.add(TrackOption("s_${gIdx}_$tIdx", gIdx, tIdx, label, selected))
                        }
                    }
                }
            }

            _snapshot.update { current ->
                current.copy(
                    videoTracks = videos,
                    audioTracks = audios,
                    subtitleTracks = subs,
                    techInfo = current.techInfo.copy(
                        videoCodec = videoCodec ?: current.techInfo.videoCodec,
                        audioCodec = audioCodec ?: current.techInfo.audioCodec,
                        bitrateKbps = if (bitrateKbps > 0) bitrateKbps else current.techInfo.bitrateKbps,
                        mimeType = mimeType ?: current.techInfo.mimeType,
                    ),
                )
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _snapshot.update {
                    it.copy(
                        techInfo = it.techInfo.copy(
                            videoWidth = videoSize.width,
                            videoHeight = videoSize.height,
                        )
                    )
                }
            }
        }
    }

    val player: ExoPlayer = buildPlayer()

    init {
        player.addListener(playerListener)
    }

    private fun buildPlayer(): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000,
            )
            .build()

        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("SignalTV-Android/1.0 ExoPlayer")

        return ExoPlayer.Builder(appContext)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(dataSourceFactory)
                    .setLiveTargetOffsetMs(6_000L)
            )
            .build()
            .apply {
                playWhenReady = true
            }
    }

    private fun updatePhase() {
        val phase = when (player.playbackState) {
            Player.STATE_IDLE -> if (_snapshot.value.errorMessage != null) PlaybackPhase.ERROR else PlaybackPhase.IDLE
            Player.STATE_BUFFERING -> PlaybackPhase.BUFFERING
            Player.STATE_READY -> if (player.playWhenReady) PlaybackPhase.PLAYING else PlaybackPhase.PAUSED
            Player.STATE_ENDED -> PlaybackPhase.PAUSED
            else -> PlaybackPhase.IDLE
        }
        val isLive = player.isCurrentMediaItemLive
        val offsetMs = if (isLive) player.currentLiveOffset.coerceAtLeast(0L) else 0L
        _snapshot.update {
            it.copy(
                phase = phase,
                errorMessage = if (phase == PlaybackPhase.PLAYING || phase == PlaybackPhase.BUFFERING) null else it.errorMessage,
                isAtLiveEdge = !isLive || offsetMs < 20_000L,
                techInfo = it.techInfo.copy(isLive = isLive, liveOffsetMs = offsetMs),
            )
        }
    }

    fun playChannel(channel: ChannelEntity) {
        currentChannel = channel
        _snapshot.update {
            PlayerSnapshot(
                phase = PlaybackPhase.BUFFERING,
                isMuted = it.isMuted,
                errorMessage = null,
            )
        }

        val headers = HashMap<String, String>()
        if (!channel.referrer.isNullOrBlank()) {
            headers["Referer"] = channel.referrer
        }
        val userAgent = channel.userAgent?.takeIf { it.isNotBlank() } ?: "SignalTV-Android/1.0 ExoPlayer"
        val factory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(userAgent)
            .setDefaultRequestProperties(headers)

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(channel.streamUrl))
            .setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setMaxPlaybackSpeed(1.03f)
                    .setMinPlaybackSpeed(0.97f)
                    .build()
            )
            .build()

        val mediaSource = DefaultMediaSourceFactory(factory).createMediaSource(mediaItem)
        player.setMediaSource(mediaSource)
        player.prepare()
        player.play()
    }

    fun retry() {
        currentChannel?.let { playChannel(it) }
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE) {
                retry()
            } else {
                player.play()
            }
        }
        updatePhase()
    }

    fun pause() {
        player.pause()
        updatePhase()
    }

    fun goLive() {
        if (player.isCurrentMediaItemLive) {
            player.seekToDefaultPosition()
            player.play()
            updatePhase()
        }
    }

    fun toggleMute() {
        val nextMuted = !_snapshot.value.isMuted
        player.volume = if (nextMuted) 0f else 1f
        _snapshot.update { it.copy(isMuted = nextMuted) }
    }

    fun stop() {
        currentChannel = null
        player.stop()
        player.clearMediaItems()
        _snapshot.value = PlayerSnapshot(isMuted = _snapshot.value.isMuted)
    }

    fun selectTrack(option: TrackOption) {
        val groups = player.currentTracks.groups
        val group = groups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(override)
            .build()
    }

    fun clearTrackOverride(trackType: Int) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(trackType)
            .build()
    }

    fun release() {
        player.removeListener(playerListener)
        player.release()
    }

    private fun buildVideoLabel(format: Format): String {
        val res = if (format.height > 0) "${format.height}p" else "Auto"
        val fps = if (format.frameRate > 0f) " ${format.frameRate.toInt()}fps" else ""
        val br = if (format.bitrate > 0) " · ${format.bitrate / 1000} kbps" else ""
        return "$res$fps$br"
    }

    private fun buildAudioLabel(format: Format): String {
        val lang = format.label ?: format.language?.uppercase() ?: "Default"
        val ch = when (format.channelCount) {
            1 -> " Mono"
            2 -> " Stereo"
            6 -> " 5.1"
            else -> ""
        }
        return "$lang$ch"
    }
}

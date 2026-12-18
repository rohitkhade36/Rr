package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.AspectMode
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelGuideRefEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.NowNextPrograms
import com.example.data.model.TrackOption
import com.example.player.ExoPlayerManager
import com.example.player.PlaybackPhase
import com.example.player.PlayerSnapshot
import com.example.ui.components.ChannelListCard
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LiveBadge
import com.example.ui.components.MetaChip
import com.example.ui.components.TrackSelectorSheet
import com.example.ui.components.formatClock
import com.example.ui.theme.LiveCrimson
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: ChannelEntity,
    playerManager: ExoPlayerManager,
    snapshot: PlayerSnapshot,
    channels: List<ChannelEntity>,
    favoriteUrls: Set<String>,
    nowNextByChannelId: Map<String, NowNextPrograms>,
    currentPrograms: List<EpgProgramEntity>,
    guideRefs: List<ChannelGuideRefEntity>,
    nowMillis: Long,
    aspectMode: AspectMode,
    isFullscreen: Boolean,
    isInPipMode: Boolean,
    onToggleFullscreen: (Boolean) -> Unit,
    onCycleAspectMode: () -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSelectChannel: (ChannelEntity) -> Unit,
    onZapRelative: (Int) -> Unit,
    onSelectTrack: (TrackOption) -> Unit,
    onOpenGuideTab: () -> Unit,
    onRequestPip: () -> Unit,
    onMinimize: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var showTracksSheet by remember { mutableStateOf(false) }
    var gestureFeedback by remember { mutableStateOf<Pair<String, Float>?>(null) }

    // Manage system bars + orientation when toggling fullscreen
    LaunchedEffect(isFullscreen, isInPipMode) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullscreen || isInPipMode) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = activity?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, snapshot.phase, controlsLocked, showChannelDrawer) {
        if (controlsVisible && snapshot.phase == PlaybackPhase.PLAYING && !showChannelDrawer) {
            delay(4000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureFeedback) {
        if (gestureFeedback != null) {
            delay(900L)
            gestureFeedback = null
        }
    }

    BackHandler {
        when {
            showChannelDrawer -> showChannelDrawer = false
            isFullscreen -> {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                onToggleFullscreen(false)
            }
            else -> onMinimize()
        }
    }

    val effectiveFullscreen = isFullscreen || isLandscape || isInPipMode
    val currentProgram = currentPrograms.firstOrNull { nowMillis in it.startTimeMs until it.endTimeMs }

    val videoContent: @Composable (Modifier) -> Unit = { videoModifier ->
        VideoSurfaceWithOverlay(
            modifier = videoModifier,
            channel = channel,
            playerManager = playerManager,
            snapshot = snapshot,
            currentProgram = currentProgram,
            nowMillis = nowMillis,
            aspectMode = aspectMode,
            isFavorite = channel.streamUrl in favoriteUrls,
            effectiveFullscreen = effectiveFullscreen,
            isInPipMode = isInPipMode,
            controlsVisible = controlsVisible && !isInPipMode,
            controlsLocked = controlsLocked,
            gestureFeedback = gestureFeedback,
            onToggleControls = { controlsVisible = !controlsVisible },
            onDoubleTap = {
                if (effectiveFullscreen && !controlsLocked) onCycleAspectMode()
                else if (!controlsLocked) playerManager.togglePlayPause()
            },
            onVerticalGesture = { isLeft, delta ->
                if (effectiveFullscreen && !controlsLocked && activity != null) {
                    if (isLeft) {
                        val lp = activity.window.attributes
                        val currentB = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                        val nextB = (currentB + delta).coerceIn(0.05f, 1f)
                        lp.screenBrightness = nextB
                        activity.window.attributes = lp
                        gestureFeedback = "Brightness" to nextB
                    } else {
                        val am = context.getSystemService(AudioManager::class.java)
                        if (am != null) {
                            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
                            val next = (cur + delta).coerceIn(0f, 1f)
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, (next * max).toInt(), 0)
                            gestureFeedback = "Volume" to next
                        }
                    }
                }
            },
            onBackOrMinimize = {
                if (isFullscreen || isLandscape) {
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    onToggleFullscreen(false)
                } else {
                    onMinimize()
                }
            },
            onToggleFullscreen = {
                val target = !isFullscreen
                onToggleFullscreen(target)
                activity?.requestedOrientation = if (target) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            },
            onCycleAspectMode = onCycleAspectMode,
            onToggleFavorite = { onToggleFavorite(channel) },
            onToggleLock = {
                controlsLocked = !controlsLocked
                controlsVisible = true
            },
            onOpenTracks = { showTracksSheet = true },
            onOpenDrawer = { showChannelDrawer = true },
            onRequestPip = onRequestPip,
            onZapRelative = onZapRelative,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (effectiveFullscreen) {
            videoContent(Modifier.fillMaxSize())
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 800.dp
                if (isWide) {
                    // Canonical tablet / unfolded two-pane layout
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.45f)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            videoContent(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                            ChannelSummaryHeader(
                                channel = channel,
                                snapshot = snapshot,
                                currentProgram = currentProgram,
                                nowMillis = nowMillis,
                                isFavorite = channel.streamUrl in favoriteUrls,
                                onToggleFavorite = { onToggleFavorite(channel) },
                                onZapRelative = onZapRelative,
                                onOpenTracks = { showTracksSheet = true },
                            )
                            PlayerDetailTabs(
                                channel = channel,
                                snapshot = snapshot,
                                channels = channels,
                                favoriteUrls = favoriteUrls,
                                nowNextByChannelId = nowNextByChannelId,
                                currentPrograms = currentPrograms,
                                guideRefs = guideRefs,
                                nowMillis = nowMillis,
                                showChannelsTab = false,
                                onSelectChannel = onSelectChannel,
                                onToggleFavorite = onToggleFavorite,
                                onOpenGuideTab = {
                                    onMinimize()
                                    onOpenGuideTab()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                Text(
                                    text = "Channels (${channels.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                )
                            }
                            items(channels, key = { it.id }) { ch ->
                                ChannelListCard(
                                    channel = ch,
                                    isPlaying = ch.streamUrl == channel.streamUrl,
                                    isFavorite = ch.streamUrl in favoriteUrls,
                                    nowNext = nowNextByChannelId[ch.id],
                                    nowMillis = nowMillis,
                                    onClick = { onSelectChannel(ch) },
                                    onToggleFavorite = { onToggleFavorite(ch) },
                                )
                            }
                        }
                    }
                } else {
                    // Portrait handheld layout: sticky 16:9 docked player + tabbed guide/switcher below
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        videoContent(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        ChannelSummaryHeader(
                            channel = channel,
                            snapshot = snapshot,
                            currentProgram = currentProgram,
                            nowMillis = nowMillis,
                            isFavorite = channel.streamUrl in favoriteUrls,
                            onToggleFavorite = { onToggleFavorite(channel) },
                            onZapRelative = onZapRelative,
                            onOpenTracks = { showTracksSheet = true },
                        )
                        PlayerDetailTabs(
                            channel = channel,
                            snapshot = snapshot,
                            channels = channels,
                            favoriteUrls = favoriteUrls,
                            nowNextByChannelId = nowNextByChannelId,
                            currentPrograms = currentPrograms,
                            guideRefs = guideRefs,
                            nowMillis = nowMillis,
                            showChannelsTab = true,
                            onSelectChannel = onSelectChannel,
                            onToggleFavorite = onToggleFavorite,
                            onOpenGuideTab = {
                                onMinimize()
                                onOpenGuideTab()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Slide-out quick channel zapper drawer in fullscreen
        AnimatedVisibility(
            visible = showChannelDrawer,
            enter = fadeIn() + slideInHorizontally { it },
            exit = fadeOut() + slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Channel Zapper",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(onClick = { showChannelDrawer = false }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(channels, key = { it.id }) { ch ->
                            val isActive = ch.streamUrl == channel.streamUrl
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectChannel(ch)
                                        showChannelDrawer = false
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ChannelLogo(name = ch.name, logoUrl = ch.logoUrl, size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = nowNextByChannelId[ch.id]?.current?.title ?: ch.groupTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTracksSheet) {
        TrackSelectorSheet(
            videoTracks = snapshot.videoTracks,
            audioTracks = snapshot.audioTracks,
            subtitleTracks = snapshot.subtitleTracks,
            onSelect = onSelectTrack,
            onDismiss = { showTracksSheet = false },
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoSurfaceWithOverlay(
    modifier: Modifier,
    channel: ChannelEntity,
    playerManager: ExoPlayerManager,
    snapshot: PlayerSnapshot,
    currentProgram: EpgProgramEntity?,
    nowMillis: Long,
    aspectMode: AspectMode,
    isFavorite: Boolean,
    effectiveFullscreen: Boolean,
    isInPipMode: Boolean,
    controlsVisible: Boolean,
    controlsLocked: Boolean,
    gestureFeedback: Pair<String, Float>?,
    onToggleControls: () -> Unit,
    onDoubleTap: () -> Unit,
    onVerticalGesture: (isLeft: Boolean, delta: Float) -> Unit,
    onBackOrMinimize: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onCycleAspectMode: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleLock: () -> Unit,
    onOpenTracks: () -> Unit,
    onOpenDrawer: () -> Unit,
    onRequestPip: () -> Unit,
    onZapRelative: (Int) -> Unit,
) {
    val resizeMode = when (aspectMode) {
        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    }

    var accumulatedDelta by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(effectiveFullscreen, controlsLocked) {
                detectTapGestures(
                    onTap = { onToggleControls() },
                    onDoubleTap = { onDoubleTap() },
                )
            }
            .pointerInput(effectiveFullscreen, controlsLocked) {
                if (effectiveFullscreen && !controlsLocked) {
                    detectVerticalDragGestures(
                        onDragStart = { accumulatedDelta = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val isLeft = change.position.x < size.width / 2f
                            val normDelta = -dragAmount / (size.height.coerceAtLeast(1) * 0.7f)
                            onVerticalGesture(isLeft, normDelta)
                        },
                    )
                }
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = playerManager.player
                    useController = false
                    keepScreenOn = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                view.player = playerManager.player
                view.resizeMode = resizeMode
            },
        )

        // Error fallback state with generated broadcast standby art
        if (snapshot.phase == PlaybackPhase.ERROR && !isInPipMode) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.img_signal_standby),
                    contentDescription = stringResource(R.string.content_desc_standby_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f))
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Text(
                        text = snapshot.errorMessage ?: stringResource(R.string.player_error_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.player_error_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { playerManager.retry() },
                            modifier = Modifier.testTag("player_retry_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_retry))
                        }
                        OutlinedButton(
                            onClick = { onZapRelative(1) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        ) {
                            Text("Next Channel", color = Color.White)
                        }
                    }
                }
            }
        }

        // Buffering indicator
        if (snapshot.phase == PlaybackPhase.BUFFERING && !isInPipMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(30.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Gesture brightness / volume indicator
        if (gestureFeedback != null && !isInPipMode) {
            val (label, value) = gestureFeedback
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.78f),
            ) {
                Column(
                    modifier = Modifier
                        .width(150.dp)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (label == "Brightness") Icons.Filled.Brightness6 else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$label ${(value * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { value },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                }
            }
        }

        // Translucent controls overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.18f),
                                Color.Black.copy(alpha = 0.80f),
                            )
                        )
                    ),
            ) {
                if (controlsLocked) {
                    IconButton(
                        onClick = onToggleLock,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.content_desc_lock),
                            tint = Color.White,
                        )
                    }
                } else {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBackOrMinimize,
                            modifier = Modifier.testTag("player_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.content_desc_back),
                                tint = Color.White,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = currentProgram?.title
                                ?: buildString {
                                    append(channel.groupTitle)
                                    if (snapshot.techInfo.videoHeight > 0) append(" · ${snapshot.techInfo.videoHeight}p")
                                }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onOpenTracks, modifier = Modifier.testTag("player_tracks_button")) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.content_desc_tracks),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onRequestPip, modifier = Modifier.testTag("player_pip_button")) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.content_desc_pip),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (effectiveFullscreen) {
                            IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("player_drawer_button")) {
                                Icon(
                                    imageVector = Icons.Filled.List,
                                    contentDescription = stringResource(R.string.content_desc_channels_drawer),
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    // Center transport controls
                    if (snapshot.phase != PlaybackPhase.ERROR) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            IconButton(
                                onClick = { onZapRelative(-1) },
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.42f), CircleShape)
                                    .testTag("player_prev_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = stringResource(R.string.content_desc_prev_channel),
                                    tint = Color.White,
                                )
                            }
                            if (snapshot.phase != PlaybackPhase.BUFFERING) {
                                IconButton(
                                    onClick = { playerManager.togglePlayPause() },
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                                        .testTag("player_play_pause_button"),
                                ) {
                                    Icon(
                                        imageVector = if (snapshot.phase == PlaybackPhase.PLAYING) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = stringResource(R.string.content_desc_play_pause),
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onZapRelative(1) },
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.42f), CircleShape)
                                    .testTag("player_next_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = stringResource(R.string.content_desc_next_channel),
                                    tint = Color.White,
                                )
                            }
                        }
                    }

                    // Bottom bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clickable { playerManager.goLive() }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("player_go_live_button"),
                        ) {
                            LiveBadge(
                                label = if (snapshot.isAtLiveEdge) "LIVE" else "GO LIVE",
                                pulsing = snapshot.isAtLiveEdge,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        if (snapshot.techInfo.videoHeight > 0) {
                            MetaChip("${snapshot.techInfo.videoHeight}p", accent = Color(0xFF7DD3FC))
                        } else if (!channel.quality.isNullOrBlank()) {
                            MetaChip(channel.quality, accent = Color(0xFF7DD3FC))
                        }
                        Spacer(Modifier.weight(1f))
                        if (effectiveFullscreen) {
                            IconButton(onClick = onToggleLock) {
                                Icon(
                                    imageVector = Icons.Filled.LockOpen,
                                    contentDescription = stringResource(R.string.content_desc_lock),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = onToggleFavorite) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = stringResource(R.string.content_desc_favorite),
                                    tint = if (isFavorite) LiveCrimson else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(onClick = { playerManager.toggleMute() }, modifier = Modifier.testTag("player_mute_button")) {
                            Icon(
                                imageVector = if (snapshot.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.content_desc_mute),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onCycleAspectMode, modifier = Modifier.testTag("player_aspect_button")) {
                            Icon(
                                imageVector = Icons.Filled.AspectRatio,
                                contentDescription = stringResource(R.string.content_desc_aspect_ratio),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onToggleFullscreen, modifier = Modifier.testTag("player_fullscreen_button")) {
                            Icon(
                                imageVector = if (effectiveFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = stringResource(R.string.content_desc_fullscreen),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    // Current program thin progress line right at the bottom edge of the video frame
                    if (currentProgram != null) {
                        val dur = (currentProgram.endTimeMs - currentProgram.startTimeMs).coerceAtLeast(1L)
                        val progress = ((nowMillis - currentProgram.startTimeMs).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .align(Alignment.BottomCenter),
                            color = LiveCrimson,
                            trackColor = Color.White.copy(alpha = 0.25f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelSummaryHeader(
    channel: ChannelEntity,
    snapshot: PlayerSnapshot,
    currentProgram: EpgProgramEntity?,
    nowMillis: Long,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onZapRelative: (Int) -> Unit,
    onOpenTracks: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChannelLogo(name = channel.name, logoUrl = channel.logoUrl, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        LiveBadge()
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = buildString {
                                if (!channel.countryFlag.isNullOrBlank()) append("${channel.countryFlag} ")
                                append(channel.groupTitle)
                                if (!channel.countryName.isNullOrBlank()) append(" · ${channel.countryName}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (snapshot.techInfo.bitrateKbps > 0) {
                            MetaChip("${snapshot.techInfo.bitrateKbps} kbps")
                        }
                    }
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("player_header_fav_button")) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.content_desc_favorite),
                        tint = if (isFavorite) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (currentProgram != null) {
                val dur = (currentProgram.endTimeMs - currentProgram.startTimeMs).coerceAtLeast(1L)
                val progress = ((nowMillis - currentProgram.startTimeMs).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = currentProgram.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${formatClock(currentProgram.startTimeMs)}–${formatClock(currentProgram.endTimeMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                            color = LiveCrimson,
                            trackColor = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onZapRelative(-1) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Prev")
                }
                OutlinedButton(
                    onClick = onOpenTracks,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Quality")
                }
                OutlinedButton(
                    onClick = { onZapRelative(1) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Next")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayerDetailTabs(
    channel: ChannelEntity,
    snapshot: PlayerSnapshot,
    channels: List<ChannelEntity>,
    favoriteUrls: Set<String>,
    nowNextByChannelId: Map<String, NowNextPrograms>,
    currentPrograms: List<EpgProgramEntity>,
    guideRefs: List<ChannelGuideRefEntity>,
    nowMillis: Long,
    showChannelsTab: Boolean,
    onSelectChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenGuideTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = if (showChannelsTab) listOf("Schedule", "Channels", "Stream Info")
    else listOf("Schedule", "Stream Info")
    var selectedIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, tabs.lastIndex)

    Column(modifier = modifier) {
        PrimaryTabRow(
            selectedTabIndex = safeIdx,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = safeIdx == idx,
                    onClick = { selectedIdx = idx },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    },
                )
            }
        }

        val currentLabel = tabs[safeIdx]
        when (currentLabel) {
            "Schedule" -> {
                val upcoming = currentPrograms.filter { it.endTimeMs >= nowMillis }
                if (upcoming.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No XMLTV Schedule Loaded",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (guideRefs.isNotEmpty()) {
                                "iptv-org lists ${guideRefs.size} guide source(s) including ${guideRefs.first().site}. Open Guide to load an XMLTV feed."
                            } else {
                                "Load an XMLTV (.xml or .xml.gz) feed in the Guide tab to display live listings for ${channel.name}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = onOpenGuideTab) {
                            Text("Open Program Guide")
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(upcoming, key = { "${it.id}_${it.startTimeMs}" }) { prog ->
                            val isNow = nowMillis in prog.startTimeMs until prog.endTimeMs
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isNow) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (isNow) LiveBadge("NOW")
                                        Text(
                                            text = "${formatClock(prog.startTimeMs)} – ${formatClock(prog.endTimeMs)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        prog.category?.let { MetaChip(it) }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = prog.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (!prog.description.isNullOrBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = prog.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Channels" -> {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(channels, key = { it.id }) { ch ->
                        ChannelListCard(
                            channel = ch,
                            isPlaying = ch.streamUrl == channel.streamUrl,
                            isFavorite = ch.streamUrl in favoriteUrls,
                            nowNext = nowNextByChannelId[ch.id],
                            nowMillis = nowMillis,
                            onClick = { onSelectChannel(ch) },
                            onToggleFavorite = { onToggleFavorite(ch) },
                        )
                    }
                }
            }

            "Stream Info" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        InfoCard("Channel Metadata") {
                            InfoRow("Channel ID", channel.tvgId.ifBlank { "—" })
                            InfoRow("Category", channel.groupTitle)
                            InfoRow("Country", channel.countryName ?: channel.countryCode ?: "Global")
                            InfoRow("Network", channel.network ?: "—")
                            InfoRow("Website", channel.website ?: "—")
                            InfoRow("Flags", buildString {
                                if (channel.isGeoBlocked) append("Geo-blocked ")
                                if (channel.isNot247) append("Not 24/7 ")
                                if (isEmpty()) append("Standard Public Feed")
                            })
                        }
                    }
                    item {
                        InfoCard("Technical Stream") {
                            val res = if (snapshot.techInfo.videoWidth > 0) {
                                "${snapshot.techInfo.videoWidth} × ${snapshot.techInfo.videoHeight}"
                            } else channel.quality ?: "Detecting…"
                            InfoRow("Resolution", res)
                            InfoRow("Bitrate", if (snapshot.techInfo.bitrateKbps > 0) "${snapshot.techInfo.bitrateKbps} kbps" else "Adaptive")
                            InfoRow("Video Codec", snapshot.techInfo.videoCodec ?: "—")
                            InfoRow("Audio Codec", snapshot.techInfo.audioCodec ?: "—")
                            InfoRow("Stream URL", channel.streamUrl)
                            if (!channel.referrer.isNullOrBlank()) InfoRow("Referrer", channel.referrer)
                        }
                    }
                    if (guideRefs.isNotEmpty()) {
                        item {
                            InfoCard("iptv-org EPG Directory Matches") {
                                guideRefs.take(8).forEach { ref ->
                                    InfoRow(ref.site, "${ref.siteName} (${ref.lang.uppercase()})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(108.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

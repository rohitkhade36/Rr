package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelEpgRow
import com.example.data.model.ChannelGuideRefEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.SyncProgress
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LiveBadge
import com.example.ui.components.MetaChip
import com.example.ui.components.ProgramDetailSheet
import com.example.ui.components.formatClock
import com.example.ui.components.formatDayLabel
import com.example.ui.theme.LiveCrimson
import kotlinx.coroutines.launch

private val CHANNEL_COL_WIDTH = 128.dp
private val MINUTE_WIDTH_DP = 3.2.dp // 192.dp per hour
private val ROW_HEIGHT = 72.dp
private val TIMELINE_HEADER_HEIGHT = 40.dp

@Composable
fun EpgGuideScreen(
    epgRows: List<ChannelEpgRow>,
    epgSources: List<EpgSourceEntity>,
    guideRefs: List<ChannelGuideRefEntity>,
    totalProgramCount: Int,
    windowBounds: Pair<Long, Long>,
    selectedDayOffset: Int,
    nowMillis: Long,
    syncProgress: SyncProgress,
    onSelectDayOffset: (Int) -> Unit,
    onSyncEpgSource: (EpgSourceEntity) -> Unit,
    onAddCustomEpgClick: () -> Unit,
    onWatchChannel: (ChannelEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    val (dayStartMs, dayEndMs) = windowBounds
    val totalMinutes = ((dayEndMs - dayStartMs) / 60_000L).toInt()
    val timelineWidth = MINUTE_WIDTH_DP * totalMinutes
    val density = LocalDensity.current
    val horizontalScroll = rememberScrollState(
        initial = with(density) {
            val offsetMin = ((nowMillis - dayStartMs) / 60_000L).coerceIn(0L, totalMinutes.toLong())
            ((MINUTE_WIDTH_DP * offsetMin.toFloat()) - 80.dp).coerceAtLeast(0.dp).toPx().toInt()
        }
    )
    val scope = rememberCoroutineScope()

    var selectedProgram by remember { mutableStateOf<Pair<EpgProgramEntity, ChannelEntity>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TV Guide (EPG)",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (totalProgramCount > 0) "$totalProgramCount programs · ${epgRows.size} channels"
                    else "XMLTV schedules & iptv-org guide index",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (epgRows.isNotEmpty() && selectedDayOffset == 0) {
                IconButton(
                    onClick = {
                        scope.launch {
                            val targetPx = with(density) {
                                val offsetMin = ((nowMillis - dayStartMs) / 60_000L).coerceIn(0L, totalMinutes.toLong())
                                ((MINUTE_WIDTH_DP * offsetMin.toFloat()) - 80.dp).coerceAtLeast(0.dp).toPx().toInt()
                            }
                            horizontalScroll.animateScrollTo(targetPx)
                        }
                    },
                    modifier = Modifier.testTag("epg_jump_now_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = stringResource(R.string.action_jump_now),
                        tint = LiveCrimson,
                    )
                }
            }
            IconButton(
                onClick = onAddCustomEpgClick,
                modifier = Modifier.testTag("epg_add_custom_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.action_add_epg),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Day Selector Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(listOf(-1, 0, 1, 2, 3)) { offset ->
                FilterChip(
                    selected = selectedDayOffset == offset,
                    onClick = { onSelectDayOffset(offset) },
                    label = { Text(formatDayLabel(offset)) },
                    leadingIcon = if (offset == 0) {
                        {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else null,
                )
            }
        }

        if (epgRows.isEmpty()) {
            // Informative Empty State with 1-tap public XMLTV presets & real iptv-org guide directory preview
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tv,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.epg_empty_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.epg_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onAddCustomEpgClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Custom XMLTV URL")
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Quick-Load Public XMLTV Guides",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                items(epgSources, key = { it.id }) { source ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = source.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = source.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { onSyncEpgSource(source) },
                                enabled = !syncProgress.isActive,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                if (syncProgress.isActive && syncProgress.label == source.name) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Load")
                                }
                            }
                        }
                    }
                }

                if (guideRefs.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "iptv-org Guide Directory (${guideRefs.size} indexed)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    items(guideRefs.take(25), key = { it.id }) { ref ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ref.siteName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${ref.channelId} · ${ref.site}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                MetaChip(ref.lang.uppercase())
                            }
                        }
                    }
                }
            }
        } else {
            // 2D Synchronized Time-Grid Electronic Program Guide
            val nowOffsetDp = if (nowMillis in dayStartMs..dayEndMs) {
                MINUTE_WIDTH_DP * ((nowMillis - dayStartMs) / 60_000f)
            } else null

            // Timeline Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TIMELINE_HEADER_HEIGHT)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(CHANNEL_COL_WIDTH)
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "CHANNEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(horizontalScroll),
                ) {
                    Row(modifier = Modifier.width(timelineWidth).fillMaxHeight()) {
                        for (halfHour in 0 until (totalMinutes / 30)) {
                            val tickMs = dayStartMs + halfHour * 30L * 60_000L
                            Box(
                                modifier = Modifier
                                    .width(MINUTE_WIDTH_DP * 30)
                                    .fillMaxHeight()
                                    .padding(start = 6.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    text = formatClock(tickMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (nowOffsetDp != null) {
                        Box(
                            modifier = Modifier
                                .offset(x = nowOffsetDp - 2.dp)
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(LiveCrimson)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Channel & Program Rows
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp),
            ) {
                items(epgRows, key = { it.channel.id }) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ROW_HEIGHT)
                            .background(MaterialTheme.colorScheme.surface),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Pinned left channel column
                        Row(
                            modifier = Modifier
                                .width(CHANNEL_COL_WIDTH)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable {
                                    if (row.channel.streamUrl.isNotBlank()) onWatchChannel(row.channel)
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChannelLogo(
                                name = row.channel.name,
                                logoUrl = row.channel.logoUrl,
                                size = 34.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.channel.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Horizontally scrollable schedule track
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .horizontalScroll(horizontalScroll),
                        ) {
                            Box(modifier = Modifier.width(timelineWidth).fillMaxHeight()) {
                                row.programs.forEach { prog ->
                                    val clippedStart = prog.startTimeMs.coerceAtLeast(dayStartMs)
                                    val clippedEnd = prog.endTimeMs.coerceAtMost(dayEndMs)
                                    val startMin = ((clippedStart - dayStartMs) / 60_000f)
                                    val durationMin = ((clippedEnd - clippedStart) / 60_000f).coerceAtLeast(10f)
                                    val xOffset = MINUTE_WIDTH_DP * startMin
                                    val blockWidth = (MINUTE_WIDTH_DP * durationMin) - 3.dp
                                    val isNow = nowMillis in prog.startTimeMs until prog.endTimeMs

                                    Surface(
                                        modifier = Modifier
                                            .offset(x = xOffset, y = 6.dp)
                                            .width(blockWidth.coerceAtLeast(24.dp))
                                            .height(ROW_HEIGHT - 12.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedProgram = prog to row.channel },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isNow) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (isNow) LiveBadge("NOW", pulsing = false)
                                                Text(
                                                    text = prog.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (isNow) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${formatClock(prog.startTimeMs)}–${formatClock(prog.endTimeMs)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                // Live crimson NOW vertical playhead needle
                                if (nowOffsetDp != null) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = nowOffsetDp - 1.dp)
                                            .width(2.dp)
                                            .fillMaxHeight()
                                            .background(LiveCrimson.copy(alpha = 0.85f))
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    selectedProgram?.let { (prog, ch) ->
        ProgramDetailSheet(
            program = prog,
            channel = ch.takeIf { it.streamUrl.isNotBlank() },
            nowMillis = nowMillis,
            onDismiss = { selectedProgram = null },
            onWatchChannel = { onWatchChannel(ch) },
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EpgSourceEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistKind
import com.example.data.model.SyncProgress
import com.example.ui.components.MetaChip
import com.example.ui.components.formatDateTime
import com.example.ui.theme.SuccessEmerald

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    activePlaylistId: String,
    epgSources: List<EpgSourceEntity>,
    syncProgress: SyncProgress,
    onSelectPlaylist: (PlaylistEntity, Boolean) -> Unit,
    onDeleteCustomPlaylist: (String) -> Unit,
    onAddPlaylistClick: () -> Unit,
    onAddEpgClick: () -> Unit,
    onSyncEpgSource: (EpgSourceEntity) -> Unit,
    onDeleteCustomEpgSource: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    val customPlaylists = playlists.filter { !it.isBuiltIn }
    val categoryPlaylists = playlists.filter { it.isBuiltIn && it.kind == PlaylistKind.IPTV_ORG_CATEGORY.name }
    val countryPlaylists = playlists.filter { it.isBuiltIn && it.kind == PlaylistKind.IPTV_ORG_COUNTRY.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Playlists & EPG",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "iptv-org.github.io feeds & custom M3U URLs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddPlaylistClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlists_add_m3u_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add M3U URL", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAddEpgClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlists_add_epg_button"),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add XMLTV", maxLines = 1)
                }
            }
        }

        if (customPlaylists.isNotEmpty()) {
            item { SectionLabel("My Custom Playlists") }
            items(customPlaylists, key = { it.id }) { pl ->
                PlaylistCard(
                    playlist = pl,
                    isActive = pl.id == activePlaylistId,
                    isSyncing = syncProgress.isActive && syncProgress.label == pl.name,
                    onClick = { onSelectPlaylist(pl, false) },
                    onRefresh = { onSelectPlaylist(pl, true) },
                    onDelete = { onDeleteCustomPlaylist(pl.id) },
                )
            }
        }

        item { SectionLabel("iptv-org.github.io Categories") }
        items(categoryPlaylists, key = { it.id }) { pl ->
            PlaylistCard(
                playlist = pl,
                isActive = pl.id == activePlaylistId,
                isSyncing = syncProgress.isActive && syncProgress.label == pl.name,
                onClick = { onSelectPlaylist(pl, false) },
                onRefresh = { onSelectPlaylist(pl, true) },
                onDelete = null,
            )
        }

        item { SectionLabel("Country Quick-Packs") }
        items(countryPlaylists, key = { it.id }) { pl ->
            PlaylistCard(
                playlist = pl,
                isActive = pl.id == activePlaylistId,
                isSyncing = syncProgress.isActive && syncProgress.label == pl.name,
                onClick = { onSelectPlaylist(pl, false) },
                onRefresh = { onSelectPlaylist(pl, true) },
                onDelete = null,
            )
        }

        item { SectionLabel("Electronic Program Guide (XMLTV)") }
        items(epgSources, key = { it.id }) { src ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = src.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = src.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (src.programCount > 0) {
                                MetaChip("${src.programCount} shows", accent = SuccessEmerald)
                                MetaChip("Synced ${formatDateTime(src.lastSyncedAt)}", accent = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                MetaChip("Not synced", accent = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    IconButton(
                        onClick = { onSyncEpgSource(src) },
                        enabled = !syncProgress.isActive,
                    ) {
                        if (syncProgress.isActive && syncProgress.label == src.name) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_sync))
                        }
                    }
                    if (!src.isBuiltIn) {
                        IconButton(onClick = { onDeleteCustomEpgSource(src.id) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistEntity,
    isActive: Boolean,
    isSyncing: Boolean,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_card_${playlist.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = when {
                    !playlist.isBuiltIn -> Icons.Filled.Link
                    playlist.kind == PlaylistKind.IPTV_ORG_COUNTRY.name -> Icons.Filled.Public
                    else -> Icons.Outlined.PlaylistPlay
                },
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Active",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = playlist.description.ifBlank { playlist.url },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (playlist.channelCount > 0) {
                        MetaChip("${playlist.channelCount} ch", accent = SuccessEmerald)
                        MetaChip("Synced ${formatDateTime(playlist.lastSyncedAt)}", accent = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        MetaChip("Tap to load", accent = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onRefresh, enabled = !isSyncing) {
                if (isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_sync),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

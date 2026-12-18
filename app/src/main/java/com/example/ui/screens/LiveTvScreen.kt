package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.NowNextPrograms
import com.example.data.model.PlaylistEntity
import com.example.data.model.SyncProgress
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelListCard
import com.example.ui.components.CountryFilterSheet
import com.example.ui.components.LiveBadge
import com.example.ui.theme.LiveCrimson

@Composable
fun LiveTvScreen(
    activePlaylist: PlaylistEntity?,
    playlists: List<PlaylistEntity>,
    channels: List<ChannelEntity>,
    totalUnfilteredCount: Int,
    categories: List<Pair<String, Int>>,
    availableCountries: List<Triple<String, String, Int>>,
    selectedCategory: String,
    selectedCountry: String?,
    favoritesOnly: Boolean,
    favoriteUrls: Set<String>,
    searchQuery: String,
    isGridMode: Boolean,
    currentChannelUrl: String?,
    nowNextByChannelId: Map<String, NowNextPrograms>,
    nowMillis: Long,
    syncProgress: SyncProgress,
    onSelectPlaylist: (PlaylistEntity) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectCountry: (String?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleGridMode: () -> Unit,
    onRefreshPlaylist: () -> Unit,
    onChannelClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onAddPlaylistClick: () -> Unit,
    contentPadding: PaddingValues,
) {
    var showCountrySheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        // Branded top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LiveBadge("ON AIR")
                }
                Text(
                    text = "${activePlaylist?.name ?: "iptv-org"} · $totalUnfilteredCount channels",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onAddPlaylistClick,
                modifier = Modifier.testTag("top_add_playlist_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.action_add_playlist),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(
                onClick = onRefreshPlaylist,
                enabled = !syncProgress.isActive,
                modifier = Modifier.testTag("refresh_playlist_button"),
            ) {
                if (syncProgress.isActive) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_sync),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            IconButton(
                onClick = onToggleGridMode,
                modifier = Modifier.testTag("toggle_layout_button"),
            ) {
                Icon(
                    imageVector = if (isGridMode) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                    contentDescription = "Toggle list or grid view",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Sync progress banner
        AnimatedVisibility(visible = syncProgress.isActive) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = syncProgress.detail.ifBlank { "Syncing ${syncProgress.label}…" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_channels_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("channel_search_input"),
        )

        // Hero broadcast banner (only when search is empty for fast scanning)
        AnimatedVisibility(visible = searchQuery.isBlank() && channels.isNotEmpty()) {
            val spotlight = channels.firstOrNull { it.streamUrl == currentChannelUrl } ?: channels.first()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(128.dp)
                    .testTag("hero_banner_card")
                    .clickable { onChannelClick(spotlight) },
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_backdrop),
                        contentDescription = stringResource(R.string.content_desc_hero_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF080B10).copy(alpha = 0.92f),
                                        Color(0xFF080B10).copy(alpha = 0.65f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LiveBadge(if (spotlight.streamUrl == currentChannelUrl) "WATCHING NOW" else "FEATURED LIVE")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = spotlight.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = nowNextByChannelId[spotlight.id]?.current?.title
                                    ?: "${spotlight.groupTitle} · iptv-org.github.io",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onChannelClick(spotlight) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("hero_tune_in_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_watch_now))
                        }
                    }
                }
            }
        }

        // Quick Playlist Source & Filter Chip Rail
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    label = { Text("Favorites") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (favoritesOnly) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.testTag("chip_favorites_filter"),
                )
            }
            if (availableCountries.isNotEmpty()) {
                item {
                    FilterChip(
                        selected = selectedCountry != null,
                        onClick = { showCountrySheet = true },
                        label = { Text(selectedCountry ?: "Country") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("chip_country_filter"),
                    )
                }
            }
            items(categories, key = { it.first }) { (cat, count) ->
                val isSelected = selectedCategory == cat
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text("$cat ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }

        // Playlist quick switcher row when multiple sources exist
        if (playlists.size > 1 && categories.size <= 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(playlists.take(8), key = { it.id }) { pl ->
                    val isActive = pl.id == activePlaylist?.id
                    Surface(
                        modifier = Modifier.clickable { onSelectPlaylist(pl) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Text(
                            text = pl.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Channel Feed or Empty / Loading State
        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (syncProgress.isActive) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = syncProgress.detail.ifBlank { "Fetching channels from iptv-org.github.io…" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(R.drawable.img_signal_standby),
                            contentDescription = stringResource(R.string.content_desc_standby_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(130.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Spacer(Modifier.height(16.dp))
                        Icon(
                            imageVector = Icons.Outlined.LiveTv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (syncProgress.error != null) "Unable to Reach Playlist"
                            else if (searchQuery.isNotBlank() || favoritesOnly) "No Matching Channels"
                            else "No Channels Loaded Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = syncProgress.error ?: "Tap Sync to load live broadcasts from iptv-org.github.io or adjust your filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onRefreshPlaylist) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_sync))
                            }
                            if (favoritesOnly || searchQuery.isNotBlank() || selectedCountry != null || selectedCategory != "All") {
                                Button(onClick = {
                                    onSearchChange("")
                                    onSelectCategory("All")
                                    onSelectCountry(null)
                                    if (favoritesOnly) onToggleFavoritesOnly()
                                }) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }
                }
            }
        } else if (isGridMode) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(channels, key = { it.id }) { ch ->
                    ChannelGridCard(
                        channel = ch,
                        isPlaying = ch.streamUrl == currentChannelUrl,
                        isFavorite = ch.streamUrl in favoriteUrls,
                        nowNext = nowNextByChannelId[ch.id],
                        onClick = { onChannelClick(ch) },
                        onToggleFavorite = { onToggleFavorite(ch) },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(channels, key = { it.id }) { ch ->
                    ChannelListCard(
                        channel = ch,
                        isPlaying = ch.streamUrl == currentChannelUrl,
                        isFavorite = ch.streamUrl in favoriteUrls,
                        nowNext = nowNextByChannelId[ch.id],
                        nowMillis = nowMillis,
                        onClick = { onChannelClick(ch) },
                        onToggleFavorite = { onToggleFavorite(ch) },
                    )
                }
            }
        }
    }

    if (showCountrySheet) {
        CountryFilterSheet(
            countries = availableCountries,
            selectedCode = selectedCountry,
            onSelect = onSelectCountry,
            onDismiss = { showCountrySheet = false },
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.GenreCardItem
import com.example.model.PlaybackUiState
import com.example.model.Playlist
import com.example.model.SearchFilter
import com.example.model.Track
import com.example.ui.components.AlbumCard
import com.example.ui.components.GenreCard
import com.example.ui.components.PlaylistCoverGrid
import com.example.ui.components.ShimmerTrackSkeleton
import com.example.ui.components.SourceBadge
import com.example.ui.components.TrackRow
import com.example.ui.components.WaveArtwork
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary
import com.example.ui.theme.WaveWarning
import com.example.ui.viewmodel.SearchUiState

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    recentSearches: List<String>,
    playbackState: PlaybackUiState,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onDeleteRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreTrackClick: (Track) -> Unit,
    onArtistClick: (ArtistSummary) -> Unit,
    onAlbumClick: (AlbumSummary) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onGenreClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val genres = listOf(
        GenreCardItem("Electronic"),
        GenreCardItem("Techno"),
        GenreCardItem("Indie"),
        GenreCardItem("Ambient")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("search_screen")
    ) {
        // Search Bar matching Image 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(WaveCard)
                .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = WaveTextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.query.isEmpty()) {
                    Text(
                        text = "Search songs, artists, albums...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = WaveTextMuted
                    )
                }
                BasicTextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = WaveTextPrimary),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        onSubmitSearch(uiState.query)
                    }),
                    modifier = Modifier.fillMaxWidth().testTag("search_input")
                )
            }
            if (uiState.query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp).testTag("search_clear")
                ) {
                    Icon(Icons.Rounded.Close, "Clear search", tint = WaveTextSecondary, modifier = Modifier.size(18.dp))
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Filters",
                    tint = WaveTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Filter chips (All, Songs, Artists, Albums, Playlists)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                val selected = uiState.selectedFilter == filter
                Surface(
                    onClick = { onSelectFilter(filter) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) Color.White else WaveCard,
                    contentColor = if (selected) Color.Black else WaveTextPrimary,
                    border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, WaveBorder),
                    modifier = Modifier.testTag("search_filter_${filter.label}")
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Instant suggestions while typing
        if (uiState.query.isNotBlank() && uiState.suggestions.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(uiState.suggestions) { suggestion ->
                    Surface(
                        onClick = {
                            keyboard?.hide()
                            onSubmitSearch(suggestion)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.06f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = WaveTextMuted, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(suggestion, style = MaterialTheme.typography.labelMedium, color = WaveTextSecondary)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 170.dp)
        ) {
            if (uiState.query.isBlank()) {
                // Recent Searches
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = WaveTextPrimary)
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                color = WaveTextSecondary,
                                modifier = Modifier.clickable(onClick = onClearRecent).padding(4.dp)
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentSearches) { q ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(WaveCard)
                                        .border(1.dp, WaveBorder, RoundedCornerShape(50))
                                        .clickable { onSubmitSearch(q) }
                                        .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.History, null, tint = WaveTextMuted, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(q, style = MaterialTheme.typography.labelMedium, color = WaveTextPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        Icons.Rounded.Close,
                                        "Remove $q",
                                        tint = WaveTextMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDeleteRecent(q) }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Popular Chart (matching Image 1)
                item {
                    SectionHeader(title = "Popular")
                }
                if (uiState.isLoadingEmptyState && uiState.emptyStatePopular.isEmpty()) {
                    items(4) { ShimmerTrackSkeleton() }
                } else {
                    itemsIndexed(uiState.emptyStatePopular.take(5), key = { idx, t -> "pop_${t.id}_$idx" }) { idx, track ->
                        TrackRow(
                            track = track,
                            indexNumber = idx + 1,
                            isCurrent = playbackState.currentTrack?.id == track.id,
                            isDownloaded = track.id in downloadedIds,
                            downloadProgress = downloadProgress[track.id],
                            onClick = { onPlayTrack(track, uiState.emptyStatePopular) },
                            onMoreClick = { onMoreTrackClick(track) },
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                // New Releases (matching Image 1)
                if (uiState.emptyStateNewReleases.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(18.dp))
                        SectionHeader(title = "New Releases")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.emptyStateNewReleases.take(10), key = { "search_rel_${it.id}" }) { track ->
                                AlbumCard(
                                    title = track.title,
                                    subtitle = track.artist,
                                    artworkUrl = track.artworkUrl,
                                    badgeText = if (track.isPreview) "Preview" else null,
                                    onClick = { onPlayTrack(track, uiState.emptyStateNewReleases) }
                                )
                            }
                        }
                    }
                }

                // Genres For You (matching Image 1)
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    SectionHeader(title = "Genres For You")
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        genres.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { g ->
                                    GenreCard(
                                        item = g,
                                        onClick = { onGenreClick(g.genre) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Active Search State
                if (uiState.isSearching) {
                    items(6) { ShimmerTrackSkeleton() }
                } else {
                    if (uiState.results.providerErrors.isNotEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WaveWarning.copy(alpha = 0.12f))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Partial sources offline: ${uiState.results.providerErrors.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WaveWarning
                                )
                            }
                        }
                    }

                    val showArtists = uiState.selectedFilter in setOf(SearchFilter.ALL, SearchFilter.ARTISTS)
                    val showAlbums = uiState.selectedFilter in setOf(SearchFilter.ALL, SearchFilter.ALBUMS)
                    val showPlaylists = uiState.selectedFilter in setOf(SearchFilter.ALL, SearchFilter.PLAYLISTS)
                    val showSongs = uiState.selectedFilter in setOf(SearchFilter.ALL, SearchFilter.SONGS)

                    if (showArtists && uiState.results.artists.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Artists")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(uiState.results.artists, key = { it.id }) { artist ->
                                    Column(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable { onArtistClick(artist) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        WaveArtwork(
                                            model = artist.artworkUrl,
                                            contentDescription = artist.name,
                                            modifier = Modifier
                                                .size(84.dp)
                                                .clip(CircleShape)
                                                .border(1.dp, WaveBorder, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = artist.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WaveTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = artist.source.providerName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WaveTextMuted
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    if (showAlbums && uiState.results.albums.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Albums")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.results.albums, key = { it.id }) { album ->
                                    AlbumCard(
                                        title = album.title,
                                        subtitle = album.artist,
                                        artworkUrl = album.artworkUrl,
                                        badgeText = album.source.providerName,
                                        onClick = { onAlbumClick(album) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    if (showPlaylists && uiState.results.playlists.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Your Playlists")
                        }
                        items(uiState.results.playlists, key = { "spl_${it.id}" }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlaylistClick(pl) }
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlaylistCoverGrid(playlist = pl, modifier = Modifier.size(52.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, color = WaveTextPrimary)
                                    Text("${pl.tracks.size} tracks", style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                                }
                            }
                        }
                    }

                    if (showSongs && uiState.results.tracks.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Songs")
                        }
                        items(uiState.results.tracks, key = { "res_${it.id}" }) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = playbackState.currentTrack?.id == track.id,
                                isDownloaded = track.id in downloadedIds,
                                downloadProgress = downloadProgress[track.id],
                                onClick = { onPlayTrack(track, uiState.results.tracks) },
                                onMoreClick = { onMoreTrackClick(track) },
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }
                    }

                    val nothingFound = (if (showSongs) uiState.results.tracks.isEmpty() else true) &&
                        (if (showArtists) uiState.results.artists.isEmpty() else true) &&
                        (if (showAlbums) uiState.results.albums.isEmpty() else true) &&
                        (if (showPlaylists) uiState.results.playlists.isEmpty() else true)

                    if (nothingFound) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.Search, null, tint = WaveTextMuted, modifier = Modifier.size(42.dp))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No results for \"${uiState.query}\"",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WaveTextPrimary
                                    )
                                    Text(
                                        text = "Try another song, artist, or genre keyword.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WaveTextSecondary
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

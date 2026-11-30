package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.PlayerStyle
import com.example.model.Track
import com.example.model.TrackSource
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.components.WaveBackground
import com.example.ui.components.WaveBottomNav
import com.example.ui.components.WaveMiniPlayer
import com.example.ui.components.WaveTab
import com.example.ui.components.formatBytes
import com.example.ui.player.AudioOutputSheet
import com.example.ui.player.FullPlayerAndroid
import com.example.ui.player.FullPlayerApple
import com.example.ui.player.LyricsBottomSheet
import com.example.ui.player.QueueBottomSheet
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.CreatePlaylistDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveGlass
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTheme
import com.example.ui.viewmodel.DetailAndProfileViewModel
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.WaveViewModel
import kotlinx.serialization.Serializable

@Serializable object RouteHome
@Serializable object RouteSearch
@Serializable object RouteLibrary
@Serializable object RouteProfile

@Serializable
data class RouteArtist(
    val artistId: String,
    val artistName: String,
    val artworkUrl: String,
    val sourceName: String
)

@Serializable
data class RoutePlaylist(val playlistId: String)

@Serializable
data class RouteAlbum(
    val albumId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String,
    val sourceName: String,
    val releaseYear: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WaveApplication).container
        setContent {
            WaveApp(container = container)
        }
    }
}

@Composable
fun WaveApp(container: WaveAppContainer) {
    val context = LocalContext.current
    val waveVm: WaveViewModel = viewModel(factory = WaveViewModel.factory(container))
    val searchVm: SearchViewModel = viewModel(factory = SearchViewModel.factory(container))
    val detailProfileVm: DetailAndProfileViewModel = viewModel(factory = DetailAndProfileViewModel.factory(container))

    val settings by waveVm.settings.collectAsStateWithLifecycle()
    val playbackState by waveVm.playbackState.collectAsStateWithLifecycle()
    val artworkPalette by waveVm.artworkPalette.collectAsStateWithLifecycle()
    val playlists by waveVm.playlists.collectAsStateWithLifecycle()
    val likedIds by waveVm.likedTrackIds.collectAsStateWithLifecycle()
    val recentlyPlayed by waveVm.recentlyPlayed.collectAsStateWithLifecycle()
    val localTracks by waveVm.localTracks.collectAsStateWithLifecycle()
    val downloadedTracks by waveVm.downloadedTracks.collectAsStateWithLifecycle()
    val downloadedIds by waveVm.downloadedTrackIds.collectAsStateWithLifecycle()
    val downloadProgress by waveVm.downloadProgress.collectAsStateWithLifecycle()
    val totalDownloadBytes by waveVm.totalDownloadBytes.collectAsStateWithLifecycle()
    val followedArtistIds by waveVm.followedArtistIds.collectAsStateWithLifecycle()
    val homeState by waveVm.homeState.collectAsStateWithLifecycle()

    val searchState by searchVm.uiState.collectAsStateWithLifecycle()
    val recentSearches by searchVm.recentSearches.collectAsStateWithLifecycle()
    val profile by detailProfileVm.profile.collectAsStateWithLifecycle()
    val totalListeningTimeMs by detailProfileVm.totalListeningTimeMs.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRouteName = navBackStack?.destination?.route.orEmpty()

    val selectedTab = when {
        currentRouteName.contains("RouteSearch") -> WaveTab.SEARCH
        currentRouteName.contains("RouteLibrary") -> WaveTab.LIBRARY
        currentRouteName.contains("RouteProfile") -> WaveTab.PROFILE
        else -> WaveTab.HOME
    }

    var isPlayerExpanded by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showOutputSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Notification permission for Android 13+ background MediaSession controls
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    var askedNotificationPermission by remember { mutableStateOf(false) }
    LaunchedEffect(playbackState.isPlaying) {
        if (playbackState.isPlaying && !askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotificationPermission = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        waveVm.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { err ->
            snackbarHostState.showSnackbar(err)
            waveVm.clearPlaybackError()
        }
    }

    val audioImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        waveVm.importLocalAudioFiles(uris)
    }

    val shareTrack: (Track) -> Unit = { track ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${track.title} — ${track.artist}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Listening to \"${track.title}\" by ${track.artist} on Nexply\n${track.streamUrl}"
            )
        }
        context.startActivity(Intent.createChooser(intent, "Share track"))
    }

    val shareArtist: (ArtistSummary) -> Unit = { artist ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Check out ${artist.name} on Nexply!")
        }
        context.startActivity(Intent.createChooser(intent, "Share artist"))
    }

    val openArtistFromTrack: (Track) -> Unit = { track ->
        val aId = track.artistId.ifBlank { "${track.source.name.lowercase()}_${track.artist}" }
        navController.navigate(
            RouteArtist(
                artistId = aId,
                artistName = track.artist,
                artworkUrl = track.artworkUrl,
                sourceName = track.source.name
            )
        )
    }

    val navigateTab: (WaveTab) -> Unit = { tab ->
        val route: Any = when (tab) {
            WaveTab.HOME -> RouteHome
            WaveTab.SEARCH -> RouteSearch
            WaveTab.LIBRARY -> RouteLibrary
            WaveTab.PROFILE -> RouteProfile
        }
        navController.navigate(route) {
            popUpTo(RouteHome) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    WaveTheme(accent = settings.themeAccent) {
        WaveBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 840.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        Column(
                            modifier = Modifier
                                .width(88.dp)
                                .fillMaxHeight()
                                .background(WaveGlass)
                                .border(0.75.dp, WaveBorder)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            WaveTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { navigateTab(tab) }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) WaveTextPrimary else WaveTextMuted
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) WaveTextPrimary else WaveTextMuted
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            navController = navController,
                            startDestination = RouteHome
                        ) {
                            composable<RouteHome> {
                                HomeScreen(
                                    homeState = homeState,
                                    playbackState = playbackState,
                                    recentlyPlayed = recentlyPlayed,
                                    downloadedTracks = downloadedTracks,
                                    downloadedIds = downloadedIds,
                                    downloadProgress = downloadProgress,
                                    onSelectChip = waveVm::selectHomeChip,
                                    onPlayTrack = waveVm::playTrack,
                                    onTogglePlayPause = waveVm::togglePlayPause,
                                    onMoreTrackClick = { optionsTrack = it },
                                    onOpenGenre = waveVm::openGenre,
                                    onCloseGenre = waveVm::closeGenre,
                                    onImportLocalClick = { audioImportLauncher.launch(arrayOf("audio/*")) },
                                    onNavigateToSearch = { navigateTab(WaveTab.SEARCH) }
                                )
                            }

                            composable<RouteSearch> {
                                SearchScreen(
                                    uiState = searchState,
                                    recentSearches = recentSearches,
                                    playbackState = playbackState,
                                    downloadedIds = downloadedIds,
                                    downloadProgress = downloadProgress,
                                    onQueryChange = searchVm::onQueryChange,
                                    onSubmitSearch = searchVm::submitSearch,
                                    onSelectFilter = searchVm::selectFilter,
                                    onDeleteRecent = searchVm::deleteRecentSearch,
                                    onClearRecent = searchVm::clearRecentSearches,
                                    onPlayTrack = waveVm::playTrack,
                                    onMoreTrackClick = { optionsTrack = it },
                                    onArtistClick = { artist ->
                                        navController.navigate(
                                            RouteArtist(
                                                artistId = artist.id,
                                                artistName = artist.name,
                                                artworkUrl = artist.artworkUrl,
                                                sourceName = artist.source.name
                                            )
                                        )
                                    },
                                    onAlbumClick = { album ->
                                        navController.navigate(
                                            RouteAlbum(
                                                albumId = album.id,
                                                title = album.title,
                                                artist = album.artist,
                                                artworkUrl = album.artworkUrl,
                                                sourceName = album.source.name,
                                                releaseYear = album.releaseYear
                                            )
                                        )
                                    },
                                    onPlaylistClick = { pl ->
                                        navController.navigate(RoutePlaylist(pl.id))
                                    },
                                    onGenreClick = { genre ->
                                        searchVm.submitSearch(genre)
                                    }
                                )
                            }

                            composable<RouteLibrary> {
                                LibraryScreen(
                                    playlists = playlists,
                                    downloadedTracks = downloadedTracks,
                                    totalDownloadBytes = totalDownloadBytes,
                                    localTracks = localTracks,
                                    playbackState = playbackState,
                                    downloadedIds = downloadedIds,
                                    downloadProgress = downloadProgress,
                                    onPlaylistClick = { pl -> navController.navigate(RoutePlaylist(pl.id)) },
                                    onCreatePlaylist = { name -> waveVm.createPlaylist(name) },
                                    onImportLocalClick = { audioImportLauncher.launch(arrayOf("audio/*")) },
                                    onPlayTrack = waveVm::playTrack,
                                    onMoreTrackClick = { optionsTrack = it },
                                    onDeleteDownload = waveVm::deleteDownload,
                                    onDeleteAllDownloads = waveVm::deleteAllDownloads
                                )
                            }

                            composable<RouteProfile> {
                                ProfileScreen(
                                    profile = profile,
                                    settings = settings,
                                    playlistsCount = playlists.size,
                                    likedCount = likedIds.size,
                                    downloadsCount = downloadedTracks.size,
                                    totalListeningTimeMs = totalListeningTimeMs,
                                    onUpdateProfile = { name, bio, done ->
                                        detailProfileVm.updateProfile(name, bio) { ok, msg ->
                                            waveVm.emitToast(msg)
                                            done(ok, msg)
                                        }
                                    },
                                    onAvatarSaved = { path ->
                                        detailProfileVm.updateAvatarPath(path)
                                        waveVm.emitToast("Profile photo updated")
                                    },
                                    onBannerSaved = { path ->
                                        detailProfileVm.updateBannerPath(path)
                                        waveVm.emitToast("Cover banner updated")
                                    },
                                    onSelectPlayerStyle = { style ->
                                        detailProfileVm.setPlayerStyle(style)
                                        waveVm.emitToast("Switched to ${style.title}")
                                    },
                                    onSelectAccent = detailProfileVm::setThemeAccent,
                                    onSelectAudioQuality = detailProfileVm::setAudioQuality,
                                    onToggleWifiOnly = detailProfileVm::setWifiOnlyDownloads,
                                    onClearCache = {
                                        detailProfileVm.clearCache { freed ->
                                            waveVm.emitToast("Cleared ${formatBytes(freed)} cache")
                                        }
                                    }
                                )
                            }

                            composable<RouteArtist> { backStackEntry ->
                                val args = backStackEntry.toRoute<RouteArtist>()
                                val source = runCatching { TrackSource.valueOf(args.sourceName) }.getOrDefault(TrackSource.AUDIUS)
                                LaunchedEffect(args.artistId, args.artistName) {
                                    detailProfileVm.loadArtist(args.artistId, args.artistName, args.artworkUrl, source)
                                }
                                val artistState by detailProfileVm.artistState.collectAsStateWithLifecycle()
                                ArtistDetailScreen(
                                    uiState = artistState,
                                    isFollowing = args.artistId in followedArtistIds,
                                    likedTrackIds = likedIds,
                                    playbackState = playbackState,
                                    downloadedIds = downloadedIds,
                                    downloadProgress = downloadProgress,
                                    onBack = { navController.popBackStack() },
                                    onShareArtist = shareArtist,
                                    onPlayAll = { tracks -> waveVm.playTrack(tracks.first(), tracks) },
                                    onPlayTrack = waveVm::playTrack,
                                    onToggleFollow = { artist ->
                                        detailProfileVm.toggleFollowArtist(artist) { followed ->
                                            waveVm.emitToast(if (followed) "Following ${artist.name}" else "Unfollowed ${artist.name}")
                                        }
                                    },
                                    onMoreTrackClick = { optionsTrack = it }
                                )
                            }

                            composable<RoutePlaylist> { backStackEntry ->
                                val args = backStackEntry.toRoute<RoutePlaylist>()
                                val playlist = playlists.firstOrNull { it.id == args.playlistId }
                                if (playlist != null) {
                                    PlaylistDetailScreen(
                                        playlist = playlist,
                                        playbackState = playbackState,
                                        downloadedIds = downloadedIds,
                                        downloadProgress = downloadProgress,
                                        onBack = { navController.popBackStack() },
                                        onPlayAll = {
                                            playlist.tracks.firstOrNull()?.let { waveVm.playTrack(it, playlist.tracks) }
                                        },
                                        onShuffleAll = { waveVm.shuffleAndPlay(playlist.tracks) },
                                        onPlayTrack = { track -> waveVm.playTrack(track, playlist.tracks) },
                                        onMoreTrackClick = { optionsTrack = it },
                                        onRenamePlaylist = { name -> waveVm.renamePlaylist(playlist.id, name) },
                                        onUpdateCover = { path -> waveVm.updatePlaylistCover(playlist.id, path) },
                                        onDeletePlaylist = { waveVm.deletePlaylist(playlist.id) },
                                        onReorderTrack = { from, to -> waveVm.reorderPlaylistTracks(playlist.id, from, to) },
                                        onRemoveTrack = { trackId -> waveVm.removeTrackFromPlaylist(playlist.id, trackId) }
                                    )
                                }
                            }

                            composable<RouteAlbum> { backStackEntry ->
                                val args = backStackEntry.toRoute<RouteAlbum>()
                                val source = runCatching { TrackSource.valueOf(args.sourceName) }.getOrDefault(TrackSource.ITUNES)
                                val summary = remember(args) {
                                    AlbumSummary(
                                        id = args.albumId,
                                        title = args.title,
                                        artist = args.artist,
                                        artworkUrl = args.artworkUrl,
                                        source = source,
                                        releaseYear = args.releaseYear
                                    )
                                }
                                LaunchedEffect(args.albumId) {
                                    detailProfileVm.loadAlbum(summary)
                                }
                                val albumState by detailProfileVm.albumState.collectAsStateWithLifecycle()
                                AlbumDetailScreen(
                                    uiState = albumState,
                                    playbackState = playbackState,
                                    downloadedIds = downloadedIds,
                                    downloadProgress = downloadProgress,
                                    onBack = { navController.popBackStack() },
                                    onPlayAll = { tracks -> if (tracks.isNotEmpty()) waveVm.playTrack(tracks.first(), tracks) },
                                    onShuffleAll = waveVm::shuffleAndPlay,
                                    onPlayTrack = waveVm::playTrack,
                                    onMoreTrackClick = { optionsTrack = it }
                                )
                            }
                        }

                        // Persistent MiniPlayer + Bottom Nav overlay
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            WaveMiniPlayer(
                                playbackState = playbackState,
                                isLiked = playbackState.currentTrack?.id in likedIds,
                                onExpand = { isPlayerExpanded = true },
                                onToggleLike = {
                                    playbackState.currentTrack?.let { waveVm.toggleLike(it) }
                                },
                                onTogglePlayPause = waveVm::togglePlayPause,
                                modifier = Modifier.padding(bottom = if (isWideScreen) 16.dp else 0.dp)
                            )
                            if (!isWideScreen) {
                                WaveBottomNav(
                                    selectedTab = selectedTab,
                                    onSelectTab = navigateTab
                                )
                            }
                        }

                        // Full-screen Dual-Style Player overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isPlayerExpanded && playbackState.currentTrack != null,
                            enter = slideInVertically(animationSpec = spring(stiffness = 380f)) { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            BackHandler(enabled = isPlayerExpanded) {
                                isPlayerExpanded = false
                            }
                            val activeTrack = playbackState.currentTrack
                            if (activeTrack != null) {
                                val isLiked = activeTrack.id in likedIds
                                val isDownloaded = activeTrack.id in downloadedIds

                                when (settings.playerStyle) {
                                    PlayerStyle.APPLE -> {
                                        FullPlayerApple(
                                            playbackState = playbackState,
                                            palette = artworkPalette,
                                            isLiked = isLiked,
                                            isDownloaded = isDownloaded,
                                            onDismiss = { isPlayerExpanded = false },
                                            onTogglePlayPause = waveVm::togglePlayPause,
                                            onPrevious = waveVm::skipPrevious,
                                            onNext = waveVm::skipNext,
                                            onSeek = waveVm::seekTo,
                                            onVolumeChange = waveVm::setVolume,
                                            onToggleLike = { waveVm.toggleLike(activeTrack) },
                                            onMoreClick = { optionsTrack = activeTrack },
                                            onOpenLyrics = { showLyricsSheet = true },
                                            onOpenOutputAndModes = { showOutputSheet = true },
                                            onOpenQueue = { showQueueSheet = true },
                                            onArtistClick = {
                                                isPlayerExpanded = false
                                                openArtistFromTrack(activeTrack)
                                            }
                                        )
                                    }

                                    PlayerStyle.ANDROID -> {
                                        FullPlayerAndroid(
                                            playbackState = playbackState,
                                            palette = artworkPalette,
                                            isLiked = isLiked,
                                            isDownloaded = isDownloaded,
                                            onDismiss = { isPlayerExpanded = false },
                                            onTogglePlayPause = waveVm::togglePlayPause,
                                            onPrevious = waveVm::skipPrevious,
                                            onNext = waveVm::skipNext,
                                            onSeek = waveVm::seekTo,
                                            onToggleShuffle = waveVm::toggleShuffle,
                                            onCycleRepeat = waveVm::cycleRepeatMode,
                                            onToggleLike = { waveVm.toggleLike(activeTrack) },
                                            onMoreClick = { optionsTrack = activeTrack },
                                            onDownloadClick = { waveVm.downloadTrack(activeTrack) },
                                            onOpenLyrics = { showLyricsSheet = true },
                                            onOpenQueue = { showQueueSheet = true },
                                            onArtistClick = {
                                                isPlayerExpanded = false
                                                openArtistFromTrack(activeTrack)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Snackbars
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 138.dp, start = 16.dp, end = 16.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = WaveCardElevated,
                                contentColor = WaveTextPrimary,
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                    }
                }
            }

            // Global Modals & Bottom Sheets
            optionsTrack?.let { track ->
                val isDownloaded = track.id in downloadedIds
                TrackOptionsSheet(
                    track = track,
                    isLiked = track.id in likedIds,
                    isDownloaded = isDownloaded,
                    onDismiss = { optionsTrack = null },
                    onPlayNext = { waveVm.playNext(track) },
                    onAddToQueue = { waveVm.addToQueue(track) },
                    onAddToPlaylist = { addToPlaylistTrack = track },
                    onToggleLike = { waveVm.toggleLike(track) },
                    onDownloadOrDelete = {
                        if (isDownloaded) waveVm.deleteDownload(track.id) else waveVm.downloadTrack(track)
                    },
                    onGoToArtist = {
                        isPlayerExpanded = false
                        openArtistFromTrack(track)
                    },
                    onShare = { shareTrack(track) }
                )
            }

            addToPlaylistTrack?.let { track ->
                AddToPlaylistSheet(
                    playlists = playlists.filter { !it.isLikedSongs },
                    onDismiss = { addToPlaylistTrack = null },
                    onSelectPlaylist = { pl -> waveVm.addTrackToPlaylist(pl.id, track) },
                    onCreateNewPlaylist = { showCreatePlaylistDialog = true }
                )
            }

            if (showCreatePlaylistDialog) {
                CreatePlaylistDialog(
                    onDismiss = { showCreatePlaylistDialog = false },
                    onConfirm = { name ->
                        waveVm.createPlaylist(name)
                        showCreatePlaylistDialog = false
                    }
                )
            }

            if (showQueueSheet) {
                QueueBottomSheet(
                    playbackState = playbackState,
                    onDismiss = { showQueueSheet = false },
                    onPlayTrack = { track -> waveVm.playTrack(track, playbackState.queue) },
                    onMoveItem = waveVm::moveQueueItem,
                    onRemoveItem = waveVm::removeFromQueue,
                    onToggleShuffle = waveVm::toggleShuffle,
                    onCycleRepeat = waveVm::cycleRepeatMode
                )
            }

            if (showLyricsSheet) {
                playbackState.currentTrack?.let { track ->
                    LyricsBottomSheet(
                        track = track,
                        onDismiss = { showLyricsSheet = false }
                    )
                }
            }

            if (showOutputSheet) {
                AudioOutputSheet(
                    playbackState = playbackState,
                    onVolumeChange = waveVm::setVolume,
                    onToggleShuffle = waveVm::toggleShuffle,
                    onCycleRepeat = waveVm::cycleRepeatMode,
                    onDismiss = { showOutputSheet = false }
                )
            }
        }
    }
}

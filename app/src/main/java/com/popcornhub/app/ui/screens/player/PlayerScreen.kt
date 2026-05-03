package com.popcornhub.app.ui.screens.player

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.popcornhub.app.R
import com.popcornhub.app.data.addon.AddonManager
import com.popcornhub.app.data.local.AppDatabase
import com.popcornhub.app.data.local.LibraryManager
import com.popcornhub.app.data.local.WatchHistoryEntity
import com.popcornhub.app.data.stremio.StremioApi
import com.popcornhub.app.membership.MembershipManager
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

@Composable
fun PlayerScreen(contentId: String, navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var meta by remember { mutableStateOf<com.popcornhub.app.data.stremio.StremioMeta?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var videoUrl by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Playback state
    var isPlaying by remember { mutableStateOf(false) }
    var currentTime by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableStateOf(0f) }

    // Flash animation for loading text
    val flashAlpha by rememberInfiniteTransition(label = "flash").animateFloat(
        initialValue = 1f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "flash"
    )

    // Controls visibility timer - hide after 5 seconds when playing
    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying && !isSeeking) {
            delay(5000)
            controlsVisible = false
        }
    }

    // Fetch streams - check for completed downloads first, then fall back to online
    LaunchedEffect(contentId) {
        isLoading = true
        try {
            println("PlayerScreen: Loading streams for contentId=$contentId")

            // First check if this content is already downloaded
            val download = withContext(Dispatchers.IO) {
                AppDatabase.getDatabase(context).downloadDao().getById(contentId)
            }
            if (download != null && download.status == "completed") {
                val file = java.io.File(download.localPath)
                if (file.exists()) {
                    videoUrl = Uri.fromFile(file).toString()
                    println("PlayerScreen: Playing local downloaded file: $videoUrl")
                    // Still try to get meta for display
                    val type = if (contentId.startsWith("tt")) "movie" else "series"
                    withContext(Dispatchers.IO) { AddonManager.init(context) }
                    val catalogAddons = AddonManager.getCatalogAddons()
                    for (addon in catalogAddons) {
                        try {
                            val baseUrl = addon.manifestUrl.substringBeforeLast("/")
                            val metaResponse = withContext(Dispatchers.IO) {
                                StremioApi.getMeta(baseUrl, type, contentId)
                            }
                            if (metaResponse.meta != null) {
                                meta = metaResponse.meta
                                println("PlayerScreen: Got meta from local: ${meta?.name}")
                                break
                            }
                        } catch (_: Exception) {}
                    }
                    isLoading = false
                    return@LaunchedEffect
                }
            }

            val type = if (contentId.startsWith("tt")) "movie" else "series"

            // Try to fetch metadata for display (poster, title)
            withContext(Dispatchers.IO) { AddonManager.init(context) }
            val catalogAddons = AddonManager.getCatalogAddons()
            for (addon in catalogAddons) {
                try {
                    val baseUrl = addon.manifestUrl.substringBeforeLast("/")
                    val metaResponse = withContext(Dispatchers.IO) {
                        StremioApi.getMeta(baseUrl, type, contentId)
                    }
                    if (metaResponse.meta != null) {
                        meta = metaResponse.meta
                        println("PlayerScreen: Got meta: ${meta?.name}")
                        break
                    }
                } catch (_: Exception) {}
            }

            val streamAddons = AddonManager.getStreamAddons()
            println("PlayerScreen: Found ${streamAddons.size} stream addons")

            for (addon in streamAddons) {
                try {
                    val base = addon.manifestUrl.removeSuffix("/manifest.json")
                    println("PlayerScreen: Fetching from ${addon.manifest.name}: $base")
                    val response = withContext(Dispatchers.IO) {
                        StremioApi.getAddonStreams(base, type, contentId)
                    }
                    println("PlayerScreen: Got ${response.streams.size} streams from ${addon.manifest.name}")

                    // Just pick the FIRST valid stream — no quality/language scoring
                    val firstStream = response.streams.firstOrNull { !it.url.isNullOrBlank() }
                    if (firstStream != null) {
                        videoUrl = firstStream.url
                        println("PlayerScreen: Playing first available stream: $videoUrl")
                        break
                    }
                } catch (e: Exception) {
                    println("PlayerScreen: Error fetching from ${addon.manifest.name}: ${e.message}")
                }
            }

            if (videoUrl == null) {
                loadError = "No streams found. Install stream addons like AIOStreams."
                println("PlayerScreen: No streams found for $contentId")
            }
        } catch (e: Exception) {
            loadError = e.message
            println("PlayerScreen: Error fetching streams: ${e.message}")
            e.printStackTrace()
        } finally { isLoading = false }
    }

    // VLC setup
    val libVLC = remember { LibVLC(context, ArrayList()) }
    val mediaPlayer = remember { MediaPlayer(libVLC) }

    // Time polling while playing
    LaunchedEffect(isPlaying, videoUrl) {
        while (isPlaying && videoUrl != null) {
            currentTime = mediaPlayer.time
            duration = mediaPlayer.length
            delay(500)
        }
    }

    // Watch history persistence
    val db = remember { AppDatabase.getDatabase(context) }

    fun saveWatchProgress() {
        if (meta == null || duration <= 0) return
        val progress = currentTime
        coroutineScope.launch(Dispatchers.IO) {
            db.watchHistoryDao().insertOrUpdate(
                WatchHistoryEntity(
                    contentId = contentId,
                    title = meta?.name ?: contentId,
                    poster = meta?.poster,
                    type = meta?.type ?: "movie",
                    progressMs = progress,
                    durationMs = duration,
                    watchedAt = System.currentTimeMillis()
                )
            )
            println("PlayerScreen: Saved watch progress for $contentId: ${progress}ms / ${duration}ms")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            saveWatchProgress()
            mediaPlayer.stop()
            mediaPlayer.detachViews()
            mediaPlayer.release()
            libVLC.release()
        }
    }

    LaunchedEffect(videoUrl) {
        videoUrl?.let { url ->
            errorMessage = null
            // Record stream usage (for membership counting)
            if (!MembershipManager.hasWatched(context, contentId)) {
                MembershipManager.recordWatch(context, contentId)
                println("PlayerScreen: Recorded stream usage for $contentId")
            }
            val media = Media(libVLC, Uri.parse(url))
            media.setHWDecoderEnabled(true, false)
            mediaPlayer.media = media
            mediaPlayer.play()
            media.release()
        }
    }

    // Periodic progress save every 10 seconds while playing
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(10000)
            saveWatchProgress()
        }
    }

    DisposableEffect(mediaPlayer) {
        val listener = MediaPlayer.EventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Playing -> {
                    isLoading = false
                    isPlaying = true
                }
                MediaPlayer.Event.Paused -> isPlaying = false
                MediaPlayer.Event.Stopped -> isPlaying = false
                MediaPlayer.Event.EncounteredError -> {
                    errorMessage = "Playback error. No compatible streams found."
                }
                MediaPlayer.Event.EndReached -> {
                    isPlaying = false
                }
            }
        }
        mediaPlayer.setEventListener(listener)
        onDispose { mediaPlayer.setEventListener(null) }
    }

    BackHandler {
        (context as? Activity)?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        navController.popBackStack()
    }

    // Helper to reset controls timer
    fun showControls() {
        controlsVisible = true
    }

    // Toggle play/pause
    fun togglePlayPause() {
        if (mediaPlayer.isPlaying) {
            mediaPlayer.pause()
        } else {
            mediaPlayer.play()
        }
        showControls()
    }

    // Seek
    fun seekTo(ms: Long) {
        mediaPlayer.setTime(ms)
        showControls()
    }

    // Rewind / Forward 5 sec
    fun seekBy(deltaMs: Long) {
        val target = (mediaPlayer.time + deltaMs).coerceAtLeast(0)
        mediaPlayer.setTime(target)
        showControls()
    }

    // Skip intro (~90 seconds)
    fun skipIntro() {
        val target = (mediaPlayer.time + 90000).coerceAtMost(mediaPlayer.length)
        mediaPlayer.setTime(target)
        showControls()
    }

    // Next episode placeholder
    fun nextEpisode() {
        Toast.makeText(context, "Next episode coming soon", Toast.LENGTH_SHORT).show()
        showControls()
    }

    // Share
    fun shareContent() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Watch ${meta?.name ?: "this"} on PopcornHub")
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share via"))
        showControls()
    }

    // Download content
    fun downloadContent() {
        println("PlayerScreen: downloadContent() called, meta=${meta?.name}")
        meta?.let { currentMeta ->
            println("PlayerScreen: Starting download for ${currentMeta.name}")
            coroutineScope.launch {
                try {
                    println("PlayerScreen: Calling LibraryManager.addDownload")
                    LibraryManager.addDownload(context, currentMeta)
                    println("PlayerScreen: Download started successfully")
                    Toast.makeText(context, "Download started", Toast.LENGTH_SHORT).show()
                    navController.navigate(NavRoutes.LIBRARY)
                } catch (e: Exception) {
                    println("PlayerScreen: Download failed: ${e.message}")
                    e.printStackTrace()
                    Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } ?: run {
            println("PlayerScreen: Metadata not loaded")
            Toast.makeText(context, "Metadata not loaded", Toast.LENGTH_SHORT).show()
        }
        showControls()
    }

    // Add to library placeholder
    fun addToLibrary() {
        Toast.makeText(context, "Added to library", Toast.LENGTH_SHORT).show()
        showControls()
    }

    val isSeries = meta?.type == "series"

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            // Loading / Error state
            if (isLoading || videoUrl == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.background_image),
                        contentDescription = "Background",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.3f
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        meta?.poster?.let { poster ->
                            AsyncImage(model = poster, contentDescription = null, modifier = Modifier.size(180.dp).clip(RoundedCornerShape(12.dp)).background(Color.DarkGray), contentScale = ContentScale.Crop)
                            Spacer(Modifier.height(24.dp))
                        }
                        Text(meta?.name ?: "Loading...", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.alpha(flashAlpha))
                        Spacer(Modifier.height(8.dp))
                        if (loadError != null) {
                            Text(loadError!!, color = Color.Red, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 32.dp))
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { navController.popBackStack() }, colors = ButtonDefaults.buttonColors(backgroundColor = Orange)) { Text("Go Back") }
                        } else {
                            Text("Finding best stream...", color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                }
            } else {
                // Video surface
                AndroidView(
                    factory = { ctx ->
                        VLCVideoLayout(ctx).apply {
                            mediaPlayer.attachViews(this, null, true, false)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Tap to toggle controls
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { controlsVisible = !controlsVisible }
                )

                // Error overlay
                if (errorMessage != null) {
                    Box(Modifier.fillMaxSize().background(Color(0xCC000000)).padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(errorMessage!!, color = Color.Red, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { navController.popBackStack() }, colors = ButtonDefaults.buttonColors(backgroundColor = Color.Gray)) { Text("Go Back") }
                        }
                    }
                }

                // Controls overlay
                if (controlsVisible && errorMessage == null) {
                    // Top gradient + controls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Back button
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    (context as? Activity)?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                    navController.popBackStack()
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(meta?.name ?: "", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            }

                            // Right: action buttons
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { addToLibrary() }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.BookmarkBorder, "Add to Library", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                IconButton(onClick = { downloadContent() }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Download, "Download", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                IconButton(onClick = { shareContent() }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Share, "Share", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                IconButton(onClick = { /* Chromecast placeholder */ showControls() }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Cast, "Chromecast", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    // Bottom gradient + controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        // Timeline
                        if (duration > 0) {
                            val progress = if (isSeeking) seekPosition else (currentTime.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                            Slider(
                                value = progress,
                                onValueChange = {
                                    isSeeking = true
                                    seekPosition = it
                                    showControls()
                                },
                                onValueChangeFinished = {
                                    seekTo((seekPosition * duration).toLong())
                                    isSeeking = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Orange,
                                    activeTrackColor = Orange,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.fillMaxWidth().height(24.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatTime(if (isSeeking) (seekPosition * duration).toLong() else currentTime), color = Color.White, fontSize = 12.sp)
                                Text(formatTime(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Playback controls row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Rewind 5s
                            IconButton(onClick = { seekBy(-5000) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Replay5, "Rewind 5s", tint = Color.White, modifier = Modifier.size(32.dp))
                            }

                            // Play/Pause
                            IconButton(
                                onClick = { togglePlayPause() },
                                modifier = Modifier.size(64.dp).background(Color.White.copy(alpha = 0.15f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            // Forward 5s
                            IconButton(onClick = { seekBy(5000) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Forward5, "Forward 5s", tint = Color.White, modifier = Modifier.size(32.dp))
                            }

                            // Skip Intro
                            IconButton(onClick = { skipIntro() }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.SkipNext, "Skip Intro", tint = Color.White, modifier = Modifier.size(28.dp))
                            }

                            // Next Episode (series only)
                            if (isSeries) {
                                IconButton(onClick = { nextEpisode() }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.QueuePlayNext, "Next Episode", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                            }

                        }
                    }
                }
            }
        }
}

package com.popcornhub.app.ui.screens.details

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.popcornhub.app.data.aws.DynamoDbCacheService
import com.popcornhub.app.data.local.AppDatabase
import com.popcornhub.app.data.local.toCachedMeta
import com.popcornhub.app.data.local.toStremioMeta
import com.popcornhub.app.data.local.LibraryManager
import com.popcornhub.app.data.stremio.StremioApi
import com.popcornhub.app.ui.components.BackgroundWrapper
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DetailsScreen(
    contentId: String,
    navController: NavController
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isLoading by remember { mutableStateOf(true) }
    var contentData by remember { mutableStateOf<com.popcornhub.app.data.stremio.StremioMeta?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var contentType by remember { mutableStateOf("movie") }
    var watchHistory by remember { mutableStateOf<com.popcornhub.app.data.local.WatchHistoryEntity?>(null) }
    var hasResumableProgress by remember { mutableStateOf(false) }

    LaunchedEffect(contentId) {
        isLoading = true
        error = null
        try {
            com.popcornhub.app.data.addon.AddonManager.init(context)
            println("DetailsScreen: Loading content with ID: $contentId")

            val type = if (contentId.startsWith("tt")) "movie" else "series"
            contentType = type

            // --- TIER 1: Room DB (local persistent cache) ---
            var meta: com.popcornhub.app.data.stremio.StremioMeta? = null
            try {
                val db = AppDatabase.getDatabase(context)
                val cached = db.cachedMetaDao().getById(contentId)
                if (cached != null) {
                    meta = cached.toStremioMeta()
                    contentData = meta
                    println("DetailsScreen: Loaded from Room DB: ${meta.name}")
                }
            } catch (e: Exception) {
                println("DetailsScreen: Room DB read error: ${e.message}")
            }

            // --- TIER 2: DynamoDB (cloud cache) ---
            if (meta == null) {
                try {
                    val cloudMeta = DynamoDbCacheService.getMeta(contentId)
                    if (cloudMeta != null) {
                        meta = cloudMeta
                        contentData = cloudMeta
                        println("DetailsScreen: Loaded from DynamoDB: ${cloudMeta.name}")
                        // Also save to Room for next time
                        try {
                            val db = AppDatabase.getDatabase(context)
                            db.cachedMetaDao().insert(cloudMeta.toCachedMeta())
                        } catch (_: Exception) {}
                    }
                } catch (e: Exception) {
                    println("DetailsScreen: DynamoDB read error: ${e.message}")
                }
            }

            // If we have cache data, show it immediately but keep loading
            if (meta != null) {
                isLoading = false
            }

            // --- TIER 3: Network (addons + Cinemeta) ---
            println("DetailsScreen: Fetching meta from addons - type: $type, id: $contentId")
            val catalogAddons = com.popcornhub.app.data.addon.AddonManager.getCatalogAddons()
            var networkMeta: com.popcornhub.app.data.stremio.StremioMeta? = null

            for (addon in catalogAddons) {
                try {
                    val baseUrl = addon.manifestUrl.substringBeforeLast("/")
                    val metaResponse = withContext(Dispatchers.IO) {
                        StremioApi.getMeta(baseUrl, type, contentId)
                    }
                    if (metaResponse.meta != null) {
                        networkMeta = metaResponse.meta
                        println("DetailsScreen: Found meta in addon: ${addon.manifest.name}")
                        break
                    }
                } catch (e: Exception) {
                    println("DetailsScreen: Error fetching meta from addon ${addon.manifest.name}: ${e.message}")
                }
            }

            if (networkMeta != null) {
                // Only update UI if network data is different or we had no cache
                if (meta == null || networkMeta.name != meta.name || networkMeta.description != meta.description) {
                    contentData = networkMeta
                    println("DetailsScreen: Updated from network: ${networkMeta.name}")
                }
                // Save to both caches
                try {
                    val db = AppDatabase.getDatabase(context)
                    db.cachedMetaDao().insert(networkMeta.toCachedMeta())
                    println("DetailsScreen: Saved meta to Room DB")
                } catch (e: Exception) {
                    println("DetailsScreen: Failed to save meta to DB: ${e.message}")
                }
                try {
                    DynamoDbCacheService.putMeta(networkMeta)
                } catch (e: Exception) {
                    println("DetailsScreen: Failed to save meta to DynamoDB: ${e.message}")
                }
                // Check watch history for resume
                try {
                    val db = AppDatabase.getDatabase(context)
                    val history = db.watchHistoryDao().getById(contentId)
                    watchHistory = history
                    hasResumableProgress = history != null && history.durationMs > 0 &&
                        (history.progressMs.toFloat() / history.durationMs.toFloat()) in 0.05f..0.95f
                    println("DetailsScreen: Watch history progress=${history?.progressMs}/${history?.durationMs}, resumable=$hasResumableProgress")
                } catch (e: Exception) {
                    println("DetailsScreen: Watch history check error: ${e.message}")
                }
            } else if (meta == null) {
                error = "Content not found in any addon"
                println("DetailsScreen: Content not found in any addon")
            }
        } catch (e: Exception) {
            error = "Failed to load content: ${e.message}"
            println("DetailsScreen: Error loading metadata: ${e.message}")
            e.printStackTrace()
        } finally {
            isLoading = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "flash")
    val flashAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flash"
    )

    ModalDrawer(
        drawerState = drawerState,
        drawerContent = { com.popcornhub.app.ui.screens.home.DrawerContent(navController, drawerState) },
        drawerBackgroundColor = Color(0xFF0A0A0A),
        gesturesEnabled = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(painterResource(R.drawable.background_image), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(0.7f)))
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.weight(1f))
                    Image(painterResource(R.drawable.popcornhub_logo), null, Modifier.size(100.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton({ navController.navigate(NavRoutes.SEARCH) }) { Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading...",
                        color = Orange,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.alpha(flashAlpha)
                    )
                }
            } else if (error != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = error ?: "Unknown error",
                        color = Color.Red,
                        fontSize = 18.sp
                    )
                }
            } else if (contentData != null) {
                val meta = contentData!!
                var liked by remember { mutableStateOf(false) }
                var loved by remember { mutableStateOf(false) }
                var saved by remember { mutableStateOf(false) }
                var isDownloaded by remember { mutableStateOf(false) }

                LaunchedEffect(meta.id) {
                    saved = LibraryManager.isInWatchlist(context, meta.id)
                    isDownloaded = LibraryManager.isDownloaded(context, meta.id)
                }
                // Hero Section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                ) {
                    val bgUrl = meta.background ?: meta.poster
                    if (!bgUrl.isNullOrBlank()) {
                        Image(
                            painter = rememberAsyncImagePainter(
                                ImageRequest.Builder(context)
                                    .data(bgUrl)
                                    .crossfade(true)
                                    .build()
                            ),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Dark gradient overlay for readability
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(0.3f),
                                        Color.Black.copy(0.6f),
                                        Color(0xFF0A0A0A)
                                    ),
                                    startY = 0f,
                                    endY = 500f
                                )
                            )
                    )

                    // Action buttons overlay (share, play, save)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Share
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Check out ${meta.name} on PopcornHub!")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share"))
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0x80000000), CircleShape)
                            ) {
                                Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            // Trailer / Play
                            IconButton(
                                onClick = { navController.navigate(NavRoutes.player(contentId)) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0x80000000), CircleShape)
                            ) {
                                Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // Centered title at bottom of hero
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 24.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = meta.name ?: "Unknown",
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                            // Decorative underline
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(60.dp)
                                    .height(3.dp)
                                    .background(Orange, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                // Info Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .offset(y = (-20).dp)
                ) {
                    // Metadata row (runtime, year, rating)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        meta.runtime?.let { rt ->
                            val runtimeText = if (rt.lowercase().contains("min")) rt else "$rt min"
                            Text(runtimeText, color = Color.White.copy(0.9f), fontSize = 13.sp)
                        }
                        if (meta.runtime != null && meta.year != null) {
                            Text("·", color = Color.Gray, fontSize = 13.sp)
                        }
                        meta.year?.let {
                            Text(it, color = Color.White.copy(0.9f), fontSize = 13.sp)
                        }
                        if ((meta.runtime != null || meta.year != null) && meta.imdbRating != null) {
                            Text("·", color = Color.Gray, fontSize = 13.sp)
                        }
                        meta.imdbRating?.let {
                            Text(
                                text = it,
                                color = Color(0xFFFFD700),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Series: Season selector (left) + Like/Love (right)
                    if (contentType == "series" && !meta.videos.isNullOrEmpty()) {
                        val seasons = meta.videos.mapNotNull { it.season }.distinct().sorted()
                        var selectedSeason by remember { mutableStateOf(seasons.firstOrNull() ?: 1) }
                        var expanded by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Season dropdown on left
                            Box(
                                modifier = Modifier
                                    .width(160.dp)
                                    .height(44.dp)
                                    .background(Color(0xFF2A2A2A), RoundedCornerShape(10.dp))
                                    .clickable { expanded = !expanded }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Season $selectedSeason",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { expanded = !expanded }) {
                                        Icon(
                                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Toggle seasons",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                        }

                        // Season dropdown menu
                        if (expanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                seasons.forEach { season ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .background(
                                                if (season == selectedSeason) Orange.copy(0.15f) else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                selectedSeason = season
                                                expanded = false
                                            }
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = "Season $season",
                                            color = if (season == selectedSeason) Orange else Color.White.copy(0.8f),
                                            fontSize = 13.sp,
                                            fontWeight = if (season == selectedSeason) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }

                        // Prominent Play button - smaller width
                        val filteredVideos = meta.videos.filter { it.season == selectedSeason }
                        val firstEpisode = filteredVideos.firstOrNull()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    navController.navigate(NavRoutes.seriesPlayer(contentId, selectedSeason, firstEpisode?.episode ?: 1))
                                },
                                colors = ButtonDefaults.buttonColors(backgroundColor = Orange),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (firstEpisode != null) "Watch S${selectedSeason}E${firstEpisode.episode}" else "Watch Now",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            // Like/Love/Download row
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { liked = !liked },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFF2A2A2A), CircleShape)
                                ) {
                                    Icon(Icons.Default.ThumbUp, null,
                                        tint = if (liked) Orange else Color.White.copy(0.7f),
                                        modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = { loved = !loved },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFF2A2A2A), CircleShape)
                                ) {
                                    Icon(if (loved) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null,
                                        tint = if (loved) Color(0xFFFF4757) else Color.White.copy(0.7f),
                                        modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (LibraryManager.isDownloaded(context, contentId)) {
                                                LibraryManager.removeDownload(context, contentId)
                                            } else {
                                                LibraryManager.addDownload(context, meta)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFF2A2A2A), CircleShape)
                                ) {
                                    Icon(Icons.Default.Download, null,
                                        tint = if (LibraryManager.isDownloaded(context, contentId)) Orange else Color.White.copy(0.7f),
                                        modifier = Modifier.size(22.dp))
                                }
                            }
                        }

                        // Episode list below play button
                        Text(
                            text = "EPISODES",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 320.dp)
                        ) {
                            items(filteredVideos) { video ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .background(Color(0xFF1A1A1A), RoundedCornerShape(10.dp))
                                        .clickable {
                                            navController.navigate(NavRoutes.seriesPlayer(contentId, video.season ?: selectedSeason, video.episode ?: 1))
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(Orange.copy(0.15f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${video.episode}",
                                                color = Orange,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = video.title ?: "Episode ${video.episode}",
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            video.released?.let {
                                                Text(
                                                    text = it,
                                                    color = Color.Gray,
                                                    fontSize = 10.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(Orange, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    } else {
                        // Movie action row: Play/Resume + Restart + Like/Love/Download
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasResumableProgress) {
                                Button(
                                    onClick = { navController.navigate(NavRoutes.player(contentId)) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(backgroundColor = Orange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Resume", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { navController.navigate("player/${contentId}?restart=true") },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(backgroundColor = Color.Transparent),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(0.5f))
                                ) {
                                    Icon(Icons.Default.Refresh, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restart", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { navController.navigate(NavRoutes.player(contentId)) },
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    colors = ButtonDefaults.buttonColors(backgroundColor = Orange),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Watch Now", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            // Like/Love/Download inline
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { liked = !liked },
                                    modifier = Modifier.size(40.dp).background(Color(0xFF2A2A2A), CircleShape)
                                ) {
                                    Icon(Icons.Default.ThumbUp, null,
                                        tint = if (liked) Orange else Color.White.copy(0.7f),
                                        modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = { loved = !loved },
                                    modifier = Modifier.size(40.dp).background(Color(0xFF2A2A2A), CircleShape)
                                ) {
                                    Icon(if (loved) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null,
                                        tint = if (loved) Color(0xFFFF4757) else Color.White.copy(0.7f),
                                        modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (LibraryManager.isDownloaded(context, contentId)) {
                                                LibraryManager.removeDownload(context, contentId)
                                            } else {
                                                LibraryManager.addDownload(context, meta)
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(40.dp).background(Color(0xFF2A2A2A), CircleShape)
                                ) {
                                    Icon(Icons.Default.Download, null,
                                        tint = if (LibraryManager.isDownloaded(context, contentId)) Orange else Color.White.copy(0.7f),
                                        modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    // Description
                    Text(
                        text = meta.description ?: "No description available",
                        color = Color.White.copy(0.85f),
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Genre tags - white text on dark pill
                    if (!meta.genres.isNullOrEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 20.dp)
                        ) {
                            meta.genres.take(5).forEach { genre ->
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF2A2A2A), RoundedCornerShape(20.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = genre,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Director
                    val directorText = when (meta.director) {
                        is String -> meta.director
                        is List<*> -> (meta.director as? List<String>)?.joinToString(", ") ?: meta.director.toString()
                        else -> null
                    }
                    if (!directorText.isNullOrBlank()) {
                        Text(
                            text = "DIRECTOR",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Box(
                            modifier = Modifier
                                .padding(bottom = 20.dp)
                                .background(Color(0xFF2A2A2A), RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(directorText, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Cast
                    if (!meta.cast.isNullOrEmpty()) {
                        Text(
                            text = "CAST",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 20.dp)
                        ) {
                            meta.cast.take(6).forEach { actor ->
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF2A2A2A), RoundedCornerShape(20.dp))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(actor, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
    }
}

@Composable
fun SeriesEpisodeSelector(
    videos: List<com.popcornhub.app.data.stremio.StremioVideo>,
    onPlayEpisode: (Int, Int) -> Unit
) {
    val seasons = videos.mapNotNull { it.season }.distinct().sorted()
    var selectedSeason by remember { mutableStateOf(seasons.firstOrNull() ?: 1) }
    var expanded by remember { mutableStateOf(false) }

    val filteredVideos = videos.filter { it.season == selectedSeason }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        // Season selector dropdown
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Color(0xFF2A2A2A), RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Season $selectedSeason",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (expanded) "▲" else "▼",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        }

        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                seasons.forEach { season ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                if (season == selectedSeason) Orange.copy(0.2f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                selectedSeason = season
                                expanded = false
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Season $season",
                            color = if (season == selectedSeason) Orange else Color.White.copy(0.8f),
                            fontSize = 14.sp,
                            fontWeight = if (season == selectedSeason) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Episode list
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "EPISODES",
            color = Color.Gray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyColumn(
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            items(filteredVideos) { video ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(Color(0xFF1A1A1A), RoundedCornerShape(10.dp))
                        .clickable { onPlayEpisode(video.season ?: 1, video.episode ?: 1) }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Orange.copy(0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${video.episode}",
                                color = Orange,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = video.title ?: "Episode ${video.episode}",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            video.released?.let {
                                Text(
                                    text = it,
                                    color = Color.Gray,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Orange, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
    }
}

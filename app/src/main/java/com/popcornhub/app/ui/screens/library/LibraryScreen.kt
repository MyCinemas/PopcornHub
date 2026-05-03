package com.popcornhub.app.ui.screens.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.DrawerValue
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.ModalDrawer
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.popcornhub.app.R
import com.popcornhub.app.data.local.AppDatabase
import com.popcornhub.app.data.local.DownloadEntity
import com.popcornhub.app.data.local.LibraryManager
import com.popcornhub.app.data.local.WatchHistoryEntity
import com.popcornhub.app.data.local.WatchlistEntity
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(navController: NavController) {
    val context = LocalContext.current
    val currentRoute = navController.currentBackStackEntry?.destination?.route ?: "library"
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var watchHistory by remember { mutableStateOf<List<WatchHistoryEntity>>(emptyList()) }
    var watchlist by remember { mutableStateOf<List<WatchlistEntity>>(emptyList()) }
    var downloads by remember { mutableStateOf<List<DownloadEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            watchHistory = withContext(Dispatchers.IO) {
                try {
                    AppDatabase.getDatabase(context).watchHistoryDao().getRecent(20)
                } catch (dbEx: Exception) {
                    android.util.Log.e("LibraryScreen", "Database error: ${dbEx.message}", dbEx)
                    emptyList<WatchHistoryEntity>()
                }
            }
            watchlist = LibraryManager.getWatchlist(context)
            downloads = LibraryManager.getDownloads(context)
        } catch (e: Exception) {
            android.util.Log.e("LibraryScreen", "Error loading library: ${e.message}", e)
        } finally {
            isLoading = false
        }
        // Poll for download progress updates
        while (true) {
            delay(3000)
            try {
                downloads = LibraryManager.getDownloads(context)
            } catch (_: Exception) { }
        }
    }

    ModalDrawer(
        drawerState = drawerState,
        drawerContent = { com.popcornhub.app.ui.screens.home.DrawerContent(navController, drawerState) },
        drawerBackgroundColor = Color(0xFF0A0A0A),
        gesturesEnabled = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0A)))

            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.weight(1f))
                    Image(painterResource(R.drawable.popcornhub_logo), null, Modifier.size(100.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton({ navController.navigate(NavRoutes.SEARCH) }) { Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                }

                // Main content - regular Column with verticalScroll instead of LazyColumn
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                Text(
                    text = "My Library",
                    color = Orange,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Continue Watching Section
                if (watchHistory.isNotEmpty()) {
                    Text(
                        text = "Continue Watching",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
                    )
                    watchHistory.forEach { histItem ->
                        val progress = if (histItem.durationMs > 0) histItem.progressMs.toFloat() / histItem.durationMs.toFloat() else 0f
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    try {
                                        navController.navigate(NavRoutes.player(histItem.contentId))
                                    } catch (_: Exception) {}
                                },
                            shape = RoundedCornerShape(12.dp),
                            backgroundColor = DarkCard,
                            elevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF333333)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, tint = Orange, modifier = Modifier.size(28.dp))
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = histItem.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${(progress * 100).toInt()}% watched",
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                    // Progress bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFF333333))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                                .height(3.dp)
                                                .background(Orange)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LibrarySectionCard(
                        icon = Icons.Default.PlayArrow,
                        title = "Continue Watching",
                        subtitle = if (isLoading) "Loading..." else "No items in progress."
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Watchlist Section
                Text(
                    text = "Watchlist",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
                )
                if (watchlist.isNotEmpty()) {
                    watchlist.forEach { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    try { navController.navigate(NavRoutes.player(item.contentId)) } catch (_: Exception) {}
                                },
                            shape = RoundedCornerShape(12.dp),
                            backgroundColor = DarkCard,
                            elevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF333333)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!item.poster.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.poster,
                                            contentDescription = item.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Default.Bookmark, null, tint = Orange, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = item.type.replaceFirstChar { it.uppercase() },
                                        color = Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            LibraryManager.removeFromWatchlist(context, item.contentId)
                                            watchlist = LibraryManager.getWatchlist(context)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = Color(0xFFFF4444), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                } else {
                    LibrarySectionCard(
                        icon = Icons.Default.Bookmark,
                        title = "Watchlist",
                        subtitle = if (isLoading) "Loading..." else "No items yet. Start adding movies and shows!"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Downloads Section
                Text(
                    text = "Downloads",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
                )
                if (downloads.isNotEmpty()) {
                    downloads.forEach { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    try { navController.navigate(NavRoutes.player(item.contentId)) } catch (_: Exception) {}
                                },
                            shape = RoundedCornerShape(12.dp),
                            backgroundColor = DarkCard,
                            elevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF333333)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!item.poster.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.poster,
                                            contentDescription = item.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Default.Download, null, tint = Orange, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    val statusText = when (item.status) {
                                        "completed" -> "Completed"
                                        "failed" -> "Failed"
                                        "torbox_pending" -> "TorBox Queued"
                                        "downloading" -> "Downloading"
                                        else -> item.status.replaceFirstChar { it.uppercase() }
                                    }
                                    val statusColor = when (item.status) {
                                        "completed" -> Color(0xFF4CAF50)
                                        "failed" -> Color(0xFFFF4444)
                                        "torbox_pending" -> Color(0xFF2196F3)
                                        "downloading" -> Orange
                                        else -> Color.Gray
                                    }
                                    Text(
                                        text = statusText,
                                        color = statusColor,
                                        fontSize = 12.sp
                                    )
                                    if (item.status == "downloading" || item.status == "pending") {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = item.progress / 100f,
                                            color = Orange,
                                            backgroundColor = Color(0xFF333333),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "${item.progress}%",
                                            color = Color.Gray,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            LibraryManager.removeDownload(context, item.contentId)
                                            downloads = LibraryManager.getDownloads(context)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = Color(0xFFFF4444), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                } else {
                    LibrarySectionCard(
                        icon = Icons.Default.Download,
                        title = "Downloads",
                        subtitle = if (isLoading) "Loading..." else "No downloads yet."
                    )
                }

                // Bottom padding
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
    }
}

@Composable
private fun LibrarySectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Orange.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Orange, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

package com.popcornhub.app.ui.screens.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.DrawerValue
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.ModalDrawer
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.popcornhub.app.R
import com.popcornhub.app.data.addon.AddonManager
import com.popcornhub.app.data.addon.CatalogCache
import com.popcornhub.app.data.aws.DynamoDbCacheService
import com.popcornhub.app.data.local.AppDatabase
import com.popcornhub.app.data.local.LibraryManager
import com.popcornhub.app.data.local.toCachedMeta
import com.popcornhub.app.data.local.toStremioMetaList
import com.popcornhub.app.data.stremio.StremioApi
import com.popcornhub.app.data.stremio.StremioMeta
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun TvHomeScreen(
    navController: NavController,
    onNavigateToDetails: (String) -> Unit = {},
    onNavigateToSearch: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var catalogs by remember { mutableStateOf<Map<String, List<StremioMeta>>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        AddonManager.init(context)
        // 1) In-memory cache (fastest)
        val cached = CatalogCache.getCatalogs()
        if (cached != null && cached.isNotEmpty()) {
            val seriesEntries = cached.filter { (key, _) ->
                key.contains("series", ignoreCase = true) || key.contains("tv", ignoreCase = true)
            }
            if (seriesEntries.isNotEmpty()) {
                catalogs = seriesEntries
                loading = false
                println("TvHomeScreen: Using in-memory cache (${seriesEntries.size} sections)")
                return@LaunchedEffect
            }
        }

        // 2) Room database (survives app restarts)
        val db = AppDatabase.getDatabase(context)
        val dbItems = db.cachedMetaDao().getByType("series")
        if (dbItems.isNotEmpty()) {
            catalogs = mapOf("Continue Watching" to dbItems.toStremioMetaList().take(20))
            loading = false
            println("TvHomeScreen: Loaded ${dbItems.size} items from local DB")
        }

        // 3) Always refresh from network in background
        kotlinx.coroutines.withTimeoutOrNull(60000L) {
            try {
                val map = mutableMapOf<String, List<StremioMeta>>()
                AddonManager.getCatalogAddons().forEach { a ->
                    val base = a.manifestUrl.substringBeforeLast("/")
                    a.manifest.catalogs?.forEach { c ->
                        if (c.extra?.any { it.isRequired == true && it.name != "skip" } == true) return@forEach
                        if (c.type != "series") return@forEach
                        try {
                            val r = kotlinx.coroutines.withContext(Dispatchers.IO) { StremioApi.getAddonCatalog(base, c.type, c.id) }
                            if (r.metas.isNotEmpty()) map["${a.manifest.name} - ${c.name}"] = r.metas.take(10)
                        } catch (_: Exception) {}
                    }
                }
                // No Cinemeta fallback - only user-installed addons
                catalogs = map; loading = false
                CatalogCache.setCatalogs(map)
                // Save to Room DB
                db.cachedMetaDao().insertAll(map.values.flatten().map { it.toCachedMeta() })
                println("TvHomeScreen: Fetched ${map.size} sections, saved to DB")
                // Save to DynamoDB cloud cache
                scope.launch {
                    try {
                        map.values.flatten().take(15).forEach { DynamoDbCacheService.putMeta(it) }
                        println("TvHomeScreen: Saved ${map.values.flatten().size} items to DynamoDB")
                    } catch (e: Exception) {
                        println("TvHomeScreen: DynamoDB save error: ${e.message}")
                    }
                }
                Unit
            } catch (_: Exception) {
                if (dbItems.isEmpty()) { catalogs = emptyMap(); loading = false }
                Unit
            }
        } ?: run { if (dbItems.isEmpty()) { catalogs = emptyMap(); loading = false } }
    }

    ModalDrawer(
        drawerState = drawerState,
        drawerContent = { TvDrawerContent(navController, drawerState) },
        drawerBackgroundColor = Color(0xFF0A0A0A),
        gesturesEnabled = true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0A)))
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.weight(1f))
                    Image(painterResource(R.drawable.popcornhub_logo), null, Modifier.size(100.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton(onNavigateToSearch) { Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                    if (loading) item { Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) { androidx.compose.material.CircularProgressIndicator(color = Orange) } }
                    else {
                        // Hero banner with first featured series item
                        val featured = catalogs.values.firstOrNull()?.firstOrNull()
                        if (featured != null) {
                            item {
                                TvHeroBanner(
                                    meta = featured,
                                    onWatchNow = { onNavigateToDetails(featured.id) },
                                    onShare = {
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, "Check out ${featured.name} on PopcornHub!")
                                        }
                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share"))
                                    },
                                    onAddToList = {
                                        scope.launch {
                                            if (LibraryManager.isInWatchlist(context, featured.id)) {
                                                LibraryManager.removeFromWatchlist(context, featured.id)
                                            } else {
                                                LibraryManager.addToWatchlist(context, featured)
                                            }
                                        }
                                    },
                                    onDownload = {
                                        scope.launch {
                                            if (LibraryManager.isDownloaded(context, featured.id)) {
                                                LibraryManager.removeDownload(context, featured.id)
                                            } else {
                                                LibraryManager.addDownload(context, featured)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        catalogs.forEach { (key, items) ->
                            if (items.isNotEmpty()) item {
                                TvGenreSection(key, items, onNavigateToDetails)
                            }
                        }
                        if (catalogs.isEmpty()) item { Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { Text("No series addons installed.", color = Color.Gray, fontSize = 16.sp) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvGenreSection(title: String, items: List<StremioMeta>, onPoster: (String) -> Unit) {
    Column(Modifier.padding(vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp, 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(16.dp, 0.dp)) {
            items(items, key = { it.id }) { TvPosterItem(it) { if (it.id.isNotBlank()) onPoster(it.id) } }
        }
    }
}

@Composable
private fun TvPosterItem(item: StremioMeta, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(110.dp).height(165.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        backgroundColor = DarkCard,
        elevation = 6.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(StremioApi.getPosterUrl(item.poster))
                    .size(220, 330)
                    .crossfade(true)
                    .build(),
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.ic_popcornhub_logo),
                error = painterResource(R.drawable.ic_popcornhub_logo)
            )
            // Dark gradient at bottom for text readability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(0.95f))
                        )
                    )
            )
            // Title at bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 12.sp
                )
            }
        }
    }
}

@Composable
private fun TvHeroBanner(
    meta: StremioMeta,
    onWatchNow: () -> Unit,
    onShare: () -> Unit,
    onAddToList: () -> Unit,
    onDownload: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Background image
        AsyncImage(
            model = meta.background ?: meta.poster,
            contentDescription = meta.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.ic_popcornhub_logo),
            error = painterResource(R.drawable.ic_popcornhub_logo)
        )

        // Heavy dark overlay for text readability (left side focus)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(0.85f),
                            Color.Black.copy(0.6f),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = 600f
                    )
                )
        )

        // Bottom fade for buttons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(0.8f)),
                        startY = 0f,
                        endY = 100f
                    )
                )
        )

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meta.name,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Metadata row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    meta.runtime?.let {
                        Text(
                            text = "${it} min",
                            color = Color.White.copy(0.9f),
                            fontSize = 12.sp
                        )
                    }
                    meta.year?.let {
                        Text(
                            text = "·",
                            color = Color.White.copy(0.6f),
                            fontSize = 12.sp
                        )
                        Text(
                            text = it,
                            color = Color.White.copy(0.9f),
                            fontSize = 12.sp
                        )
                    }
                    meta.imdbRating?.let {
                        Text(
                            text = "·",
                            color = Color.White.copy(0.6f),
                            fontSize = 12.sp
                        )
                        Text(
                            text = it,
                            color = Color(0xFFFFD700),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Genre tags
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    meta.genres?.take(3)?.forEach { genre ->
                        Box(
                            modifier = Modifier
                                .background(Color.White.copy(0.15f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = genre,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Description (2 lines max)
                Text(
                    text = meta.description ?: "",
                    color = Color.White.copy(0.85f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                    modifier = Modifier.widthIn(max = 220.dp)
                )
            }

            // Bottom action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Watch Now
                Button(
                    onClick = onWatchNow,
                    colors = ButtonDefaults.buttonColors(backgroundColor = Orange),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.width(8.dp))

                // Share
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(0.15f), CircleShape)
                ) {
                    Icon(Icons.Default.Share, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }

                Spacer(Modifier.width(8.dp))

                // Add to list
                IconButton(
                    onClick = onAddToList,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(0.15f), CircleShape)
                ) {
                    Icon(Icons.Default.Bookmark, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }

                Spacer(Modifier.width(8.dp))

                // Download
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White.copy(0.15f), CircleShape)
                ) {
                    Icon(Icons.Default.Download, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun TvDrawerContent(nav: NavController, drawer: androidx.compose.material.DrawerState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("Guest") }
    var premium by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val account = com.popcornhub.app.auth.AccountManager.getCurrentAccount(ctx)
        if (account != null) {
            name = account.username
            premium = account.accountType == com.popcornhub.app.auth.AccountManager.AccountType.PREMIUM
        }
    }

    val currentRoute = nav.currentBackStackEntry?.destination?.route ?: ""

    Column(Modifier.fillMaxHeight().width(280.dp).padding(16.dp)) {
        Spacer(Modifier.height(24.dp))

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
                Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Orange, Color(0xFFFF9500)))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(8.dp).clip(CircleShape).background(
                                if (premium) Orange else Color.Gray
                            )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (premium) "Premium" else "Basic", color = if (premium) Orange else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        androidx.compose.material.Divider(color = Color.White.copy(0.1f), thickness = 1.dp)
        Spacer(Modifier.height(16.dp))

        Text(
            text = "BROWSE",
            color = Orange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        val menuItems = listOf(
            Triple(Icons.Default.Movie, "Movies", "home"),
            Triple(Icons.Default.Tv, "TV Series", "tv"),
            Triple(Icons.Default.Explore, "Discover", "discover"),
            Triple(Icons.Default.LibraryBooks, "Library", "library")
        )

        menuItems.forEach { (icon, label, route) ->
            val isSelected = currentRoute == route || (route == "home" && currentRoute.isBlank())
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { scope.launch { drawer.close() }; nav.navigate(route) },
                shape = RoundedCornerShape(12.dp),
                backgroundColor = if (isSelected) Orange.copy(alpha = 0.2f) else Color.Transparent,
                elevation = 0.dp
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(
                            if (isSelected) Orange.copy(alpha = 0.3f) else DarkCard
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = if (isSelected) Orange else Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(label, color = if (isSelected) Orange else Color.White, fontSize = 15.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                    if (isSelected) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Orange))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        androidx.compose.material.Divider(color = Color.White.copy(0.1f), thickness = 1.dp)
        Spacer(Modifier.height(16.dp))

        Text(
            text = "MORE",
            color = Orange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
        )

        val moreItems = listOf(
            Triple(Icons.Default.CardGiftcard, "Referrals", "referrals"),
            Triple(Icons.Default.Settings, "Settings", "settings"),
            Triple(Icons.Default.Help, "Help", "help")
        )

        moreItems.forEach { (icon, label, route) ->
            val isSelected = currentRoute == route
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { scope.launch { drawer.close() }; nav.navigate(route) },
                shape = RoundedCornerShape(12.dp),
                backgroundColor = if (isSelected) Orange.copy(alpha = 0.2f) else Color.Transparent,
                elevation = 0.dp
            ) {
                Row(
                    Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(
                            if (isSelected) Orange.copy(alpha = 0.3f) else DarkCard
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = if (isSelected) Orange else Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(label, color = if (isSelected) Orange else Color.White, fontSize = 15.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                    if (isSelected) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Orange))
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
    }
}

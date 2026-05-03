package com.popcornhub.app.ui.screens.discover

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.popcornhub.app.data.local.toCachedMeta
import com.popcornhub.app.data.local.toStremioMetaList
import com.popcornhub.app.data.stremio.StremioApi
import com.popcornhub.app.data.stremio.StremioMeta
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun DiscoverScreen(
    navController: NavController,
    onNavigateToDetails: (String) -> Unit = {},
    onNavigateToSearch: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var filteredAddonContent by remember { mutableStateOf<List<StremioMeta>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    var selectedType by remember { mutableStateOf("All") }
    var selectedGenre by remember { mutableStateOf("All") }
    var selectedYear by remember { mutableStateOf("All") }
    val types = listOf("All", "Movies", "Series")
    val genres = listOf("All", "Action", "Adventure", "Animation", "Comedy", "Crime", "Drama", "Horror", "Sci-Fi", "Thriller", "Romance", "Mystery", "Fantasy")
    val years = listOf("All", "2026", "2025", "2024", "2023", "2022", "2021", "2020", "2019", "2018", "2017", "2016", "2015", "2014", "2013", "2012", "2011", "2010", "2009", "2008", "2007", "2006", "2005", "2004", "2003", "2002", "2001", "2000", "1999", "1998", "1997", "1996", "1995", "1994", "1993", "1992", "1991", "1990", "1989", "1988", "1987", "1986", "1985", "1984", "1983", "1982", "1981", "1980", "1979", "1978", "1977", "1976", "1975", "1974", "1973", "1972", "1971", "1970", "1969", "1968", "1967", "1966", "1965", "1964", "1963", "1962", "1961", "1960", "1959", "1958", "1957", "1956", "1955", "1954", "1953", "1952", "1951", "1950")
    var showTypeDropdown by remember { mutableStateOf(false) }
    var showGenreDropdown by remember { mutableStateOf(false) }
    var showYearDropdown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AddonManager.init(context)
        // 1) In-memory cache (fastest) - flatten all cached catalogs and apply filters
        val cached = CatalogCache.getCatalogs()
        if (cached != null && cached.isNotEmpty()) {
            val allMetas = cached.values.flatten()
            filteredAddonContent = allMetas.filter { meta ->
                val typeMatch = selectedType == "All" ||
                    (selectedType == "Movies" && meta.type == "movie") ||
                    (selectedType == "Series" && meta.type == "series")
                val genreMatch = selectedGenre == "All" ||
                    (meta.genres?.any { it.equals(selectedGenre, ignoreCase = true) } == true)
                val yearMatch = selectedYear == "All" ||
                    (meta.releaseInfo?.contains(selectedYear) == true)
                typeMatch && genreMatch && yearMatch
            }
            isLoading = false
            println("DiscoverScreen: Using in-memory cache (${cached.size} sections, ${allMetas.size} items)")
            return@LaunchedEffect
        }

        // 2) Room database (survives app restarts)
        val db = AppDatabase.getDatabase(context)
        val dbItems = db.cachedMetaDao().getAll()
        if (dbItems.isNotEmpty()) {
            val allMetas = dbItems.toStremioMetaList()
            filteredAddonContent = allMetas.filter { meta ->
                val typeMatch = selectedType == "All" ||
                    (selectedType == "Movies" && meta.type == "movie") ||
                    (selectedType == "Series" && meta.type == "series")
                val genreMatch = selectedGenre == "All" ||
                    (meta.genres?.any { it.equals(selectedGenre, ignoreCase = true) } == true)
                val yearMatch = selectedYear == "All" ||
                    (meta.releaseInfo?.contains(selectedYear) == true)
                typeMatch && genreMatch && yearMatch
            }
            isLoading = false
            println("DiscoverScreen: Loaded ${dbItems.size} items from local DB")
        }

        // 3) Always refresh from network in background
        kotlinx.coroutines.withTimeoutOrNull(60000L) {
            try {
                val allAddonContent = mutableListOf<StremioMeta>()
                val catalogAddons = AddonManager.getCatalogAddons()
                catalogAddons.forEach { addon ->
                    val baseUrl = addon.manifestUrl.substringBeforeLast("/")
                    addon.manifest.catalogs?.forEach { catalog ->
                        try {
                            val hasRequiredExtras = catalog.extra?.any { it.isRequired == true && it.name != "skip" } == true
                            if (hasRequiredExtras) return@forEach
                            val response = kotlinx.coroutines.withContext(Dispatchers.IO) { StremioApi.getAddonCatalog(baseUrl, catalog.type, catalog.id) }
                            allAddonContent.addAll(response.metas)
                        } catch (e: Exception) {
                            println("Failed to fetch catalog from ${addon.manifest.name}: ${e.message}")
                        }
                    }
                }
                filteredAddonContent = allAddonContent.filter { meta ->
                    val typeMatch = selectedType == "All" ||
                        (selectedType == "Movies" && meta.type == "movie") ||
                        (selectedType == "Series" && meta.type == "series")
                    val genreMatch = selectedGenre == "All" ||
                        (meta.genres?.any { it.equals(selectedGenre, ignoreCase = true) } == true)
                    val yearMatch = selectedYear == "All" ||
                        (meta.releaseInfo?.contains(selectedYear) == true)
                    typeMatch && genreMatch && yearMatch
                }
                isLoading = false
                // Save to Room DB for next app start
                db.cachedMetaDao().insertAll(allAddonContent.map { it.toCachedMeta() })
                println("DiscoverScreen: Fetched ${allAddonContent.size} items, saved to DB")
                // Save to DynamoDB cloud cache
                scope.launch {
                    try {
                        allAddonContent.take(15).forEach { DynamoDbCacheService.putMeta(it) }
                        println("DiscoverScreen: Saved ${allAddonContent.size} items to DynamoDB")
                    } catch (e: Exception) {
                        println("DiscoverScreen: DynamoDB save error: ${e.message}")
                    }
                }
                Unit
            } catch (e: Exception) {
                println("DiscoverScreen load failed: ${e.message}")
                if (dbItems.isEmpty()) { isLoading = false }
                Unit
            }
        } ?: run { if (dbItems.isEmpty()) isLoading = false }
    }

    ModalDrawer(
        drawerState = drawerState,
        drawerContent = { DiscoverDrawerContent(navController, drawerState) },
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

                // Filter chips - one line
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip("Type: $selectedType", showTypeDropdown, { showTypeDropdown = it }, types, { selectedType = it })
                    FilterChip("Genre: $selectedGenre", showGenreDropdown, { showGenreDropdown = it }, genres, { selectedGenre = it })
                    FilterChip("Year: $selectedYear", showYearDropdown, { showYearDropdown = it }, years, { selectedYear = it })
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material.CircularProgressIndicator(color = Orange)
                    }
                } else if (filteredAddonContent.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No content found", color = Color.Gray, fontSize = 16.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .weight(1f)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filteredAddonContent, key = { it.id }) { item ->
                            StremioGridItem(item) {
                                if (item.id.isNotBlank()) {
                                    onNavigateToDetails(item.id)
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
private fun DiscoverDrawerContent(nav: NavController, drawer: androidx.compose.material.DrawerState) {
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

@Composable
private fun FilterChip(
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    Box {
        Card(
            modifier = Modifier.clickable { onExpandedChange(!expanded) },
            shape = RoundedCornerShape(20.dp),
            backgroundColor = Color(0xFF2A2A2A),
            elevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Default.ArrowDropDown, null, tint = Orange, modifier = Modifier.size(16.dp))
            }
        }
        androidx.compose.material.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.background(Color(0xFF1E1E1E))
        ) {
            options.forEach { option ->
                androidx.compose.material.DropdownMenuItem(
                    onClick = {
                        onOptionSelected(option)
                        onExpandedChange(false)
                    }
                ) {
                    Text(option, color = if (label.contains(option)) Orange else Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun StremioGridItem(item: StremioMeta, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(LocalContext.current)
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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp
                )
            }
        }
    }
}

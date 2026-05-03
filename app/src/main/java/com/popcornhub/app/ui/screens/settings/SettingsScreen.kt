package com.popcornhub.app.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.DrawerValue
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.ModalDrawer
import androidx.compose.material.Text
import androidx.compose.material.rememberDrawerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.auth.AccountManager
import com.popcornhub.app.membership.MembershipManager
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.launch

@Composable
private fun SettingsItemRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Orange.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = Orange, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        }
    }
}

private fun iconFor(name: String): ImageVector = when (name) {
    "account" -> Icons.Default.AccountCircle
    "membership" -> Icons.Default.CardMembership
    "notifications" -> Icons.Default.Notifications
    "interface" -> Icons.Default.Palette
    "playback" -> Icons.Default.PlayCircle
    "audio" -> Icons.Default.VolumeUp
    "help" -> Icons.AutoMirrored.Filled.Help
    else -> Icons.Default.Settings
}

@Composable
private fun SettingsDrawerContent(nav: NavController, drawer: androidx.compose.material.DrawerState, currentRoute: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("Guest") }
    var premium by remember { mutableStateOf(false) }
    
    // Get actual account info and stream count
    var remainingStreams by remember { mutableStateOf(0) }
    var streamsLoaded by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        val account = AccountManager.getCurrentAccount(ctx)
        if (account != null) {
            name = account.username
            premium = account.accountType == AccountManager.AccountType.PREMIUM
        }
        remainingStreams = MembershipManager.getRemainingStreams(ctx)
        streamsLoaded = true
    }
    
    Column(Modifier.fillMaxHeight().width(280.dp).padding(16.dp).verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(24.dp))
        
        // User Profile Card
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
        
        if (!premium && streamsLoaded) {
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                backgroundColor = if (remainingStreams <= 3) Color(0xFFCC0000).copy(alpha = 0.2f) else Orange.copy(alpha = 0.15f),
                elevation = 0.dp
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, null, tint = if (remainingStreams <= 3) Color(0xFFFF4444) else Orange, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (remainingStreams <= 1) "$remainingStreams stream left" else "$remainingStreams streams left",
                        color = if (remainingStreams <= 3) Color(0xFFFF4444) else Orange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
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
        
        // Menu items with active state highlighting
        val menuItems = listOf(
            Triple(Icons.Default.Home, "Home", NavRoutes.HOME),
            Triple(Icons.Default.Movie, "Movies", NavRoutes.MOVIES),
            Triple(Icons.Default.Tv, "TV Series", NavRoutes.TV),
            Triple(Icons.Default.Search, "Search", NavRoutes.SEARCH),
            Triple(Icons.AutoMirrored.Filled.LibraryBooks, "Library", NavRoutes.LIBRARY)
        )
        
        menuItems.forEach { (icon, label, route) ->
            val isSelected = currentRoute == route
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { 
                        scope.launch { 
                            drawer.close()
                            if (currentRoute != route) nav.navigate(route) { popUpTo(NavRoutes.HOME) { inclusive = false } }
                        }
                    },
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
            Triple(Icons.Default.Settings, "Settings", NavRoutes.SETTINGS),
            Triple(Icons.Default.AccountCircle, "Account Info", NavRoutes.ACCOUNT_INFO),
            Triple(Icons.AutoMirrored.Filled.Help, "Help", NavRoutes.SUPPORT)
        )
        
        moreItems.forEach { (icon, label, route) ->
            val isSelected = currentRoute == route
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { 
                        scope.launch { 
                            drawer.close()
                            if (currentRoute != route) nav.navigate(route)
                        }
                    },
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
                }
            }
        }
        
        Spacer(Modifier.weight(1f))
        androidx.compose.material.Divider(color = Color.White.copy(0.1f), thickness = 1.dp)
        Spacer(Modifier.height(12.dp))
        
        // Bottom action buttons
        if (AccountManager.isLoggedIn(ctx)) {
            Card(
                modifier = Modifier.fillMaxWidth().height(48.dp).clickable {
                    scope.launch {
                        drawer.close()
                        AccountManager.logout(ctx)
                        nav.navigate("login") { popUpTo("home") { inclusive = true } }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                backgroundColor = Color(0xFF1A1A1A),
                elevation = 0.dp
            ) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = Color(0xFFFF5555), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Logout", color = Color(0xFFFF5555), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentRoute = navController.currentBackStackEntry?.destination?.route ?: "settings"
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var isLoggedIn by remember { mutableStateOf(AccountManager.isLoggedIn(context)) }
    var username by remember { mutableStateOf("") }
    var showConfirmLogout by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val account = AccountManager.getCurrentAccount(context)
        if (account != null) {
            username = account.username
        }
    }

    ModalDrawer(
        drawerState = drawerState,
        drawerContent = { com.popcornhub.app.ui.screens.home.DrawerContent(navController, drawerState) },
        drawerBackgroundColor = Color(0xFF0A0A0A),
        gesturesEnabled = true
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f))) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header: burger on left, logo centered, search on right
                Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                    Spacer(Modifier.weight(1f))
                    Image(painterResource(R.drawable.popcornhub_logo), null, Modifier.size(100.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton({ navController.navigate(NavRoutes.SEARCH) }) { Icon(Icons.Default.Search, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Profile Section (Login/Logout)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .clickable {
                                if (!isLoggedIn) {
                                    navController.navigate(NavRoutes.LOGIN) {
                                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                                    }
                                } else {
                                    showConfirmLogout = true
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = DarkCard,
                        elevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(Orange, Color(0xFFFF9500)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isLoggedIn) username.ifBlank { "Account" } else "Guest",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isLoggedIn) "Tap to Log Out" else "Tap to Log In",
                                    color = Orange,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Icon(
                                if (isLoggedIn) Icons.AutoMirrored.Filled.ExitToApp else Icons.Default.ChevronRight,
                                null,
                                tint = Color.Gray,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Membership & Usage card
                    val isPremium = MembershipManager.isPremium(context)
                    val remaining = MembershipManager.getRemainingStreams(context)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .clickable { navController.navigate(NavRoutes.MEMBERSHIP) },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = if (isPremium) Orange.copy(alpha = 0.15f) else DarkCard,
                        elevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isPremium) Orange else Color(0xFF333333)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Star, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPremium) "Premium" else "Basic Plan",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!isPremium) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$remaining streams left",
                                        color = if (remaining <= 2) Color(0xFFFF4444) else Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
                        }
                    }

                    // Account section
                    Text("ACCOUNT", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))

                    SettingsItemRow(
                        icon = Icons.Default.AccountCircle,
                        label = "Account Info",
                        onClick = { navController.navigate(NavRoutes.ACCOUNT_INFO) }
                    )

                    SettingsItemRow(
                        icon = Icons.Default.Star,
                        label = "Membership & Usage",
                        onClick = { navController.navigate(NavRoutes.MEMBERSHIP) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Preferences section
                    Text("PREFERENCES", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))

                    SettingsItemRow(
                        icon = Icons.Default.Palette,
                        label = "Interface Language",
                        onClick = { navController.navigate(NavRoutes.INTERFACE_LANGUAGE) }
                    )

                    SettingsItemRow(
                        icon = Icons.Default.PlayCircle,
                        label = "Playback Settings",
                        onClick = { navController.navigate(NavRoutes.PLAYBACK_SETTINGS) }
                    )

                    SettingsItemRow(
                        icon = Icons.Default.VolumeUp,
                        label = "Audio",
                        onClick = { navController.navigate(NavRoutes.AUDIO) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Support section
                    Text("SUPPORT", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(bottom = 12.dp))

                    SettingsItemRow(
                        icon = Icons.AutoMirrored.Filled.Help,
                        label = "Support / Help",
                        onClick = { navController.navigate(NavRoutes.SUPPORT) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Addons
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable { navController.navigate(NavRoutes.ADDONS) },
                        shape = RoundedCornerShape(12.dp),
                        backgroundColor = DarkCard,
                        elevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Orange.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Extension, null, tint = Orange, modifier = Modifier.size(22.dp))
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("Addons", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        } // end overlay Box
    } // end outer Box
    } // end ModalDrawer content

    // Logout confirmation dialog
    if (showConfirmLogout) {
        androidx.compose.material.AlertDialog(
            onDismissRequest = { showConfirmLogout = false },
            title = { Text("Log Out?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("You will be logged out of your account.", color = Color.Gray) },
            confirmButton = {
                Text(
                    "Log Out",
                    color = Color(0xFFFF4444),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        scope.launch {
                            AccountManager.logout(context)
                            isLoggedIn = false
                            username = ""
                            showConfirmLogout = false
                        }
                    }.padding(16.dp)
                )
            },
            dismissButton = {
                Text(
                    "Cancel",
                    color = Orange,
                    modifier = Modifier.clickable { showConfirmLogout = false }.padding(16.dp)
                )
            },
            backgroundColor = DarkCard
        )
    }
}

package com.popcornhub.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.popcornhub.app.R
import com.popcornhub.app.domain.model.ContentItem
import com.popcornhub.app.domain.model.ContentSection
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import com.popcornhub.app.ui.theme.TextSecondary

@Composable
fun BackgroundWrapper(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Background Image
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        // Dark overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )
        
        // Content
        content()
    }
}

@Composable
fun PosterItem(
    item: ContentItem,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .width(110.dp)
            .height(165.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = DarkCard,
        elevation = 8.dp
    ) {
        Box {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xCC000000)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun ContentSectionRow(
    section: ContentSection,
    onContentClick: (ContentItem) -> Unit = {}
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = section.title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(section.items) { item ->
                PosterItem(item) { onContentClick(item) }
            }
        }
    }
}

@Composable
fun BottomNavBar(
    selectedTab: String,
    navController: androidx.navigation.NavController
) {
    val tabs = listOf("home", "discover", "addons", "referrals", "settings")
    val labels = listOf("Home", "Discovery", "Addons", "Referrals", "Settings")
    val icons = listOf(
        Icons.Default.Home,
        Icons.Default.Explore,
        Icons.Default.Extension,
        Icons.Default.People,
        Icons.Default.Settings
    )

    Surface(
        elevation = 8.dp,
        color = Color(0xFF0A0A0A)
    ) {
        BottomNavigation(
            backgroundColor = Color.Transparent,
            contentColor = Color.White,
            elevation = 0.dp
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = selectedTab == tab
                BottomNavigationItem(
                    selected = isSelected,
                    onClick = {
                        if (selectedTab != tab) {
                            navController.navigate(tab) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    icon = {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(
                                            Orange.copy(alpha = 0.15f),
                                            androidx.compose.foundation.shape.CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icons[index],
                                        contentDescription = labels[index],
                                        tint = Orange,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = icons[index],
                                    contentDescription = labels[index],
                                    tint = Color(0xFF666666),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            labels[index],
                            color = if (isSelected) Orange else Color(0xFF666666),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    selectedContentColor = Orange,
                    unselectedContentColor = Color(0xFF666666)
                )
            }
        }
    }
}

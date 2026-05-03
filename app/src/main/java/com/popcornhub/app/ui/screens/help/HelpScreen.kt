package com.popcornhub.app.ui.screens.help

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.ui.components.BottomNavBar
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange

@Composable
fun HelpScreen(navController: NavController) {
    val currentRoute = navController.currentBackStackEntry?.destination?.route ?: "help"

    val helpItems = listOf(
        HelpItem("How to install addons", "Browse and install Stremio addons for content", Icons.AutoMirrored.Filled.ArrowForward),
        HelpItem("Stream not loading", "Check your internet and addon configuration", Icons.AutoMirrored.Filled.ArrowForward),
        HelpItem("Video quality issues", "Ensure your device supports the codec", Icons.AutoMirrored.Filled.ArrowForward),
        HelpItem("Account & Billing", "Manage your subscription and payment details", Icons.AutoMirrored.Filled.ArrowForward),
        HelpItem("Contact Support", "Reach out for personalized help", Icons.AutoMirrored.Filled.ArrowForward),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)))

        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Image(
                    painter = painterResource(id = R.drawable.popcornhub_logo),
                    contentDescription = "Logo",
                    modifier = Modifier.size(110.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                item {
                    Text(
                        text = "Help & Support",
                        color = Orange,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }
                items(helpItems) { item ->
                    HelpCard(item = item)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            BottomNavBar(currentRoute, navController)
        }
    }
}

data class HelpItem(val title: String, val subtitle: String, val icon: ImageVector)

@Composable
private fun HelpCard(item: HelpItem) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { },
        shape = RoundedCornerShape(16.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).background(Orange.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = Orange,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.subtitle,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

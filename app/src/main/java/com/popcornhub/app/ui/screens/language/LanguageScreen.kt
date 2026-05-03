package com.popcornhub.app.ui.screens.language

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
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.locale.LocaleManager
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import com.popcornhub.app.utils.NetworkUtils

data class Language(
    val code: String,
    val name: String,
    val nativeName: String,
    val flag: String
)

@Composable
fun LanguageScreen(navController: NavController) {
    val languages = listOf(
        Language("en", "English", "English", "🇺🇸"),
        Language("es", "Spanish", "Español", "🇪🇸"),
        Language("fr", "French", "Français", "🇫🇷"),
        Language("de", "German", "Deutsch", "🇩🇪"),
        Language("it", "Italian", "Italiano", "🇮🇹"),
        Language("pt", "Portuguese", "Português", "🇵🇹"),
        Language("ru", "Russian", "Русский", "🇷🇺"),
        Language("ar", "Arabic", "العربية", "🇸🇦"),
        Language("hi", "Hindi", "हिन्दी", "🇮🇳"),
        Language("zh", "Chinese", "中文", "🇨🇳"),
        Language("ja", "Japanese", "日本語", "🇯🇵"),
        Language("ko", "Korean", "한국어", "🇰🇷"),
        Language("tr", "Turkish", "Türkçe", "🇹🇷"),
        Language("pl", "Polish", "Polski", "🇵🇱"),
        Language("nl", "Dutch", "Nederlands", "🇳🇱"),
        Language("sv", "Swedish", "Svenska", "🇸🇪"),
        Language("id", "Indonesian", "Bahasa Indonesia", "🇮🇩"),
        Language("vi", "Vietnamese", "Tiếng Việt", "🇻🇳"),
        Language("th", "Thai", "ไทย", "🇹🇭"),
        Language("bn", "Bengali", "বাংলা", "🇧🇩")
    )

    var selectedLanguage by remember { mutableStateOf<Language?>(null) }
    val context = LocalContext.current
    val activity = context as? android.app.Activity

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

        Column(modifier = Modifier.fillMaxSize()) {
            // Header with Logo and Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.popcornhub_logo),
                        contentDescription = "Logo",
                        tint = Orange,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Language",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Select your preferred language",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
            ) {
                item {
                    Text(
                        text = "AVAILABLE LANGUAGES",
                        color = Orange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                    )
                }
                
                items(languages) { language ->
                    LanguageItem(
                        language = language,
                        isSelected = selectedLanguage == language,
                        onClick = { selectedLanguage = language }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable(
                                enabled = selectedLanguage != null
                            ) {
                                selectedLanguage?.let { lang ->
                                    LocaleManager.saveLanguage(context, lang.code)
                                    LocaleManager.setLanguageSelected(context)
                                    LocaleManager.applyLocale(context, lang.code)
                                    if (!NetworkUtils.isOnline(context)) {
                                        navController.navigate(NavRoutes.LIBRARY) {
                                            popUpTo("language") { inclusive = true }
                                        }
                                    } else {
                                        navController.navigate("login") {
                                            popUpTo("language") { inclusive = true }
                                        }
                                    }
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = if (selectedLanguage != null) Orange else DarkCard,
                        elevation = if (selectedLanguage != null) 8.dp else 4.dp
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Continue",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                
                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun LanguageItem(
    language: Language,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = if (isSelected) Orange.copy(alpha = 0.2f) else DarkCard,
        elevation = if (isSelected) 6.dp else 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Orange.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = language.flag,
                        fontSize = 28.sp
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = language.nativeName,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = language.name,
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }
            
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Orange),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

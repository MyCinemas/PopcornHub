package com.popcornhub.app.ui.screens.splash

import android.content.res.Configuration
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.locale.LocaleManager
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.utils.NetworkUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(navController: NavController) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var isVideoFinished by remember { mutableStateOf(false) }

    val videoRes = if (isLandscape) R.raw.logo_anime_tilted else R.raw.logo_anime
    val videoUri = remember(videoRes) {
        Uri.parse("android.resource://${context.packageName}/$videoRes")
    }

    LaunchedEffect(Unit) {
        // Max wait 4 seconds then force navigate
        launch {
            delay(4000)
            isVideoFinished = true
        }
    }

    LaunchedEffect(isVideoFinished) {
        if (isVideoFinished) {
            val languageSelected = LocaleManager.isLanguageSelected(context)
            if (!languageSelected) {
                navController.navigate(NavRoutes.LANGUAGE) {
                    popUpTo(NavRoutes.SPLASH) { inclusive = true }
                }
            } else if (!NetworkUtils.isOnline(context)) {
                navController.navigate(NavRoutes.LIBRARY) {
                    popUpTo(NavRoutes.SPLASH) { inclusive = true }
                }
            } else {
                val savedLanguage = LocaleManager.getSavedLanguage(context)
                LocaleManager.applyLocale(context, savedLanguage)
                navController.navigate(NavRoutes.HOME) {
                    popUpTo(NavRoutes.SPLASH) { inclusive = true }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(videoUri)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        mp.setVolume(0f, 0f)
                        start()
                    }
                    setOnCompletionListener {
                        isVideoFinished = true
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

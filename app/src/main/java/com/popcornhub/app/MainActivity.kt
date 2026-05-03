package com.popcornhub.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.navigation.compose.rememberNavController
import com.popcornhub.app.data.addon.AddonManager
import com.popcornhub.app.locale.LocaleManager
import com.popcornhub.app.service.DownloadProgressService
import com.popcornhub.app.ui.navigation.AppNavHost
import com.popcornhub.app.ui.navigation.NavRoutes
import com.popcornhub.app.ui.theme.PopcornHubTheme
import com.popcornhub.app.utils.NetworkUtils

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val savedLang = LocaleManager.getSavedLanguage(newBase)
        val context = LocaleManager.updateBaseContextLocale(newBase, savedLang)
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        window.insetsController?.let { controller ->
            controller.hide(WindowInsets.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val savedLang = LocaleManager.getSavedLanguage(this)
        LocaleManager.applyLocale(this, savedLang)
        
        // Initialize AddonManager
        AddonManager.init(this)

        // Start download progress service
        val serviceIntent = Intent(this, DownloadProgressService::class.java)
        startService(serviceIntent)

        val isRtl = LocaleManager.isRtl(this)

        val isOnline = NetworkUtils.isOnline(this)
        val startDestination = if (isOnline) NavRoutes.SPLASH else NavRoutes.LIBRARY

        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                PopcornHubTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colors.background
                    ) {
                        val navController = rememberNavController()
                        AppNavHost(navController = navController, startDestination = startDestination)
                    }
                }
            }
        }
    }
}

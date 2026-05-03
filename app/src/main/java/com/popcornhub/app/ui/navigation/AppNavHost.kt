package com.popcornhub.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.popcornhub.app.ui.screens.discover.DiscoverScreen
import com.popcornhub.app.ui.screens.home.HomeScreen
import com.popcornhub.app.ui.screens.language.LanguageScreen
import com.popcornhub.app.ui.screens.library.LibraryScreen
import com.popcornhub.app.ui.screens.login.LoginScreen
import com.popcornhub.app.ui.screens.search.SearchScreen
import com.popcornhub.app.ui.screens.settings.AudioSettingsScreen
import com.popcornhub.app.ui.screens.settings.InterfaceLanguageScreen
import com.popcornhub.app.ui.screens.settings.PlaybackSettingsScreen
import com.popcornhub.app.ui.screens.settings.SettingsScreen
import com.popcornhub.app.ui.screens.settings.SupportScreen
import com.popcornhub.app.ui.screens.splash.SplashScreen
import com.popcornhub.app.ui.screens.details.DetailsScreen
import com.popcornhub.app.ui.screens.player.PlayerScreen
import com.popcornhub.app.ui.screens.tv.TvHomeScreen

@Composable
fun AppNavHost(navController: NavHostController, startDestination: String = NavRoutes.SPLASH) {
    NavHost(navController = navController, startDestination = startDestination) {

        composable(NavRoutes.SPLASH) {
            SplashScreen(navController = navController)
        }

        composable(NavRoutes.LANGUAGE) {
            LanguageScreen(navController = navController)
        }

        composable(NavRoutes.LOGIN) {
            LoginScreen(navController = navController)
        }

        composable(NavRoutes.HOME) {
            HomeScreen(
                navController = navController,
                onNavigateToDetails = { id -> navController.navigate(NavRoutes.details(id)) },
                onNavigateToPlayer = { url -> navController.navigate(NavRoutes.player(url)) },
                onNavigateToSearch = { navController.navigate(NavRoutes.SEARCH) }
            )
        }

        composable(NavRoutes.DISCOVER) {
            DiscoverScreen(
                navController = navController,
                onNavigateToDetails = { id -> navController.navigate(NavRoutes.details(id)) },
                onNavigateToSearch = { navController.navigate(NavRoutes.SEARCH) }
            )
        }

        composable(NavRoutes.SEARCH) {
            SearchScreen(
                navController = navController,
                onNavigateToDetails = { id -> navController.navigate(NavRoutes.details(id)) }
            )
        }

        composable(NavRoutes.ADDONS) {
            com.popcornhub.app.ui.screens.addons.AddonsScreen(navController = navController)
        }

        composable(NavRoutes.REFERRALS) {
            com.popcornhub.app.ui.screens.referrals.ReferralsScreen(navController = navController)
        }

        composable(NavRoutes.MEMBERSHIP) {
            com.popcornhub.app.ui.screens.membership.MembershipScreen(navController = navController)
        }

        composable("help") {
            com.popcornhub.app.ui.screens.help.HelpScreen(navController = navController)
        }

        composable(NavRoutes.SETTINGS) {
            SettingsScreen(navController = navController)
        }

        composable(NavRoutes.ACCOUNT_INFO) {
            com.popcornhub.app.ui.screens.settings.AccountInfoScreen(navController = navController)
        }

        composable(NavRoutes.PLAYBACK_SETTINGS) {
            com.popcornhub.app.ui.screens.settings.PlaybackSettingsScreen(navController = navController)
        }

        composable(NavRoutes.INTERFACE_LANGUAGE) {
            InterfaceLanguageScreen(navController = navController)
        }

        composable(NavRoutes.AUDIO) {
            AudioSettingsScreen(navController = navController)
        }

        composable(NavRoutes.SUPPORT) {
            SupportScreen(navController = navController)
        }

        composable(NavRoutes.TV) {
            TvHomeScreen(
                navController = navController,
                onNavigateToDetails = { id -> navController.navigate(NavRoutes.details(id)) },
                onNavigateToSearch = { navController.navigate(NavRoutes.SEARCH) }
            )
        }

        composable(NavRoutes.LIBRARY) {
            LibraryScreen(navController = navController)
        }

        composable(
            route = NavRoutes.DETAILS,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) {
            val contentId = try {
                java.net.URLDecoder.decode(it.arguments?.getString("id") ?: "", "UTF-8")
            } catch (_: Exception) {
                it.arguments?.getString("id") ?: ""
            }
            DetailsScreen(
                contentId = contentId,
                navController = navController
            )
        }

        composable(
            route = NavRoutes.PLAYER,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) {
            val contentId = try {
                java.net.URLDecoder.decode(it.arguments?.getString("id") ?: "", "UTF-8")
            } catch (_: Exception) {
                it.arguments?.getString("id") ?: ""
            }
            PlayerScreen(
                contentId = contentId,
                navController = navController
            )
        }

        composable(
            route = NavRoutes.CATALOG_LIST,
            arguments = listOf(
                navArgument("title") { type = NavType.StringType },
                navArgument("type") { type = NavType.StringType },
                navArgument("catalogId") { type = NavType.StringType },
                navArgument("genre") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val title = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("title") ?: "", "UTF-8")
            val type = backStackEntry.arguments?.getString("type") ?: "movie"
            val catalogId = backStackEntry.arguments?.getString("catalogId") ?: "top"
            val genreArg = backStackEntry.arguments?.getString("genre") ?: "none"
            val genre = if (genreArg == "none") null else java.net.URLDecoder.decode(genreArg, "UTF-8")
            com.popcornhub.app.ui.screens.catalog.CatalogListScreen(
                title = title,
                type = type,
                catalogId = catalogId,
                genre = genre,
                navController = navController
            )
        }
    }
}

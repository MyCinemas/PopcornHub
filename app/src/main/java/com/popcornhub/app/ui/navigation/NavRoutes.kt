package com.popcornhub.app.ui.navigation

object NavRoutes {
    const val SPLASH = "splash"
    const val LANGUAGE = "language"
    const val LOGIN = "login"
    const val HOME = "home"
    const val MOVIES = "movies"
    const val DISCOVER = "discover"
    const val SEARCH = "search"
    const val ADDONS = "addons"
    const val REFERRALS = "referrals"
    const val MEMBERSHIP = "membership"
    const val SETTINGS = "settings"
    const val PLAYBACK_SETTINGS = "playback_settings"
    const val ACCOUNT_INFO = "account_info"
    const val TV = "tv"
    const val LIBRARY = "library"
    const val INTERFACE_LANGUAGE = "interface_language"
    const val AUDIO = "audio"
    const val SUPPORT = "support"
    const val PLAYER = "player/{id}"
    const val DETAILS = "details/{id}"
    const val CATALOG_LIST = "catalog_list/{title}/{type}/{catalogId}/{genre}"

    fun player(id: String): String {
        return "player/$id"
    }
    fun seriesPlayer(id: String, season: Int, episode: Int): String {
        return player("$id:$season:$episode")
    }
    fun details(id: String) = "details/${java.net.URLEncoder.encode(id, "UTF-8")}"
    fun catalogList(title: String, type: String, catalogId: String, genre: String? = null): String {
        val encodedTitle = java.net.URLEncoder.encode(title, "UTF-8")
        val encodedGenre = genre?.let { java.net.URLEncoder.encode(it, "UTF-8") } ?: "none"
        return "catalog_list/$encodedTitle/$type/$catalogId/$encodedGenre"
    }
}

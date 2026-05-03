package com.popcornhub.app.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object JsonLoader {

    val gson = Gson()

    fun loadJson(context: Context, path: String): String {
        return context.assets.open(path).use { it.bufferedReader().readText() }
    }

    inline fun <reified T> load(context: Context, path: String): T {
        val json = loadJson(context, path)
        return gson.fromJson(json, object : TypeToken<T>() {}.type)
    }

    fun loadHome(context: Context): com.popcornhub.app.domain.model.HomeJson {
        return load(context, "home/home.json")
    }

    fun loadSearch(context: Context): com.popcornhub.app.domain.model.SearchJson {
        return load(context, "search/serch.json")
    }

    fun loadSettings(context: Context): com.popcornhub.app.domain.model.SettingsJson {
        return load(context, "settings/settings.json")
    }

    fun loadAccountInfo(context: Context): com.popcornhub.app.domain.model.AccountInfoJson {
        return load(context, "settings/account_info.json")
    }
}

package com.popcornhub.app.utils

import android.content.Context

object PrefsHelper {
    private const val PREFS = "popcornhub_prefs"

    fun getBoolean(context: Context, key: String, default: Boolean): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(key, default)
    }

    fun putBoolean(context: Context, key: String, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(key, value).apply()
    }

    fun getInt(context: Context, key: String, default: Int): Int {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(key, default)
    }

    fun putInt(context: Context, key: String, value: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(key, value).apply()
    }

    fun getString(context: Context, key: String, default: String?): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key, default)
    }

    fun putString(context: Context, key: String, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(key, value).apply()
    }
}

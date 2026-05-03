package com.popcornhub.app.membership

import android.content.Context
import androidx.core.content.edit
import com.popcornhub.app.utils.NotificationHelper
import java.util.Calendar

object MembershipManager {

    private const val PREFS_NAME = "membership_prefs"
    private const val KEY_ACCOUNT_TYPE = "account_type"
    private const val KEY_STREAMS_USED = "streams_used"
    private const val KEY_EXTRA_STREAMS = "extra_streams"
    private const val KEY_MONTH_RESET = "month_reset"
    private const val KEY_WATCHED_IDS = "watched_ids"
    private const val KEY_NOTIFIED_3_STREAMS = "notified_3_streams"
    private const val KEY_NOTIFIED_1_STREAM = "notified_1_stream"

    private const val BASIC_STREAM_LIMIT = 10

    enum class AccountType {
        BASIC, PREMIUM
    }

    fun getAccountType(context: Context): AccountType {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return try {
            AccountType.valueOf(prefs.getString(KEY_ACCOUNT_TYPE, "BASIC") ?: "BASIC")
        } catch (_: IllegalArgumentException) {
            AccountType.BASIC
        }
    }

    fun setAccountType(context: Context, type: AccountType) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString(KEY_ACCOUNT_TYPE, type.name) }
    }

    fun isPremium(context: Context): Boolean {
        return getAccountType(context) == AccountType.PREMIUM
    }

    fun getStreamsUsed(context: Context): Int {
        checkAndResetIfNeeded(context)
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_STREAMS_USED, 0)
    }

    fun getExtraStreams(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_EXTRA_STREAMS, 0)
    }

    fun getStreamLimit(context: Context): Int {
        return if (isPremium(context)) Int.MAX_VALUE else BASIC_STREAM_LIMIT + getExtraStreams(context)
    }

    fun getRemainingStreams(context: Context): Int {
        return getStreamLimit(context) - getStreamsUsed(context)
    }

    fun canWatch(context: Context, contentId: String): Boolean {
        if (isPremium(context)) return true
        if (hasWatched(context, contentId)) return true
        return getRemainingStreams(context) > 0
    }

    fun recordWatch(context: Context, contentId: String) {
        if (isPremium(context)) return
        if (hasWatched(context, contentId)) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getInt(KEY_STREAMS_USED, 0)
        val newCount = current + 1
        val limit = getStreamLimit(context)
        val remaining = limit - newCount

        prefs.edit {
            putInt(KEY_STREAMS_USED, newCount)
            val watched = prefs.getStringSet(KEY_WATCHED_IDS, mutableSetOf()) ?: mutableSetOf()
            watched.add(contentId)
            putStringSet(KEY_WATCHED_IDS, watched)

            // Send notifications at 3 and 1 streams remaining
            if (remaining == 3 && !prefs.getBoolean(KEY_NOTIFIED_3_STREAMS, false)) {
                NotificationHelper.sendStreamsRemainingNotification(context, 3)
                putBoolean(KEY_NOTIFIED_3_STREAMS, true)
            }
            if (remaining == 1 && !prefs.getBoolean(KEY_NOTIFIED_1_STREAM, false)) {
                NotificationHelper.sendStreamsRemainingNotification(context, 1)
                putBoolean(KEY_NOTIFIED_1_STREAM, true)
            }
            if (remaining == 0) {
                NotificationHelper.sendNoStreamsLeftNotification(context)
            }
        }
    }

    fun hasWatched(context: Context, contentId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val watched = prefs.getStringSet(KEY_WATCHED_IDS, mutableSetOf()) ?: mutableSetOf()
        return watched.contains(contentId)
    }

    fun buyExtraStreams(context: Context, amount: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getInt(KEY_EXTRA_STREAMS, 0)
        prefs.edit { putInt(KEY_EXTRA_STREAMS, current + amount) }
    }

    fun resetUsage(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putInt(KEY_STREAMS_USED, 0)
                putStringSet(KEY_WATCHED_IDS, mutableSetOf())
            }
    }

    private fun checkAndResetIfNeeded(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedMonth = prefs.getInt(KEY_MONTH_RESET, -1)
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
        if (savedMonth != currentMonth) {
            prefs.edit {
                putInt(KEY_STREAMS_USED, 0)
                putInt(KEY_MONTH_RESET, currentMonth)
                putStringSet(KEY_WATCHED_IDS, mutableSetOf())
                // Reset extra streams too? No, keep purchased extras
            }
        }
    }
}

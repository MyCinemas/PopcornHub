package com.popcornhub.app.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.popcornhub.app.R

object NotificationHelper {

    private const val CHANNEL_ID = "stream_alerts"
    private const val CHANNEL_NAME = "Stream Alerts"

    private const val NOTIF_ID_STREAMS_3 = 1001
    private const val NOTIF_ID_STREAMS_1 = 1002

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when your stream limit is running low"
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun sendStreamsRemainingNotification(context: Context, remaining: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val title = when (remaining) {
            3 -> "3 Streams Left"
            1 -> "Only 1 Stream Left!"
            else -> "$remaining Streams Remaining"
        }

        val message = when (remaining) {
            3 -> "You're running low on streams this month. Upgrade to Premium for unlimited access."
            1 -> "This is your last stream this month! Tap to upgrade to Premium now."
            else -> "You have $remaining streams left this month."
        }

        val notificationId = when (remaining) {
            3 -> NOTIF_ID_STREAMS_3
            1 -> NOTIF_ID_STREAMS_1
            else -> 1000 + remaining
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_popcornhub_logo)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    fun sendNoStreamsLeftNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_popcornhub_logo)
            .setContentTitle("No Streams Left")
            .setContentText("You've used all your streams this month. Upgrade to Premium for unlimited access.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1003, notification)
    }
}

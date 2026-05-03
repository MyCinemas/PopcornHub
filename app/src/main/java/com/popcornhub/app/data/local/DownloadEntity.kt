package com.popcornhub.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey
    val contentId: String,
    val title: String,
    val poster: String?,
    val type: String,
    val localPath: String,
    val status: String = "completed", // completed, pending, failed, torbox_pending
    val progress: Int = 0, // 0-100
    val downloadedAt: Long = System.currentTimeMillis()
)

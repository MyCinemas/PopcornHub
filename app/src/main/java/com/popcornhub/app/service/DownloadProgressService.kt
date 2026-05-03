package com.popcornhub.app.service

import android.app.DownloadManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.database.Cursor
import com.popcornhub.app.data.local.AppDatabase
import kotlinx.coroutines.*

class DownloadProgressService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isRunning = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isRunning) {
            isRunning = true
            startProgressPolling()
        }
        return START_STICKY
    }

    private fun startProgressPolling() {
        serviceScope.launch {
            while (isActive) {
                updateAllDownloads()
                delay(2000) // Poll every 2 seconds
            }
        }
    }

    private suspend fun updateAllDownloads() {
        try {
            val db = AppDatabase.getDatabase(applicationContext)
            val downloads = db.downloadDao().getAll()
            val dm = applicationContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

            println("DownloadProgressService: Checking ${downloads.size} downloads")

            for (download in downloads) {
                if (download.status == "pending" || download.status == "downloading") {
                    println("DownloadProgressService: Checking download ${download.contentId} - ${download.status}")
                    // Query DownloadManager for progress
                    val query = DownloadManager.Query()
                    val cursor: Cursor? = dm.query(query)

                    var found = false
                    cursor?.use {
                        println("DownloadProgressService: Found ${it.count} downloads in DownloadManager")
                        while (it.moveToNext()) {
                            val localUriIndex = it.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                            val bytesDownloadedIndex = it.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                            val bytesTotalIndex = it.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                            val statusIndex = it.getColumnIndex(DownloadManager.COLUMN_STATUS)

                            if (localUriIndex != -1 && bytesDownloadedIndex != -1 && bytesTotalIndex != -1 && statusIndex != -1) {
                                val localUri = it.getString(localUriIndex)
                                val localPath = localUri?.removePrefix("file://")
                                
                                println("DownloadProgressService: DM download localPath=$localPath, looking for=${download.localPath}")
                                
                                if (localPath == download.localPath) {
                                    found = true
                                    val bytesDownloaded = it.getLong(bytesDownloadedIndex)
                                    val bytesTotal = it.getLong(bytesTotalIndex)
                                    val status = it.getInt(statusIndex)

                                    val progress = if (bytesTotal > 0) {
                                        ((bytesDownloaded * 100) / bytesTotal).toInt()
                                    } else 0

                                    val newStatus = when (status) {
                                        DownloadManager.STATUS_SUCCESSFUL -> "completed"
                                        DownloadManager.STATUS_FAILED -> "failed"
                                        DownloadManager.STATUS_PAUSED -> "paused"
                                        DownloadManager.STATUS_PENDING -> "pending"
                                        DownloadManager.STATUS_RUNNING -> "downloading"
                                        else -> "pending"
                                    }

                                    println("DownloadProgressService: Updating ${download.contentId} to status=$newStatus, progress=$progress")

                                    // Update if progress or status changed
                                    if (download.progress != progress || download.status != newStatus) {
                                        val updated = download.copy(progress = progress, status = newStatus)
                                        db.downloadDao().update(updated)
                                    }
                                    break
                                }
                            }
                        }
                    }
                    if (!found) {
                        println("DownloadProgressService: Download ${download.contentId} not found in DownloadManager yet")
                    }
                }
            }
        } catch (e: Exception) {
            println("DownloadProgressService: Error: ${e.message}")
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        isRunning = false
    }

    override fun onBind(intent: Intent?) = null
}

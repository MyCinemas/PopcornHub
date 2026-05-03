package com.popcornhub.app.receiver

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.database.Cursor
import com.popcornhub.app.data.local.AppDatabase
import com.popcornhub.app.data.local.DownloadEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE) {
            val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (downloadId != -1L) {
                checkDownloadStatus(context, downloadId)
            }
        }
    }

    private fun checkDownloadStatus(context: Context, downloadId: Long) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor: Cursor? = dm.query(query)

        cursor?.use {
            if (it.moveToFirst()) {
                val statusIndex = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val localUriIndex = it.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                
                if (statusIndex != -1 && localUriIndex != -1) {
                    val status = it.getInt(statusIndex)
                    val localUri = it.getString(localUriIndex)
                    
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        // Find the download in our database by local path
                        val localPath = localUri?.removePrefix("file://")
                        if (localPath != null) {
                            updateDownloadStatus(context, localPath, "completed")
                        }
                    } else if (status == DownloadManager.STATUS_FAILED) {
                        val localPath = localUri?.removePrefix("file://")
                        if (localPath != null) {
                            updateDownloadStatus(context, localPath, "failed")
                        }
                    }
                }
            }
        }
    }

    private fun updateDownloadStatus(context: Context, localPath: String, status: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val download = db.downloadDao().getByLocalPath(localPath)
                if (download != null) {
                    val updated = download.copy(status = status)
                    db.downloadDao().update(updated)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

package com.popcornhub.app.data.local

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import com.popcornhub.app.data.addon.AddonManager
import com.popcornhub.app.data.stremio.StremioApi
import com.popcornhub.app.data.stremio.StremioMeta
import com.popcornhub.app.data.torbox.TorBoxApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LibraryManager {

    suspend fun isInWatchlist(context: Context, contentId: String): Boolean {
        return try {
            val db = AppDatabase.getDatabase(context)
            db.watchlistDao().getById(contentId) != null
        } catch (_: Exception) {
            false
        }
    }

    suspend fun addToWatchlist(context: Context, meta: StremioMeta) {
        withContext(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                val item = WatchlistEntity(
                    contentId = meta.id,
                    title = meta.name,
                    poster = meta.poster,
                    type = meta.type
                )
                db.watchlistDao().insert(item)
            } catch (_: Exception) { }
        }
    }

    suspend fun removeFromWatchlist(context: Context, contentId: String) {
        withContext(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                db.watchlistDao().delete(contentId)
            } catch (_: Exception) { }
        }
    }

    suspend fun getWatchlist(context: Context): List<WatchlistEntity> {
        return withContext(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                db.watchlistDao().getAll()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    suspend fun isDownloaded(context: Context, contentId: String): Boolean {
        return try {
            val db = AppDatabase.getDatabase(context)
            db.downloadDao().getById(contentId) != null
        } catch (_: Exception) {
            false
        }
    }

    suspend fun getDownloads(context: Context): List<DownloadEntity> {
        return withContext(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                db.downloadDao().getAll()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    suspend fun addDownload(context: Context, meta: StremioMeta) {
        withContext(Dispatchers.IO) {
            try {
                AddonManager.init(context)
                val streamAddons = AddonManager.getStreamAddons()
                var directUrl: String? = null
                var infoHash: String? = null

                // Try all addons to find a direct URL or infoHash
                for (addon in streamAddons) {
                    val baseUrl = addon.manifestUrl.replace("/manifest.json", "")
                    val response = StremioApi.getAddonStreams(baseUrl, meta.type, meta.id)
                    // Prefer direct URL
                    val urlStream = response.streams.firstOrNull { !it.url.isNullOrBlank() }
                    if (urlStream != null) {
                        directUrl = urlStream.url
                        break
                    }
                    // Fall back to infoHash
                    val hashStream = response.streams.firstOrNull { !it.infoHash.isNullOrBlank() }
                    if (hashStream != null) {
                        infoHash = hashStream.infoHash
                        break
                    }
                }

                val folder = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: context.filesDir
                val localDir = java.io.File(folder, "popcornhub_downloads")
                if (!localDir.exists()) localDir.mkdirs()

                val safeId = meta.id.replace(":", "_").replace("/", "_").replace("\\", "_")
                val localPath = java.io.File(localDir, "${safeId}.mp4").absolutePath

                val db = AppDatabase.getDatabase(context)
                val item = DownloadEntity(
                    contentId = meta.id,
                    title = meta.name,
                    poster = meta.poster,
                    type = meta.type,
                    localPath = localPath,
                    status = if (directUrl != null) "pending" else if (infoHash != null) "torbox_pending" else "failed"
                )
                db.downloadDao().insert(item)

                if (directUrl != null) {
                    val request = DownloadManager.Request(Uri.parse(directUrl))
                        .setTitle(meta.name)
                        .setDescription("Downloading...")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                        .setDestinationUri(Uri.parse("file://$localPath"))
                        .setAllowedOverMetered(true)
                        .setAllowedOverRoaming(true)

                    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    dm.enqueue(request)
                } else if (infoHash != null) {
                    // Use TorBox to download torrent
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Sending to TorBox...", Toast.LENGTH_SHORT).show()
                    }
                    val torboxUrl = TorBoxApi.waitForTorrentAndGetUrl(context, infoHash, meta.name)
                    if (torboxUrl != null) {
                        // Update status
                        db.downloadDao().insert(item.copy(status = "downloading"))
                        val request = DownloadManager.Request(Uri.parse(torboxUrl))
                            .setTitle(meta.name)
                            .setDescription("Downloading from TorBox...")
                            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                            .setDestinationUri(Uri.parse("file://$localPath"))
                            .setAllowedOverMetered(true)
                            .setAllowedOverRoaming(true)
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        dm.enqueue(request)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "TorBox download started", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        db.downloadDao().insert(item.copy(status = "failed"))
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "TorBox download failed", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "No downloadable stream found", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) { }
        }
    }

    suspend fun removeDownload(context: Context, contentId: String) {
        withContext(Dispatchers.IO) {
            try {
                val db = AppDatabase.getDatabase(context)
                val item = db.downloadDao().getById(contentId)
                item?.localPath?.let { path ->
                    java.io.File(path).delete()
                }
                db.downloadDao().delete(contentId)
            } catch (_: Exception) { }
        }
    }
}

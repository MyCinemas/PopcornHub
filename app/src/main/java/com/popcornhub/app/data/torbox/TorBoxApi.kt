package com.popcornhub.app.data.torbox

import android.content.Context
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.popcornhub.app.data.DataStoreManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class TorBoxAddTorrentResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: TorBoxTorrentData?,
    @SerializedName("error") val error: String?,
    @SerializedName("detail") val detail: String?
)

data class TorBoxTorrentData(
    @SerializedName("torrent_id") val torrentId: Int?,
    @SerializedName("hash") val hash: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("magnet") val magnet: String?
)

data class TorBoxMyListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<TorBoxTorrentItem>?
)

data class TorBoxTorrentItem(
    @SerializedName("id") val id: Int,
    @SerializedName("hash") val hash: String,
    @SerializedName("name") val name: String,
    @SerializedName("download_state") val downloadState: String,
    @SerializedName("files") val files: List<TorBoxTorrentFile>?,
    @SerializedName("download_finished") val downloadFinished: Boolean,
    @SerializedName("download_present") val downloadPresent: Boolean
)

data class TorBoxTorrentFile(
    @SerializedName("id") val id: Int,
    @SerializedName("short_name") val shortName: String?,
    @SerializedName("name") val name: String,
    @SerializedName("size") val size: Long
)

data class TorBoxRequestDownloadResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: String?,
    @SerializedName("error") val error: String?,
    @SerializedName("detail") val detail: String?
)

object TorBoxApi {
    private const val BASE_URL = "https://api.torbox.app/v1/api"
    private val gson = Gson()

    private suspend fun getApiKey(context: Context): String? {
        val key = DataStoreManager(context).torboxApiKey.first()
        return key.ifBlank { null }
    }

    private fun apiConnection(urlString: String, apiKey: String, method: String = "GET", body: String? = null): HttpURLConnection {
        val url = URL(urlString)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.setRequestProperty("Authorization", "Bearer $apiKey")
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        if (body != null && (method == "POST" || method == "PUT")) {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray()) }
        }
        return conn
    }

    suspend fun addTorrentByHash(context: Context, infoHash: String, name: String): TorBoxAddTorrentResponse? {
        val apiKey = getApiKey(context) ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val magnet = buildMagnetLink(infoHash, name)
                val body = "magnet=${URLEncoder.encode(magnet, "UTF-8")}"
                val conn = apiConnection("$BASE_URL/torrents/addtorrent", apiKey, "POST", body)
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                gson.fromJson(json, TorBoxAddTorrentResponse::class.java)
            } catch (e: Exception) {
                println("TorBoxApi: Error adding torrent: ${e.message}")
                null
            }
        }
    }

    suspend fun getTorrentList(context: Context): TorBoxMyListResponse? {
        val apiKey = getApiKey(context) ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val conn = apiConnection("$BASE_URL/torrents/mylist?bearer_token=$apiKey", apiKey, "GET")
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                gson.fromJson(json, TorBoxMyListResponse::class.java)
            } catch (e: Exception) {
                println("TorBoxApi: Error getting torrent list: ${e.message}")
                null
            }
        }
    }

    suspend fun requestDownloadUrl(context: Context, torrentId: Int, fileId: Int): String? {
        val apiKey = getApiKey(context) ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val body = "torrent_id=$torrentId&file_id=$fileId&token=$apiKey&user_agent=PopcornHub"
                val conn = apiConnection("$BASE_URL/torrents/requestdl", apiKey, "POST", body)
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val response = gson.fromJson(json, TorBoxRequestDownloadResponse::class.java)
                if (response?.success == true) response.data else null
            } catch (e: Exception) {
                println("TorBoxApi: Error requesting download: ${e.message}")
                null
            }
        }
    }

    suspend fun getDownloadUrl(context: Context, torrentId: Int, fileId: Int): String? {
        val apiKey = getApiKey(context) ?: return null
        return withContext(Dispatchers.IO) {
            try {
                val conn = apiConnection(
                    "$BASE_URL/torrents/geturl?token=$apiKey&torrent_id=$torrentId&file_id=$fileId",
                    apiKey, "GET"
                )
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val response = gson.fromJson(json, TorBoxRequestDownloadResponse::class.java)
                if (response?.success == true) response.data else null
            } catch (e: Exception) {
                println("TorBoxApi: Error getting download URL: ${e.message}")
                null
            }
        }
    }

    suspend fun waitForTorrentAndGetUrl(context: Context, infoHash: String, name: String): String? {
        val apiKey = getApiKey(context) ?: return null

        // First, try to find if torrent already exists
        val existing = findTorrentByHash(context, infoHash)
        val torrentId = if (existing != null) {
            existing.id
        } else {
            // Add new torrent
            val addResponse = addTorrentByHash(context, infoHash, name)
            addResponse?.data?.torrentId ?: return null
        }

        // Poll until cached/downloaded
        repeat(60) { // Max 60 attempts = ~5 minutes with 5s delay
            val list = getTorrentList(context)
            val torrent = list?.data?.find { it.id == torrentId }
            if (torrent != null) {
                if (torrent.downloadFinished || torrent.downloadPresent || torrent.downloadState == "cached") {
                    // Get the largest video file
                    val videoFile = torrent.files
                        ?.filter { it.name.endsWith(".mp4", true) || it.name.endsWith(".mkv", true) || it.name.endsWith(".avi", true) }
                        ?.maxByOrNull { it.size }
                        ?: torrent.files?.maxByOrNull { it.size }
                    if (videoFile != null) {
                        // Try to get direct URL
                        val url = getDownloadUrl(context, torrentId, videoFile.id)
                            ?: requestDownloadUrl(context, torrentId, videoFile.id)
                        if (url != null) return url
                    }
                }
                if (torrent.downloadState == "error" || torrent.downloadState == "failed") {
                    return null
                }
            }
            delay(5000)
        }
        return null
    }

    private suspend fun findTorrentByHash(context: Context, infoHash: String): TorBoxTorrentItem? {
        val list = getTorrentList(context)
        return list?.data?.find { it.hash.equals(infoHash, ignoreCase = true) }
    }

    private fun buildMagnetLink(infoHash: String, name: String): String {
        val encodedName = URLEncoder.encode(name, "UTF-8")
        return "magnet:?xt=urn:btih:${infoHash.lowercase()}&dn=$encodedName&tr=udp://tracker.opentrackr.org:1337/announce"
    }
}

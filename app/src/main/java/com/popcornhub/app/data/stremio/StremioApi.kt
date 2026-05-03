package com.popcornhub.app.data.stremio

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

data class StremioManifest(
    @SerializedName("id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("description")
    val description: String?,
    @SerializedName("version")
    val version: String,
    @SerializedName("catalogs")
    val catalogs: List<StremioCatalog>?,
    @SerializedName("resources")
    val resources: List<Any>?,
    @SerializedName("types")
    val types: List<String>?,
    @SerializedName("logo")
    val logo: String?
)

data class StremioResource(
    @SerializedName("name")
    val name: String?,
    @SerializedName("types")
    val types: List<String>?,
    @SerializedName("idPrefixes")
    val idPrefixes: List<String>?
)

data class StremioCatalog(
    @SerializedName("id")
    val id: String,
    @SerializedName("type")
    val type: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("genres")
    val genres: List<String>?,
    @SerializedName("extra")
    val extra: List<StremioExtra>?
)

data class StremioExtra(
    @SerializedName("name")
    val name: String,
    @SerializedName("options")
    val options: List<String>?,
    @SerializedName("isRequired")
    val isRequired: Boolean?
)

data class StremioCatalogResponse(
    @SerializedName("metas")
    val metas: List<StremioMeta>
)

data class StremioMetaResponse(
    @SerializedName("meta")
    val meta: StremioMeta?
)

data class StremioMeta(
    @SerializedName("id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("type")
    val type: String,
    @SerializedName("poster")
    val poster: String?,
    @SerializedName("background")
    val background: String?,
    @SerializedName("logo")
    val logo: String?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("releaseInfo")
    val releaseInfo: String?,
    @SerializedName("runtime")
    val runtime: String?,
    @SerializedName("genres")
    val genres: List<String>?,
    @SerializedName("country")
    val country: String?,
    @SerializedName("imdbRating")
    val imdbRating: String?,
    @SerializedName("videos")
    val videos: List<StremioVideo>?,
    @SerializedName("year")
    val year: String?,
    @SerializedName("rating")
    val rating: String?,
    @SerializedName("cast")
    val cast: List<String>?,
    @SerializedName("director")
    val director: Any?
)

data class StremioVideo(
    @SerializedName("id")
    val id: String,
    @SerializedName("title")
    val title: String?,
    @SerializedName("released")
    val released: String?,
    @SerializedName("season")
    val season: Int?,
    @SerializedName("episode")
    val episode: Int?
)

data class StremioStreamResponse(
    @SerializedName("streams")
    val streams: List<StremioStream>
)

data class StremioStream(
    @SerializedName("url")
    val url: String?,
    @SerializedName("name")
    val name: String?,
    @SerializedName("title")
    val title: String?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("quality")
    val quality: String?,
    @SerializedName("infoHash")
    val infoHash: String?,
    @SerializedName("fileIdx")
    val fileIdx: Int?
)

object StremioApi {
    private val gson = Gson()

    suspend fun getManifest(url: String): StremioManifest = withContext(Dispatchers.IO) {
        try {
            println("StremioApi: Fetching manifest from: $url")
            val json = URL(url).readText()
            println("StremioApi: JSON response length: ${json.length}")
            println("StremioApi: JSON preview: ${json.take(500)}")
            
            // Validate response is JSON, not HTML
            val trimmed = json.trim()
            when {
                trimmed.startsWith("<!DOCTYPE") || trimmed.startsWith("<html") -> {
                    throw Exception("Server returned HTML instead of JSON. The URL may be incorrect or the addon is down.")
                }
                !trimmed.startsWith("{") && !trimmed.startsWith("[") -> {
                    throw Exception("Invalid JSON format: Response does not start with { or [. First chars: ${trimmed.take(50)}")
                }
            }
            
            val manifest = gson.fromJson(json, StremioManifest::class.java)
            println("StremioApi: Manifest parsed successfully - Name: ${manifest.name}")
            manifest
        } catch (e: Exception) {
            println("StremioApi: Error fetching manifest: ${e.message}")
            e.printStackTrace()
            throw Exception("Failed to parse manifest: ${e.message}")
        }
    }

    suspend fun getAddonStreams(
        baseUrl: String,
        type: String,
        id: String,
        season: Int? = null,
        episode: Int? = null
    ): StremioStreamResponse = withContext(Dispatchers.IO) {
        val url = if (season != null && episode != null) {
            "$baseUrl/stream/$type/$id:$season:$episode.json"
        } else {
            "$baseUrl/stream/$type/$id.json"
        }
        println("StremioApi: Fetching streams from addon: $url")
        try {
            val json = URL(url).readText()
            println("StremioApi: Addon response length: ${json.length}, preview: ${json.take(200)}")
            val response = gson.fromJson(json, StremioStreamResponse::class.java)
            println("StremioApi: Parsed ${response.streams.size} streams from addon")
            response.streams.forEachIndexed { index, stream ->
                println("StremioApi: Addon stream $index - url=${stream.url != null}, infoHash=${stream.infoHash != null}, name=${stream.name}")
            }
            response
        } catch (e: Exception) {
            println("StremioApi: Error fetching addon streams: ${e.message}")
            e.printStackTrace()
            StremioStreamResponse(emptyList())
        }
    }

    suspend fun getAddonCatalog(
        baseUrl: String,
        type: String,
        catalogId: String,
        skip: Int = 0
    ): StremioCatalogResponse = withContext(Dispatchers.IO) {
        val url = "$baseUrl/catalog/$type/$catalogId/skip=$skip.json"
        try {
            kotlinx.coroutines.withTimeout(10000L) {
                val json = URL(url).readText()
                gson.fromJson(json, StremioCatalogResponse::class.java)
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            println("StremioApi: Timeout fetching catalog from $url")
            throw Exception("Timeout fetching catalog")
        }
    }

    suspend fun getMeta(
        baseUrl: String,
        type: String,
        id: String
    ): StremioMetaResponse = withContext(Dispatchers.IO) {
        val url = "$baseUrl/meta/$type/$id.json"
        println("StremioApi: Fetching meta from: $url")
        try {
            kotlinx.coroutines.withTimeout(10000L) {
                val json = URL(url).readText()
                println("StremioApi: Meta response length: ${json.length}, preview: ${json.take(200)}")
                val response = gson.fromJson(json, StremioMetaResponse::class.java)
                println("StremioApi: Meta parsed - name: ${response.meta?.name}, type: ${response.meta?.type}")
                response
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            println("StremioApi: Timeout fetching meta from $url")
            throw Exception("Timeout fetching meta")
        } catch (e: Exception) {
            println("StremioApi: Error fetching meta: ${e.message}")
            throw e
        }
    }

    fun getPosterUrl(poster: String?): String? {
        return poster
    }

    fun getBackgroundUrl(background: String?): String? {
        return background
    }
}

package com.popcornhub.app.data.aws

import aws.sdk.kotlin.services.dynamodb.model.AttributeValue
import aws.sdk.kotlin.services.dynamodb.model.GetItemRequest
import aws.sdk.kotlin.services.dynamodb.model.PutItemRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.popcornhub.app.data.stremio.StremioMeta
import com.popcornhub.app.data.stremio.StremioVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DynamoDbCacheService {

    private const val TTL_HOURS = 48L
    private val gson = Gson()

    suspend fun getMeta(id: String): StremioMeta? = withContext(Dispatchers.IO) {
        if (!AwsConfig.isConfigured) return@withContext null
        val client = AwsConfig.createDynamoDbClient() ?: return@withContext null
        try {
            val response = client.getItem(GetItemRequest {
                tableName = AwsConfig.tableName
                key = mapOf("id" to AttributeValue.S(id))
            })
            val item = response.item ?: return@withContext null

            // Check TTL
            val ttl = item["ttl"]?.asN()?.toLongOrNull()
            if (ttl != null && System.currentTimeMillis() / 1000 > ttl) {
                return@withContext null // Expired
            }

            return@withContext itemToMeta(item)
        } catch (e: Exception) {
            println("DynamoDbCache: getMeta error: ${e.message}")
            null
        } finally {
            client.close()
        }
    }

    suspend fun putMeta(meta: StremioMeta) = withContext(Dispatchers.IO) {
        if (!AwsConfig.isConfigured || meta.id.isNullOrBlank()) return@withContext
        val client = AwsConfig.createDynamoDbClient() ?: return@withContext
        try {
            val ttl = (System.currentTimeMillis() / 1000) + (TTL_HOURS * 3600)
            val item = mutableMapOf(
                "id" to AttributeValue.S(meta.id),
                "name" to AttributeValue.S(meta.name ?: ""),
                "type" to AttributeValue.S(meta.type ?: "movie"),
                "poster" to AttributeValue.S(meta.poster ?: ""),
                "background" to AttributeValue.S(meta.background ?: ""),
                "description" to AttributeValue.S(meta.description ?: ""),
                "runtime" to AttributeValue.S(meta.runtime ?: ""),
                "year" to AttributeValue.S(meta.year ?: ""),
                "imdbRating" to AttributeValue.S(meta.imdbRating ?: ""),
                "rating" to AttributeValue.S(meta.rating ?: ""),
                "genres" to AttributeValue.S(meta.genres?.joinToString(",") ?: ""),
                "cast" to AttributeValue.S(meta.cast?.joinToString(",") ?: ""),
                "director" to AttributeValue.S(
                    when (meta.director) {
                        is String -> meta.director as String
                        is List<*> -> (meta.director as? List<String>)?.joinToString(",") ?: ""
                        else -> ""
                    }
                ),
                "videos" to AttributeValue.S(
                    if (meta.videos.isNullOrEmpty()) ""
                    else gson.toJson(meta.videos)
                ),
                "timestamp" to AttributeValue.N(System.currentTimeMillis().toString()),
                "ttl" to AttributeValue.N(ttl.toString())
            )
            client.putItem(PutItemRequest {
                tableName = AwsConfig.tableName
                this.item = item
            })
            println("DynamoDbCache: Saved meta ${meta.id}")
        } catch (e: Exception) {
            println("DynamoDbCache: putMeta error: ${e.message}")
        } finally {
            client.close()
        }
    }

    private fun itemToMeta(item: Map<String, AttributeValue>): StremioMeta {
        val genresStr = item["genres"]?.asS() ?: ""
        val castStr = item["cast"]?.asS() ?: ""
        val videosStr = item["videos"]?.asS() ?: ""
        val videos = if (videosStr.isNotBlank()) {
            try {
                val listType = object : TypeToken<List<StremioVideo>>() {}.type
                gson.fromJson<List<StremioVideo>>(videosStr, listType)
            } catch (_: Exception) {
                null
            }
        } else null

        return StremioMeta(
            id = item["id"]?.asS() ?: "",
            name = item["name"]?.asS() ?: "",
            type = item["type"]?.asS() ?: "movie",
            poster = item["poster"]?.asS(),
            background = item["background"]?.asS(),
            logo = null,
            description = item["description"]?.asS(),
            releaseInfo = null,
            runtime = item["runtime"]?.asS(),
            genres = if (genresStr.isNotBlank()) genresStr.split(",") else null,
            country = null,
            imdbRating = item["imdbRating"]?.asS(),
            videos = videos,
            year = item["year"]?.asS(),
            rating = item["rating"]?.asS(),
            cast = if (castStr.isNotBlank()) castStr.split(",") else null,
            director = item["director"]?.asS()?.takeIf { it.isNotBlank() }
        )
    }
}

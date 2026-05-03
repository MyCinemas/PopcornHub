package com.popcornhub.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_meta")
data class CachedMeta(
    @PrimaryKey
    val id: String,
    val name: String,
    val type: String,
    val poster: String?,
    val background: String?,
    val description: String?,
    val releaseInfo: String?,
    val runtime: String?,
    val genres: String?, // comma-separated
    val imdbRating: String?,
    val year: String?,
    val cast: String?, // comma-separated
    val director: String?,
    val cachedAt: Long = System.currentTimeMillis()
)

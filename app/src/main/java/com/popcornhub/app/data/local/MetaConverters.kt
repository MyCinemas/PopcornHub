package com.popcornhub.app.data.local

import com.popcornhub.app.data.stremio.StremioMeta

fun StremioMeta.toCachedMeta(): CachedMeta {
    return CachedMeta(
        id = id,
        name = name,
        type = type,
        poster = poster,
        background = background,
        description = description,
        releaseInfo = releaseInfo,
        runtime = runtime,
        genres = genres?.joinToString(","),
        imdbRating = imdbRating,
        year = year,
        cast = cast?.joinToString(","),
        director = director?.toString(),
        cachedAt = System.currentTimeMillis()
    )
}

fun CachedMeta.toStremioMeta(): StremioMeta {
    return StremioMeta(
        id = id,
        name = name,
        type = type,
        poster = poster,
        background = background,
        logo = null,
        description = description,
        releaseInfo = releaseInfo,
        runtime = runtime,
        genres = genres?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() },
        country = null,
        imdbRating = imdbRating,
        videos = null,
        year = year,
        rating = null,
        cast = cast?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() },
        director = director
    )
}

fun List<CachedMeta>.toStremioMetaList(): List<StremioMeta> {
    return map { it.toStremioMeta() }
}

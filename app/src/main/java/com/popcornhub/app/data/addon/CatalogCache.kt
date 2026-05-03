package com.popcornhub.app.data.addon

import com.popcornhub.app.data.stremio.StremioMeta

object CatalogCache {
    private var cachedCatalogs: Map<String, List<StremioMeta>> = emptyMap()
    private var isLoaded = false
    private var lastLoadTime = 0L
    private const val CACHE_TTL_MS = 30 * 60 * 1000L // 30 minutes

    fun getCatalogs(): Map<String, List<StremioMeta>>? {
        if (!isLoaded) return null
        if (System.currentTimeMillis() - lastLoadTime > CACHE_TTL_MS) {
            isLoaded = false
            return null
        }
        return cachedCatalogs
    }

    fun setCatalogs(catalogs: Map<String, List<StremioMeta>>) {
        cachedCatalogs = catalogs
        isLoaded = true
        lastLoadTime = System.currentTimeMillis()
    }

    fun clear() {
        cachedCatalogs = emptyMap()
        isLoaded = false
        lastLoadTime = 0L
    }

    fun isValid(): Boolean {
        return isLoaded && (System.currentTimeMillis() - lastLoadTime <= CACHE_TTL_MS)
    }
}

package com.popcornhub.app

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import coil.disk.DiskCache
import com.popcornhub.app.locale.LocaleManager
import com.popcornhub.app.utils.NotificationHelper

class PopcornHubApp : Application(), ImageLoaderFactory {

    private lateinit var imageLoader: ImageLoader

    override fun attachBaseContext(base: Context) {
        val lang = LocaleManager.getSavedLanguage(base)
        val localized = LocaleManager.updateBaseContextLocale(base, lang)
        super.attachBaseContext(localized)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
        imageLoader = ImageLoader.Builder(this)
            .memoryCache(
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            )
            .diskCache(
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100 * 1024 * 1024)
                    .build()
            )
            .crossfade(true)
            .allowHardware(true)
            .build()
    }

    override fun newImageLoader(): ImageLoader = imageLoader
}

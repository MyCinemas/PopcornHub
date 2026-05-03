package com.popcornhub.app.data.addon

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.popcornhub.app.data.stremio.StremioManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Addon(
    val manifestUrl: String,
    val manifest: StremioManifest,
    val isEnabled: Boolean = true,
    val addedAt: Long = System.currentTimeMillis()
)

object AddonManager {
    private const val PREFS_NAME = "addons_prefs"
    private const val KEY_ADDONS = "installed_addons"
    private val gson = Gson()
    
    private lateinit var prefs: SharedPreferences
    private var cachedAddons: MutableList<Addon> = mutableListOf()
    
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadAddons()
    }
    
    private fun loadAddons() {
        val addonsJson = prefs.getString(KEY_ADDONS, null)
        if (addonsJson != null) {
            try {
                val type = object : TypeToken<MutableList<Addon>>() {}.type
                cachedAddons = gson.fromJson(addonsJson, type) ?: mutableListOf()
            } catch (e: Exception) {
                println("AddonManager: Failed to load addons (likely data model change), clearing cache: ${e.message}")
                // Clear invalid data due to model change
                cachedAddons = mutableListOf()
                saveAddons()
            }
        }
    }
    
    private fun saveAddons() {
        val addonsJson = gson.toJson(cachedAddons)
        prefs.edit().putString(KEY_ADDONS, addonsJson).apply()
    }
    
    suspend fun addAddon(manifestUrl: String, manifest: StremioManifest): Boolean = withContext(Dispatchers.IO) {
        // Check if already exists
        if (cachedAddons.any { it.manifestUrl == manifestUrl }) {
            println("AddonManager: Addon already exists: $manifestUrl")
            return@withContext false
        }
        
        val addon = Addon(
            manifestUrl = manifestUrl,
            manifest = manifest,
            isEnabled = true
        )
        println("AddonManager: Adding addon - Name: ${manifest.name}, URL: $manifestUrl")
        println("AddonManager: Manifest resources: ${manifest.resources}")
        cachedAddons.add(addon)
        try {
            saveAddons()
            println("AddonManager: Successfully saved addon. Total addons: ${cachedAddons.size}")
            return@withContext true
        } catch (e: Exception) {
            println("AddonManager: Failed to save addon: ${e.message}")
            e.printStackTrace()
            cachedAddons.remove(addon)
            return@withContext false
        }
    }
    
    suspend fun removeAddon(manifestUrl: String): Boolean = withContext(Dispatchers.IO) {
        val removed = cachedAddons.removeIf { it.manifestUrl == manifestUrl }
        if (removed) {
            saveAddons()
        }
        return@withContext removed
    }
    
    suspend fun toggleAddon(manifestUrl: String, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        val addon = cachedAddons.find { it.manifestUrl == manifestUrl }
        if (addon != null) {
            val index = cachedAddons.indexOf(addon)
            cachedAddons[index] = addon.copy(isEnabled = enabled)
            saveAddons()
            return@withContext true
        }
        return@withContext false
    }
    
    fun getAddons(): List<Addon> {
        return cachedAddons.toList()
    }
    
    fun getEnabledAddons(): List<Addon> {
        return cachedAddons.filter { it.isEnabled }
    }
    
    fun getAddon(manifestUrl: String): Addon? {
        return cachedAddons.find { it.manifestUrl == manifestUrl }
    }
    
    fun hasCatalogAddons(): Boolean {
        return cachedAddons.any { it.isEnabled && it.manifest.catalogs?.isNotEmpty() == true }
    }

    fun getCatalogAddons(): List<Addon> {
        return cachedAddons.filter { it.isEnabled && it.manifest.catalogs?.isNotEmpty() == true }
    }

    fun hasStreamAddons(): Boolean {
        return cachedAddons.any { it.isEnabled && hasStreamResource(it.manifest.resources) }
    }

    fun getStreamAddons(): List<Addon> {
        val enabledAddons = cachedAddons.filter { it.isEnabled }
        println("AddonManager: Total enabled addons: ${enabledAddons.size}")
        enabledAddons.forEach { addon ->
            println("AddonManager: Addon ${addon.manifest.name} has resources: ${addon.manifest.resources}")
            println("AddonManager: Has stream resource? ${hasStreamResource(addon.manifest.resources)}")
        }
        return enabledAddons.filter { hasStreamResource(it.manifest.resources) }
    }

    private fun hasStreamResource(resources: List<Any>?): Boolean {
        if (resources == null) {
            println("AddonManager: Resources is null")
            return false
        }
        val hasStream = resources.any { resource ->
            when (resource) {
                is String -> {
                    println("AddonManager: Checking string resource: $resource")
                    resource == "stream"
                }
                is com.google.gson.JsonObject -> {
                    val name = resource.get("name")?.asString
                    println("AddonManager: Checking JsonObject resource with name: $name")
                    name == "stream"
                }
                is Map<*, *> -> {
                    val name = resource["name"] as? String
                    println("AddonManager: Checking Map resource with name: $name")
                    name == "stream"
                }
                else -> {
                    println("AddonManager: Unknown resource type: ${resource.javaClass}")
                    false
                }
            }
        }
        println("AddonManager: hasStreamResource result: $hasStream")
        return hasStream
    }
}

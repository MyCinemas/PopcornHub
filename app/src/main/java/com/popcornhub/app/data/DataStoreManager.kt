package com.popcornhub.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "popcornhub_prefs")

class DataStoreManager(private val context: Context) {

    companion object {
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_PLAYBACK_QUALITY = stringPreferencesKey("playback_quality")
        val KEY_AUDIO_LANGUAGE = stringPreferencesKey("audio_language")
        val KEY_AUDIO_CODEC = stringPreferencesKey("audio_codec")
        val KEY_SUBTITLE_LANGUAGE = stringPreferencesKey("subtitle_language")
        val KEY_HARDWARE_ACCELERATION = booleanPreferencesKey("hardware_acceleration")
        val KEY_AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
        val KEY_AUDIO_BOOST = booleanPreferencesKey("audio_boost")
        val KEY_DEBRID_PROVIDER = stringPreferencesKey("debrid_provider")
        val KEY_BUFFER_SIZE = stringPreferencesKey("buffer_size")
        val KEY_SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val KEY_TORBOX_API_KEY = stringPreferencesKey("torbox_api_key")
        val KEY_USER_EMAIL = stringPreferencesKey("user_email")
        val KEY_ENABLED_ADDONS = stringPreferencesKey("enabled_addons")
    }

    val language: Flow<String> = context.dataStore.data.map { it[KEY_LANGUAGE] ?: "en" }

    val playbackQuality: Flow<String> = context.dataStore.data.map { it[KEY_PLAYBACK_QUALITY] ?: "auto" }

    val audioLanguage: Flow<String> = context.dataStore.data.map { it[KEY_AUDIO_LANGUAGE] ?: "en" }

    val audioCodec: Flow<String> = context.dataStore.data.map { it[KEY_AUDIO_CODEC] ?: "auto" }

    val subtitleLanguage: Flow<String> = context.dataStore.data.map { it[KEY_SUBTITLE_LANGUAGE] ?: "en" }

    val hardwareAcceleration: Flow<Boolean> = context.dataStore.data.map { it[KEY_HARDWARE_ACCELERATION] ?: true }

    val autoplayNext: Flow<Boolean> = context.dataStore.data.map { it[KEY_AUTOPLAY_NEXT] ?: true }

    val audioBoost: Flow<Boolean> = context.dataStore.data.map { it[KEY_AUDIO_BOOST] ?: false }

    val debridProvider: Flow<String> = context.dataStore.data.map { it[KEY_DEBRID_PROVIDER] ?: "none" }

    val bufferSize: Flow<String> = context.dataStore.data.map { it[KEY_BUFFER_SIZE] ?: "medium" }

    val subtitlesEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_SUBTITLES_ENABLED] ?: true }

    val torboxApiKey: Flow<String> = context.dataStore.data.map { it[KEY_TORBOX_API_KEY] ?: "" }

    suspend fun saveLanguage(language: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language }
    }

    suspend fun savePlaybackQuality(quality: String) {
        context.dataStore.edit { it[KEY_PLAYBACK_QUALITY] = quality }
    }

    suspend fun saveAudioLanguage(language: String) {
        context.dataStore.edit { it[KEY_AUDIO_LANGUAGE] = language }
    }

    suspend fun saveAudioCodec(codec: String) {
        context.dataStore.edit { it[KEY_AUDIO_CODEC] = codec }
    }

    suspend fun saveSubtitleLanguage(language: String) {
        context.dataStore.edit { it[KEY_SUBTITLE_LANGUAGE] = language }
    }

    suspend fun saveHardwareAcceleration(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HARDWARE_ACCELERATION] = enabled }
    }

    suspend fun saveAutoplayNext(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTOPLAY_NEXT] = enabled }
    }

    suspend fun saveAudioBoost(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUDIO_BOOST] = enabled }
    }

    suspend fun saveDebridProvider(provider: String) {
        context.dataStore.edit { it[KEY_DEBRID_PROVIDER] = provider }
    }

    suspend fun saveBufferSize(size: String) {
        context.dataStore.edit { it[KEY_BUFFER_SIZE] = size }
    }

    suspend fun saveSubtitlesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SUBTITLES_ENABLED] = enabled }
    }

    suspend fun saveTorboxApiKey(key: String) {
        context.dataStore.edit { it[KEY_TORBOX_API_KEY] = key }
    }

    suspend fun saveUserEmail(email: String) {
        context.dataStore.edit { it[KEY_USER_EMAIL] = email }
    }
}

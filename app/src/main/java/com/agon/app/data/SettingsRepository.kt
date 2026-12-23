package com.agon.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "khayal_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val API_KEY = stringPreferencesKey("openai_api_key")
        val ENDPOINT_URL = stringPreferencesKey("openai_endpoint_url")
        val DEFAULT_MODEL = stringPreferencesKey("default_model")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val OUTPUT_FORMAT = stringPreferencesKey("output_format")
        val DEFAULT_SIZE = stringPreferencesKey("default_size")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_BACKGROUND = stringPreferencesKey("default_background")
        val IMAGE_COUNT = intPreferencesKey("image_count")
        val AUTO_APPEND_STYLE = booleanPreferencesKey("auto_append_style")
        val DEMO_FALLBACK = booleanPreferencesKey("demo_fallback")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.studioDataStore.data.map { prefs ->
        AppSettings(
            apiKey = prefs[Keys.API_KEY] ?: "",
            endpointUrl = prefs[Keys.ENDPOINT_URL] ?: DEFAULT_IMAGES_ENDPOINT,
            defaultModel = prefs[Keys.DEFAULT_MODEL] ?: DEFAULT_MODEL_ID,
            customModelId = prefs[Keys.CUSTOM_MODEL] ?: "",
            outputFormat = OutputFormat.entries.firstOrNull { it.apiValue == prefs[Keys.OUTPUT_FORMAT] }
                ?: OutputFormat.PNG,
            defaultSize = ImageSize.entries.firstOrNull { it.apiValue == prefs[Keys.DEFAULT_SIZE] }
                ?: ImageSize.SQUARE,
            defaultQuality = ImageQuality.entries.firstOrNull { it.apiValue == prefs[Keys.DEFAULT_QUALITY] }
                ?: ImageQuality.MEDIUM,
            defaultBackground = ImageBackground.entries.firstOrNull { it.apiValue == prefs[Keys.DEFAULT_BACKGROUND] }
                ?: ImageBackground.AUTO,
            imageCount = (prefs[Keys.IMAGE_COUNT] ?: 1).coerceIn(1, 2),
            autoAppendStyle = prefs[Keys.AUTO_APPEND_STYLE] ?: true,
            demoFallbackEnabled = prefs[Keys.DEMO_FALLBACK] ?: true,
            themeMode = ThemeMode.entries.firstOrNull { it.id == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.SYSTEM,
        )
    }

    suspend fun saveApiKey(apiKey: String) {
        context.studioDataStore.edit { it[Keys.API_KEY] = apiKey.trim() }
    }

    suspend fun saveEndpointUrl(url: String) {
        val clean = url.trim().ifEmpty { DEFAULT_IMAGES_ENDPOINT }
        context.studioDataStore.edit { it[Keys.ENDPOINT_URL] = clean }
    }

    suspend fun saveDefaultModel(modelId: String) {
        context.studioDataStore.edit { it[Keys.DEFAULT_MODEL] = modelId }
    }

    suspend fun saveCustomModel(customModel: String) {
        context.studioDataStore.edit { it[Keys.CUSTOM_MODEL] = customModel.trim() }
    }

    suspend fun saveOutputFormat(format: OutputFormat) {
        context.studioDataStore.edit { it[Keys.OUTPUT_FORMAT] = format.apiValue }
    }

    suspend fun saveDefaultSize(size: ImageSize) {
        context.studioDataStore.edit { it[Keys.DEFAULT_SIZE] = size.apiValue }
    }

    suspend fun saveDefaultQuality(quality: ImageQuality) {
        context.studioDataStore.edit { it[Keys.DEFAULT_QUALITY] = quality.apiValue }
    }

    suspend fun saveDefaultBackground(background: ImageBackground) {
        context.studioDataStore.edit { it[Keys.DEFAULT_BACKGROUND] = background.apiValue }
    }

    suspend fun saveImageCount(count: Int) {
        context.studioDataStore.edit { it[Keys.IMAGE_COUNT] = count.coerceIn(1, 2) }
    }

    suspend fun saveAutoAppendStyle(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_APPEND_STYLE] = enabled }
    }

    suspend fun saveDemoFallback(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DEMO_FALLBACK] = enabled }
    }

    suspend fun saveThemeMode(themeMode: ThemeMode) {
        context.studioDataStore.edit { it[Keys.THEME_MODE] = themeMode.id }
    }
}

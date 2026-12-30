package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.ai.SupportedGeminiImageModels
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sticker_studio_prefs")

class UserPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val DEFAULT_PUBLISHER = stringPreferencesKey("default_publisher")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.LANGUAGE]
        AppLanguage.entries.firstOrNull { it.code == raw } ?: AppLanguage.ENGLISH
    }

    val defaultPublisher: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_PUBLISHER] ?: "WastickMaker"
    }

    val geminiApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        val stored = prefs[Keys.GEMINI_API_KEY].orEmpty().trim()
        if (stored.isNotEmpty()) {
            stored
        } else {
            val buildKey = BuildConfig.GEMINI_API_KEY.trim()
            if (buildKey.equals("MY_GEMINI_API_KEY", ignoreCase = true)) "" else buildKey
        }
    }

    val hasUserStoredKey: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.GEMINI_API_KEY].orEmpty().isNotBlank()
    }

    val geminiModelId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.GEMINI_MODEL_ID]?.takeIf { it.isNotBlank() }
            ?: SupportedGeminiImageModels.first().id
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setDefaultPublisher(publisher: String) {
        val cleaned = publisher.trim().ifEmpty { "WastickMaker" }
        context.dataStore.edit { it[Keys.DEFAULT_PUBLISHER] = cleaned }
    }

    suspend fun setGeminiApiKey(key: String) {
        context.dataStore.edit { it[Keys.GEMINI_API_KEY] = key.trim() }
    }

    suspend fun clearGeminiApiKey() {
        context.dataStore.edit { it.remove(Keys.GEMINI_API_KEY) }
    }

    suspend fun setGeminiModelId(modelId: String) {
        val cleaned = modelId.trim().ifEmpty { SupportedGeminiImageModels.first().id }
        context.dataStore.edit { it[Keys.GEMINI_MODEL_ID] = cleaned }
    }
}

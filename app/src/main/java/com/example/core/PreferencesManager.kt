package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "jonosathi_prefs")

enum class AppLanguage {
    BENGALI,
    ENGLISH
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

class PreferencesManager(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyTheme = stringPreferencesKey("theme_mode")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyLanguage] ?: AppLanguage.BENGALI.name
        enumValues<AppLanguage>().firstOrNull { it.name == raw } ?: AppLanguage.BENGALI
    }

    val themeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyTheme] ?: ThemeMode.SYSTEM.name
        enumValues<ThemeMode>().firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[keyLanguage] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[keyTheme] = mode.name }
    }
}

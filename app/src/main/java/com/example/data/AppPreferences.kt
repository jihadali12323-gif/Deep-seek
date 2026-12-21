package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "deepseek_prefs")

enum class ThemeMode(val label: String) {
  DARK("Dark"),
  LIGHT("Light"),
  SYSTEM("System"),
}

/**
 * Lightweight client-only DataStore preferences for theme mode and last selected game package.
 */
class AppPreferences(private val context: Context) {

  private object Keys {
    val SELECTED_GAME_PACKAGE = stringPreferencesKey("selected_game_package")
    val THEME_MODE = stringPreferencesKey("theme_mode")
  }

  val selectedGamePackage: Flow<String?> = context.appDataStore.data.map { prefs ->
    prefs[Keys.SELECTED_GAME_PACKAGE]
  }

  val themeMode: Flow<ThemeMode> = context.appDataStore.data.map { prefs ->
    when (prefs[Keys.THEME_MODE]) {
      ThemeMode.LIGHT.name -> ThemeMode.LIGHT
      ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
      else -> ThemeMode.DARK
    }
  }

  suspend fun setSelectedGamePackage(packageName: String?) {
    context.appDataStore.edit { prefs ->
      if (packageName.isNullOrBlank()) {
        prefs.remove(Keys.SELECTED_GAME_PACKAGE)
      } else {
        prefs[Keys.SELECTED_GAME_PACKAGE] = packageName
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.appDataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.name
    }
  }
}

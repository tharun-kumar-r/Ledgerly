package com.example.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val storageKey: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromKey(key: String?): AppThemeMode =
      entries.firstOrNull { it.storageKey == key } ?: SYSTEM
  }
}

class ThemePreferenceStore(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val _themeMode = MutableStateFlow(
    AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.storageKey)),
  )
  val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

  fun setThemeMode(mode: AppThemeMode) {
    prefs.edit().putString(KEY_THEME_MODE, mode.storageKey).apply()
    _themeMode.value = mode
  }

  fun toggleDarkMode(currentlyDark: Boolean) {
    setThemeMode(if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
  }

  private companion object {
    const val PREFS_NAME = "ledgerly_ui_prefs"
    const val KEY_THEME_MODE = "theme_mode"
  }
}

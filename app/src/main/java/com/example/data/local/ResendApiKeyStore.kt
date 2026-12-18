package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ResendApiKeyStore(context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val _apiKey = MutableStateFlow(readStoredKey())
  val apiKey: StateFlow<String> = _apiKey.asStateFlow()

  private fun readStoredKey(): String {
    return prefs.getString(KEY_RESEND_API, "")?.trim().orEmpty()
  }

  fun getApiKey(): String = _apiKey.value

  fun hasApiKey(): Boolean = isUsableKey(_apiKey.value)

  fun setApiKey(newKey: String) {
    val clean = newKey.trim()
    prefs.edit().putString(KEY_RESEND_API, clean).apply()
    _apiKey.value = clean
  }

  fun clearApiKey() {
    prefs.edit().remove(KEY_RESEND_API).apply()
    _apiKey.value = ""
  }

  companion object {
    private const val PREFS_NAME = "ledgerly_resend_prefs"
    private const val KEY_RESEND_API = "resend_api_key"
    private const val PLACEHOLDER_KEY = "YOUR_RESEND_API_KEY"

    fun isUsableKey(candidate: String): Boolean {
      val trimmed = candidate.trim()
      return trimmed.isNotEmpty() && trimmed != PLACEHOLDER_KEY
    }

    fun maskedPreview(key: String): String {
      val trimmed = key.trim()
      return when {
        trimmed.isEmpty() -> ""
        trimmed.length <= 8 -> "••••••••"
        else -> "${trimmed.take(5)}••••${trimmed.takeLast(4)}"
      }
    }
  }
}

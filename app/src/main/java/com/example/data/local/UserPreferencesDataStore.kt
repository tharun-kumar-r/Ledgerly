package com.example.data.local

import java.security.MessageDigest
import java.util.Locale

enum class AppCurrency(
  val code: String,
  val symbol: String,
  val displayName: String,
  val formatLocale: Locale,
  val allowDecimals: Boolean = true,
) {
  INR("INR", "₹", "Indian Rupee", Locale("en", "IN"), allowDecimals = true),
  USD("USD", "$", "US Dollar", Locale.US, allowDecimals = true),
  EUR("EUR", "€", "Euro", Locale.GERMANY, allowDecimals = true),
  GBP("GBP", "£", "British Pound", Locale.UK, allowDecimals = true),
  AED("AED", "AED ", "UAE Dirham", Locale.US, allowDecimals = true),
  SGD("SGD", "S$", "Singapore Dollar", Locale.US, allowDecimals = true),
  AUD("AUD", "A$", "Australian Dollar", Locale.US, allowDecimals = true),
  CAD("CAD", "C$", "Canadian Dollar", Locale.CANADA, allowDecimals = true),
  JPY("JPY", "¥", "Japanese Yen", Locale.JAPAN, allowDecimals = false);

  fun shortLabel(): String = "$code (${symbol.trim()})"

  companion object {
    fun fromCode(raw: String?): AppCurrency {
      val clean = raw?.trim().orEmpty()
      return entries.firstOrNull { it.code.equals(clean, ignoreCase = true) } ?: INR
    }
  }
}

object PinHasher {
  fun hash(pin: String): String {
    val salted = "ledgerly-salt:$pin".toByteArray(Charsets.UTF_8)
    val digest = MessageDigest.getInstance("SHA-256").digest(salted)
    return digest.joinToString("") { "%02x".format(it) }
  }
}

data class UserProfileState(
  val id: String = "",
  val userId: String = "",
  val fullName: String = "Ledgerly User",
  val email: String = "",
  val pinHash: String = PinHasher.hash("1234"),
  val pinLength: Int = 4,
  val hideBalanceByDefault: Boolean = false,
  val currencyCode: String = AppCurrency.INR.code,
  val seededInitialData: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

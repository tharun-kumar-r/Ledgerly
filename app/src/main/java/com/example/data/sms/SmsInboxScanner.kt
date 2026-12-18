package com.example.data.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.local.SmsMessageEntity
import com.example.data.local.SmsStatus
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SmsInboxScanner(private val context: Context) {

  fun hasReadSmsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
      PackageManager.PERMISSION_GRANTED

  fun scanDeviceInbox(): List<SmsMessageEntity> {
    if (!hasReadSmsPermission()) return emptyList()

    val results = mutableListOf<SmsMessageEntity>()
    val projection = arrayOf(
      Telephony.Sms._ID,
      Telephony.Sms.ADDRESS,
      Telephony.Sms.BODY,
      Telephony.Sms.DATE,
    )

    try {
      context.contentResolver.query(
        Telephony.Sms.Inbox.CONTENT_URI,
        projection,
        null,
        null,
        "${Telephony.Sms.DATE} DESC LIMIT 100",
      )?.use { cursor ->
        val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
        val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

        while (cursor.moveToNext()) {
          val sender = cursor.getString(addressIdx).orEmpty()
          val body = cursor.getString(bodyIdx).orEmpty()
          val timestamp = cursor.getLong(dateIdx)
          parseTransactionSms(sender, body, timestamp)?.let { results.add(it) }
        }
      }
    } catch (_: SecurityException) {
      return emptyList()
    } catch (_: Exception) {
      return emptyList()
    }

    return results
  }

  fun parseTransactionSms(sender: String, body: String, timestampMillis: Long): SmsMessageEntity? {
    val lower = body.lowercase(Locale.ROOT)
    val isCredit = listOf("credited", "received", "deposited", "credit ").any { it in lower }
    val isDebit = listOf("debited", "spent", "paid", "withdrawn", "purchase", "debit ").any { it in lower }
    if (!isCredit && !isDebit) return null

    // Ignore OTP or promotional messages
    if ("otp" in lower && "debited" !in lower && "credited" !in lower) return null

    val amountRegex = Regex(
      """(?:rs\.?|inr|₹|usd|\$|eur|€|gbp|£|aed|sgd|s\$|aud|a\$|cad|c\$|jpy|¥)\s*([\d,]+(?:\.\d{1,2})?)""",
      RegexOption.IGNORE_CASE,
    )
    val match = amountRegex.find(body) ?: return null
    val amountValue = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
    if (amountValue <= 0.0) return null

    val type = if (isCredit && !isDebit) "credit" else "debit"
    val bank = detectBank(sender, body)
    val merchant = extractMerchant(body, type, bank)

    val dateObj = Date(timestampMillis)
    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(dateObj)
    val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(dateObj)
    val signature = computeSignature("$sender|$body|$timestampMillis")

    return SmsMessageEntity(
      id = "sms-${signature.take(12)}",
      bank = bank,
      name = merchant,
      type = type,
      amount = amountValue,
      date = dateStr,
      time = timeStr,
      rawBody = body.trim(),
      status = SmsStatus.PENDING.value,
      signatureHash = signature,
    )
  }

  private fun detectBank(sender: String, body: String): String {
    val combined = "$sender $body".uppercase(Locale.ROOT)
    return when {
      "HDFC" in combined -> "HDFC Bank"
      "ICICI" in combined -> "ICICI Bank"
      "SBI" in combined -> "SBI"
      "AXIS" in combined -> "Axis Bank"
      "KOTAK" in combined -> "Kotak Bank"
      "YES" in combined -> "Yes Bank"
      "IDFC" in combined -> "IDFC First"
      sender.isNotBlank() -> sender.take(16)
      else -> "Bank Alert"
    }
  }

  private fun extractMerchant(body: String, type: String, bank: String): String {
    val atRegex = Regex("""(?:at|to|from|info:|for)\s+([A-Za-z0-9 &._-]{3,28})""", RegexOption.IGNORE_CASE)
    val candidate = atRegex.find(body)?.groupValues?.getOrNull(1)?.trim()
      ?.trimEnd('.', ',', ';', ':')
      ?.takeIf { it.isNotBlank() && !it.startsWith("A/c", ignoreCase = true) }
    return candidate ?: if (type == "credit") "$bank Credit" else "$bank Expense"
  }

  companion object {
    fun computeSignature(raw: String): String {
      val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
      return bytes.joinToString("") { "%02x".format(it) }
    }
  }
}

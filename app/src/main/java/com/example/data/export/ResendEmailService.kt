package com.example.data.export

import android.util.Base64
import com.example.BuildConfig
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.util.Formatters
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class ResendEmailService {

  private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .writeTimeout(25, TimeUnit.SECONDS)
    .readTimeout(25, TimeUnit.SECONDS)
    .build()

  suspend fun sendExcelReport(
    recipientEmail: String,
    accountHolderName: String,
    periodLabel: String,
    transactions: List<TransactionEntity>,
    xlsxBytes: ByteArray,
    fileName: String,
    apiKeyOverride: String = "",
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val apiKey = resolveApiKey(apiKeyOverride)
    if (apiKey == null) {
      return@withContext Result.failure(
        IllegalStateException("Resend API key is not set. Add your Resend API key in Account -> Resend API Key."),
      )
    }

    val cleanEmail = recipientEmail.trim()
    if (!EMAIL_REGEX.matches(cleanEmail)) {
      return@withContext Result.failure(
        IllegalArgumentException("Please enter a valid recipient email address."),
      )
    }

    val totalCredit = transactions
      .filter { TransactionType.fromString(it.type) == TransactionType.CREDIT }
      .sumOf { it.amount }
    val totalDebit = transactions
      .filter { TransactionType.fromString(it.type) == TransactionType.DEBIT }
      .sumOf { it.amount }
    val netBalance = totalCredit - totalDebit

    val htmlBody = buildEmailHtml(
      accountHolderName = accountHolderName,
      periodLabel = periodLabel,
      txCount = transactions.size,
      totalCredit = Formatters.formatInr(totalCredit),
      totalDebit = Formatters.formatInr(totalDebit),
      netBalance = (if (netBalance < 0) "-" else "") + Formatters.formatInr(netBalance),
    )

    val base64Attachment = Base64.encodeToString(xlsxBytes, Base64.NO_WRAP)
    val payload = JSONObject()
      .put("from", "Ledgerly <onboarding@resend.dev>")
      .put("to", JSONArray().put(cleanEmail))
      .put("subject", "Ledgerly Excel Report — $periodLabel")
      .put("html", htmlBody)
      .put(
        "attachments",
        JSONArray().put(
          JSONObject()
            .put("filename", fileName)
            .put("content", base64Attachment),
        ),
      )

    val requestBody = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    val request = Request.Builder()
      .url("https://api.resend.com/emails")
      .addHeader("Authorization", "Bearer $apiKey")
      .addHeader("Content-Type", "application/json")
      .post(requestBody)
      .build()

    try {
      client.newCall(request).execute().use { response ->
        val rawBody = response.body?.string().orEmpty()
        if (response.isSuccessful) {
          Result.success(Unit)
        } else {
          val errorMsg = parseResendError(rawBody, response.code)
          Result.failure(IOException(errorMsg))
        }
      }
    } catch (e: Exception) {
      Result.failure(IOException(e.message ?: "Network error while sending email."))
    }
  }

  private fun parseResendError(rawBody: String, statusCode: Int): String {
    return try {
      val json = JSONObject(rawBody)
      json.optString("message").takeIf { it.isNotBlank() }
        ?: "Email delivery failed (HTTP $statusCode)."
    } catch (_: Exception) {
      "Email delivery failed (HTTP $statusCode)."
    }
  }

  private fun buildEmailHtml(
    accountHolderName: String,
    periodLabel: String,
    txCount: Int,
    totalCredit: String,
    totalDebit: String,
    netBalance: String,
  ): String {
    val safeName = escapeHtml(accountHolderName)
    val safePeriod = escapeHtml(periodLabel)
    return """
      <div style="font-family: Inter, -apple-system, sans-serif; max-width: 520px; margin: 0 auto; padding: 24px; color: #111827;">
        <div style="background: #9CE800; color: #0F172A; padding: 16px 20px; border-radius: 16px; margin-bottom: 20px;">
          <h2 style="margin: 0 0 4px 0; font-size: 20px;">Ledgerly Transaction Report</h2>
          <p style="margin: 0; font-size: 13px; opacity: 0.85;">Prepared for $safeName · $safePeriod</p>
        </div>
        <p style="font-size: 14px; color: #4B5563; line-height: 1.5;">
          Your Excel workbook (.xlsx) containing <strong>$txCount</strong> transaction(s) is attached to this email.
        </p>
        <table style="width: 100%; border-collapse: collapse; margin-top: 16px; background: #F6F7F9; border-radius: 12px;">
          <tr>
            <td style="padding: 12px 16px; font-size: 13px; color: #6A707E;">Total Earned</td>
            <td style="padding: 12px 16px; font-size: 14px; font-weight: 600; color: #15803D; text-align: right;">+$totalCredit</td>
          </tr>
          <tr>
            <td style="padding: 12px 16px; font-size: 13px; color: #6A707E;">Total Spent</td>
            <td style="padding: 12px 16px; font-size: 14px; font-weight: 600; color: #B91C1C; text-align: right;">-$totalDebit</td>
          </tr>
          <tr>
            <td style="padding: 12px 16px; font-size: 13px; color: #111827; font-weight: 600;">Net Balance</td>
            <td style="padding: 12px 16px; font-size: 15px; font-weight: 700; color: #111827; text-align: right;">$netBalance</td>
          </tr>
        </table>
      </div>
    """.trimIndent()
  }

  private fun escapeHtml(input: String): String {
    return buildString(input.length) {
      for (ch in input) {
        when (ch) {
          '&' -> append("&amp;")
          '<' -> append("&lt;")
          '>' -> append("&gt;")
          '"' -> append("&quot;")
          '\'' -> append("&#39;")
          else -> append(ch)
        }
      }
    }
  }

  companion object {
    val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun resolveApiKey(apiKeyOverride: String, fallbackKey: String = BuildConfig.RESEND_API_KEY): String? {
      val overrideTrimmed = apiKeyOverride.trim()
      if (overrideTrimmed.isNotEmpty() && overrideTrimmed != "YOUR_RESEND_API_KEY") {
        return overrideTrimmed
      }
      val fallbackTrimmed = fallbackKey.trim()
      if (fallbackTrimmed.isNotEmpty() && fallbackTrimmed != "YOUR_RESEND_API_KEY") {
        return fallbackTrimmed
      }
      return null
    }
  }
}

package com.example.data.remote

import com.example.data.local.AppCurrency
import com.example.data.local.SmsMessageEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileState
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class LedgerVault(
  val schemaVersion: Int = 1,
  val profile: UserProfileState = UserProfileState(),
  val transactions: List<TransactionEntity> = emptyList(),
  val smsMessages: List<SmsMessageEntity> = emptyList(),
  val vaultUpdatedAtMillis: Long = System.currentTimeMillis(),
) {
  fun toJsonString(): String {
    val root = JSONObject()
    root.put("schemaVersion", schemaVersion)
    root.put("vaultUpdatedAtMillis", vaultUpdatedAtMillis)

    val profileObj = JSONObject().apply {
      put("id", profile.id)
      put("userId", profile.userId)
      put("fullName", profile.fullName)
      put("email", profile.email)
      put("pinHash", profile.pinHash)
      put("pinLength", profile.pinLength)
      put("hideBalanceByDefault", profile.hideBalanceByDefault)
      put("currencyCode", profile.currencyCode)
      put("seededInitialData", profile.seededInitialData)
      put("createdAt", profile.createdAt)
      put("updatedAt", profile.updatedAt)
    }
    root.put("profile", profileObj)

    val txArray = JSONArray()
    transactions.forEach { tx ->
      txArray.put(
        JSONObject().apply {
          put("id", tx.id)
          put("userId", tx.userId)
          put("name", tx.name)
          put("type", tx.type)
          put("amount", tx.amount)
          put("date", tx.date)
          put("time", tx.time)
          put("note", tx.note)
          put("createdAt", tx.createdAt)
          put("updatedAt", tx.updatedAt)
        },
      )
    }
    root.put("transactions", txArray)

    val smsArray = JSONArray()
    smsMessages.forEach { sms ->
      smsArray.put(
        JSONObject().apply {
          put("id", sms.id)
          put("userId", sms.userId)
          put("bank", sms.bank)
          put("name", sms.name)
          put("type", sms.type)
          put("amount", sms.amount)
          put("date", sms.date)
          put("time", sms.time)
          put("rawBody", sms.rawBody)
          put("status", sms.status)
          put("signatureHash", sms.signatureHash)
          put("createdAt", sms.createdAt)
          put("updatedAt", sms.updatedAt)
        },
      )
    }
    root.put("smsMessages", smsArray)

    return root.toString()
  }

  companion object {
    fun fromJsonString(json: String): LedgerVault {
      val root = JSONObject(json)
      val schemaVersion = root.optInt("schemaVersion", 1)
      val vaultUpdatedAt = root.optLong("vaultUpdatedAtMillis", 0L)

      val pObj = root.optJSONObject("profile")
      val profile = if (pObj != null) {
        UserProfileState(
          id = pObj.optString("id"),
          userId = pObj.optString("userId"),
          fullName = pObj.optString("fullName", "Ledgerly User"),
          email = pObj.optString("email"),
          pinHash = pObj.optString("pinHash"),
          pinLength = pObj.optInt("pinLength", 4).coerceIn(4, 6),
          hideBalanceByDefault = pObj.optBoolean("hideBalanceByDefault", false),
          currencyCode = AppCurrency.fromCode(pObj.optString("currencyCode", AppCurrency.INR.code)).code,
          seededInitialData = pObj.optBoolean("seededInitialData", false),
          createdAt = pObj.optLong("createdAt", System.currentTimeMillis()),
          updatedAt = pObj.optLong("updatedAt", System.currentTimeMillis()),
        )
      } else {
        UserProfileState()
      }

      val txList = mutableListOf<TransactionEntity>()
      val txArray = root.optJSONArray("transactions") ?: JSONArray()
      for (i in 0 until txArray.length()) {
        val obj = txArray.optJSONObject(i) ?: continue
        txList.add(
          TransactionEntity(
            id = obj.optString("id"),
            userId = obj.optString("userId"),
            name = obj.optString("name"),
            type = obj.optString("type", "debit"),
            amount = obj.optDouble("amount", 0.0),
            date = obj.optString("date"),
            time = obj.optString("time"),
            note = obj.optString("note"),
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L),
          ),
        )
      }

      val smsList = mutableListOf<SmsMessageEntity>()
      val smsArray = root.optJSONArray("smsMessages") ?: JSONArray()
      for (i in 0 until smsArray.length()) {
        val obj = smsArray.optJSONObject(i) ?: continue
        smsList.add(
          SmsMessageEntity(
            id = obj.optString("id"),
            userId = obj.optString("userId"),
            bank = obj.optString("bank"),
            name = obj.optString("name"),
            type = obj.optString("type", "debit"),
            amount = obj.optDouble("amount", 0.0),
            date = obj.optString("date"),
            time = obj.optString("time"),
            rawBody = obj.optString("rawBody"),
            status = obj.optString("status", "PENDING"),
            signatureHash = obj.optString("signatureHash"),
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L),
          ),
        )
      }

      return LedgerVault(
        schemaVersion = schemaVersion,
        profile = profile,
        transactions = txList,
        smsMessages = smsList,
        vaultUpdatedAtMillis = vaultUpdatedAt,
      )
    }
  }
}

class DriveAuthRequiredException(message: String) : IOException(message)

data class RemoteVaultResult(
  val fileId: String?,
  val vault: LedgerVault?,
)

class GoogleDriveAppDataClient(
  private val httpClient: OkHttpClient = OkHttpClient(),
) {

  suspend fun fetchVault(accessToken: String): RemoteVaultResult = withContext(Dispatchers.IO) {
    val fileId = findVaultFileId(accessToken) ?: return@withContext RemoteVaultResult(null, null)

    val downloadReq = Request.Builder()
      .url("$DRIVE_FILES_URL/$fileId?alt=media")
      .header("Authorization", "Bearer $accessToken")
      .get()
      .build()

    httpClient.newCall(downloadReq).execute().use { response ->
      if (response.code == 401 || response.code == 403) {
        throw DriveAuthRequiredException("Google Drive permission required (${response.code})")
      }
      if (!response.isSuccessful) {
        throw IOException("Failed to download Drive vault (${response.code})")
      }
      val body = response.body?.string().orEmpty()
      if (body.isBlank()) {
        return@withContext RemoteVaultResult(fileId, null)
      }
      val vault = LedgerVault.fromJsonString(body)
      RemoteVaultResult(fileId, vault)
    }
  }

  suspend fun saveVault(
    accessToken: String,
    existingFileId: String?,
    vault: LedgerVault,
  ): String = withContext(Dispatchers.IO) {
    val payload = vault.toJsonString()
    val resolvedId = existingFileId ?: findVaultFileId(accessToken)

    if (resolvedId != null) {
      val patchReq = Request.Builder()
        .url("$DRIVE_UPLOAD_URL/$resolvedId?uploadType=media")
        .header("Authorization", "Bearer $accessToken")
        .patch(payload.toRequestBody(JSON_MEDIA_TYPE))
        .build()

      httpClient.newCall(patchReq).execute().use { response ->
        if (response.code == 401 || response.code == 403) {
          throw DriveAuthRequiredException("Google Drive permission required (${response.code})")
        }
        if (response.isSuccessful) {
          return@withContext resolvedId
        }
        if (response.code != 404) {
          throw IOException("Failed to update Drive vault (${response.code})")
        }
      }
    }

    // Create new file in appDataFolder using multipart/related
    val boundary = "ledgerly-${UUID.randomUUID()}"
    val metadataJson = JSONObject().apply {
      put("name", VAULT_FILE_NAME)
      put("parents", JSONArray().put("appDataFolder"))
    }.toString()

    val multipartBody = buildString {
      append("--$boundary\r\n")
      append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
      append(metadataJson)
      append("\r\n--$boundary\r\n")
      append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
      append(payload)
      append("\r\n--$boundary--\r\n")
    }

    val createReq = Request.Builder()
      .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id")
      .header("Authorization", "Bearer $accessToken")
      .post(multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType()))
      .build()

    httpClient.newCall(createReq).execute().use { response ->
      if (response.code == 401 || response.code == 403) {
        throw DriveAuthRequiredException("Google Drive permission required (${response.code})")
      }
      if (!response.isSuccessful) {
        throw IOException("Failed to create Drive vault (${response.code})")
      }
      val respJson = JSONObject(response.body?.string().orEmpty())
      respJson.optString("id").ifBlank {
        throw IOException("Google Drive did not return a file ID")
      }
    }
  }

  private fun findVaultFileId(accessToken: String): String? {
    val queryUrl =
      "$DRIVE_FILES_URL?spaces=appDataFolder&q=name%3D%27$VAULT_FILE_NAME%27%20and%20trashed%3Dfalse&fields=files(id,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=1"
    val request = Request.Builder()
      .url(queryUrl)
      .header("Authorization", "Bearer $accessToken")
      .get()
      .build()

    httpClient.newCall(request).execute().use { response ->
      if (response.code == 401 || response.code == 403) {
        throw DriveAuthRequiredException("Google Drive permission required (${response.code})")
      }
      if (!response.isSuccessful) {
        throw IOException("Failed to query Drive appDataFolder (${response.code})")
      }
      val body = response.body?.string().orEmpty()
      val files = JSONObject(body).optJSONArray("files") ?: return null
      if (files.length() == 0) return null
      return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
    }
  }

  companion object {
    const val DRIVE_APPDATA_SCOPE_URL = "https://www.googleapis.com/auth/drive.appdata"
    private const val VAULT_FILE_NAME = "ledgerly_vault.json"
    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"
    private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
  }
}

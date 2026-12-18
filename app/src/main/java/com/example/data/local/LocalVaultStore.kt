package com.example.data.local

import android.content.Context
import com.example.data.remote.LedgerVault
import java.io.File

class LocalVaultStore(private val context: Context) {

  private fun vaultFileFor(userId: String): File {
    val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(context.filesDir, "ledgerly_vault_$safeId.json")
  }

  private fun metaFileFor(userId: String): File {
    val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(context.filesDir, "ledgerly_drive_meta_$safeId.txt")
  }

  @Synchronized
  fun readVault(userId: String): LedgerVault? {
    val file = vaultFileFor(userId)
    if (!file.exists()) return null
    return runCatching {
      val content = file.readText(Charsets.UTF_8)
      if (content.isBlank()) null else LedgerVault.fromJsonString(content)
    }.getOrNull()
  }

  @Synchronized
  fun writeVault(userId: String, vault: LedgerVault) {
    val target = vaultFileFor(userId)
    val tmp = File(context.filesDir, "${target.name}.tmp")
    tmp.writeText(vault.toJsonString(), Charsets.UTF_8)
    if (!tmp.renameTo(target)) {
      target.writeText(vault.toJsonString(), Charsets.UTF_8)
      tmp.delete()
    }
  }

  @Synchronized
  fun readDriveFileId(userId: String): String? {
    val file = metaFileFor(userId)
    if (!file.exists()) return null
    return runCatching { file.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() } }.getOrNull()
  }

  @Synchronized
  fun writeDriveFileId(userId: String, fileId: String?) {
    val file = metaFileFor(userId)
    if (fileId.isNullOrBlank()) {
      file.delete()
    } else {
      file.writeText(fileId, Charsets.UTF_8)
    }
  }
}

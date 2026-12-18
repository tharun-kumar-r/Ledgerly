package com.example.data.repository

import com.example.data.local.AppCurrency
import com.example.data.local.LocalVaultStore
import com.example.data.local.PinHasher
import com.example.data.local.SmsMessageEntity
import com.example.data.local.SmsStatus
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserProfileState
import com.example.data.remote.DriveAuthRequiredException
import com.example.data.remote.GoogleDriveAppDataClient
import com.example.data.remote.LedgerVault
import com.example.data.sms.SmsInboxScanner
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface DriveSyncStatus {
  data object Idle : DriveSyncStatus
  data object Syncing : DriveSyncStatus
  data class Synced(val timestampMillis: Long) : DriveSyncStatus
  data object NeedsPermission : DriveSyncStatus
  data class PendingSync(val reason: String) : DriveSyncStatus
}

class LedgerRepository(
  private val localStore: LocalVaultStore,
  private val driveClient: GoogleDriveAppDataClient,
  private val smsScanner: SmsInboxScanner,
  private val currentUserId: String,
  private val googleDisplayName: String?,
  private val googleEmail: String?,
) {
  private val vaultMutex = Mutex()
  private val hasExistingLocalCache: Boolean
  private val _vaultFlow: MutableStateFlow<LedgerVault>
  private val _driveSyncStatus = MutableStateFlow<DriveSyncStatus>(DriveSyncStatus.Idle)
  val driveSyncStatus: StateFlow<DriveSyncStatus> = _driveSyncStatus.asStateFlow()

  init {
    val cached = localStore.readVault(currentUserId)
    hasExistingLocalCache = cached != null
    val initialVault = cached ?: createInitialSeedVault()
    if (cached == null) {
      localStore.writeVault(currentUserId, initialVault)
    }
    _vaultFlow = MutableStateFlow(initialVault)
  }

  fun hasReadSmsPermission(): Boolean = smsScanner.hasReadSmsPermission()

  fun observeUserProfile(): Flow<UserProfileState> =
    _vaultFlow.map { it.profile }

  fun observeTransactions(): Flow<List<TransactionEntity>> =
    _vaultFlow.map { vault ->
      vault.transactions.sortedWith(
        compareByDescending<TransactionEntity> { it.date }
          .thenByDescending { it.time }
          .thenByDescending { it.createdAt },
      )
    }

  fun observePendingSms(): Flow<List<SmsMessageEntity>> =
    _vaultFlow.map { vault ->
      vault.smsMessages
        .filter { it.status == SmsStatus.PENDING.value }
        .sortedWith(
          compareByDescending<SmsMessageEntity> { it.date }
            .thenByDescending { it.time },
        )
    }

  fun markDriveNeedsPermission() {
    _driveSyncStatus.value = DriveSyncStatus.NeedsPermission
  }

  suspend fun syncWithGoogleDrive(accessToken: String, isInitialSync: Boolean): Result<Unit> {
    return try {
      _driveSyncStatus.value = DriveSyncStatus.Syncing
      vaultMutex.withLock {
        val localVault = _vaultFlow.value
        val existingFileId = localStore.readDriveFileId(currentUserId)
        val remote = driveClient.fetchVault(accessToken)
        val remoteVault = remote.vault
        val resolvedRemoteId = remote.fileId ?: existingFileId

        val shouldAdoptRemote = remoteVault != null && (
          (!hasExistingLocalCache && isInitialSync && existingFileId == null) ||
            remoteVault.vaultUpdatedAtMillis > localVault.vaultUpdatedAtMillis
          )

        if (shouldAdoptRemote && remoteVault != null) {
          val lockedEmail = googleEmail?.trim()?.takeIf { it.isNotEmpty() } ?: remoteVault.profile.email
          val adopted = remoteVault.copy(
            profile = remoteVault.profile.copy(
              id = currentUserId,
              userId = currentUserId,
              email = lockedEmail,
            ),
          )
          localStore.writeVault(currentUserId, adopted)
          localStore.writeDriveFileId(currentUserId, resolvedRemoteId)
          _vaultFlow.value = adopted
        } else {
          val newFileId = driveClient.saveVault(accessToken, resolvedRemoteId, localVault)
          localStore.writeDriveFileId(currentUserId, newFileId)
        }
      }
      _driveSyncStatus.value = DriveSyncStatus.Synced(System.currentTimeMillis())
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: DriveAuthRequiredException) {
      _driveSyncStatus.value = DriveSyncStatus.NeedsPermission
      Result.failure(e)
    } catch (e: Exception) {
      _driveSyncStatus.value = DriveSyncStatus.PendingSync(
        e.localizedMessage ?: "Saved locally · Drive sync pending",
      )
      Result.failure(e)
    }
  }

  suspend fun pushLocalVaultToDrive(accessToken: String): Result<Unit> {
    return try {
      _driveSyncStatus.value = DriveSyncStatus.Syncing
      vaultMutex.withLock {
        val existingFileId = localStore.readDriveFileId(currentUserId)
        val savedId = driveClient.saveVault(accessToken, existingFileId, _vaultFlow.value)
        localStore.writeDriveFileId(currentUserId, savedId)
      }
      _driveSyncStatus.value = DriveSyncStatus.Synced(System.currentTimeMillis())
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: DriveAuthRequiredException) {
      _driveSyncStatus.value = DriveSyncStatus.NeedsPermission
      Result.failure(e)
    } catch (e: Exception) {
      _driveSyncStatus.value = DriveSyncStatus.PendingSync(
        e.localizedMessage ?: "Saved locally · Drive sync pending",
      )
      Result.failure(e)
    }
  }

  suspend fun saveTransaction(
    id: String?,
    name: String,
    type: String,
    amount: Double,
    date: String,
    time: String,
    note: String,
  ): Result<Unit> {
    return try {
      val cleanName = name.trim()
      val cleanType = if (type.equals("credit", ignoreCase = true)) "credit" else "debit"
      val cleanNote = note.trim().take(300)
      require(cleanName.isNotEmpty() && cleanName.length <= 100) { "Transaction name must be 1–100 characters." }
      require(amount > 0.0 && amount <= 1_000_000_000.0) { "Amount must be greater than 0." }
      require(date.matches(DATE_REGEX)) { "Invalid date format." }
      require(time.matches(TIME_REGEX)) { "Invalid time format." }

      val now = System.currentTimeMillis()
      mutateVault { vault ->
        val existingId = id?.trim()?.takeIf { it.isNotEmpty() }
        val updatedList = if (existingId != null && vault.transactions.any { it.id == existingId }) {
          vault.transactions.map { tx ->
            if (tx.id == existingId) {
              tx.copy(
                name = cleanName,
                type = cleanType,
                amount = amount,
                date = date,
                time = time,
                note = cleanNote,
                updatedAt = now,
              )
            } else {
              tx
            }
          }
        } else {
          val newTx = TransactionEntity(
            id = "tx-$now",
            userId = currentUserId,
            name = cleanName,
            type = cleanType,
            amount = amount,
            date = date,
            time = time,
            note = cleanNote,
            createdAt = now,
            updatedAt = now,
          )
          listOf(newTx) + vault.transactions
        }
        vault.copy(transactions = updatedList, vaultUpdatedAtMillis = now)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteTransaction(id: String): Result<Unit> {
    return try {
      require(id.isNotBlank()) { "Invalid transaction ID." }
      val now = System.currentTimeMillis()
      mutateVault { vault ->
        vault.copy(
          transactions = vault.transactions.filterNot { it.id == id },
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun confirmSmsAsTransaction(
    sms: SmsMessageEntity,
    overrideName: String = sms.name,
    overrideType: String = sms.type,
    overrideAmount: Double = sms.amount,
    overrideDate: String = sms.date,
    overrideTime: String = sms.time,
    overrideNote: String = "${sms.bank} SMS",
  ): Result<Unit> {
    return try {
      val cleanName = overrideName.trim()
      val cleanType = if (overrideType.equals("credit", ignoreCase = true)) "credit" else "debit"
      val cleanNote = overrideNote.trim().take(300)
      require(cleanName.isNotEmpty() && cleanName.length <= 100) { "Transaction name must be 1–100 characters." }
      require(overrideAmount > 0.0 && overrideAmount <= 1_000_000_000.0) { "Amount must be greater than 0." }
      require(overrideDate.matches(DATE_REGEX)) { "Invalid date format." }
      require(overrideTime.matches(TIME_REGEX)) { "Invalid time format." }
      require(sms.id.isNotBlank()) { "Invalid SMS ID." }

      val now = System.currentTimeMillis()
      mutateVault { vault ->
        val newTx = TransactionEntity(
          id = "tx-$now",
          userId = currentUserId,
          name = cleanName,
          type = cleanType,
          amount = overrideAmount,
          date = overrideDate,
          time = overrideTime,
          note = cleanNote,
          createdAt = now,
          updatedAt = now,
        )
        val updatedSms = vault.smsMessages.map { item ->
          if (item.id == sms.id) {
            item.copy(status = SmsStatus.CONFIRMED.value, updatedAt = now)
          } else {
            item
          }
        }
        vault.copy(
          transactions = listOf(newTx) + vault.transactions,
          smsMessages = updatedSms,
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun ignoreSms(smsId: String): Result<Unit> {
    return try {
      require(smsId.isNotBlank()) { "Invalid SMS ID." }
      val now = System.currentTimeMillis()
      mutateVault { vault ->
        vault.copy(
          smsMessages = vault.smsMessages.map { item ->
            if (item.id == smsId) {
              item.copy(status = SmsStatus.IGNORED.value, updatedAt = now)
            } else {
              item
            }
          },
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun scanForNewSms(): Result<Int> {
    return try {
      val scanned = smsScanner.scanDeviceInbox()
      if (scanned.isEmpty()) return Result.success(0)

      var addedCount = 0
      val now = System.currentTimeMillis()
      mutateVault { vault ->
        val existingSignatures = vault.smsMessages.map { it.signatureHash }.toSet()
        val fresh = scanned
          .filter { it.signatureHash !in existingSignatures }
          .map { sms ->
            sms.copy(
              userId = currentUserId,
              status = SmsStatus.PENDING.value,
              createdAt = now,
              updatedAt = now,
            )
          }
        addedCount = fresh.size
        if (fresh.isEmpty()) {
          vault
        } else {
          vault.copy(
            smsMessages = fresh + vault.smsMessages,
            vaultUpdatedAtMillis = now,
          )
        }
      }
      Result.success(addedCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun updateProfile(fullName: String, email: String): Result<Unit> {
    return try {
      val cleanName = fullName.trim()
      val cleanEmail = email.trim()
      require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Full name must be 1–80 characters." }
      require(cleanEmail.length <= 160) { "Email must be 160 characters or less." }

      val now = System.currentTimeMillis()
      mutateVault { vault ->
        val lockedEmail = googleEmail?.trim()?.takeIf { it.isNotEmpty() }
          ?: vault.profile.email.trim().takeIf { it.isNotEmpty() }
          ?: cleanEmail
        vault.copy(
          profile = vault.profile.copy(
            fullName = cleanName,
            email = lockedEmail,
            updatedAt = now,
          ),
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun updatePin(newPin: String): Result<Unit> {
    return try {
      val cleanPin = newPin.trim()
      require(cleanPin.matches(Regex("^\\d{4,6}$"))) { "PIN must be 4 to 6 digits." }

      val now = System.currentTimeMillis()
      mutateVault { vault ->
        vault.copy(
          profile = vault.profile.copy(
            pinHash = PinHasher.hash(cleanPin),
            pinLength = cleanPin.length,
            updatedAt = now,
          ),
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun setHideBalanceByDefault(hide: Boolean): Result<Unit> {
    return try {
      val now = System.currentTimeMillis()
      mutateVault { vault ->
        vault.copy(
          profile = vault.profile.copy(
            hideBalanceByDefault = hide,
            updatedAt = now,
          ),
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun updateCurrency(currencyCode: String): Result<Unit> {
    return try {
      val resolved = AppCurrency.fromCode(currencyCode)
      val now = System.currentTimeMillis()
      mutateVault { vault ->
        vault.copy(
          profile = vault.profile.copy(
            currencyCode = resolved.code,
            updatedAt = now,
          ),
          vaultUpdatedAtMillis = now,
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun mutateVault(transform: (LedgerVault) -> LedgerVault) {
    vaultMutex.withLock {
      val current = _vaultFlow.value
      val next = transform(current)
      if (next !== current) {
        localStore.writeVault(currentUserId, next)
        _vaultFlow.value = next
      }
    }
  }

  private fun createInitialSeedVault(): LedgerVault {
    val now = System.currentTimeMillis()
    val safeName = (googleDisplayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Ledgerly User").take(80)
    val safeEmail = googleEmail.orEmpty().trim().take(160)
    val profile = UserProfileState(
      id = currentUserId,
      userId = currentUserId,
      fullName = safeName,
      email = safeEmail,
      pinHash = PinHasher.hash("1234"),
      pinLength = 4,
      hideBalanceByDefault = false,
      seededInitialData = true,
      createdAt = now,
      updatedAt = now,
    )
    return LedgerVault(
      schemaVersion = 1,
      profile = profile,
      transactions = defaultSeedTransactions(now),
      smsMessages = defaultSeedSmsMessages(now),
      vaultUpdatedAtMillis = 1L, // Low timestamp so existing Google Drive backup wins on fresh second-device install
    )
  }

  private fun defaultSeedTransactions(now: Long): List<TransactionEntity> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val today = fmt.format(Calendar.getInstance().time)
    val yesterday = fmt.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time)
    val thisMonthDay1 = fmt.format(Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }.time)
    val thisMonthDay3 = fmt.format(
      Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 3.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
      }.time,
    )
    val thisMonthDay12 = fmt.format(
      Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 12.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
      }.time,
    )
    val thisMonthDay15 = fmt.format(
      Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 15.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
      }.time,
    )
    val lastMonthDay1 = fmt.format(
      Calendar.getInstance().apply {
        add(Calendar.MONTH, -1)
        set(Calendar.DAY_OF_MONTH, 1)
      }.time,
    )
    val lastMonthDay3 = fmt.format(
      Calendar.getInstance().apply {
        add(Calendar.MONTH, -1)
        set(Calendar.DAY_OF_MONTH, 3)
      }.time,
    )
    val twoMonthsAgoDay22 = fmt.format(
      Calendar.getInstance().apply {
        add(Calendar.MONTH, -2)
        set(Calendar.DAY_OF_MONTH, 22)
      }.time,
    )

    return listOf(
      TransactionEntity(
        id = "tx-9",
        userId = currentUserId,
        name = "Metro Card Top-up",
        type = TransactionType.DEBIT.value,
        amount = 500.0,
        date = today,
        time = "08:45",
        note = "Commute",
        createdAt = now,
        updatedAt = now,
      ),
      TransactionEntity(
        id = "tx-5",
        userId = currentUserId,
        name = "Electricity Bill",
        type = TransactionType.DEBIT.value,
        amount = 2340.0,
        date = yesterday,
        time = "10:05",
        note = "BESCOM auto-pay",
        createdAt = now - 1,
        updatedAt = now - 1,
      ),
      TransactionEntity(
        id = "tx-4",
        userId = currentUserId,
        name = "Freelance Design",
        type = TransactionType.CREDIT.value,
        amount = 18500.0,
        date = thisMonthDay15,
        time = "16:20",
        note = "UI audit invoice",
        createdAt = now - 2,
        updatedAt = now - 2,
      ),
      TransactionEntity(
        id = "tx-3",
        userId = currentUserId,
        name = "Swiggy Instamart",
        type = TransactionType.DEBIT.value,
        amount = 1840.0,
        date = thisMonthDay12,
        time = "19:42",
        note = "Weekly groceries",
        createdAt = now - 3,
        updatedAt = now - 3,
      ),
      TransactionEntity(
        id = "tx-2",
        userId = currentUserId,
        name = "House Rent",
        type = TransactionType.DEBIT.value,
        amount = 24000.0,
        date = thisMonthDay3,
        time = "11:15",
        note = "NEFT to landlord",
        createdAt = now - 4,
        updatedAt = now - 4,
      ),
      TransactionEntity(
        id = "tx-1",
        userId = currentUserId,
        name = "Monthly Salary",
        type = TransactionType.CREDIT.value,
        amount = 85000.0,
        date = thisMonthDay1,
        time = "09:30",
        note = "TechCorp India Pvt Ltd",
        createdAt = now - 5,
        updatedAt = now - 5,
      ),
      TransactionEntity(
        id = "tx-7",
        userId = currentUserId,
        name = "November Rent",
        type = TransactionType.DEBIT.value,
        amount = 24000.0,
        date = lastMonthDay3,
        time = "11:10",
        note = "NEFT to landlord",
        createdAt = now - 6,
        updatedAt = now - 6,
      ),
      TransactionEntity(
        id = "tx-6",
        userId = currentUserId,
        name = "November Salary",
        type = TransactionType.CREDIT.value,
        amount = 85000.0,
        date = lastMonthDay1,
        time = "09:30",
        note = "TechCorp India Pvt Ltd",
        createdAt = now - 7,
        updatedAt = now - 7,
      ),
      TransactionEntity(
        id = "tx-8",
        userId = currentUserId,
        name = "Festive Travel",
        type = TransactionType.DEBIT.value,
        amount = 14200.0,
        date = twoMonthsAgoDay22,
        time = "14:40",
        note = "Flight & cab",
        createdAt = now - 8,
        updatedAt = now - 8,
      ),
    )
  }

  private fun defaultSeedSmsMessages(now: Long): List<SmsMessageEntity> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val today = fmt.format(Calendar.getInstance().time)
    val yesterday = fmt.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time)

    return listOf(
      SmsMessageEntity(
        id = "sms-101",
        userId = currentUserId,
        bank = "HDFC Bank",
        name = "Swiggy Instamart",
        type = TransactionType.DEBIT.value,
        amount = 1240.0,
        date = today,
        time = "10:42",
        rawBody = "Rs.1240.00 debited from A/c XX4812 on $today at Swiggy Instamart. Avl Bal: Rs.1,17,180.",
        status = SmsStatus.PENDING.value,
        signatureHash = SmsInboxScanner.computeSignature("seed-sms-101"),
        createdAt = now,
        updatedAt = now,
      ),
      SmsMessageEntity(
        id = "sms-102",
        userId = currentUserId,
        bank = "ICICI Bank",
        name = "Dividend Payout",
        type = TransactionType.CREDIT.value,
        amount = 3450.0,
        date = today,
        time = "09:15",
        rawBody = "Acct XX9031 credited with INR 3,450.00 on $today. Info: ACH-DIVIDEND-INFOSYS.",
        status = SmsStatus.PENDING.value,
        signatureHash = SmsInboxScanner.computeSignature("seed-sms-102"),
        createdAt = now,
        updatedAt = now,
      ),
      SmsMessageEntity(
        id = "sms-103",
        userId = currentUserId,
        bank = "SBI Card",
        name = "Uber India",
        type = TransactionType.DEBIT.value,
        amount = 385.0,
        date = yesterday,
        time = "21:10",
        rawBody = "Rs.385.00 spent on SBI Card XX1104 at UBER INDIA SYSTEMS on $yesterday.",
        status = SmsStatus.PENDING.value,
        signatureHash = SmsInboxScanner.computeSignature("seed-sms-103"),
        createdAt = now,
        updatedAt = now,
      ),
      SmsMessageEntity(
        id = "sms-104",
        userId = currentUserId,
        bank = "Axis Bank",
        name = "Airtel Fiber",
        type = TransactionType.DEBIT.value,
        amount = 999.0,
        date = yesterday,
        time = "14:05",
        rawBody = "INR 999.00 debited from Axis Bank A/c XX7720 for UPI/Airtel Broadband.",
        status = SmsStatus.PENDING.value,
        signatureHash = SmsInboxScanner.computeSignature("seed-sms-104"),
        createdAt = now,
        updatedAt = now,
      ),
    )
  }

  private companion object {
    val DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
    val TIME_REGEX = Regex("""^\d{2}:\d{2}$""")
  }
}

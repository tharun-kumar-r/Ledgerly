package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.ExcelWorkbookGenerator
import com.example.data.export.ResendEmailService
import com.example.data.local.AppCurrency
import com.example.data.local.PinHasher
import com.example.data.local.ResendApiKeyStore
import com.example.data.local.SmsMessageEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.local.UserProfileState
import com.example.data.repository.DriveSyncStatus
import com.example.data.repository.LedgerRepository
import com.example.ui.auth.DriveAuthorizationResult
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class DashboardPeriodFilter(val label: String) {
  THIS_MONTH("This Month"),
  LAST_MONTH("Last Month"),
  LAST_3_MONTHS("Last 3 Months"),
  CUSTOM("Custom Date Range"),
}

enum class TransactionsPeriodFilter(val label: String) {
  TODAY("Today"),
  YESTERDAY("Yesterday"),
  THIS_WEEK("This Week"),
  THIS_MONTH("This Month"),
  LAST_MONTH("Last Month"),
  CUSTOM("Custom Range"),
}

enum class TransactionFormMode {
  CREATE,
  EDIT,
  SMS_EDIT,
}

data class TransactionDraft(
  val mode: TransactionFormMode = TransactionFormMode.CREATE,
  val transactionId: String? = null,
  val smsId: String? = null,
  val type: TransactionType = TransactionType.DEBIT,
  val name: String = "",
  val amountText: String = "",
  val date: String = Formatters.todayDateString(),
  val time: String = Formatters.currentTimeString(),
  val note: String = "",
)

data class DashboardUiState(
  val userProfile: UserProfileState = UserProfileState(),
  val currency: AppCurrency = AppCurrency.INR,
  val totalBalance: Double = 0.0,
  val isBalanceVisible: Boolean = true,
  val periodFilter: DashboardPeriodFilter = DashboardPeriodFilter.THIS_MONTH,
  val customStartDate: String = "",
  val customEndDate: String = "",
  val earnedAmount: Double = 0.0,
  val spentAmount: Double = 0.0,
  val earnedPercent: Int = 0,
  val spentPercent: Int = 0,
  val recentTransactions: List<TransactionEntity> = emptyList(),
  val pendingSmsCount: Int = 0,
)

data class TransactionsUiState(
  val currency: AppCurrency = AppCurrency.INR,
  val periodFilter: TransactionsPeriodFilter = TransactionsPeriodFilter.THIS_MONTH,
  val customStartDate: String = "",
  val customEndDate: String = "",
  val thisMonthCredit: Double = 0.0,
  val thisMonthDebit: Double = 0.0,
  val lastMonthCredit: Double = 0.0,
  val lastMonthDebit: Double = 0.0,
  val creditDeltaPercent: Int = 0,
  val debitDeltaPercent: Int = 0,
  val groupedTransactions: Map<String, List<TransactionEntity>> = emptyMap(),
  val totalFilteredCount: Int = 0,
)

sealed interface EmailSendState {
  data object Idle : EmailSendState
  data object Sending : EmailSendState
  data class Success(val message: String) : EmailSendState
  data class Error(val message: String) : EmailSendState
}

class LedgerViewModel(
  private val repository: LedgerRepository,
  private val resendApiKeyStore: ResendApiKeyStore,
  private val currentUserId: String,
  private val googleDisplayName: String?,
  private val googleEmail: String?,
  private val requestDriveAuth: suspend () -> DriveAuthorizationResult,
) : ViewModel() {

  private val emailService = ResendEmailService()

  val driveSyncStatus: StateFlow<DriveSyncStatus> = repository.driveSyncStatus
  val resendApiKey: StateFlow<String> = resendApiKeyStore.apiKey

  val userProfile: StateFlow<UserProfileState> = repository.observeUserProfile()
    .stateIn(
      viewModelScope,
      SharingStarted.Eagerly,
      UserProfileState(
        id = currentUserId,
        userId = currentUserId,
        fullName = googleDisplayName?.takeIf { it.isNotBlank() } ?: "Ledgerly User",
        email = googleEmail.orEmpty(),
      ),
    )

  val allTransactions: StateFlow<List<TransactionEntity>> = repository.observeTransactions()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val pendingSmsMessages: StateFlow<List<SmsMessageEntity>> = repository.observePendingSms()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private val _isBalanceVisible = MutableStateFlow(true)
  private val _dashboardFilter = MutableStateFlow(DashboardPeriodFilter.THIS_MONTH)
  private val _dashboardCustomStart = MutableStateFlow("")
  private val _dashboardCustomEnd = MutableStateFlow("")

  private val _transactionsFilter = MutableStateFlow(TransactionsPeriodFilter.THIS_MONTH)
  private val _transactionsCustomStart = MutableStateFlow("")
  private val _transactionsCustomEnd = MutableStateFlow("")

  private val _transactionDraft = MutableStateFlow(TransactionDraft())
  val transactionDraft: StateFlow<TransactionDraft> = _transactionDraft.asStateFlow()

  private val _hasReadSmsPermission = MutableStateFlow(repository.hasReadSmsPermission())
  val hasReadSmsPermission: StateFlow<Boolean> = _hasReadSmsPermission.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _emailSendState = MutableStateFlow<EmailSendState>(EmailSendState.Idle)
  val emailSendState: StateFlow<EmailSendState> = _emailSendState.asStateFlow()

  private var toastJob: Job? = null
  private var initializedVisibilityFromPrefs = false

  val dashboardUiState: StateFlow<DashboardUiState> = combine(
    userProfile,
    allTransactions,
    pendingSmsMessages,
    _isBalanceVisible,
    combine(_dashboardFilter, _dashboardCustomStart, _dashboardCustomEnd) { f, s, e -> Triple(f, s, e) },
  ) { profile, txs, pendingSms, balanceVisible, filterTuple ->
    val (filter, customStart, customEnd) = filterTuple
    val totalBalance = txs.fold(0.0) { acc, tx ->
      if (TransactionType.fromString(tx.type) == TransactionType.CREDIT) acc + tx.amount else acc - tx.amount
    }

    val currentMonthPrefix = Formatters.currentMonthPrefix()
    val previousMonthPrefix = Formatters.previousMonthPrefix()
    val threeMonthsStart = Formatters.threeMonthsAgoStartDate()

    val periodTxs = txs.filter { tx ->
      when (filter) {
        DashboardPeriodFilter.THIS_MONTH -> tx.date.startsWith(currentMonthPrefix)
        DashboardPeriodFilter.LAST_MONTH -> tx.date.startsWith(previousMonthPrefix)
        DashboardPeriodFilter.LAST_3_MONTHS -> tx.date >= threeMonthsStart
        DashboardPeriodFilter.CUSTOM -> {
          val afterStart = customStart.isBlank() || tx.date >= customStart
          val beforeEnd = customEnd.isBlank() || tx.date <= customEnd
          afterStart && beforeEnd
        }
      }
    }

    val earned = periodTxs
      .filter { TransactionType.fromString(it.type) == TransactionType.CREDIT }
      .sumOf { it.amount }
    val spent = periodTxs
      .filter { TransactionType.fromString(it.type) == TransactionType.DEBIT }
      .sumOf { it.amount }
    val combined = earned + spent
    val earnedPct = if (combined > 0.0) ((earned / combined) * 100.0).toInt() else 0
    val spentPct = if (combined > 0.0) (100 - earnedPct).coerceAtLeast(0) else 0

    DashboardUiState(
      userProfile = profile,
      currency = AppCurrency.fromCode(profile.currencyCode),
      totalBalance = totalBalance,
      isBalanceVisible = balanceVisible,
      periodFilter = filter,
      customStartDate = customStart,
      customEndDate = customEnd,
      earnedAmount = earned,
      spentAmount = spent,
      earnedPercent = earnedPct,
      spentPercent = spentPct,
      recentTransactions = txs.take(4),
      pendingSmsCount = pendingSms.size,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardUiState())

  val transactionsUiState: StateFlow<TransactionsUiState> = combine(
    userProfile,
    allTransactions,
    _transactionsFilter,
    _transactionsCustomStart,
    _transactionsCustomEnd,
  ) { profile, txs, filter, customStart, customEnd ->
    val currentMonth = Formatters.currentMonthPrefix()
    val previousMonth = Formatters.previousMonthPrefix()
    val today = Formatters.todayDateString()
    val yesterday = Formatters.yesterdayDateString()
    val weekStart = Formatters.sevenDaysAgoDateString()

    val thisMonthCredit = txs
      .filter { it.date.startsWith(currentMonth) && TransactionType.fromString(it.type) == TransactionType.CREDIT }
      .sumOf { it.amount }
    val thisMonthDebit = txs
      .filter { it.date.startsWith(currentMonth) && TransactionType.fromString(it.type) == TransactionType.DEBIT }
      .sumOf { it.amount }
    val lastMonthCredit = txs
      .filter { it.date.startsWith(previousMonth) && TransactionType.fromString(it.type) == TransactionType.CREDIT }
      .sumOf { it.amount }
    val lastMonthDebit = txs
      .filter { it.date.startsWith(previousMonth) && TransactionType.fromString(it.type) == TransactionType.DEBIT }
      .sumOf { it.amount }

    val creditDelta = if (lastMonthCredit > 0.0) {
      (((thisMonthCredit - lastMonthCredit) / lastMonthCredit) * 100.0).toInt()
    } else {
      0
    }
    val debitDelta = if (lastMonthDebit > 0.0) {
      (((thisMonthDebit - lastMonthDebit) / lastMonthDebit) * 100.0).toInt()
    } else {
      0
    }

    val filtered = txs.filter { tx ->
      when (filter) {
        TransactionsPeriodFilter.TODAY -> tx.date == today
        TransactionsPeriodFilter.YESTERDAY -> tx.date == yesterday
        TransactionsPeriodFilter.THIS_WEEK -> tx.date >= weekStart && tx.date <= today
        TransactionsPeriodFilter.THIS_MONTH -> tx.date.startsWith(currentMonth)
        TransactionsPeriodFilter.LAST_MONTH -> tx.date.startsWith(previousMonth)
        TransactionsPeriodFilter.CUSTOM -> {
          val afterStart = customStart.isBlank() || tx.date >= customStart
          val beforeEnd = customEnd.isBlank() || tx.date <= customEnd
          afterStart && beforeEnd
        }
      }
    }

    val grouped = filtered.groupBy { it.date }
    TransactionsUiState(
      currency = AppCurrency.fromCode(profile.currencyCode),
      periodFilter = filter,
      customStartDate = customStart,
      customEndDate = customEnd,
      thisMonthCredit = thisMonthCredit,
      thisMonthDebit = thisMonthDebit,
      lastMonthCredit = lastMonthCredit,
      lastMonthDebit = lastMonthDebit,
      creditDeltaPercent = creditDelta,
      debitDeltaPercent = debitDelta,
      groupedTransactions = grouped,
      totalFilteredCount = filtered.size,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TransactionsUiState())

  init {
    viewModelScope.launch {
      userProfile.collect { profile ->
        if (!initializedVisibilityFromPrefs) {
          _isBalanceVisible.value = !profile.hideBalanceByDefault
          initializedVisibilityFromPrefs = true
        }
      }
    }
  }

  fun syncWithDriveToken(accessToken: String, isInitialSync: Boolean = true) {
    viewModelScope.launch {
      repository.syncWithGoogleDrive(accessToken, isInitialSync = isInitialSync)
    }
  }

  fun onDriveConsentDeclined() {
    repository.markDriveNeedsPermission()
  }

  private fun pushChangesToDriveInBackground() {
    viewModelScope.launch {
      when (val authResult = requestDriveAuth()) {
        is DriveAuthorizationResult.Authorized -> {
          repository.pushLocalVaultToDrive(authResult.accessToken)
        }
        is DriveAuthorizationResult.NeedsConsent -> {
          repository.markDriveNeedsPermission()
        }
        is DriveAuthorizationResult.Error -> {
          // Keeps local vault intact; next sync will upload
        }
      }
    }
  }

  fun showToast(message: String) {
    toastJob?.cancel()
    _toastMessage.value = message
    toastJob = viewModelScope.launch {
      delay(2600L)
      _toastMessage.value = null
    }
  }

  fun hideBalance() {
    _isBalanceVisible.value = false
  }

  fun unlockBalance() {
    _isBalanceVisible.value = true
  }

  fun isUsingDefaultPin(): Boolean {
    return userProfile.value.pinHash == PinHasher.hash("1234")
  }

  fun syncVisibilityWithDefaultPreference() {
    _isBalanceVisible.value = !userProfile.value.hideBalanceByDefault
  }

  fun setDashboardPeriodFilter(filter: DashboardPeriodFilter) {
    _dashboardFilter.value = filter
  }

  fun setDashboardCustomRange(start: String, end: String) {
    _dashboardCustomStart.value = start
    _dashboardCustomEnd.value = end
  }

  fun setTransactionsPeriodFilter(filter: TransactionsPeriodFilter) {
    _transactionsFilter.value = filter
  }

  fun setTransactionsCustomRange(start: String, end: String) {
    _transactionsCustomStart.value = start
    _transactionsCustomEnd.value = end
  }

  fun startCreateTransaction() {
    _transactionDraft.value = TransactionDraft(
      mode = TransactionFormMode.CREATE,
      type = TransactionType.DEBIT,
      date = Formatters.todayDateString(),
      time = Formatters.currentTimeString(),
    )
  }

  fun startEditTransaction(tx: TransactionEntity) {
    _transactionDraft.value = TransactionDraft(
      mode = TransactionFormMode.EDIT,
      transactionId = tx.id,
      type = TransactionType.fromString(tx.type),
      name = tx.name,
      amountText = if (tx.amount % 1.0 == 0.0) tx.amount.toLong().toString() else tx.amount.toString(),
      date = tx.date,
      time = tx.time,
      note = tx.note,
    )
  }

  fun startEditSmsTransaction(sms: SmsMessageEntity) {
    _transactionDraft.value = TransactionDraft(
      mode = TransactionFormMode.SMS_EDIT,
      smsId = sms.id,
      type = TransactionType.fromString(sms.type),
      name = sms.name,
      amountText = if (sms.amount % 1.0 == 0.0) sms.amount.toLong().toString() else sms.amount.toString(),
      date = sms.date,
      time = sms.time,
      note = "${sms.bank} SMS",
    )
  }

  fun switchDraftMode(mode: TransactionFormMode) {
    when (mode) {
      TransactionFormMode.CREATE -> startCreateTransaction()
      TransactionFormMode.EDIT -> {
        val firstTx = allTransactions.value.firstOrNull()
        if (firstTx != null && _transactionDraft.value.transactionId == null) {
          startEditTransaction(firstTx)
        } else {
          _transactionDraft.value = _transactionDraft.value.copy(mode = TransactionFormMode.EDIT)
        }
      }
      TransactionFormMode.SMS_EDIT -> {
        val firstSms = pendingSmsMessages.value.firstOrNull()
        if (firstSms != null && _transactionDraft.value.smsId == null) {
          startEditSmsTransaction(firstSms)
        } else {
          _transactionDraft.value = _transactionDraft.value.copy(mode = TransactionFormMode.SMS_EDIT)
        }
      }
    }
  }

  fun saveTransactionFromForm(
    mode: TransactionFormMode,
    transactionId: String?,
    smsId: String?,
    type: TransactionType,
    name: String,
    amount: Double,
    date: String,
    time: String,
    note: String,
    toastText: String,
  ) {
    viewModelScope.launch {
      val result = if (mode == TransactionFormMode.SMS_EDIT && smsId != null) {
        val sms = pendingSmsMessages.value.firstOrNull { it.id == smsId }
        if (sms != null) {
          repository.confirmSmsAsTransaction(
            sms = sms,
            overrideName = name,
            overrideType = type.value,
            overrideAmount = amount,
            overrideDate = date,
            overrideTime = time,
            overrideNote = note,
          )
        } else {
          repository.saveTransaction(null, name, type.value, amount, date, time, note)
        }
      } else {
        repository.saveTransaction(
          id = if (mode == TransactionFormMode.EDIT) transactionId else null,
          name = name,
          type = type.value,
          amount = amount,
          date = date,
          time = time,
          note = note,
        )
      }
      result.fold(
        onSuccess = {
          showToast(toastText)
          pushChangesToDriveInBackground()
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to save transaction") },
      )
    }
  }

  fun deleteTransaction(id: String, toastText: String) {
    viewModelScope.launch {
      repository.deleteTransaction(id).fold(
        onSuccess = {
          showToast(toastText)
          pushChangesToDriveInBackground()
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to delete transaction") },
      )
    }
  }

  fun confirmSms(sms: SmsMessageEntity, toastText: String) {
    viewModelScope.launch {
      repository.confirmSmsAsTransaction(sms).fold(
        onSuccess = {
          showToast(toastText)
          pushChangesToDriveInBackground()
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to confirm SMS") },
      )
    }
  }

  fun ignoreSms(smsId: String, toastText: String) {
    viewModelScope.launch {
      repository.ignoreSms(smsId).fold(
        onSuccess = {
          showToast(toastText)
          pushChangesToDriveInBackground()
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to ignore SMS") },
      )
    }
  }

  fun refreshSmsPermissionStatus() {
    _hasReadSmsPermission.value = repository.hasReadSmsPermission()
  }

  fun scanSmsInbox(onResult: (Int) -> Unit) {
    viewModelScope.launch {
      _hasReadSmsPermission.value = repository.hasReadSmsPermission()
      repository.scanForNewSms().fold(
        onSuccess = { newCount ->
          onResult(newCount)
          if (newCount > 0) {
            pushChangesToDriveInBackground()
          }
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "SMS scan failed") },
      )
    }
  }

  fun verifyPin(enteredPin: String): Boolean {
    return PinHasher.hash(enteredPin) == userProfile.value.pinHash
  }

  fun updateProfile(fullName: String, email: String, toastText: String) {
    viewModelScope.launch {
      repository.updateProfile(fullName, email).fold(
        onSuccess = {
          showToast(toastText)
          pushChangesToDriveInBackground()
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to update profile") },
      )
    }
  }

  fun updatePin(newPin: String) {
    viewModelScope.launch {
      repository.updatePin(newPin).fold(
        onSuccess = { pushChangesToDriveInBackground() },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to update PIN") },
      )
    }
  }

  fun setHideBalanceByDefault(hide: Boolean) {
    viewModelScope.launch {
      _isBalanceVisible.value = !hide
      repository.setHideBalanceByDefault(hide).fold(
        onSuccess = { pushChangesToDriveInBackground() },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to update preference") },
      )
    }
  }

  fun updateCurrency(currency: AppCurrency, toastText: String) {
    viewModelScope.launch {
      repository.updateCurrency(currency.code).fold(
        onSuccess = {
          showToast(toastText)
          pushChangesToDriveInBackground()
        },
        onFailure = { err -> showToast(err.localizedMessage ?: "Failed to update currency") },
      )
    }
  }

  fun saveResendApiKey(apiKey: String, toastText: String) {
    resendApiKeyStore.setApiKey(apiKey)
    showToast(toastText)
  }

  fun clearResendApiKey(toastText: String) {
    resendApiKeyStore.clearApiKey()
    showToast(toastText)
  }

  fun resetEmailSendState() {
    _emailSendState.value = EmailSendState.Idle
  }

  fun getExportTransactions(includeAll: Boolean): List<TransactionEntity> {
    return if (includeAll) {
      allTransactions.value
    } else {
      transactionsUiState.value.groupedTransactions.values.flatten()
    }
  }

  fun buildExportReport(includeAll: Boolean): Pair<String, ByteArray> {
    val txs = getExportTransactions(includeAll)
    val periodLabel = if (includeAll) {
      "All Transactions"
    } else {
      transactionsUiState.value.periodFilter.label
    }
    val currency = AppCurrency.fromCode(userProfile.value.currencyCode)
    val bytes = ExcelWorkbookGenerator.generateTransactionsXlsx(
      accountHolderName = userProfile.value.fullName,
      periodLabel = periodLabel,
      transactions = txs,
      currencyCode = currency.code,
    )
    val scopeTag = if (includeAll) "All" else transactionsUiState.value.periodFilter.name.lowercase()
    val fileName = "Ledgerly_${scopeTag}_${Formatters.todayDateString()}.xlsx"
    return fileName to bytes
  }

  fun sendExcelReportByEmail(
    recipientEmail: String,
    includeAll: Boolean,
    successMessageTemplate: String,
  ) {
    if (_emailSendState.value is EmailSendState.Sending) return
    val cleanEmail = recipientEmail.trim()
    viewModelScope.launch {
      _emailSendState.value = EmailSendState.Sending
      val txs = getExportTransactions(includeAll)
      val periodLabel = if (includeAll) {
        "All Transactions"
      } else {
        transactionsUiState.value.periodFilter.label
      }
      val currency = AppCurrency.fromCode(userProfile.value.currencyCode)
      val (fileName, bytes) = withContext(Dispatchers.Default) {
        buildExportReport(includeAll)
      }
      val result = emailService.sendExcelReport(
        recipientEmail = cleanEmail,
        accountHolderName = userProfile.value.fullName,
        periodLabel = periodLabel,
        transactions = txs,
        xlsxBytes = bytes,
        fileName = fileName,
        apiKeyOverride = resendApiKeyStore.getApiKey(),
        currency = currency,
      )
      _emailSendState.value = result.fold(
        onSuccess = {
          EmailSendState.Success(String.format(successMessageTemplate, cleanEmail))
        },
        onFailure = { err ->
          EmailSendState.Error(err.message ?: "Failed to send email.")
        },
      )
    }
  }
}

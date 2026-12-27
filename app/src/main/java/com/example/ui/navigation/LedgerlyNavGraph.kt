package com.example.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.export.ResendEmailService
import com.example.data.local.AppCurrency
import com.example.data.repository.DriveSyncStatus
import com.example.ui.components.BalancePinUnlockDialog
import com.example.ui.components.ExportLedgerDialog
import com.example.ui.components.LedgerlyBottomNavBar
import com.example.ui.components.LedgerlyToast
import com.example.ui.components.MainTab
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImportSmsScreen
import com.example.ui.screens.PinSignInScreen
import com.example.ui.screens.ResetPinScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.viewmodel.LedgerViewModel

object LedgerlyRoutes {
  const val ROUTE_PIN_SIGN_IN = "pin_sign_in"
  const val ROUTE_RESET_PIN = "reset_pin"
  const val ROUTE_HOME = "home"
  const val ROUTE_TRANSACTIONS = "transactions"
  const val ROUTE_IMPORT_SMS = "import_sms"
  const val ROUTE_ACCOUNT = "account"
  const val ROUTE_ADD_EDIT_TRANSACTION = "add_edit_transaction"
}

@Composable
fun LedgerlyApp(
  viewModel: LedgerViewModel,
  isDarkTheme: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
  onRequestDriveSync: () -> Unit,
  onSignOutGoogle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: LedgerlyRoutes.ROUTE_PIN_SIGN_IN
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var isUnlocked by rememberSaveable { mutableStateOf(false) }
  var showExportDialog by rememberSaveable { mutableStateOf(false) }
  var exportDefaultIncludeAll by rememberSaveable { mutableStateOf(false) }
  var showBalancePinDialog by rememberSaveable { mutableStateOf(false) }

  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val dashboardState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
  val transactionsState by viewModel.transactionsUiState.collectAsStateWithLifecycle()
  val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
  val pendingSms by viewModel.pendingSmsMessages.collectAsStateWithLifecycle()
  val hasSmsPermission by viewModel.hasReadSmsPermission.collectAsStateWithLifecycle()
  val draft by viewModel.transactionDraft.collectAsStateWithLifecycle()
  val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
  val emailSendState by viewModel.emailSendState.collectAsStateWithLifecycle()
  val resendApiKey by viewModel.resendApiKey.collectAsStateWithLifecycle()
  val driveSyncStatus by viewModel.driveSyncStatus.collectAsStateWithLifecycle()
  val needsDriveBanner = isUnlocked && driveSyncStatus is DriveSyncStatus.NeedsPermission

  val mainTabsRoutes = setOf(
    LedgerlyRoutes.ROUTE_HOME,
    LedgerlyRoutes.ROUTE_TRANSACTIONS,
    LedgerlyRoutes.ROUTE_IMPORT_SMS,
    LedgerlyRoutes.ROUTE_ACCOUNT,
  )
  val showBottomBar = isUnlocked && currentRoute in mainTabsRoutes
  val activeTab = when (currentRoute) {
    LedgerlyRoutes.ROUTE_TRANSACTIONS -> MainTab.TRANSACTIONS
    LedgerlyRoutes.ROUTE_IMPORT_SMS -> MainTab.IMPORT_SMS
    LedgerlyRoutes.ROUTE_ACCOUNT -> MainTab.ACCOUNT
    else -> MainTab.HOME
  }

  val toastSmsConfirmed = stringResource(R.string.toast_sms_confirmed)
  val toastSmsIgnored = stringResource(R.string.toast_sms_ignored)
  val toastScanNoNew = stringResource(R.string.toast_scan_no_new)
  val toastProfileUpdated = stringResource(R.string.toast_profile_updated)
  val toastAppLocked = stringResource(R.string.toast_app_locked)
  val toastResendKeySaved = stringResource(R.string.toast_resend_key_saved)
  val toastResendKeyCleared = stringResource(R.string.toast_resend_key_cleared)
  val currencyToastTemplate = stringResource(R.string.toast_currency_updated)
  val emailSentTemplate = stringResource(R.string.email_sent_success_template)
  val activeCurrency = AppCurrency.fromCode(userProfile.currencyCode)

  fun lockApplication(showToast: Boolean) {
    showExportDialog = false
    showBalancePinDialog = false
    viewModel.hideBalance()
    isUnlocked = false
    if (showToast) {
      viewModel.showToast(toastAppLocked)
    }
    val dest = navController.currentDestination?.route
    if (dest != LedgerlyRoutes.ROUTE_PIN_SIGN_IN) {
      navController.navigate(LedgerlyRoutes.ROUTE_PIN_SIGN_IN) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
      }
    }
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP && context.findHostActivity()?.isChangingConfigurations != true) {
        if (isUnlocked) {
          lockApplication(showToast = false)
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  fun navigateToTab(tab: MainTab) {
    val targetRoute = when (tab) {
      MainTab.HOME -> LedgerlyRoutes.ROUTE_HOME
      MainTab.TRANSACTIONS -> LedgerlyRoutes.ROUTE_TRANSACTIONS
      MainTab.IMPORT_SMS -> LedgerlyRoutes.ROUTE_IMPORT_SMS
      MainTab.ACCOUNT -> LedgerlyRoutes.ROUTE_ACCOUNT
    }
    navController.navigate(targetRoute) {
      popUpTo(LedgerlyRoutes.ROUTE_HOME) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
      bottomBar = {
        if (showBottomBar) {
          LedgerlyBottomNavBar(
            currentTab = activeTab,
            pendingSmsCount = pendingSms.size,
            onSelectTab = ::navigateToTab,
            onAddTransactionClick = {
              viewModel.startCreateTransaction()
              navController.navigate(LedgerlyRoutes.ROUTE_ADD_EDIT_TRANSACTION)
            },
          )
        }
      },
    ) { innerPadding ->
      Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = needsDriveBanner) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = innerPadding.calculateTopPadding(), start = 16.dp, end = 16.dp),
            shape = MaterialTheme.shapes.medium,
          ) {
            Row(
              modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.CloudUpload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.drive_connect_banner),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              TextButton(onClick = onRequestDriveSync) {
                Text(
                  text = stringResource(R.string.drive_connect_btn),
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = LedgerlyRoutes.ROUTE_PIN_SIGN_IN,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
          composable(LedgerlyRoutes.ROUTE_PIN_SIGN_IN) {
            PinSignInScreen(
              userProfile = userProfile,
              onVerifyPin = { pin -> viewModel.verifyPin(pin) },
              onUnlocked = {
                isUnlocked = true
                viewModel.syncVisibilityWithDefaultPreference()
                navController.navigate(LedgerlyRoutes.ROUTE_HOME) {
                  popUpTo(LedgerlyRoutes.ROUTE_PIN_SIGN_IN) { inclusive = true }
                }
              },
              onNavigateToResetPin = {
                navController.navigate(LedgerlyRoutes.ROUTE_RESET_PIN)
              },
              onSignOutGoogle = onSignOutGoogle,
            )
          }

          composable(LedgerlyRoutes.ROUTE_RESET_PIN) {
            ResetPinScreen(
              onVerifyCurrentPin = { pin -> viewModel.verifyPin(pin) },
              onUpdatePin = { newPin -> viewModel.updatePin(newPin) },
              onBack = { navController.popBackStack() },
            )
          }

          composable(LedgerlyRoutes.ROUTE_HOME) {
            HomeDashboardScreen(
              uiState = dashboardState,
              isDarkTheme = isDarkTheme,
              onToggleDarkMode = onToggleDarkMode,
              onHideBalance = { viewModel.hideBalance() },
              onRequestUnlockBalance = { showBalancePinDialog = true },
              onImportSmsClick = { navigateToTab(MainTab.IMPORT_SMS) },
              onAddManualEntryClick = {
                viewModel.startCreateTransaction()
                navController.navigate(LedgerlyRoutes.ROUTE_ADD_EDIT_TRANSACTION)
              },
              onPeriodFilterSelected = { viewModel.setDashboardPeriodFilter(it) },
              onCustomRangeChanged = { s, e -> viewModel.setDashboardCustomRange(s, e) },
              onViewAllTransactionsClick = { navigateToTab(MainTab.TRANSACTIONS) },
              onEditTransactionClick = { tx ->
                viewModel.startEditTransaction(tx)
                navController.navigate(LedgerlyRoutes.ROUTE_ADD_EDIT_TRANSACTION)
              },
              onAccountAvatarClick = { navigateToTab(MainTab.ACCOUNT) },
              modifier = Modifier.padding(top = if (!needsDriveBanner) innerPadding.calculateTopPadding() else 0.dp),
            )
          }

          composable(LedgerlyRoutes.ROUTE_TRANSACTIONS) {
            TransactionsScreen(
              uiState = transactionsState,
              onPeriodFilterSelected = { viewModel.setTransactionsPeriodFilter(it) },
              onCustomRangeChanged = { s, e -> viewModel.setTransactionsCustomRange(s, e) },
              onEditTransactionClick = { tx ->
                viewModel.startEditTransaction(tx)
                navController.navigate(LedgerlyRoutes.ROUTE_ADD_EDIT_TRANSACTION)
              },
              onExportClick = {
                exportDefaultIncludeAll = false
                showExportDialog = true
              },
              modifier = Modifier.padding(top = if (!needsDriveBanner) innerPadding.calculateTopPadding() else 0.dp),
            )
          }

          composable(LedgerlyRoutes.ROUTE_IMPORT_SMS) {
            val resources = LocalContext.current.resources
            ImportSmsScreen(
              pendingSms = pendingSms,
              hasReadSmsPermission = hasSmsPermission,
              currency = activeCurrency,
              onPermissionResult = { viewModel.refreshSmsPermissionStatus() },
              onScanClick = {
                viewModel.scanSmsInbox { count ->
                  val msg = if (count > 0) {
                    resources.getString(R.string.toast_scan_found_new, count)
                  } else {
                    toastScanNoNew
                  }
                  viewModel.showToast(msg)
                }
              },
              onIgnoreSms = { sms -> viewModel.ignoreSms(sms.id, toastSmsIgnored) },
              onEditSms = { sms ->
                viewModel.startEditSmsTransaction(sms)
                navController.navigate(LedgerlyRoutes.ROUTE_ADD_EDIT_TRANSACTION)
              },
              onConfirmSms = { sms -> viewModel.confirmSms(sms, toastSmsConfirmed) },
              modifier = Modifier.padding(top = if (!needsDriveBanner) innerPadding.calculateTopPadding() else 0.dp),
            )
          }

          composable(LedgerlyRoutes.ROUTE_ACCOUNT) {
            AccountScreen(
              userProfile = userProfile,
              resendApiKey = resendApiKey,
              onSaveResendApiKey = { key ->
                viewModel.saveResendApiKey(key, toastResendKeySaved)
              },
              onClearResendApiKey = {
                viewModel.clearResendApiKey(toastResendKeyCleared)
              },
              driveSyncStatus = driveSyncStatus,
              onSyncDriveClick = onRequestDriveSync,
              isDarkTheme = isDarkTheme,
              onToggleDarkMode = onToggleDarkMode,
              hasReadSmsPermission = hasSmsPermission,
              onPermissionResult = { viewModel.refreshSmsPermissionStatus() },
              onSaveProfile = { name, email ->
                viewModel.updateProfile(name, email, toastProfileUpdated)
              },
              onOpenExportClick = {
                exportDefaultIncludeAll = true
                showExportDialog = true
              },
              onNavigateToResetPin = {
                navController.navigate(LedgerlyRoutes.ROUTE_RESET_PIN)
              },
              onToggleHideBalanceByDefault = { hide ->
                viewModel.setHideBalanceByDefault(hide)
              },
              onSelectCurrency = { currency ->
                viewModel.updateCurrency(currency, String.format(currencyToastTemplate, currency.shortLabel()))
              },
              onLockApplication = {
                lockApplication(showToast = true)
              },
              onSignOutGoogle = onSignOutGoogle,
              modifier = Modifier.padding(top = if (!needsDriveBanner) innerPadding.calculateTopPadding() else 0.dp),
            )
          }

          composable(LedgerlyRoutes.ROUTE_ADD_EDIT_TRANSACTION) {
            AddEditTransactionScreen(
              draft = draft,
              currency = activeCurrency,
              onSwitchMode = { mode -> viewModel.switchDraftMode(mode) },
              onSave = { mode, txId, smsId, type, name, amount, date, time, note, toast ->
                viewModel.saveTransactionFromForm(
                  mode = mode,
                  transactionId = txId,
                  smsId = smsId,
                  type = type,
                  name = name,
                  amount = amount,
                  date = date,
                  time = time,
                  note = note,
                  toastText = toast,
                )
              },
              onDelete = { txId, toast ->
                viewModel.deleteTransaction(txId, toast)
              },
              onBack = { navController.popBackStack() },
            )
          }
        }
      }
    }

    if (showExportDialog) {
      ExportLedgerDialog(
        defaultEmail = userProfile.email,
        hasResendApiKey = ResendEmailService.resolveApiKey(resendApiKey) != null,
        filteredCount = transactionsState.totalFilteredCount,
        allCount = allTransactions.size,
        defaultIncludeAll = exportDefaultIncludeAll,
        emailSendState = emailSendState,
        onBuildExcelReport = { includeAll -> viewModel.buildExportReport(includeAll) },
        onSendEmail = { recipient, includeAll ->
          viewModel.sendExcelReportByEmail(
            recipientEmail = recipient,
            includeAll = includeAll,
            successMessageTemplate = emailSentTemplate,
          )
        },
        onResetEmailState = { viewModel.resetEmailSendState() },
        onShowToast = { msg -> viewModel.showToast(msg) },
        onDismiss = { showExportDialog = false },
      )
    }

    if (showBalancePinDialog) {
      BalancePinUnlockDialog(
        pinLength = userProfile.pinLength,
        isUsingDefaultPin = viewModel.isUsingDefaultPin(),
        onVerifyPin = { pin -> viewModel.verifyPin(pin) },
        onUnlocked = {
          viewModel.unlockBalance()
          showBalancePinDialog = false
        },
        onDismiss = { showBalancePinDialog = false },
      )
    }

    LedgerlyToast(
      message = toastMessage,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = if (showBottomBar) 96.dp else 0.dp),
    )
  }
}

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findHostActivity()
  else -> null
}

package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalVaultStore
import com.example.data.local.ResendApiKeyStore
import com.example.data.remote.GoogleDriveAppDataClient
import com.example.data.repository.LedgerRepository
import com.example.data.sms.SmsInboxScanner
import com.example.ui.auth.DriveAuthorizationResult
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.extractDriveAccessTokenFromIntent
import com.example.ui.auth.requestDriveAppDataAuthorization
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.navigation.LedgerlyApp
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.theme.ThemePreferenceStore
import com.example.ui.viewmodel.LedgerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val context = LocalContext.current
      val themeStore = remember(context) { ThemePreferenceStore(context) }
      val themeMode by themeStore.themeMode.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      val view = LocalView.current
      if (!view.isInEditMode) {
        SideEffect {
          val window = (view.context as? Activity)?.window ?: return@SideEffect
          val controller = WindowCompat.getInsetsController(window, view)
          controller.isAppearanceLightStatusBars = !useDarkTheme
          controller.isAppearanceLightNavigationBars = !useDarkTheme
        }
      }

      LedgerlyTheme(darkTheme = useDarkTheme) {
        LedgerlyRoot(
          isDarkTheme = useDarkTheme,
          onToggleDarkMode = { enabled ->
            themeStore.setThemeMode(if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
          },
        )
      }
    }
  }
}

@Composable
private fun LedgerlyRoot(
  isDarkTheme: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
) {
  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser
  val context = LocalContext.current
  val resendApiKeyStore = remember(context) { ResendApiKeyStore(context) }

  if (user == null) {
    GoogleAuthScreen(
      resendApiKeyStore = resendApiKeyStore,
      onAuthSuccess = {},
    )
  } else {
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    key(user.uid) {
      val ledgerViewModel: LedgerViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val repository = LedgerRepository(
              localStore = LocalVaultStore(app),
              driveClient = GoogleDriveAppDataClient(),
              smsScanner = SmsInboxScanner(app),
              currentUserId = user.uid,
              googleDisplayName = user.displayName,
              googleEmail = user.email,
            )
            LedgerViewModel(
              repository = repository,
              resendApiKeyStore = resendApiKeyStore,
              currentUserId = user.uid,
              googleDisplayName = user.displayName,
              googleEmail = user.email,
              requestDriveAuth = { requestDriveAppDataAuthorization(app) },
            )
          }
        },
      )

      val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
      ) { activityResult ->
        val token = if (activityResult.resultCode == Activity.RESULT_OK) {
          extractDriveAccessTokenFromIntent(context, activityResult.data)
        } else {
          null
        }
        if (!token.isNullOrBlank()) {
          ledgerViewModel.syncWithDriveToken(token, isInitialSync = true)
        } else {
          ledgerViewModel.onDriveConsentDeclined()
        }
      }

      fun triggerDriveAuthAndSync(isInitial: Boolean, promptIfNeeded: Boolean) {
        scope.launch {
          when (val authRes = requestDriveAppDataAuthorization(context)) {
            is DriveAuthorizationResult.Authorized -> {
              ledgerViewModel.syncWithDriveToken(authRes.accessToken, isInitialSync = isInitial)
            }
            is DriveAuthorizationResult.NeedsConsent -> {
              if (promptIfNeeded) {
                driveConsentLauncher.launch(
                  IntentSenderRequest.Builder(authRes.pendingIntent.intentSender).build(),
                )
              } else {
                ledgerViewModel.onDriveConsentDeclined()
              }
            }
            is DriveAuthorizationResult.Error -> {
              ledgerViewModel.onDriveConsentDeclined()
            }
          }
        }
      }

      LaunchedEffect(user.uid) {
        triggerDriveAuthAndSync(isInitial = true, promptIfNeeded = false)
      }

      LedgerlyApp(
        viewModel = ledgerViewModel,
        isDarkTheme = isDarkTheme,
        onToggleDarkMode = onToggleDarkMode,
        onRequestDriveSync = { triggerDriveAuthAndSync(isInitial = false, promptIfNeeded = true) },
        onSignOutGoogle = {
          signOutFromGoogle(
            credentialManager = credentialManager,
            scope = scope,
          )
        },
      )
    }
  }
}

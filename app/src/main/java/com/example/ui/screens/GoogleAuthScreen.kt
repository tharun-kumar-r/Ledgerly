package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ResendApiKeyStore
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.ledgerlyOutlinedTextFieldColors
import com.example.ui.components.ledgerlySupportingText

@Composable
fun GoogleAuthScreen(
  resendApiKeyStore: ResendApiKeyStore,
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val storedResendKey by resendApiKeyStore.apiKey.collectAsStateWithLifecycle()
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  var expandResendSetup by remember { mutableStateOf(false) }
  var resendKeyInput by remember(storedResendKey) { mutableStateOf(storedResendKey) }
  var showResendKey by remember { mutableStateOf(false) }
  var resendKeyError by remember { mutableStateOf<String?>(null) }
  var keySavedNotice by remember { mutableStateOf(false) }
  val resendKeyEmptyError = stringResource(R.string.resend_key_empty_error)
  val resendHelperText = stringResource(R.string.resend_key_helper)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface)
      .statusBarsPadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 520.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        modifier = Modifier.size(64.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.AccountBalanceWallet,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.auth_cloud_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(28.dp))

      Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.CloudDone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = stringResource(R.string.auth_simple_note),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

          // Optional manual Resend API key during App Setup
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { expandResendSetup = !expandResendSetup }
                .testTag("setup_resend_key_toggle"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Key,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
                Column {
                  Text(
                    text = stringResource(R.string.resend_key_setup_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = if (ResendApiKeyStore.isUsableKey(storedResendKey)) {
                      stringResource(R.string.resend_key_status_set, ResendApiKeyStore.maskedPreview(storedResendKey))
                    } else {
                      stringResource(R.string.resend_key_setup_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                  Text(
                    text = stringResource(
                      if (ResendApiKeyStore.isUsableKey(storedResendKey)) {
                        R.string.resend_key_chip_set
                      } else {
                        R.string.resend_key_chip_optional
                      },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Icon(
                  imageVector = if (expandResendSetup) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            AnimatedVisibility(visible = expandResendSetup) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = resendKeyInput,
                  onValueChange = {
                    resendKeyInput = it
                    resendKeyError = null
                    keySavedNotice = false
                  },
                  label = { Text(stringResource(R.string.resend_key_label)) },
                  placeholder = { Text(stringResource(R.string.resend_key_placeholder)) },
                  isError = resendKeyError != null,
                  supportingText = ledgerlySupportingText(
                    errorMessage = resendKeyError,
                    helperText = resendHelperText,
                  ),
                  singleLine = true,
                  visualTransformation = if (showResendKey) {
                    VisualTransformation.None
                  } else {
                    PasswordVisualTransformation()
                  },
                  trailingIcon = {
                    IconButton(onClick = { showResendKey = !showResendKey }) {
                      Icon(
                        imageVector = if (showResendKey) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = stringResource(
                          if (showResendKey) R.string.cd_hide_api_key else R.string.cd_show_api_key,
                        ),
                      )
                    }
                  },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                  shape = MaterialTheme.shapes.medium,
                  colors = ledgerlyOutlinedTextFieldColors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_resend_key_input"),
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                ) {
                  if (ResendApiKeyStore.isUsableKey(storedResendKey)) {
                    TextButton(
                      onClick = {
                        resendApiKeyStore.clearApiKey()
                        resendKeyInput = ""
                        resendKeyError = null
                        keySavedNotice = false
                      },
                      modifier = Modifier.testTag("setup_resend_key_clear"),
                    ) {
                      Text(stringResource(R.string.resend_key_clear_btn))
                    }
                  }
                  TextButton(
                    onClick = {
                      val trimmed = resendKeyInput.trim()
                      if (!ResendApiKeyStore.isUsableKey(trimmed)) {
                        resendKeyError = resendKeyEmptyError
                        keySavedNotice = false
                      } else {
                        resendKeyError = null
                        resendApiKeyStore.setApiKey(trimmed)
                        keySavedNotice = true
                      }
                    },
                    modifier = Modifier.testTag("setup_resend_key_save"),
                  ) {
                    Text(stringResource(R.string.resend_key_save_btn))
                  }
                }
                if (keySavedNotice) {
                  Text(
                    text = stringResource(R.string.toast_resend_key_saved),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }

          AnimatedVisibility(visible = errorMessage != null) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Error,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = errorMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          Button(
            onClick = {
              val pendingKey = resendKeyInput.trim()
              if (pendingKey.isNotEmpty()) {
                resendApiKeyStore.setApiKey(pendingKey)
              }
              errorMessage = null
              isSigningIn = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isSigningIn = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isSigningIn = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = {
                  isSigningIn = false
                },
              )
            },
            enabled = !isSigningIn,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("google_sign_in_button"),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.auth_signing_in),
                style = MaterialTheme.typography.labelLarge,
              )
            } else {
              Text(
                text = stringResource(R.string.sign_in_with_google),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.AppCurrency
import com.example.data.local.ResendApiKeyStore
import com.example.data.local.UserProfileState
import com.example.data.repository.DriveSyncStatus
import com.example.ui.components.ledgerlyOutlinedTextFieldColors
import com.example.ui.components.ledgerlySupportingText
import com.example.ui.theme.LedgerlyTheme
import com.example.util.Formatters

@Composable
fun AccountScreen(
  userProfile: UserProfileState,
  resendApiKey: String,
  onSaveResendApiKey: (String) -> Unit,
  onClearResendApiKey: () -> Unit,
  driveSyncStatus: DriveSyncStatus,
  onSyncDriveClick: () -> Unit,
  isDarkTheme: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
  hasReadSmsPermission: Boolean,
  onPermissionResult: (Boolean) -> Unit,
  onSaveProfile: (String, String) -> Unit,
  onOpenExportClick: () -> Unit,
  onNavigateToResetPin: () -> Unit,
  onToggleHideBalanceByDefault: (Boolean) -> Unit,
  onSelectCurrency: (AppCurrency) -> Unit,
  onLockApplication: () -> Unit,
  onSignOutGoogle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ledgerColors = LedgerlyTheme.colors
  var editingProfile by remember { mutableStateOf(false) }
  var nameInput by remember(userProfile.fullName) { mutableStateOf(userProfile.fullName) }
  var profileError by remember { mutableStateOf<String?>(null) }

  var editingResendKey by remember { mutableStateOf(false) }
  var resendKeyInput by remember(resendApiKey) { mutableStateOf(resendApiKey) }
  var showResendKey by remember { mutableStateOf(false) }
  var resendKeyError by remember { mutableStateOf<String?>(null) }
  var showCurrencyDialog by remember { mutableStateOf(false) }
  val selectedCurrency = remember(userProfile.currencyCode) {
    AppCurrency.fromCode(userProfile.currencyCode)
  }

  val nameErrorText = stringResource(R.string.signup_name_error)
  val resendKeyEmptyError = stringResource(R.string.resend_key_empty_error)

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    onPermissionResult(granted)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      // Top Header
      item {
        Column {
          Text(
            text = stringResource(R.string.profile_preferences_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.account_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      // A. User Profile Card + Inline Edit Form
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                Surface(
                  modifier = Modifier.size(48.dp),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = Formatters.initialsFromName(userProfile.fullName),
                      style = MaterialTheme.typography.titleMedium,
                    )
                  }
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = userProfile.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("account_profile_name"),
                  )
                  Text(
                    text = userProfile.email.ifBlank { stringResource(R.string.email_not_set) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("account_profile_email"),
                  )
                  val syncStatusLabel = when (driveSyncStatus) {
                    is DriveSyncStatus.Synced, DriveSyncStatus.Idle -> stringResource(R.string.cloud_sync_active)
                    DriveSyncStatus.Syncing -> stringResource(R.string.cloud_sync_syncing)
                    DriveSyncStatus.NeedsPermission -> stringResource(R.string.cloud_sync_needs_permission)
                    is DriveSyncStatus.PendingSync -> stringResource(R.string.cloud_sync_pending)
                  }
                  val syncStatusColor = when (driveSyncStatus) {
                    is DriveSyncStatus.Synced, DriveSyncStatus.Idle -> ledgerColors.credit
                    DriveSyncStatus.Syncing -> MaterialTheme.colorScheme.onSurfaceVariant
                    DriveSyncStatus.NeedsPermission, is DriveSyncStatus.PendingSync -> MaterialTheme.colorScheme.error
                  }
                  Text(
                    text = syncStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = syncStatusColor,
                  )
                }
              }

              Surface(
                onClick = {
                  nameInput = userProfile.fullName
                  profileError = null
                  editingProfile = !editingProfile
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_edit_profile"),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Text(
                    text = stringResource(R.string.edit_btn),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          AnimatedVisibility(visible = editingProfile) {
            Surface(
              shape = MaterialTheme.shapes.extraLarge,
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = stringResource(R.string.full_name_label),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                  value = nameInput,
                  onValueChange = {
                    nameInput = it
                    profileError = null
                  },
                  isError = profileError != null,
                  supportingText = ledgerlySupportingText(errorMessage = profileError),
                  trailingIcon = if (profileError != null) {
                    {
                      Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  } else {
                    null
                  },
                  singleLine = true,
                  shape = MaterialTheme.shapes.medium,
                  colors = ledgerlyOutlinedTextFieldColors(),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_name_input"),
                )

                Text(
                  text = stringResource(R.string.email_label),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                  value = userProfile.email,
                  onValueChange = {},
                  readOnly = true,
                  enabled = false,
                  placeholder = { Text(stringResource(R.string.email_placeholder)) },
                  supportingText = {
                    Text(stringResource(R.string.email_locked_helper))
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Outlined.Email,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp),
                    )
                  },
                  trailingIcon = {
                    Icon(
                      imageVector = Icons.Outlined.Lock,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                  singleLine = true,
                  shape = MaterialTheme.shapes.medium,
                  colors = OutlinedTextFieldDefaults.colors(
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    disabledSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_email_input"),
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                ) {
                  Surface(
                    onClick = {
                      profileError = null
                      editingProfile = false
                    },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.heightIn(min = 48.dp),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                      Text(
                        text = stringResource(R.string.cancel_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.size(8.dp))
                  Surface(
                    onClick = {
                      val trimmedName = nameInput.trim()
                      if (trimmedName.isEmpty()) {
                        profileError = nameErrorText
                      } else {
                        onSaveProfile(trimmedName, userProfile.email)
                        editingProfile = false
                      }
                    },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("save_name_button"),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                      Text(
                        text = stringResource(R.string.save_profile_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // B. Security Section
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.security_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clickable(onClick = onNavigateToResetPin)
                  .padding(horizontal = 16.dp, vertical = 14.dp)
                  .testTag("change_reset_pin_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Pin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.change_or_reset_pin),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Icon(
                  imageVector = Icons.Filled.ChevronRight,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = stringResource(R.string.hide_balance_by_default),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(R.string.hide_balance_subtitle),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = userProfile.hideBalanceByDefault,
                  onCheckedChange = onToggleHideBalanceByDefault,
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                  ),
                  modifier = Modifier.testTag("toggle_hide_balance_default"),
                )
              }
            }
          }
        }
      }

      // C. Preferences Section
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.preferences_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = stringResource(R.string.dark_mode_label),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(R.string.dark_mode_subtitle),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = isDarkTheme,
                  onCheckedChange = onToggleDarkMode,
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                  ),
                  modifier = Modifier.testTag("toggle_dark_mode"),
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clickable(onClick = onSyncDriveClick)
                  .padding(horizontal = 16.dp, vertical = 12.dp)
                  .testTag("account_drive_sync_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = stringResource(R.string.drive_sync_row_title),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = when (driveSyncStatus) {
                        is DriveSyncStatus.Synced, DriveSyncStatus.Idle -> stringResource(R.string.cloud_sync_active)
                        DriveSyncStatus.Syncing -> stringResource(R.string.cloud_sync_syncing)
                        DriveSyncStatus.NeedsPermission -> stringResource(R.string.cloud_sync_needs_permission)
                        is DriveSyncStatus.PendingSync -> stringResource(R.string.cloud_sync_pending)
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                  Text(
                    text = stringResource(
                      if (driveSyncStatus is DriveSyncStatus.NeedsPermission) {
                        R.string.drive_connect_btn
                      } else {
                        R.string.drive_sync_row_action
                      },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clickable(onClick = onOpenExportClick)
                  .padding(horizontal = 16.dp, vertical = 12.dp)
                  .testTag("account_export_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.FileDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = stringResource(R.string.export_account_row_title),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(R.string.export_account_row_subtitle),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Icon(
                  imageVector = Icons.Filled.ChevronRight,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              // Manual Resend API Key row + inline editor
              val hasSavedKey = ResendApiKeyStore.isUsableKey(resendApiKey)
              Column {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable {
                      resendKeyInput = resendApiKey
                      resendKeyError = null
                      editingResendKey = !editingResendKey
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("account_resend_key_row"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Key,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.size(20.dp),
                    )
                    Column {
                      Text(
                        text = stringResource(R.string.resend_key_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = if (hasSavedKey) {
                          stringResource(R.string.resend_key_status_set, ResendApiKeyStore.maskedPreview(resendApiKey))
                        } else {
                          stringResource(R.string.resend_key_status_missing)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  Surface(
                    shape = CircleShape,
                    color = if (hasSavedKey) ledgerColors.creditContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (hasSavedKey) ledgerColors.onCreditContainer else MaterialTheme.colorScheme.onSurface,
                  ) {
                    Text(
                      text = stringResource(
                        if (hasSavedKey) R.string.resend_key_chip_edit else R.string.resend_key_chip_add,
                      ),
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                }

                AnimatedVisibility(visible = editingResendKey) {
                  Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    val resendHelperText = stringResource(R.string.resend_key_helper)
                    OutlinedTextField(
                      value = resendKeyInput,
                      onValueChange = {
                        resendKeyInput = it
                        resendKeyError = null
                      },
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
                      colors = ledgerlyOutlinedTextFieldColors(),
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_resend_key_input"),
                    )

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.End,
                    ) {
                      if (hasSavedKey) {
                        Surface(
                          onClick = {
                            onClearResendApiKey()
                            resendKeyInput = ""
                            resendKeyError = null
                            editingResendKey = false
                          },
                          shape = MaterialTheme.shapes.medium,
                          color = ledgerColors.debitContainer,
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("account_resend_key_clear"),
                        ) {
                          Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                          ) {
                            Text(
                              text = stringResource(R.string.resend_key_clear_btn),
                              style = MaterialTheme.typography.labelMedium,
                              color = ledgerColors.onDebitContainer,
                            )
                          }
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                      }

                      Surface(
                        onClick = {
                          resendKeyError = null
                          editingResendKey = false
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.heightIn(min = 48.dp),
                      ) {
                        Box(
                          contentAlignment = Alignment.Center,
                          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                          Text(
                            text = stringResource(R.string.cancel_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                          )
                        }
                      }
                      Spacer(modifier = Modifier.size(8.dp))
                      Surface(
                        onClick = {
                          val trimmed = resendKeyInput.trim()
                          if (!ResendApiKeyStore.isUsableKey(trimmed)) {
                            resendKeyError = resendKeyEmptyError
                          } else {
                            onSaveResendApiKey(trimmed)
                            editingResendKey = false
                          }
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                          .heightIn(min = 48.dp)
                          .testTag("account_resend_key_save"),
                      ) {
                        Box(
                          contentAlignment = Alignment.Center,
                          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                          Text(
                            text = stringResource(R.string.resend_key_save_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                          )
                        }
                      }
                    }
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clickable { showCurrencyDialog = true }
                  .padding(horizontal = 16.dp, vertical = 14.dp)
                  .testTag("account_currency_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CurrencyExchange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = stringResource(R.string.currency_label),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "${selectedCurrency.displayName} (${selectedCurrency.code})",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                  ) {
                    Text(
                      text = selectedCurrency.shortLabel(),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                  Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .clickable(enabled = !hasReadSmsPermission) {
                    permissionLauncher.launch(Manifest.permission.READ_SMS)
                  }
                  .padding(horizontal = 16.dp, vertical = 12.dp)
                  .testTag("sms_permission_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Sms,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = stringResource(R.string.sms_read_permission_label),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = stringResource(R.string.sms_read_permission_subtitle),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Surface(
                  shape = CircleShape,
                  color = if (hasReadSmsPermission) ledgerColors.creditContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                  contentColor = if (hasReadSmsPermission) ledgerColors.onCreditContainer else MaterialTheme.colorScheme.onSurface,
                ) {
                  Text(
                    text = stringResource(
                      if (hasReadSmsPermission) R.string.permission_granted else R.string.permission_grant_action,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp)
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.about_ledgerly),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Text(
                  text = stringResource(R.string.app_version),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Lock Application & Sign Out Buttons
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onLockApplication,
            shape = MaterialTheme.shapes.extraLarge,
            colors = ButtonDefaults.buttonColors(
              containerColor = ledgerColors.debitContainer,
              contentColor = ledgerColors.onDebitContainer,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("btn_lock_app"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
              text = stringResource(R.string.lock_application_btn),
              style = MaterialTheme.typography.labelLarge,
            )
          }

          OutlinedButton(
            onClick = onSignOutGoogle,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("btn_sign_out_google"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Logout,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
              text = stringResource(R.string.sign_out_google_btn),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }

  if (showCurrencyDialog) {
    CurrencyPickerDialog(
      selectedCurrency = selectedCurrency,
      onSelectCurrency = { chosen ->
        showCurrencyDialog = false
        if (chosen != selectedCurrency) {
          onSelectCurrency(chosen)
        }
      },
      onDismiss = { showCurrencyDialog = false },
    )
  }
}

@Composable
private fun CurrencyPickerDialog(
  selectedCurrency: AppCurrency,
  onSelectCurrency: (AppCurrency) -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp)
        .testTag("currency_picker_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.select_currency_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.select_currency_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(AppCurrency.entries.size) { index ->
            val item = AppCurrency.entries[index]
            val isSelected = item == selectedCurrency
            Surface(
              onClick = { onSelectCurrency(item) },
              shape = MaterialTheme.shapes.large,
              color = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceContainerLow
              },
              border = if (isSelected) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
              } else {
                null
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("currency_option_${item.code}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Surface(
                    shape = CircleShape,
                    color = if (isSelected) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    contentColor = if (isSelected) {
                      MaterialTheme.colorScheme.onPrimary
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(36.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = item.symbol.trim(),
                        style = MaterialTheme.typography.labelMedium,
                      )
                    }
                  }
                  Column {
                    Text(
                      text = item.displayName,
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = item.code,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          Surface(
            onClick = onDismiss,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
              Text(
                text = stringResource(R.string.cancel_btn),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.export.ResendEmailService
import com.example.ui.components.ledgerlyOutlinedTextFieldColors
import com.example.ui.components.ledgerlySupportingText
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.viewmodel.EmailSendState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val XLSX_MIME_TYPE =
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@Composable
fun ExportLedgerDialog(
  defaultEmail: String,
  hasResendApiKey: Boolean,
  filteredCount: Int,
  allCount: Int,
  defaultIncludeAll: Boolean,
  emailSendState: EmailSendState,
  onBuildExcelReport: (includeAll: Boolean) -> Pair<String, ByteArray>,
  onSendEmail: (recipientEmail: String, includeAll: Boolean) -> Unit,
  onResetEmailState: () -> Unit,
  onShowToast: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val ledgerColors = LedgerlyTheme.colors
  val scope = rememberCoroutineScope()

  var includeAll by remember { mutableStateOf(defaultIncludeAll || filteredCount == 0) }
  var recipientEmail by remember(defaultEmail) { mutableStateOf(defaultEmail) }
  var localError by remember { mutableStateOf<String?>(null) }
  var emailFieldError by remember { mutableStateOf<String?>(null) }

  val selectedCount = if (includeAll) allCount else filteredCount
  val noEntriesError = stringResource(R.string.export_no_entries_error)
  val invalidEmailError = stringResource(R.string.signup_email_error)
  val excelSavedToast = stringResource(R.string.toast_excel_saved)
  val saveFailedMsg = stringResource(R.string.export_save_failed)
  val shareChooserTitle = stringResource(R.string.export_share_chooser_title)

  val createDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument(XLSX_MIME_TYPE),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val saved = withContext(Dispatchers.IO) {
          runCatching {
            val (_, bytes) = onBuildExcelReport(includeAll)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
              stream.write(bytes)
              stream.flush()
            } ?: error("Null output stream")
          }.isSuccess
        }
        if (saved) {
          onShowToast(excelSavedToast)
        } else {
          localError = saveFailedMsg
        }
      }
    }
  }

  LaunchedEffect(Unit) {
    onResetEmailState()
  }

  Dialog(
    onDismissRequest = {
      if (emailSendState !is EmailSendState.Sending) {
        onDismiss()
      }
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              modifier = Modifier.size(44.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.Description,
                  contentDescription = null,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            Column {
              Text(
                text = stringResource(R.string.export_ledger_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.export_ledger_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          IconButton(
            onClick = {
              if (emailSendState !is EmailSendState.Sending) onDismiss()
            },
            modifier = Modifier.testTag("btn_close_export_dialog"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.close_btn),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Scope Selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.export_scope_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ScopeChip(
              label = stringResource(R.string.export_scope_filtered, filteredCount),
              selected = !includeAll,
              onClick = {
                includeAll = false
                localError = null
              },
              modifier = Modifier
                .weight(1f)
                .testTag("export_scope_filtered_chip"),
            )
            ScopeChip(
              label = stringResource(R.string.export_scope_all, allCount),
              selected = includeAll,
              onClick = {
                includeAll = true
                localError = null
              },
              modifier = Modifier
                .weight(1f)
                .testTag("export_scope_all_chip"),
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

        // Excel Export Actions
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.export_excel_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                localError = null
                if (selectedCount == 0) {
                  localError = noEntriesError
                } else {
                  val (fileName, _) = onBuildExcelReport(includeAll)
                  createDocumentLauncher.launch(fileName)
                }
              },
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_save_excel"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.save_excel_btn),
                style = MaterialTheme.typography.labelLarge,
              )
            }

            OutlinedButton(
              onClick = {
                localError = null
                if (selectedCount == 0) {
                  localError = noEntriesError
                } else {
                  scope.launch {
                    val shareIntent = withContext(Dispatchers.IO) {
                      runCatching {
                        val (fileName, bytes) = onBuildExcelReport(includeAll)
                        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                        val targetFile = File(exportsDir, fileName)
                        targetFile.writeBytes(bytes)
                        val uri = FileProvider.getUriForFile(
                          context,
                          "${context.packageName}.fileprovider",
                          targetFile,
                        )
                        Intent(Intent.ACTION_SEND).apply {
                          type = XLSX_MIME_TYPE
                          putExtra(Intent.EXTRA_STREAM, uri)
                          putExtra(Intent.EXTRA_SUBJECT, fileName)
                          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                      }.getOrNull()
                    }
                    if (shareIntent != null) {
                      context.startActivity(Intent.createChooser(shareIntent, shareChooserTitle))
                    } else {
                      localError = saveFailedMsg
                    }
                  }
                }
              },
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_share_excel"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.share_excel_btn),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)

        // Send to Email Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.send_email_section),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )

          val emailLocked = defaultEmail.isNotBlank()
          val emailLockedHelper = stringResource(R.string.email_locked_helper)
          OutlinedTextField(
            value = recipientEmail,
            onValueChange = {
              if (!emailLocked) {
                recipientEmail = it
                emailFieldError = null
                localError = null
                if (emailSendState is EmailSendState.Error || emailSendState is EmailSendState.Success) {
                  onResetEmailState()
                }
              }
            },
            readOnly = emailLocked,
            enabled = !emailLocked,
            label = { Text(stringResource(R.string.recipient_email_label)) },
            placeholder = { Text(stringResource(R.string.email_placeholder)) },
            isError = emailFieldError != null,
            supportingText = ledgerlySupportingText(
              errorMessage = emailFieldError,
              helperText = if (emailLocked) emailLockedHelper else null,
            ),
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Email,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            },
            trailingIcon = when {
              emailFieldError != null -> {
                {
                  Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              emailLocked -> {
                {
                  Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              else -> null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = MaterialTheme.shapes.medium,
            colors = ledgerlyOutlinedTextFieldColors(
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("export_email_input"),
          )

          if (!hasResendApiKey) {
            Text(
              text = stringResource(R.string.export_missing_resend_key),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("export_missing_resend_key_notice"),
            )
          }

          val activeError = localError ?: (emailSendState as? EmailSendState.Error)?.message
          AnimatedVisibility(visible = activeError != null) {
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
                  text = activeError.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          AnimatedVisibility(visible = emailSendState is EmailSendState.Success) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = ledgerColors.creditContainer,
              contentColor = ledgerColors.onCreditContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = (emailSendState as? EmailSendState.Success)?.message.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          val isSending = emailSendState is EmailSendState.Sending
          Button(
            onClick = {
              localError = null
              emailFieldError = null
              val trimmed = recipientEmail.trim()
              when {
                selectedCount == 0 -> localError = noEntriesError
                !ResendEmailService.EMAIL_REGEX.matches(trimmed) -> emailFieldError = invalidEmailError
                else -> onSendEmail(trimmed, includeAll)
              }
            },
            enabled = !isSending,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("btn_send_export_email"),
          ) {
            if (isSending) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.sending_email_btn),
                style = MaterialTheme.typography.labelLarge,
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Email,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.send_excel_email_btn),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ScopeChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.medium,
    color = if (selected) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    },
    contentColor = if (selected) {
      MaterialTheme.colorScheme.onPrimary
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    },
    modifier = modifier.heightIn(min = 48.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
      )
    }
  }
}

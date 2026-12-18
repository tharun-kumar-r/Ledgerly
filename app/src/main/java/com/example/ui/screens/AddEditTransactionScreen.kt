package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppCurrency
import com.example.data.local.TransactionType
import com.example.ui.components.TransactionTypeSegmentedControl
import com.example.ui.components.ledgerlyOutlinedTextFieldColors
import com.example.ui.components.ledgerlySupportingText
import com.example.ui.viewmodel.TransactionDraft
import com.example.ui.viewmodel.TransactionFormMode
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
  draft: TransactionDraft,
  currency: AppCurrency,
  onSwitchMode: (TransactionFormMode) -> Unit,
  onSave: (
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
  ) -> Unit,
  onDelete: ((transactionId: String, toastText: String) -> Unit)?,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedType by remember(draft) { mutableStateOf(draft.type) }
  var amountText by remember(draft) { mutableStateOf(draft.amountText) }
  var nameText by remember(draft) { mutableStateOf(draft.name) }
  var dateText by remember(draft) { mutableStateOf(draft.date) }
  var timeText by remember(draft) { mutableStateOf(draft.time) }
  var noteText by remember(draft) { mutableStateOf(draft.note) }
  var amountError by remember(draft) { mutableStateOf<String?>(null) }
  var nameError by remember(draft) { mutableStateOf<String?>(null) }
  var noteError by remember(draft) { mutableStateOf<String?>(null) }

  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }

  val invalidAmountMsg = stringResource(R.string.amount_error_invalid)
  val emptyNameMsg = stringResource(R.string.tx_name_error_empty)
  val noteTooLongMsg = stringResource(R.string.tx_note_error_too_long)

  val titleRes = when (draft.mode) {
    TransactionFormMode.CREATE -> R.string.add_transaction_title
    TransactionFormMode.EDIT -> R.string.edit_transaction_title
    TransactionFormMode.SMS_EDIT -> R.string.sms_edit_transaction_title
  }
  val submitRes = when (draft.mode) {
    TransactionFormMode.CREATE -> R.string.save_transaction_btn
    TransactionFormMode.EDIT -> R.string.update_transaction_btn
    TransactionFormMode.SMS_EDIT -> R.string.save_and_confirm_btn
  }
  val toastRes = when (draft.mode) {
    TransactionFormMode.CREATE -> R.string.toast_transaction_saved
    TransactionFormMode.EDIT -> R.string.toast_transaction_updated
    TransactionFormMode.SMS_EDIT -> R.string.toast_sms_edited_confirmed
  }
  val toastSuccessText = stringResource(toastRes)
  val toastDeletedText = stringResource(R.string.toast_transaction_deleted)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 600.dp)
        .fillMaxSize(),
    ) {
      // Sticky Top Contextual Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .testTag("tx_screen_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_go_back),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
        }

        Text(
          text = stringResource(titleRes),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )

        if (draft.mode == TransactionFormMode.EDIT && draft.transactionId != null && onDelete != null) {
          IconButton(
            onClick = {
              onDelete(draft.transactionId, toastDeletedText)
              onBack()
            },
            modifier = Modifier.testTag("tx_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.delete_transaction_cd),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(22.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.size(48.dp))
        }
      }

      // Scrollable Form Content
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {

      // Mode Switcher (Manual Entry / Edit Entry / SMS Edit)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ModeSwitcherTab(
          label = stringResource(R.string.mode_manual_entry),
          selected = draft.mode == TransactionFormMode.CREATE,
          onClick = { onSwitchMode(TransactionFormMode.CREATE) },
          modifier = Modifier
            .weight(1f)
            .testTag("mode_create_btn"),
        )
        ModeSwitcherTab(
          label = stringResource(R.string.mode_edit_entry),
          selected = draft.mode == TransactionFormMode.EDIT,
          onClick = { onSwitchMode(TransactionFormMode.EDIT) },
          modifier = Modifier
            .weight(1f)
            .testTag("mode_edit_btn"),
        )
        ModeSwitcherTab(
          label = stringResource(R.string.mode_sms_edit),
          selected = draft.mode == TransactionFormMode.SMS_EDIT,
          onClick = { onSwitchMode(TransactionFormMode.SMS_EDIT) },
          modifier = Modifier
            .weight(1f)
            .testTag("mode_sms_btn"),
        )
      }

      // 1. Transaction Type Segmented Control
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.transaction_type_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        TransactionTypeSegmentedControl(
          selectedType = selectedType,
          onSelectType = { selectedType = it },
        )
      }

      // 2. Amount
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.amount_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { input ->
            val filtered = input.filter { it.isDigit() || it == '.' }
            if (filtered.count { it == '.' } <= 1) {
              amountText = filtered
              amountError = null
            }
          },
          placeholder = { Text("0.00") },
          prefix = {
            Text(
              text = currency.symbol.trim() + " ",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          isError = amountError != null,
          supportingText = ledgerlySupportingText(errorMessage = amountError),
          trailingIcon = if (amountError != null) {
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
          textStyle = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = MaterialTheme.shapes.large,
          colors = ledgerlyOutlinedTextFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_amount_input"),
        )
      }

      // 3. Transaction Name
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.transaction_name_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
          value = nameText,
          onValueChange = {
            nameText = it
            nameError = null
          },
          placeholder = { Text(stringResource(R.string.transaction_name_placeholder)) },
          isError = nameError != null,
          supportingText = ledgerlySupportingText(errorMessage = nameError),
          trailingIcon = if (nameError != null) {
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
          shape = MaterialTheme.shapes.large,
          colors = ledgerlyOutlinedTextFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_name_input"),
        )
      }

      // 4 & 5. Date and Time
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.date_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(
            onClick = { showDatePicker = true },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("tx_date_picker"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = dateText,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = stringResource(R.string.time_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(
            onClick = { showTimePicker = true },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("tx_time_picker"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = timeText,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      // 6. Optional Note
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = stringResource(R.string.note_optional_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = {
            noteText = it
            noteError = if (it.trim().length > 300) noteTooLongMsg else null
          },
          placeholder = { Text(stringResource(R.string.note_placeholder)) },
          isError = noteError != null,
          supportingText = ledgerlySupportingText(errorMessage = noteError),
          trailingIcon = if (noteError != null) {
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
          minLines = 3,
          maxLines = 4,
          shape = MaterialTheme.shapes.large,
          colors = ledgerlyOutlinedTextFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_note_input"),
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      }

      // Sticky Bottom Actions (always visible without scrolling)
      Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              onClick = onBack,
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("tx_cancel_btn"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = stringResource(R.string.cancel_btn),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }

            Button(
              onClick = {
                val trimmedName = nameText.trim()
                val parsedAmount = amountText.toDoubleOrNull()
                val trimmedNote = noteText.trim()
                val nextAmountError = if (parsedAmount == null || parsedAmount <= 0.0) invalidAmountMsg else null
                val nextNameError = if (trimmedName.isEmpty()) emptyNameMsg else null
                val nextNoteError = if (trimmedNote.length > 300) noteTooLongMsg else null

                amountError = nextAmountError
                nameError = nextNameError
                noteError = nextNoteError

                if (nextAmountError == null && nextNameError == null && nextNoteError == null && parsedAmount != null) {
                  onSave(
                    draft.mode,
                    draft.transactionId,
                    draft.smsId,
                    selectedType,
                    trimmedName,
                    parsedAmount,
                    dateText,
                    timeText,
                    trimmedNote,
                    toastSuccessText,
                  )
                  onBack()
                }
              },
              shape = MaterialTheme.shapes.large,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
              modifier = Modifier
                .weight(1.35f)
                .height(52.dp)
                .testTag("tx_submit_btn"),
            ) {
              Text(
                text = stringResource(submitRes),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }

  if (showDatePicker) {
    SimpleDatePickerModal(
      onDateSelected = { picked ->
        dateText = picked
        showDatePicker = false
      },
      onDismiss = { showDatePicker = false },
    )
  }

  if (showTimePicker) {
    val parts = timeText.split(":")
    val initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 12
    val initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val timeState = rememberTimePickerState(
      initialHour = initialHour,
      initialMinute = initialMinute,
      is24Hour = true,
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      confirmButton = {
        TextButton(onClick = {
          timeText = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
          showTimePicker = false
        }) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) {
          Text(stringResource(R.string.cancel_btn))
        }
      },
      text = {
        TimePicker(state = timeState)
      },
    )
  }
}

@Composable
private fun ModeSwitcherTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick),
    shape = CircleShape,
    color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.TransactionRow
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.viewmodel.TransactionsPeriodFilter
import com.example.ui.viewmodel.TransactionsUiState
import com.example.util.Formatters

@Composable
fun TransactionsScreen(
  uiState: TransactionsUiState,
  onPeriodFilterSelected: (TransactionsPeriodFilter) -> Unit,
  onCustomRangeChanged: (String, String) -> Unit,
  onEditTransactionClick: (TransactionEntity) -> Unit,
  onExportClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ledgerColors = LedgerlyTheme.colors
  var filterExpanded by remember { mutableStateOf(false) }
  var pickingStart by remember { mutableStateOf(false) }
  var pickingEnd by remember { mutableStateOf(false) }
  var showThisMonthCredit by rememberSaveable { mutableStateOf(false) }
  var showLastMonthCredit by rememberSaveable { mutableStateOf(false) }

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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.ledger_history),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.transactions_title),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onExportClick,
              modifier = Modifier.testTag("btn_export_transactions"),
            ) {
              Icon(
                imageVector = Icons.Outlined.FileDownload,
                contentDescription = stringResource(R.string.export_btn),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
              )
            }

            Box {
              Surface(
                onClick = { filterExpanded = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("transactions_date_filter"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = uiState.periodFilter.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }

              DropdownMenu(
                expanded = filterExpanded,
                onDismissRequest = { filterExpanded = false },
              ) {
                TransactionsPeriodFilter.entries.forEach { option ->
                  DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                      filterExpanded = false
                      onPeriodFilterSelected(option)
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Custom Date Range Panel
      item {
        AnimatedVisibility(visible = uiState.periodFilter == TransactionsPeriodFilter.CUSTOM) {
          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              DateChipField(
                label = stringResource(R.string.date_from),
                value = uiState.customStartDate.ifBlank { Formatters.threeMonthsAgoStartDate() },
                onClick = { pickingStart = true },
                modifier = Modifier.weight(1f),
              )
              DateChipField(
                label = stringResource(R.string.date_to),
                value = uiState.customEndDate.ifBlank { Formatters.todayDateString() },
                onClick = { pickingEnd = true },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // A. Monthly Comparison 2x2 Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = stringResource(R.string.monthly_comparison),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Current Month Credit
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.extraLarge,
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            ) {
              Column(
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = stringResource(R.string.this_month_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = { showThisMonthCredit = !showThisMonthCredit },
                    modifier = Modifier.testTag("toggle_this_month_credit_eye"),
                  ) {
                    Icon(
                      imageVector = if (showThisMonthCredit) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                      contentDescription = stringResource(
                        if (showThisMonthCredit) R.string.cd_hide_monthly_credit else R.string.cd_show_monthly_credit,
                      ),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Text(
                  text = if (showThisMonthCredit) {
                    "+" + Formatters.formatInr(uiState.thisMonthCredit)
                  } else {
                    stringResource(R.string.balance_masked)
                  },
                  style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                  color = ledgerColors.credit,
                  modifier = Modifier
                    .padding(end = 12.dp)
                    .testTag("value_this_month_credit"),
                )
                val deltaText = (if (uiState.creditDeltaPercent >= 0) "+" else "") + uiState.creditDeltaPercent
                Surface(
                  shape = CircleShape,
                  color = ledgerColors.creditContainer,
                  contentColor = ledgerColors.onCreditContainer,
                  modifier = Modifier.padding(top = 2.dp, end = 12.dp),
                ) {
                  Text(
                    text = stringResource(R.string.delta_vs_last_mo, deltaText),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }

            // Current Month Debit (Spend — always visible, no eye icon)
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.extraLarge,
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = stringResource(R.string.this_month_debit),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "-" + Formatters.formatInr(uiState.thisMonthDebit),
                  style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                  color = ledgerColors.debit,
                  modifier = Modifier.testTag("value_this_month_debit"),
                )
                val deltaText = (if (uiState.debitDeltaPercent >= 0) "+" else "") + uiState.debitDeltaPercent
                Surface(
                  shape = CircleShape,
                  color = ledgerColors.debitContainer,
                  contentColor = ledgerColors.onDebitContainer,
                ) {
                  Text(
                    text = stringResource(R.string.delta_vs_last_mo, deltaText),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Last Month Credit
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.extraLarge,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              Column(
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = stringResource(R.string.last_month_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = { showLastMonthCredit = !showLastMonthCredit },
                    modifier = Modifier.testTag("toggle_last_month_credit_eye"),
                  ) {
                    Icon(
                      imageVector = if (showLastMonthCredit) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                      contentDescription = stringResource(
                        if (showLastMonthCredit) R.string.cd_hide_last_month_credit else R.string.cd_show_last_month_credit,
                      ),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Text(
                  text = if (showLastMonthCredit) {
                    "+" + Formatters.formatInr(uiState.lastMonthCredit)
                  } else {
                    stringResource(R.string.balance_masked)
                  },
                  style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier
                    .padding(end = 12.dp)
                    .testTag("value_last_month_credit"),
                )
              }
            }

            // Last Month Debit (always visible, no eye icon)
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.extraLarge,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = stringResource(R.string.last_month_debit),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "-" + Formatters.formatInr(uiState.lastMonthDebit),
                  style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("value_last_month_debit"),
                )
              }
            }
          }
        }
      }

      // C. Grouped Transaction List
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.entries_heading),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (uiState.totalFilteredCount == 1) {
                stringResource(R.string.items_count_singular, 1)
              } else {
                stringResource(R.string.items_count_plural, uiState.totalFilteredCount)
              },
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (uiState.groupedTransactions.isEmpty()) {
            Surface(
              shape = MaterialTheme.shapes.extraLarge,
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  modifier = Modifier.size(48.dp),
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                      contentDescription = null,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
                Text(
                  text = stringResource(R.string.no_transactions_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.no_transactions_subtitle),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
              uiState.groupedTransactions.forEach { (dateStr, entries) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                  )
                  Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column {
                      entries.forEachIndexed { index, tx ->
                        val isCredit = TransactionType.fromString(tx.type) == TransactionType.CREDIT
                        val fallbackLabel = stringResource(
                          if (isCredit) R.string.badge_credit else R.string.badge_debit,
                        )
                        val noteOrType = tx.note.ifBlank { fallbackLabel }
                        TransactionRow(
                          transaction = tx,
                          subtitle = "$noteOrType · ${tx.time}",
                          onEditClick = { onEditTransactionClick(tx) },
                        )
                        if (index < entries.lastIndex) {
                          HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (pickingStart) {
    SimpleDatePickerModal(
      onDateSelected = { picked ->
        pickingStart = false
        onCustomRangeChanged(picked, uiState.customEndDate)
      },
      onDismiss = { pickingStart = false },
    )
  }

  if (pickingEnd) {
    SimpleDatePickerModal(
      onDateSelected = { picked ->
        pickingEnd = false
        onCustomRangeChanged(uiState.customStartDate, picked)
      },
      onDismiss = { pickingEnd = false },
    )
  }
}

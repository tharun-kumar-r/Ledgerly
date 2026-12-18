package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionEntity
import com.example.ui.components.TransactionRow
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.viewmodel.DashboardPeriodFilter
import com.example.ui.viewmodel.DashboardUiState
import com.example.util.Formatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
  uiState: DashboardUiState,
  isDarkTheme: Boolean,
  onToggleDarkMode: (Boolean) -> Unit,
  onHideBalance: () -> Unit,
  onRequestUnlockBalance: () -> Unit,
  onImportSmsClick: () -> Unit,
  onAddManualEntryClick: () -> Unit,
  onPeriodFilterSelected: (DashboardPeriodFilter) -> Unit,
  onCustomRangeChanged: (String, String) -> Unit,
  onViewAllTransactionsClick: () -> Unit,
  onEditTransactionClick: (TransactionEntity) -> Unit,
  onAccountAvatarClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ledgerColors = LedgerlyTheme.colors
  var filterDropdownExpanded by remember { mutableStateOf(false) }
  var pickingStartDate by remember { mutableStateOf(false) }
  var pickingEndDate by remember { mutableStateOf(false) }
  var showEarnedSummary by rememberSaveable { mutableStateOf(false) }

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
      // Top App Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.size(38.dp),
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.AccountBalanceWallet,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column {
              Text(
                text = stringResource(R.string.personal_ledger),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = stringResource(
                  R.string.hello_user,
                  Formatters.firstName(uiState.userProfile.fullName),
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            IconButton(
              onClick = { onToggleDarkMode(!isDarkTheme) },
              modifier = Modifier.testTag("home_theme_toggle_button"),
            ) {
              Icon(
                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = stringResource(R.string.cd_toggle_theme),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
              )
            }

            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .clickable(onClick = onAccountAvatarClick)
                .testTag("home_account_avatar"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = Formatters.initialsFromName(uiState.userProfile.fullName),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      // A. Overall Balance Card
      item {
        val isPositive = uiState.totalBalance >= 0.0
        val balanceString = if (uiState.isBalanceVisible) {
          (if (uiState.totalBalance < 0) "-" else "") +
            Formatters.formatCurrency(uiState.totalBalance, uiState.currency)
        } else {
          Formatters.maskedBalance(uiState.currency)
        }

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("card_hero_balance"),
          shape = MaterialTheme.shapes.extraLarge,
          color = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.overall_balance),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
              )

              Surface(
                shape = CircleShape,
                color = if (isPositive) ledgerColors.creditContainer else ledgerColors.debitContainer,
                contentColor = if (isPositive) ledgerColors.onCreditContainer else ledgerColors.onDebitContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(if (isPositive) ledgerColors.credit else ledgerColors.debit),
                  )
                  Text(
                    text = stringResource(if (isPositive) R.string.status_positive else R.string.status_negative),
                    style = MaterialTheme.typography.labelSmall,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = balanceString,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                  .weight(1f)
                  .testTag("overall_balance_value"),
              )

              IconButton(
                onClick = {
                  if (uiState.isBalanceVisible) {
                    onHideBalance()
                  } else {
                    onRequestUnlockBalance()
                  }
                },
                modifier = Modifier.testTag("toggle_balance_button"),
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = if (uiState.isBalanceVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = stringResource(
                      if (uiState.isBalanceVisible) R.string.cd_hide_balance else R.string.cd_show_balance,
                    ),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
              text = stringResource(R.string.balance_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
            )
          }
        }
      }

      // B. Primary Quick Actions
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            onClick = onImportSmsClick,
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("btn_import_sms"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Sms,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = stringResource(R.string.import_expenses_from_messages),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

              if (uiState.pendingSmsCount > 0) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                  Text(
                    text = uiState.pendingSmsCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          Button(
            onClick = onAddManualEntryClick,
            shape = MaterialTheme.shapes.extraLarge,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("btn_add_manual"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
              text = stringResource(R.string.add_manual_entry),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      // C & D. Financial Summary with Date Filter
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.financial_summary),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Box {
              Surface(
                onClick = { filterDropdownExpanded = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("dashboard_date_filter"),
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
                expanded = filterDropdownExpanded,
                onDismissRequest = { filterDropdownExpanded = false },
              ) {
                DashboardPeriodFilter.entries.forEach { option ->
                  DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                      filterDropdownExpanded = false
                      onPeriodFilterSelected(option)
                    },
                  )
                }
              }
            }
          }

          AnimatedVisibility(visible = uiState.periodFilter == DashboardPeriodFilter.CUSTOM) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                DateChipField(
                  label = stringResource(R.string.date_from),
                  value = uiState.customStartDate.ifBlank { Formatters.threeMonthsAgoStartDate() },
                  onClick = { pickingStartDate = true },
                  modifier = Modifier.weight(1f),
                )
                DateChipField(
                  label = stringResource(R.string.date_to),
                  value = uiState.customEndDate.ifBlank { Formatters.todayDateString() },
                  onClick = { pickingEndDate = true },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          // Progress Card
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              FinancialProgressBarRow(
                dotColor = ledgerColors.credit,
                label = stringResource(R.string.earned_label),
                amountText = if (showEarnedSummary) {
                  "+" + Formatters.formatCurrency(uiState.earnedAmount, uiState.currency)
                } else {
                  Formatters.maskedBalance(uiState.currency)
                },
                amountColor = ledgerColors.credit,
                percent = uiState.earnedPercent,
                barColor = ledgerColors.credit,
                isAmountVisible = showEarnedSummary,
                onToggleVisibility = { showEarnedSummary = !showEarnedSummary },
                eyeTestTag = "toggle_dashboard_earned_eye",
                amountTestTag = "dashboard_earned_value",
              )
              FinancialProgressBarRow(
                dotColor = ledgerColors.debit,
                label = stringResource(R.string.spent_label),
                amountText = "-" + Formatters.formatCurrency(uiState.spentAmount, uiState.currency),
                amountColor = ledgerColors.debit,
                percent = uiState.spentPercent,
                barColor = ledgerColors.debit,
              )
            }
          }
        }
      }

      // Recent Activity Preview
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.recent_activity),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(
              onClick = onViewAllTransactionsClick,
              modifier = Modifier.testTag("home_view_all_transactions"),
            ) {
              Text(
                text = stringResource(R.string.view_all),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            if (uiState.recentTransactions.isEmpty()) {
              Text(
                text = stringResource(R.string.no_recent_activity),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
              )
            } else {
              Column {
                uiState.recentTransactions.forEachIndexed { index, tx ->
                  TransactionRow(
                    transaction = tx,
                    subtitle = "${tx.date} · ${tx.time}",
                    currency = uiState.currency,
                    onEditClick = { onEditTransactionClick(tx) },
                  )
                  if (index < uiState.recentTransactions.lastIndex) {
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

  if (pickingStartDate) {
    SimpleDatePickerModal(
      onDateSelected = { picked ->
        pickingStartDate = false
        onCustomRangeChanged(picked, uiState.customEndDate)
      },
      onDismiss = { pickingStartDate = false },
    )
  }

  if (pickingEndDate) {
    SimpleDatePickerModal(
      onDateSelected = { picked ->
        pickingEndDate = false
        onCustomRangeChanged(uiState.customStartDate, picked)
      },
      onDismiss = { pickingEndDate = false },
    )
  }
}

@Composable
private fun FinancialProgressBarRow(
  dotColor: Color,
  label: String,
  amountText: String,
  amountColor: Color,
  percent: Int,
  barColor: Color,
  isAmountVisible: Boolean = true,
  onToggleVisibility: (() -> Unit)? = null,
  eyeTestTag: String? = null,
  amountTestTag: String? = null,
) {
  val animatedFraction by animateFloatAsState(
    targetValue = (percent.coerceIn(0, 100) / 100f),
    animationSpec = tween(durationMillis = 350),
    label = "progress_fraction",
  )

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dotColor),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (onToggleVisibility != null) {
          IconButton(
            onClick = onToggleVisibility,
            modifier = if (eyeTestTag != null) Modifier.testTag(eyeTestTag) else Modifier,
          ) {
            Icon(
              imageVector = if (isAmountVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
              contentDescription = stringResource(
                if (isAmountVisible) R.string.cd_hide_earned_summary else R.string.cd_show_earned_summary,
              ),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Text(
          text = amountText,
          style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
          color = amountColor,
          modifier = if (amountTestTag != null) Modifier.testTag(amountTestTag) else Modifier,
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
          text = "$percent%",
          style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(fraction = animatedFraction)
          .height(10.dp)
          .clip(CircleShape)
          .background(barColor),
      )
    }
  }
}

@Composable
fun DateChipField(
  label: String,
  value: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    modifier = modifier.heightIn(min = 48.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Icon(
        imageVector = Icons.Outlined.CalendarToday,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDatePickerModal(
  onDateSelected: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val state = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(onClick = {
        val millis = state.selectedDateMillis ?: System.currentTimeMillis()
        val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
        onDateSelected(formatted)
      }) {
        Text("OK")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.cancel_btn))
      }
    },
  ) {
    DatePicker(state = state)
  }
}

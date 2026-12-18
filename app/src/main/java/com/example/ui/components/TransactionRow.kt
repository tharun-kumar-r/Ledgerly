package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppCurrency
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.LedgerlyTheme
import com.example.util.Formatters

@Composable
fun TransactionRow(
  transaction: TransactionEntity,
  subtitle: String,
  onEditClick: () -> Unit,
  modifier: Modifier = Modifier,
  currency: AppCurrency = AppCurrency.INR,
) {
  val isCredit = TransactionType.fromString(transaction.type) == TransactionType.CREDIT
  val ledgerColors = LedgerlyTheme.colors
  val iconBg = if (isCredit) ledgerColors.creditContainer else ledgerColors.debitContainer
  val iconTint = if (isCredit) ledgerColors.onCreditContainer else ledgerColors.onDebitContainer
  val amountColor = if (isCredit) ledgerColors.credit else ledgerColors.debit
  val iconVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = iconVector,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(18.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = transaction.name,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = Formatters.formatSignedCurrency(transaction.amount, isCredit = isCredit, currency = currency),
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
        color = amountColor,
      )
      IconButton(
        onClick = onEditClick,
        modifier = Modifier.testTag("edit_tx_${transaction.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Edit,
          contentDescription = stringResource(R.string.cd_edit_transaction, transaction.name),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TransactionType
import com.example.ui.theme.LedgerlyTheme

@Composable
fun TransactionTypeSegmentedControl(
  selectedType: TransactionType,
  onSelectType: (TransactionType) -> Unit,
  modifier: Modifier = Modifier,
) {
  val ledgerColors = LedgerlyTheme.colors
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    val isCredit = selectedType == TransactionType.CREDIT
    SegmentOption(
      label = stringResource(R.string.credit_plus),
      selected = isCredit,
      selectedTextColor = ledgerColors.credit,
      onClick = { onSelectType(TransactionType.CREDIT) },
      modifier = Modifier
        .weight(1f)
        .testTag("type_btn_credit"),
    )
    SegmentOption(
      label = stringResource(R.string.debit_minus),
      selected = !isCredit,
      selectedTextColor = ledgerColors.debit,
      onClick = { onSelectType(TransactionType.DEBIT) },
      modifier = Modifier
        .weight(1f)
        .testTag("type_btn_debit"),
    )
  }
}

@Composable
private fun SegmentOption(
  label: String,
  selected: Boolean,
  selectedTextColor: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onClick),
    color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else androidx.compose.ui.graphics.Color.Transparent,
    shape = MaterialTheme.shapes.small,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = if (selected) selectedTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

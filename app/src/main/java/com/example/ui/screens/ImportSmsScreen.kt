package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SmsMessageEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.theme.SourceCodeProFontFamily
import com.example.util.Formatters

@Composable
fun ImportSmsScreen(
  pendingSms: List<SmsMessageEntity>,
  hasReadSmsPermission: Boolean,
  onPermissionResult: (Boolean) -> Unit,
  onScanClick: () -> Unit,
  onIgnoreSms: (SmsMessageEntity) -> Unit,
  onEditSms: (SmsMessageEntity) -> Unit,
  onConfirmSms: (SmsMessageEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val ledgerColors = LedgerlyTheme.colors
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    onPermissionResult(granted)
    if (granted) {
      onScanClick()
    }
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
      verticalArrangement = Arrangement.spacedBy(16.dp),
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
              text = stringResource(R.string.message_scanner_subtitle),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.import_sms_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ) {
                Text(
                  text = pendingSms.size.toString(),
                  style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }

          Surface(
            onClick = {
              if (!hasReadSmsPermission) {
                permissionLauncher.launch(Manifest.permission.READ_SMS)
              } else {
                onScanClick()
              }
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_refresh_sms"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.scan_btn),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      // Permission / Duplicate Info Strip
      item {
        Surface(
          shape = MaterialTheme.shapes.extraLarge,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(enabled = !hasReadSmsPermission) {
              permissionLauncher.launch(Manifest.permission.READ_SMS)
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.VerifiedUser,
              contentDescription = null,
              tint = if (hasReadSmsPermission) ledgerColors.credit else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(
                if (hasReadSmsPermission) R.string.sms_permission_active_strip
                else R.string.sms_permission_prompt_strip,
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Empty State or SMS Cards
      if (pendingSms.isEmpty()) {
        item {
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
                color = ledgerColors.creditContainer,
                contentColor = ledgerColors.onCreditContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
              Text(
                text = stringResource(R.string.sms_all_caught_up),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.sms_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(pendingSms, key = { it.id }) { sms ->
          val isCredit = TransactionType.fromString(sms.type) == TransactionType.CREDIT
          val amountColor = if (isCredit) ledgerColors.credit else ledgerColors.debit
          val badgeBg = if (isCredit) ledgerColors.creditContainer else ledgerColors.debitContainer
          val badgeFg = if (isCredit) ledgerColors.onCreditContainer else ledgerColors.onDebitContainer

          Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sms_card_${sms.id}"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = sms.name,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                      shape = CircleShape,
                      color = badgeBg,
                      contentColor = badgeFg,
                    ) {
                      Text(
                        text = stringResource(if (isCredit) R.string.badge_credit else R.string.badge_debit),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "${sms.bank} · ${sms.date} · ${sms.time}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Text(
                  text = Formatters.formatSignedInr(sms.amount, isCredit = isCredit),
                  style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                  color = amountColor,
                )
              }

              // Raw SMS Monospace Block
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = sms.rawBody,
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = SourceCodeProFontFamily),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(10.dp),
                )
              }

              // 3-Button Footer: Ignore | Edit | Confirm
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = { onIgnoreSms(sms) },
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sms_ignore_${sms.id}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = stringResource(R.string.sms_ignore_btn),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Surface(
                  onClick = { onEditSms(sms) },
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sms_edit_${sms.id}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = stringResource(R.string.sms_edit_btn),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }

                Surface(
                  onClick = { onConfirmSms(sms) },
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("sms_confirm_${sms.id}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = stringResource(R.string.sms_confirm_btn),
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
  }
}

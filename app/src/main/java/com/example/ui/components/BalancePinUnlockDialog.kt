package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import kotlinx.coroutines.delay

@Composable
fun BalancePinUnlockDialog(
  pinLength: Int,
  isUsingDefaultPin: Boolean,
  onVerifyPin: (String) -> Boolean,
  onUnlocked: () -> Unit,
  onDismiss: () -> Unit,
) {
  val safeLength = pinLength.coerceIn(4, 6)
  var enteredPin by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }

  LaunchedEffect(isError) {
    if (isError) {
      delay(450L)
      enteredPin = ""
    }
  }

  fun onDigit(digit: String) {
    if (enteredPin.length >= safeLength) return
    isError = false
    val next = enteredPin + digit
    enteredPin = next
    if (next.length == safeLength) {
      if (onVerifyPin(next)) {
        onUnlocked()
      } else {
        isError = true
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .testTag("balance_pin_unlock_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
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
              modifier = Modifier.size(40.dp),
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.LockOpen,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column {
              Text(
                text = stringResource(R.string.unlock_balance_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.unlock_balance_subtitle, safeLength),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("btn_close_balance_pin_dialog"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.close_btn),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isUsingDefaultPin) {
          Text(
            text = stringResource(R.string.unlock_balance_default_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }

        // PIN dot slots
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          for (i in 0 until safeLength) {
            val filled = i < enteredPin.length
            Box(
              modifier = Modifier
                .width(42.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (filled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                  },
                ),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier = Modifier
                  .size(if (filled) 12.dp else 8.dp)
                  .clip(CircleShape)
                  .background(
                    if (filled) {
                      MaterialTheme.colorScheme.onSurface
                    } else {
                      MaterialTheme.colorScheme.outlineVariant
                    },
                  ),
              )
            }
          }
        }

        AnimatedVisibility(visible = isError) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Error,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(R.string.unlock_balance_wrong_pin),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }

        // Compact numeric keypad
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
          )
          rows.forEach { rowDigits ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowDigits.forEach { digit ->
                BalanceKeypadDigit(
                  digit = digit,
                  onClick = { onDigit(digit) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("balance_pin_key_$digit"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              onClick = {
                enteredPin = ""
                isError = false
              },
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("balance_pin_key_clear"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = stringResource(R.string.keypad_clear),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            BalanceKeypadDigit(
              digit = "0",
              onClick = { onDigit("0") },
              modifier = Modifier
                .weight(1f)
                .testTag("balance_pin_key_0"),
            )

            Surface(
              onClick = {
                if (enteredPin.isNotEmpty()) {
                  enteredPin = enteredPin.dropLast(1)
                  isError = false
                }
              },
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("balance_pin_key_backspace"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.Backspace,
                  contentDescription = stringResource(R.string.cd_backspace),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("btn_cancel_balance_pin"),
          ) {
            Text(text = stringResource(R.string.cancel_btn))
          }
        }
      }
    }
  }
}

@Composable
private fun BalanceKeypadDigit(
  digit: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.height(52.dp),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = digit,
        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

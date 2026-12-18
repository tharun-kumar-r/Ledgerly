package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserProfileState
import com.example.ui.theme.LedgerlyTheme
import kotlinx.coroutines.delay

@Composable
fun PinSignInScreen(
  userProfile: UserProfileState,
  onVerifyPin: (String) -> Boolean,
  onUnlocked: () -> Unit,
  onNavigateToResetPin: () -> Unit,
  onSignOutGoogle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pinLength = userProfile.pinLength.coerceIn(4, 6)
  var currentPin by remember { mutableStateOf("") }
  var showPin by remember { mutableStateOf(false) }
  var isError by remember { mutableStateOf(false) }
  var isSuccess by remember { mutableStateOf(false) }

  LaunchedEffect(isError) {
    if (isError) {
      delay(400L)
      currentPin = ""
    }
  }

  LaunchedEffect(isSuccess) {
    if (isSuccess) {
      delay(350L)
      onUnlocked()
    }
  }

  fun onDigitPressed(digit: String) {
    if (isSuccess || currentPin.length >= pinLength) return
    isError = false
    val nextPin = currentPin + digit
    currentPin = nextPin
    if (nextPin.length == pinLength) {
      if (onVerifyPin(nextPin)) {
        isError = false
        isSuccess = true
      } else {
        isSuccess = false
        isError = true
      }
    }
  }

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
        .widthIn(max = 600.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Brand & Welcome
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 12.dp),
      ) {
        Surface(
          modifier = Modifier.size(56.dp),
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.AccountBalanceWallet,
              contentDescription = null,
              modifier = Modifier.size(28.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = stringResource(R.string.welcome_back),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = userProfile.fullName,
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.enter_pin_subtitle, pinLength),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }

      // PIN Dots + Feedback + Keypad
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.padding(vertical = 20.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in 0 until pinLength) {
              val char = currentPin.getOrNull(i)
              PinDigitSlot(
                digit = char,
                showPin = showPin,
              )
            }
          }

          IconButton(
            onClick = { showPin = !showPin },
            modifier = Modifier
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainerLow)
              .testTag("toggle_pin_visibility"),
          ) {
            Icon(
              imageVector = if (showPin) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
              contentDescription = stringResource(if (showPin) R.string.cd_hide_pin else R.string.cd_show_pin),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        AnimatedVisibility(visible = isError) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Error,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.incorrect_pin_error),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }

        AnimatedVisibility(visible = isSuccess) {
          val ledgerColors = LedgerlyTheme.colors
          Surface(
            shape = CircleShape,
            color = ledgerColors.creditContainer,
            contentColor = ledgerColors.onCreditContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.pin_unlocked_success),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }

        // Numeric Keypad
        Column(
          modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
          )
          rows.forEach { rowDigits ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowDigits.forEach { digit ->
                KeypadDigitButton(
                  digit = digit,
                  onClick = { onDigitPressed(digit) },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_$digit"),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              onClick = {
                currentPin = ""
                isError = false
                isSuccess = false
              },
              modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .testTag("pin_key_clear"),
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = stringResource(R.string.keypad_clear),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            KeypadDigitButton(
              digit = "0",
              onClick = { onDigitPressed("0") },
              modifier = Modifier
                .weight(1f)
                .testTag("pin_key_0"),
            )

            Surface(
              onClick = {
                if (currentPin.isNotEmpty() && !isSuccess) {
                  currentPin = currentPin.dropLast(1)
                  isError = false
                }
              },
              modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .testTag("pin_key_backspace"),
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.Backspace,
                  contentDescription = stringResource(R.string.cd_backspace),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }

      // Footer
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        TextButton(
          onClick = onNavigateToResetPin,
          modifier = Modifier.testTag("forgot_reset_pin_button"),
        ) {
          Text(
            text = stringResource(R.string.forgot_or_reset_pin),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        TextButton(
          onClick = onSignOutGoogle,
          modifier = Modifier.testTag("sign_out_google_from_pin_button"),
        ) {
          Text(
            text = stringResource(R.string.switch_google_account),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun PinDigitSlot(
  digit: Char?,
  showPin: Boolean,
) {
  val shape = RoundedCornerShape(12.dp)
  when {
    showPin && digit != null -> {
      Surface(
        modifier = Modifier
          .width(46.dp)
          .height(54.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = digit.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    digit != null -> {
      Box(
        modifier = Modifier
          .width(46.dp)
          .height(54.dp)
          .clip(shape)
          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onPrimary),
        )
      }
    }
    else -> {
      Box(
        modifier = Modifier
          .width(46.dp)
          .height(54.dp)
          .clip(shape)
          .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outlineVariant),
        )
      }
    }
  }
}

@Composable
private fun KeypadDigitButton(
  digit: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.height(64.dp),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = digit,
        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

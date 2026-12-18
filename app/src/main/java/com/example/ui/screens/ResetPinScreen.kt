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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.theme.SourceCodeProFontFamily
import kotlinx.coroutines.delay

@Composable
fun ResetPinScreen(
  onVerifyCurrentPin: (String) -> Boolean,
  onUpdatePin: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var currentPin by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var confirmNewPin by remember { mutableStateOf("") }

  var showCurrent by remember { mutableStateOf(false) }
  var showNew by remember { mutableStateOf(false) }
  var showConfirm by remember { mutableStateOf(false) }

  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isSuccess by remember { mutableStateOf(false) }

  val currFormatError = stringResource(R.string.reset_curr_pin_format_error)
  val currWrongError = stringResource(R.string.reset_curr_pin_wrong_error)
  val newFormatError = stringResource(R.string.reset_new_pin_format_error)
  val mismatchError = stringResource(R.string.reset_pin_mismatch_error)

  LaunchedEffect(isSuccess) {
    if (isSuccess) {
      delay(650L)
      onBack()
    }
  }

  fun submit() {
    errorMessage = null
    isSuccess = false

    when {
      !currentPin.matches(Regex("^\\d{4,6}$")) -> errorMessage = currFormatError
      !onVerifyCurrentPin(currentPin) -> errorMessage = currWrongError
      !newPin.matches(Regex("^\\d{4,6}$")) -> errorMessage = newFormatError
      newPin != confirmNewPin -> errorMessage = mismatchError
      else -> {
        onUpdatePin(newPin)
        isSuccess = true
      }
    }
  }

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
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 20.dp),
    ) {
      // Task Flow Header with Back Button
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(bottom = 24.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("reset_pin_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cd_go_back),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column {
          Text(
            text = stringResource(R.string.reset_pin_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.reset_pin_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Form Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          PinEntryField(
            label = stringResource(R.string.current_pin_label),
            placeholder = stringResource(R.string.current_pin_placeholder),
            value = currentPin,
            onValueChange = {
              currentPin = it.filter(Char::isDigit).take(6)
              errorMessage = null
            },
            visible = showCurrent,
            onToggleVisibility = { showCurrent = !showCurrent },
            testTag = "curr_pin_input",
          )

          PinEntryField(
            label = stringResource(R.string.new_pin_label),
            placeholder = stringResource(R.string.pin_placeholder),
            value = newPin,
            onValueChange = {
              newPin = it.filter(Char::isDigit).take(6)
              errorMessage = null
            },
            visible = showNew,
            onToggleVisibility = { showNew = !showNew },
            testTag = "new_pin_input",
          )

          PinEntryField(
            label = stringResource(R.string.confirm_new_pin_label),
            placeholder = stringResource(R.string.confirm_new_pin_placeholder),
            value = confirmNewPin,
            onValueChange = {
              confirmNewPin = it.filter(Char::isDigit).take(6)
              errorMessage = null
            },
            visible = showConfirm,
            onToggleVisibility = { showConfirm = !showConfirm },
            testTag = "confirm_new_pin_input",
          )

          AnimatedVisibility(visible = errorMessage != null) {
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Error,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = errorMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          AnimatedVisibility(visible = isSuccess) {
            val ledgerColors = LedgerlyTheme.colors
            Surface(
              shape = MaterialTheme.shapes.large,
              color = ledgerColors.creditContainer,
              contentColor = ledgerColors.onCreditContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.reset_pin_success),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          Button(
            onClick = { submit() },
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("update_pin_button"),
          ) {
            Text(
              text = stringResource(R.string.update_pin_btn),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PinEntryField(
  label: String,
  placeholder: String,
  value: String,
  onValueChange: (String) -> Unit,
  visible: Boolean,
  onToggleVisibility: () -> Unit,
  testTag: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      placeholder = { Text(placeholder) },
      singleLine = true,
      textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = SourceCodeProFontFamily,
        letterSpacing = 4.sp,
      ),
      visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
      trailingIcon = {
        IconButton(onClick = onToggleVisibility) {
          Icon(
            imageVector = if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
            contentDescription = stringResource(if (visible) R.string.cd_hide_pin else R.string.cd_show_pin),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
      shape = MaterialTheme.shapes.medium,
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.Transparent,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag(testTag),
    )
  }
}

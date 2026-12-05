package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun LockScreen(
  canUseSystemAuth: Boolean,
  hasAppPin: Boolean,
  errorMessage: String?,
  onUnlockWithSystem: () -> Unit,
  onVerifyPin: (String) -> Boolean,
  onCreatePin: (String) -> Unit,
  onOpenSystemSecuritySettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  var showPinPad by remember(canUseSystemAuth, hasAppPin) {
    mutableStateOf(!canUseSystemAuth)
  }
  var pinInput by remember { mutableStateOf("") }
  var firstPinDraft by remember { mutableStateOf<String?>(null) }
  var localError by remember { mutableStateOf<String?>(null) }

  val isSettingUpPin = !hasAppPin && showPinPad
  val activeError = localError ?: errorMessage

  val titleText = when {
    isSettingUpPin && firstPinDraft == null -> "Crea un PIN de acceso"
    isSettingUpPin && firstPinDraft != null -> "Confirma tu PIN"
    showPinPad -> "Ingresa tu PIN"
    else -> stringResource(R.string.vault_locked_title)
  }

  val subtitleText = when {
    isSettingUpPin && firstPinDraft == null ->
      "Este dispositivo no tiene huella o PIN del sistema configurado. Elige un PIN de 4 dígitos para proteger Pxio Autenticator."
    isSettingUpPin && firstPinDraft != null ->
      "Vuelve a ingresar los 4 dígitos para confirmar."
    showPinPad ->
      "Introduce tu PIN de 4 dígitos para acceder a tus códigos."
    else -> stringResource(R.string.vault_locked_subtitle)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 380.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        modifier = Modifier
          .size(76.dp)
          .clip(CircleShape),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
      ) {
        Box(
          modifier = Modifier.background(
            Brush.radialGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
              )
            )
          ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (showPinPad) Icons.Filled.Pin else Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
      Text(
        text = titleText,
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFontFamily),
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = subtitleText,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      if (!activeError.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = activeError,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      if (showPinPad) {
        // 4-dot PIN indicator
        Row(
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(4) { idx ->
            val filled = idx < pinInput.length
            val dotColor by animateColorAsState(
              targetValue = if (filled) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
              },
              label = "pinDot",
            )
            Box(
              modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(dotColor),
            )
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        NumericPinPad(
          onDigit = { digit ->
            if (pinInput.length < 4) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              localError = null
              val next = pinInput + digit
              pinInput = next
              if (next.length == 4) {
                if (isSettingUpPin) {
                  val draft = firstPinDraft
                  if (draft == null) {
                    firstPinDraft = next
                    pinInput = ""
                  } else if (draft == next) {
                    onCreatePin(next)
                    pinInput = ""
                    firstPinDraft = null
                  } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    localError = "Los PIN no coinciden. Inténtalo de nuevo."
                    firstPinDraft = null
                    pinInput = ""
                  }
                } else {
                  val ok = onVerifyPin(next)
                  if (!ok) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    localError = "PIN incorrecto"
                    pinInput = ""
                  }
                }
              }
            }
          },
          onBackspace = {
            if (pinInput.isNotEmpty()) {
              pinInput = pinInput.dropLast(1)
            }
          },
          showBiometricKey = canUseSystemAuth,
          onBiometricClick = {
            showPinPad = false
            onUnlockWithSystem()
          },
        )

        if (!canUseSystemAuth && isSettingUpPin) {
          Spacer(modifier = Modifier.height(14.dp))
          TextButton(onClick = onOpenSystemSecuritySettings) {
            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Configurar huella/PIN en Android")
          }
        }
      } else {
        Button(
          onClick = onUnlockWithSystem,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("unlock_vault_button"),
        ) {
          Icon(Icons.Filled.Fingerprint, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_unlock_vault))
        }

        if (hasAppPin) {
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedButton(
            onClick = { showPinPad = true },
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("use_pxio_pin_button"),
          ) {
            Icon(Icons.Filled.Pin, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Usar PIN de Pxio")
          }
        }
      }
    }
  }
}

@Composable
private fun NumericPinPad(
  onDigit: (String) -> Unit,
  onBackspace: () -> Unit,
  showBiometricKey: Boolean,
  onBiometricClick: () -> Unit,
) {
  val rows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
  )

  Column(
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    rows.forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        row.forEach { digit ->
          PinKeyButton(label = digit, onClick = { onDigit(digit) })
        }
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
      if (showBiometricKey) {
        Surface(
          modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .clickable(onClick = onBiometricClick)
            .testTag("pin_biometric_key"),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Fingerprint,
              contentDescription = "Usar huella o bloqueo del sistema",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      } else {
        Spacer(modifier = Modifier.size(68.dp))
      }

      PinKeyButton(label = "0", onClick = { onDigit("0") })

      Surface(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .clickable(onClick = onBackspace)
          .testTag("pin_backspace_key"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Borrar dígito",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .size(68.dp)
      .clip(CircleShape)
      .clickable(onClick = onClick)
      .testTag("pin_key_$label"),
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 22.sp,
        ),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

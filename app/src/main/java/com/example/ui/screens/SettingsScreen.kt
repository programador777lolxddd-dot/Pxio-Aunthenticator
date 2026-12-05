package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.pxio.authenticator.BuildConfig
import com.example.data.ThemeMode
import com.example.data.VaultPreferences
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.update.AvailableUpdate

@Composable
fun SettingsScreen(
  preferences: VaultPreferences,
  accountCount: Int,
  canUseSystemAuth: Boolean,
  isCheckingUpdate: Boolean,
  availableUpdate: AvailableUpdate?,
  onToggleBlockScreenshots: (Boolean) -> Unit,
  onToggleHideCodes: (Boolean) -> Unit,
  onToggleNextCodePreview: (Boolean) -> Unit,
  onToggleBiometricLock: (Boolean) -> Unit,
  onSetAppPin: (String) -> Unit,
  onClearAppPin: () -> Unit,
  onLockNow: () -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onOpenUpdateUrl: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showPinSetupDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column {
        Text(
          text = "Seguridad y Bóveda",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Configura la protección local y respaldos de Pxio Auntenticator",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Protection card
      SettingsSectionCard(title = "Protección de privacidad") {
        SettingsSwitchRow(
          icon = Icons.Filled.Fingerprint,
          title = "Bloqueo al abrir la app",
          subtitle = when {
            canUseSystemAuth && preferences.hasAppPin ->
              "Activo con huella/PIN del celular y PIN de Pxio"
            canUseSystemAuth ->
              "Exige huella, rostro o PIN del celular al entrar"
            preferences.hasAppPin ->
              "Activo con PIN de 4 dígitos de Pxio"
            else ->
              "Solicitará crear un PIN de 4 dígitos al entrar"
          },
          checked = preferences.biometricLockEnabled,
          testTag = "switch_biometric_lock",
          onCheckedChange = onToggleBiometricLock,
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { showPinSetupDialog = true },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("manage_pin_button"),
          ) {
            Icon(Icons.Filled.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (preferences.hasAppPin) "Cambiar PIN" else "Definir PIN",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (preferences.biometricLockEnabled) {
            OutlinedButton(
              onClick = onLockNow,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("lock_now_button"),
            ) {
              Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Bloquear",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
          icon = Icons.Filled.ScreenshotMonitor,
          title = "Bloquear capturas de pantalla",
          subtitle = "Impide capturas, grabaciones y transmisión de pantalla (FLAG_SECURE)",
          checked = preferences.blockScreenshots,
          testTag = "switch_block_screenshots",
          onCheckedChange = onToggleBlockScreenshots,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
          icon = Icons.Filled.VisibilityOff,
          title = "Ocultar códigos hasta tocar",
          subtitle = "Muestra puntos hasta que toques la tarjeta para revelar",
          checked = preferences.hideCodesUntilTapped,
          testTag = "switch_hide_codes",
          onCheckedChange = onToggleHideCodes,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SettingsSwitchRow(
          icon = Icons.Filled.Timer,
          title = "Mostrar siguiente código",
          subtitle = "Anticipa el próximo código cuando queden 6 segundos",
          checked = preferences.showNextCodePreview,
          testTag = "switch_next_code",
          onCheckedChange = onToggleNextCodePreview,
        )
      }

      // Theme card
      SettingsSectionCard(title = "Apariencia") {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(bottom = 10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Tema visual",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = preferences.themeMode == mode,
              onClick = { onThemeModeChange(mode) },
              label = { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              modifier = Modifier
                .weight(1f)
                .testTag("theme_${mode.name.lowercase()}"),
            )
          }
        }
      }

      // Backup card
      SettingsSectionCard(title = "Respaldo e importación") {
        Text(
          text = "Tus claves secretas se almacenan localmente en este dispositivo. Exporta un archivo JSON o importa enlaces otpauth:// cuando cambies de teléfono.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onExportBackup,
            enabled = accountCount > 0,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("export_backup_button"),
          ) {
            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Exportar", maxLines = 1)
          }
          OutlinedButton(
            onClick = onImportBackup,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("import_backup_button"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Importar", maxLines = 1)
          }
        }
      }

      // Updates card
      SettingsSectionCard(title = "Actualizaciones") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Versión instalada: v${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (availableUpdate != null) {
                "Nueva versión ${availableUpdate.versionTag} disponible"
              } else {
                "Verifica lanzamientos oficiales en GitHub"
              },
              style = MaterialTheme.typography.bodySmall,
              color = if (availableUpdate != null) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
          if (isCheckingUpdate) {
            Box(
              modifier = Modifier
                .width(86.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (availableUpdate != null) {
          Button(
            onClick = { onOpenUpdateUrl(availableUpdate.actionUrl) },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("settings_update_button"),
          ) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Actualizar a ${availableUpdate.versionTag}")
          }
        } else {
          OutlinedButton(
            onClick = onCheckForUpdates,
            enabled = !isCheckingUpdate,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("check_updates_button"),
          ) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Buscar actualizaciones")
          }
        }
      }

      // Security status footer
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Pxio Auntenticator • Motor RFC 6238 (SHA-1, SHA-256, SHA-512)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Spacer(modifier = Modifier.height(80.dp))
    }
  }

  if (showPinSetupDialog) {
    PinConfigDialog(
      hasExistingPin = preferences.hasAppPin,
      canRemovePin = canUseSystemAuth,
      onDismiss = { showPinSetupDialog = false },
      onSavePin = { pin ->
        onSetAppPin(pin)
        showPinSetupDialog = false
      },
      onRemovePin = {
        onClearAppPin()
        showPinSetupDialog = false
      },
    )
  }
}

@Composable
private fun PinConfigDialog(
  hasExistingPin: Boolean,
  canRemovePin: Boolean,
  onDismiss: () -> Unit,
  onSavePin: (String) -> Unit,
  onRemovePin: () -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  val isValid = pin.length == 4 && pin.all { it.isDigit() } && pin == confirmPin

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (hasExistingPin) "Cambiar PIN de Pxio" else "Definir PIN de Pxio") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Ingresa un PIN numérico de 4 dígitos para proteger el acceso a la bóveda.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
          label = { Text("Nuevo PIN (4 dígitos)") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = confirmPin,
          onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
          label = { Text("Confirmar PIN") },
          singleLine = true,
          isError = confirmPin.length == 4 && confirmPin != pin,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSavePin(pin) },
        enabled = isValid,
      ) {
        Text("Guardar")
      }
    },
    dismissButton = {
      Row {
        if (hasExistingPin && canRemovePin) {
          TextButton(onClick = onRemovePin) {
            Text("Quitar PIN", color = MaterialTheme.colorScheme.error)
          }
        }
        TextButton(onClick = onDismiss) {
          Text("Cancelar")
        }
      }
    },
  )
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 10.dp),
      )
      content()
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(10.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

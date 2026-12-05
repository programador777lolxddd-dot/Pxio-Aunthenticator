package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.TotpAccountEntity
import com.example.data.TotpRepository
import com.example.totp.Base32Codec
import com.example.totp.OtpAuthParseResult
import com.example.totp.OtpAuthUriParser
import com.example.totp.QrCodeGenerator
import com.example.totp.TotpAlgorithm
import com.example.ui.TotpCodeItem
import com.example.ui.theme.IssuerBadgeColors
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMethodPickerSheet(
  onDismiss: () -> Unit,
  onScanCamera: () -> Unit,
  onPickGalleryQr: () -> Unit,
  onManualEntry: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Agregar cuenta 2FA",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Elige cómo deseas importar tu clave de autenticación TOTP.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))

      MethodOptionCard(
        icon = Icons.Filled.QrCodeScanner,
        title = "Escanear código QR",
        subtitle = "Usa la cámara en tiempo real para leer el QR",
        accent = MaterialTheme.colorScheme.primary,
        testTag = "method_scan_qr",
        onClick = {
          onDismiss()
          onScanCamera()
        },
      )

      MethodOptionCard(
        icon = Icons.Filled.PhotoLibrary,
        title = "Imagen QR desde galería",
        subtitle = "Selecciona una captura de pantalla con QR",
        accent = MaterialTheme.colorScheme.secondary,
        testTag = "method_pick_gallery",
        onClick = {
          onDismiss()
          onPickGalleryQr()
        },
      )

      MethodOptionCard(
        icon = Icons.Filled.Key,
        title = "Ingresar clave o URI manualmente",
        subtitle = "Escribe tu clave Base32 o pega un enlace otpauth://",
        accent = MaterialTheme.colorScheme.tertiary,
        testTag = "method_manual_entry",
        onClick = {
          onDismiss()
          onManualEntry()
        },
      )
    }
  }
}

@Composable
private fun MethodOptionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag)
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = accent)
      }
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
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditAccountSheet(
  existingAccount: TotpAccountEntity? = null,
  onDismiss: () -> Unit,
  onSaveNew: (
    issuer: String,
    accountName: String,
    secret: String,
    algorithm: TotpAlgorithm,
    digits: Int,
    period: Int,
    colorIndex: Int,
  ) -> Unit,
  onSaveEdit: (TotpAccountEntity) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val clipboardManager = LocalClipboardManager.current

  var issuer by remember { mutableStateOf(existingAccount?.issuer ?: "") }
  var accountName by remember { mutableStateOf(existingAccount?.accountName ?: "") }
  var secret by remember { mutableStateOf(existingAccount?.secret ?: "") }
  var algorithm by remember { mutableStateOf(existingAccount?.totpAlgorithm ?: TotpAlgorithm.SHA1) }
  var digits by remember { mutableIntStateOf(existingAccount?.digits ?: 6) }
  var period by remember { mutableIntStateOf(existingAccount?.period ?: 30) }
  var colorIndex by remember {
    mutableIntStateOf(existingAccount?.colorIndex ?: 0)
  }
  var showSecret by remember { mutableStateOf(existingAccount == null) }
  var showAdvanced by remember { mutableStateOf(false) }
  var uriError by remember { mutableStateOf<String?>(null) }

  val isSecretValid = remember(secret) { Base32Codec.isValid(secret) }
  val canSave = issuer.isNotBlank() && isSecretValid

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existingAccount == null) "Nueva clave TOTP" else "Editar cuenta",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (existingAccount == null) {
          TextButton(
            onClick = {
              val clip = clipboardManager.getText()?.text.orEmpty().trim()
              if (clip.startsWith("otpauth://", ignoreCase = true)) {
                when (val parsed = OtpAuthUriParser.parse(clip)) {
                  is OtpAuthParseResult.Success -> {
                    issuer = parsed.data.issuer
                    accountName = parsed.data.accountName
                    secret = parsed.data.secret
                    algorithm = parsed.data.algorithm
                    digits = parsed.data.digits
                    period = parsed.data.period
                    colorIndex = TotpRepository.defaultColorIndex(parsed.data.issuer)
                    uriError = null
                  }
                  is OtpAuthParseResult.Error -> uriError = parsed.message
                }
              } else if (Base32Codec.isValid(clip)) {
                secret = Base32Codec.normalize(clip)
                uriError = null
              } else {
                uriError = "El portapapeles no contiene una URI otpauth:// ni clave Base32."
              }
            },
            modifier = Modifier.testTag("paste_otpauth_button"),
          ) {
            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pegar URI / Clave")
          }
        }
      }

      if (uriError != null) {
        Text(
          text = uriError.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      if (existingAccount == null) {
        val quickServices = listOf("Google", "GitHub", "Discord", "Microsoft", "AWS", "Binance")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickServices.forEach { service ->
            FilterChip(
              selected = issuer.equals(service, ignoreCase = true),
              onClick = {
                issuer = service
                colorIndex = TotpRepository.defaultColorIndex(service)
              },
              label = { Text(service) },
            )
          }
        }
      }

      OutlinedTextField(
        value = issuer,
        onValueChange = {
          issuer = it
          if (existingAccount == null && it.isNotBlank()) {
            colorIndex = TotpRepository.defaultColorIndex(it)
          }
        },
        label = { Text("Servicio / Emisor *") },
        placeholder = { Text("Ej. GitHub, Google, Discord") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("issuer_input"),
      )

      OutlinedTextField(
        value = accountName,
        onValueChange = { accountName = it },
        label = { Text("Cuenta o correo") },
        placeholder = { Text("Ej. usuario@correo.com") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("account_input"),
      )

      OutlinedTextField(
        value = secret,
        onValueChange = { secret = it.uppercase() },
        label = { Text("Clave secreta (Base32) *") },
        placeholder = { Text("Ej. JBSWY3DPEHPK3PXP") },
        singleLine = true,
        isError = secret.isNotBlank() && !isSecretValid,
        supportingText = {
          if (secret.isNotBlank() && !isSecretValid) {
            Text("Usa caracteres Base32 válidos (A-Z, 2-7)")
          }
        },
        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
          IconButton(onClick = { showSecret = !showSecret }) {
            Icon(
              imageVector = if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = "Mostrar u ocultar clave secreta",
            )
          }
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("secret_input"),
      )

      // Color badge picker
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Color de insignia",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          IssuerBadgeColors.forEachIndexed { idx, color ->
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                  if (colorIndex == idx) {
                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                  } else {
                    Modifier
                  }
                )
                .clickable { colorIndex = idx },
              contentAlignment = Alignment.Center,
            ) {
              if (colorIndex == idx) {
                Icon(
                  Icons.Filled.Check,
                  contentDescription = null,
                  tint = Color.Black,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      TextButton(
        onClick = { showAdvanced = !showAdvanced },
        modifier = Modifier.align(Alignment.Start),
      ) {
        Text("Parámetros avanzados (algoritmo, dígitos, período)")
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = null,
        )
      }

      AnimatedVisibility(visible = showAdvanced) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Algoritmo", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TotpAlgorithm.entries.forEach { algo ->
              FilterChip(
                selected = algorithm == algo,
                onClick = { algorithm = algo },
                label = { Text(algo.label) },
              )
            }
          }

          Text("Dígitos", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(6, 7, 8).forEach { d ->
              FilterChip(
                selected = digits == d,
                onClick = { digits = d },
                label = { Text("$d dígitos") },
              )
            }
          }

          Text("Período de rotación", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 60).forEach { p ->
              FilterChip(
                selected = period == p,
                onClick = { period = p },
                label = { Text("${p}s") },
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
        ) {
          Text("Cancelar")
        }
        Button(
          onClick = {
            if (existingAccount == null) {
              onSaveNew(issuer, accountName, secret, algorithm, digits, period, colorIndex)
            } else {
              onSaveEdit(
                existingAccount.copy(
                  issuer = issuer,
                  accountName = accountName,
                  secret = Base32Codec.normalize(secret),
                  algorithm = algorithm.uriParam,
                  digits = digits,
                  period = period,
                  colorIndex = colorIndex,
                )
              )
            }
          },
          enabled = canSave,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("save_account_button"),
        ) {
          Text(if (existingAccount == null) "Guardar clave" else "Actualizar")
        }
      }
    }
  }
}

@Composable
fun AccountDetailDialog(
  item: TotpCodeItem,
  onDismiss: () -> Unit,
  onCopyCode: (String) -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  var revealSecret by remember { mutableStateOf(false) }

  val otpUri = remember(item.entity) {
    OtpAuthUriParser.buildUri(
      issuer = item.entity.issuer,
      accountName = item.entity.accountName,
      secret = item.entity.secret,
      algorithm = item.entity.totpAlgorithm,
      digits = item.entity.digits,
      period = item.entity.period,
    )
  }

  val qrBitmap = remember(otpUri) { QrCodeGenerator.generateQrBitmap(otpUri, 512) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IssuerAvatar(issuer = item.entity.issuer, colorIndex = item.entity.colorIndex)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(item.entity.issuer, style = MaterialTheme.typography.titleLarge)
          Text(
            item.entity.accountName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = item.formattedCode,
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${item.entity.totpAlgorithm.label} • ${item.entity.digits} dígitos • ${item.entity.period}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            TotpTimerRing(remainingSeconds = item.remainingSeconds, progress = item.progress)
          }
        }

        if (qrBitmap != null) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = Color.White,
            modifier = Modifier.padding(top = 4.dp),
          ) {
            Image(
              bitmap = qrBitmap,
              contentDescription = "Código QR de respaldo para ${item.entity.issuer}",
              modifier = Modifier
                .size(190.dp)
                .padding(10.dp),
            )
          }
          Text(
            text = "Escanea este QR en otro dispositivo para transferir esta cuenta.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (revealSecret) item.entity.secret else "••••••••••••••••",
              style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { revealSecret = !revealSecret }) {
              Icon(
                if (revealSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = "Ver clave secreta",
              )
            }
            IconButton(
              onClick = {
                clipboardManager.setText(AnnotatedString(item.entity.secret))
                onCopyCode("Clave secreta copiada")
              },
            ) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar clave secreta")
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) {
        Text("Cerrar")
      }
    },
  )
}

@Composable
fun DeleteAccountConfirmDialog(
  account: TotpAccountEntity,
  onDismiss: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("¿Eliminar ${account.issuer}?") },
    text = {
      Text(
        "Se eliminará la clave TOTP de \"${account.accountName}\" de este dispositivo. Asegúrate de tener códigos de recuperación antes de borrarla."
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.testTag("confirm_delete_button"),
      ) {
        Text("Eliminar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar")
      }
    },
  )
}

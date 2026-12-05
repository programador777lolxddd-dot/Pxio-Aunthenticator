package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerScreen(
  onBack: () -> Unit,
  onQrScanned: (String) -> Unit,
  onPickGalleryImage: () -> Unit,
  onManualEntry: () -> Unit,
  scanError: String?,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var torchEnabled by remember { mutableStateOf(false) }
  var hasProcessedCode by remember { mutableStateOf(false) }

  // Reset detection flag when error is dismissed so user can scan again
  LaunchedEffect(scanError) {
    if (scanError == null) {
      hasProcessedCode = false
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black),
  ) {
    if (hasCameraPermission) {
      val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
      val scanner = remember {
        val options = BarcodeScannerOptions.Builder()
          .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
          .build()
        BarcodeScanning.getClient(options)
      }

      val cameraController = remember {
        LifecycleCameraController(context).apply {
          setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
      }

      DisposableEffect(lifecycleOwner) {
        cameraController.bindToLifecycle(lifecycleOwner)
        cameraController.setImageAnalysisAnalyzer(analysisExecutor) { imageProxy ->
          val mediaImage = imageProxy.image
          if (mediaImage != null && !hasProcessedCode) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
              .addOnSuccessListener { barcodes ->
                val rawValue = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                if (rawValue != null && !hasProcessedCode) {
                  hasProcessedCode = true
                  onQrScanned(rawValue)
                }
              }
              .addOnCompleteListener {
                imageProxy.close()
              }
          } else {
            imageProxy.close()
          }
        }
        onDispose {
          cameraController.clearImageAnalysisAnalyzer()
          cameraController.unbind()
          scanner.close()
          analysisExecutor.shutdown()
        }
      }

      AndroidView(
        factory = { ctx ->
          PreviewView(ctx).apply {
            controller = cameraController
            scaleType = PreviewView.ScaleType.FILL_CENTER
          }
        },
        modifier = Modifier.fillMaxSize(),
      )

      ScannerReticleOverlay(modifier = Modifier.fillMaxSize())

      // Bottom HUD controls
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (scanError != null) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = scanError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
              TextButton(onClick = onClearError) {
                Text("Reintentar", color = MaterialTheme.colorScheme.onErrorContainer)
              }
            }
          }
        } else {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.65f),
          ) {
            Text(
              text = "Apunta al código QR de autenticación 2FA",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(18.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalIconButton(
            onClick = {
              torchEnabled = !torchEnabled
              cameraController.enableTorch(torchEnabled)
            },
            colors = IconButtonDefaults.filledTonalIconButtonColors(
              containerColor = Color.Black.copy(alpha = 0.65f),
              contentColor = if (torchEnabled) MaterialTheme.colorScheme.primary else Color.White,
            ),
            modifier = Modifier
              .size(52.dp)
              .testTag("scanner_torch_button"),
          ) {
            Icon(
              imageVector = if (torchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
              contentDescription = "Alternar linterna",
            )
          }

          FilledTonalIconButton(
            onClick = onPickGalleryImage,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
              containerColor = Color.Black.copy(alpha = 0.65f),
              contentColor = Color.White,
            ),
            modifier = Modifier
              .size(52.dp)
              .testTag("scanner_gallery_button"),
          ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = "Elegir imagen QR de galería")
          }

          FilledTonalIconButton(
            onClick = onManualEntry,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
              containerColor = Color.Black.copy(alpha = 0.65f),
              contentColor = Color.White,
            ),
            modifier = Modifier
              .size(52.dp)
              .testTag("scanner_manual_button"),
          ) {
            Icon(Icons.Filled.Key, contentDescription = "Ingresar clave manualmente")
          }
        }
      }
    } else {
      // Permission denied / rationale fallback
      Column(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
          modifier = Modifier.size(72.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.CameraAlt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
          text = "Permiso de cámara requerido",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Permite el acceso a la cámara para escanear códigos QR TOTP, o importa una imagen desde tu galería sin permisos adicionales.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Text("Permitir cámara")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = onPickGalleryImage,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Importar QR desde galería")
        }
        Spacer(modifier = Modifier.height(6.dp))
        TextButton(
          onClick = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
              data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
          },
        ) {
          Text("Abrir ajustes de la app")
        }
      }
    }

    // Top bar overlay
    Row(
      modifier = Modifier
        .align(Alignment.TopStart)
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = Color.Black.copy(alpha = 0.55f),
          contentColor = Color.White,
        ),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("scanner_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a la bóveda")
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = "Escáner QR",
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun ScannerReticleOverlay(modifier: Modifier = Modifier) {
  val primaryColor = MaterialTheme.colorScheme.primary
  val transition = rememberInfiniteTransition(label = "laserBeam")
  val beamProgress by transition.animateFloat(
    initialValue = 0.08f,
    targetValue = 0.92f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1900, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "beamY",
  )

  Canvas(
    modifier = modifier.graphicsLayer {
      compositingStrategy = CompositingStrategy.Offscreen
    },
  ) {
    val boxSize = minOf(size.width, size.height) * 0.66f
    val left = (size.width - boxSize) / 2f
    val top = (size.height - boxSize) / 2f
    val cornerRadius = 24.dp.toPx()

    // Dimmed backdrop
    drawRect(color = Color.Black.copy(alpha = 0.58f))

    // Transparent cutout
    drawRoundRect(
      color = Color.Transparent,
      topLeft = Offset(left, top),
      size = Size(boxSize, boxSize),
      cornerRadius = CornerRadius(cornerRadius, cornerRadius),
      blendMode = BlendMode.Clear,
    )

    // Corner brackets
    val stroke = 4.dp.toPx()
    val bracketLen = 32.dp.toPx()
    val right = left + boxSize
    val bottom = top + boxSize

    // Top-left
    drawLine(primaryColor, Offset(left, top + bracketLen), Offset(left, top), stroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(left, top), Offset(left + bracketLen, top), stroke, StrokeCap.Round)

    // Top-right
    drawLine(primaryColor, Offset(right - bracketLen, top), Offset(right, top), stroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(right, top), Offset(right, top + bracketLen), stroke, StrokeCap.Round)

    // Bottom-left
    drawLine(primaryColor, Offset(left, bottom - bracketLen), Offset(left, bottom), stroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(left, bottom), Offset(left + bracketLen, bottom), stroke, StrokeCap.Round)

    // Bottom-right
    drawLine(primaryColor, Offset(right - bracketLen, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
    drawLine(primaryColor, Offset(right, bottom), Offset(right, bottom - bracketLen), stroke, StrokeCap.Round)

    // Animated scan beam
    val beamY = top + boxSize * beamProgress
    drawLine(
      color = primaryColor.copy(alpha = 0.85f),
      start = Offset(left + 14.dp.toPx(), beamY),
      end = Offset(right - 14.dp.toPx(), beamY),
      strokeWidth = 2.5.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }
}

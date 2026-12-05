package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.TotpAccountEntity
import com.example.ui.MainViewModel
import com.example.ui.TotpCodeItem
import com.example.ui.components.AccountDetailDialog
import com.example.ui.components.AddEditAccountSheet
import com.example.ui.components.AddMethodPickerSheet
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.screens.LockScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.PxioAuntenticatorTheme
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
object VaultRoute

@Serializable
object ScannerRoute

@Serializable
object SettingsRoute

class MainActivity : FragmentActivity() {

  private var suppressNextBackgroundLock = false

  fun suppressAutoLockForExternalFlow() {
    suppressNextBackgroundLock = true
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.setFlags(
      WindowManager.LayoutParams.FLAG_SECURE,
      WindowManager.LayoutParams.FLAG_SECURE,
    )
    enableEdgeToEdge()

    setContent {
      val viewModel: MainViewModel = viewModel()
      val preferences by viewModel.preferences.collectAsStateWithLifecycle()
      val accountCount by viewModel.accountCount.collectAsStateWithLifecycle()
      val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
      val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
      val lifecycleOwner = LocalLifecycleOwner.current

      // Re-lock automatically when app returns from background (ignoring external pickers/prompts)
      DisposableEffect(lifecycleOwner, this) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_STOP) {
            if (suppressNextBackgroundLock) {
              suppressNextBackgroundLock = false
            } else if (!isChangingConfigurations) {
              viewModel.lockVaultIfEnabled()
            }
          } else if (event == Lifecycle.Event.ON_RESUME) {
            suppressNextBackgroundLock = false
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      LaunchedEffect(preferences.blockScreenshots) {
        if (preferences.blockScreenshots) {
          window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
          )
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }

      val canUseSystemAuth = remember(this) { canAuthenticateWithDevice(this) }

      @Suppress("DEPRECATION")
      val keyguardLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
      ) { result ->
        if (result.resultCode == RESULT_OK) {
          viewModel.unlockVault()
        }
      }

      PxioAuntenticatorTheme(themeMode = preferences.themeMode) {
        if (!prefsLoaded) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        } else {
          val shouldShowLock = preferences.biometricLockEnabled && isUnlocked != true
          if (shouldShowLock) {
          var lockError by remember { mutableStateOf<String?>(null) }

          val triggerSystemAuth = remember(this, canUseSystemAuth) {
            {
              if (canUseSystemAuth) {
                suppressAutoLockForExternalFlow()
                launchSystemAuthentication(
                  activity = this,
                  onSuccess = {
                    lockError = null
                    viewModel.unlockVault()
                  },
                  onFallbackLegacyKeyguard = { intent ->
                    suppressAutoLockForExternalFlow()
                    keyguardLauncher.launch(intent)
                  },
                  onError = { msg -> lockError = msg },
                )
              }
            }
          }

          LaunchedEffect(canUseSystemAuth, shouldShowLock) {
            if (shouldShowLock && canUseSystemAuth) {
              triggerSystemAuth()
            }
          }

          LockScreen(
            canUseSystemAuth = canUseSystemAuth,
            hasAppPin = preferences.hasAppPin,
            errorMessage = lockError,
            onUnlockWithSystem = triggerSystemAuth,
            onVerifyPin = { pin ->
              val ok = viewModel.verifyAndUnlockWithPin(pin)
              if (ok) lockError = null
              ok
            },
            onCreatePin = { pin ->
              lockError = null
              viewModel.setAppPin(pin)
            },
            onOpenSystemSecuritySettings = {
              suppressAutoLockForExternalFlow()
              startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
            },
          )
        } else {
          PxioAppShell(
            viewModel = viewModel,
            preferences = preferences,
            accountCount = accountCount,
            canUseSystemAuth = canUseSystemAuth,
            onLaunchExternalFlow = ::suppressAutoLockForExternalFlow,
          )
        }
        }
      }
    }
  }

  private fun canAuthenticateWithDevice(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val biometricResult = manager.canAuthenticate(
      BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    )
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    return biometricResult == BiometricManager.BIOMETRIC_SUCCESS || (keyguard?.isDeviceSecure == true)
  }

  private fun launchSystemAuthentication(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onFallbackLegacyKeyguard: (Intent) -> Unit,
    onError: (String) -> Unit,
  ) {
    val biometricManager = BiometricManager.from(activity)
    val canBiometric = biometricManager.canAuthenticate(
      BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    ) == BiometricManager.BIOMETRIC_SUCCESS

    if (!canBiometric && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
      val keyguard = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
      @Suppress("DEPRECATION")
      val intent = keyguard?.createConfirmDeviceCredentialIntent(
        activity.getString(R.string.biometric_prompt_title),
        activity.getString(R.string.biometric_prompt_subtitle),
      )
      if (intent != null) {
        onFallbackLegacyKeyguard(intent)
        return
      }
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val biometricPrompt = BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
            errorCode != BiometricPrompt.ERROR_CANCELED
          ) {
            onError(errString.toString())
          }
        }
      },
    )

    val builder = BiometricPrompt.PromptInfo.Builder()
      .setTitle(activity.getString(R.string.biometric_prompt_title))
      .setSubtitle(activity.getString(R.string.biometric_prompt_subtitle))
      .setAllowedAuthenticators(
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
          BiometricManager.Authenticators.DEVICE_CREDENTIAL
      )

    runCatching {
      biometricPrompt.authenticate(builder.build())
    }.onFailure { err ->
      onError(err.localizedMessage ?: "No se pudo abrir la autenticación del dispositivo.")
    }
  }
}

@Composable
private fun PxioAppShell(
  viewModel: MainViewModel,
  preferences: com.example.data.VaultPreferences,
  accountCount: Int,
  canUseSystemAuth: Boolean,
  onLaunchExternalFlow: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
  val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()

  var showAddMethodPicker by remember { mutableStateOf(false) }
  var showManualAddSheet by remember { mutableStateOf(false) }
  var editingAccount by remember { mutableStateOf<TotpAccountEntity?>(null) }
  var detailItem by remember { mutableStateOf<TotpCodeItem?>(null) }
  var deletingAccount by remember { mutableStateOf<TotpAccountEntity?>(null) }
  var scannerError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    viewModel.events.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        val image = InputImage.fromFilePath(context, uri)
        val options = BarcodeScannerOptions.Builder()
          .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
          .build()
        BarcodeScanning.getClient(options).process(image)
          .addOnSuccessListener { barcodes ->
            val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
            if (raw == null) {
              viewModel.emitMessage("No se detectó ningún código QR válido en la imagen.")
            } else {
              viewModel.importFromOtpAuthUri(
                rawUri = raw,
                onSuccess = { issuer ->
                  viewModel.emitMessage("Cuenta $issuer agregada desde imagen QR")
                  if (currentDestination?.hasRoute<ScannerRoute>() == true) {
                    navController.popBackStack()
                  }
                },
                onError = { msg -> viewModel.emitMessage(msg) },
              )
            }
          }
          .addOnFailureListener {
            viewModel.emitMessage("No se pudo analizar la imagen seleccionada.")
          }
      }.onFailure {
        viewModel.emitMessage("Error al abrir la imagen.")
      }
    }
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val json = viewModel.buildBackupJson()
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
          }
        }.onSuccess {
          viewModel.emitMessage("Respaldo exportado correctamente")
        }.onFailure {
          viewModel.emitMessage("No se pudo guardar el respaldo")
        }
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.onSuccess { content ->
          viewModel.importBackupText(content)
        }.onFailure {
          viewModel.emitMessage("No se pudo leer el archivo seleccionado")
        }
      }
    }
  }

  val launchPhotoPicker = {
    onLaunchExternalFlow()
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
  }

  val isVault = currentDestination?.hasRoute<VaultRoute>() == true
  val isSettings = currentDestination?.hasRoute<SettingsRoute>() == true
  val isScanner = currentDestination?.hasRoute<ScannerRoute>() == true

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavRail && !isScanner) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          NavigationRailItem(
            selected = isVault,
            onClick = {
              navController.navigate(VaultRoute) {
                popUpTo<VaultRoute> { saveState = true }
                launchSingleTop = true
                restoreState = true
              }
            },
            icon = {
              Icon(
                if (isVault) Icons.Filled.Shield else Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.nav_vault),
              )
            },
            label = { Text(stringResource(R.string.nav_vault)) },
            modifier = Modifier.testTag("nav_vault"),
          )
          NavigationRailItem(
            selected = isSettings,
            onClick = {
              navController.navigate(SettingsRoute) {
                popUpTo<VaultRoute> { saveState = true }
                launchSingleTop = true
                restoreState = true
              }
            },
            icon = {
              Icon(
                if (isSettings) Icons.Filled.Security else Icons.Outlined.Security,
                contentDescription = stringResource(R.string.nav_settings),
              )
            },
            label = { Text(stringResource(R.string.nav_settings)) },
            modifier = Modifier.testTag("nav_settings"),
          )
        }
      }

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
          if (isVault) {
            FloatingActionButton(
              onClick = { showAddMethodPicker = true },
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.testTag("fab_add_account"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = "Agregar cuenta TOTP")
            }
          }
        },
        bottomBar = {
          if (!useNavRail && !isScanner) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              NavigationBarItem(
                selected = isVault,
                onClick = {
                  navController.navigate(VaultRoute) {
                    popUpTo<VaultRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    if (isVault) Icons.Filled.Shield else Icons.Outlined.Shield,
                    contentDescription = null,
                  )
                },
                label = { Text(stringResource(R.string.nav_vault)) },
                modifier = Modifier.testTag("nav_vault"),
              )
              NavigationBarItem(
                selected = isSettings,
                onClick = {
                  navController.navigate(SettingsRoute) {
                    popUpTo<VaultRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    if (isSettings) Icons.Filled.Security else Icons.Outlined.Security,
                    contentDescription = null,
                  )
                },
                label = { Text(stringResource(R.string.nav_settings)) },
                modifier = Modifier.testTag("nav_settings"),
              )
            }
          }
        },
        modifier = Modifier.weight(1f),
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = VaultRoute,
          enterTransition = { fadeIn(animationSpec = tween(140)) },
          exitTransition = { fadeOut(animationSpec = tween(100)) },
          popEnterTransition = { fadeIn(animationSpec = tween(140)) },
          popExitTransition = { fadeOut(animationSpec = tween(100)) },
          modifier = Modifier.padding(innerPadding),
        ) {
          composable<VaultRoute> {
            val vaultUiState by viewModel.uiState.collectAsStateWithLifecycle()
            VaultScreen(
              uiState = vaultUiState,
              onSearchQueryChange = viewModel::setSearchQuery,
              onFilterChange = viewModel::setFilter,
              onRevealAccount = viewModel::revealAccountTemporarily,
              onCopySuccess = { issuer ->
                viewModel.emitMessage(context.getString(R.string.code_copied_snackbar, issuer))
              },
              onShowDetail = { detailItem = it },
              onTogglePin = viewModel::togglePinned,
              onEditAccount = { editingAccount = it },
              onDeleteAccount = { deletingAccount = it },
              onOpenScanner = {
                scannerError = null
                onLaunchExternalFlow()
                navController.navigate(ScannerRoute)
              },
              onOpenManualAdd = { showManualAddSheet = true },
              onPickQrFromGallery = launchPhotoPicker,
            )
          }

          composable<ScannerRoute> {
            QrScannerScreen(
              onBack = { navController.popBackStack() },
              onQrScanned = { raw ->
                viewModel.importFromOtpAuthUri(
                  rawUri = raw,
                  onSuccess = { issuer ->
                    scannerError = null
                    viewModel.emitMessage("Cuenta $issuer agregada")
                    navController.popBackStack()
                  },
                  onError = { err ->
                    scannerError = err
                  },
                )
              },
              onPickGalleryImage = launchPhotoPicker,
              onManualEntry = {
                navController.popBackStack()
                showManualAddSheet = true
              },
              scanError = scannerError,
              onClearError = { scannerError = null },
            )
          }

          composable<SettingsRoute> {
            SettingsScreen(
              preferences = preferences,
              accountCount = accountCount,
              canUseSystemAuth = canUseSystemAuth,
              isCheckingUpdate = isCheckingUpdate,
              availableUpdate = availableUpdate,
              onToggleBlockScreenshots = viewModel::setBlockScreenshots,
              onToggleHideCodes = viewModel::setHideCodesUntilTapped,
              onToggleNextCodePreview = viewModel::setShowNextCodePreview,
              onToggleBiometricLock = viewModel::setBiometricLockEnabled,
              onSetAppPin = viewModel::setAppPin,
              onClearAppPin = viewModel::clearAppPin,
              onLockNow = viewModel::lockVaultIfEnabled,
              onThemeModeChange = viewModel::setThemeMode,
              onExportBackup = {
                onLaunchExternalFlow()
                exportLauncher.launch("pxio_auntenticator_respaldo.json")
              },
              onImportBackup = {
                onLaunchExternalFlow()
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
              },
              onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
              onOpenUpdateUrl = { url ->
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure {
                  viewModel.emitMessage("No se pudo abrir el enlace de actualización.")
                }
              },
            )
          }
        }
      }
    }
  }

  if (showAddMethodPicker) {
    AddMethodPickerSheet(
      onDismiss = { showAddMethodPicker = false },
      onScanCamera = {
        scannerError = null
        onLaunchExternalFlow()
        navController.navigate(ScannerRoute)
      },
      onPickGalleryQr = launchPhotoPicker,
      onManualEntry = { showManualAddSheet = true },
    )
  }

  if (showManualAddSheet) {
    AddEditAccountSheet(
      existingAccount = null,
      onDismiss = { showManualAddSheet = false },
      onSaveNew = { issuer, accountName, secret, algorithm, digits, period, colorIndex ->
        viewModel.addManualAccount(
          issuer = issuer,
          accountName = accountName,
          secret = secret,
          algorithm = algorithm,
          digits = digits,
          period = period,
          colorIndex = colorIndex,
          onDone = { showManualAddSheet = false },
        )
      },
      onSaveEdit = {},
    )
  }

  editingAccount?.let { account ->
    AddEditAccountSheet(
      existingAccount = account,
      onDismiss = { editingAccount = null },
      onSaveNew = { _, _, _, _, _, _, _ -> },
      onSaveEdit = { updated ->
        viewModel.updateAccount(updated) {
          editingAccount = null
        }
      },
    )
  }

  detailItem?.let { current ->
    val vaultUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val liveItem = vaultUiState.items.firstOrNull { it.entity.id == current.entity.id } ?: current
    AccountDetailDialog(
      item = liveItem,
      onDismiss = { detailItem = null },
      onCopyCode = { msg -> viewModel.emitMessage(msg) },
    )
  }

  deletingAccount?.let { account ->
    DeleteAccountConfirmDialog(
      account = account,
      onDismiss = { deletingAccount = null },
      onConfirmDelete = {
        viewModel.deleteAccount(account)
        deletingAccount = null
      },
    )
  }

  availableUpdate?.let { update ->
    AlertDialog(
      onDismissRequest = viewModel::dismissUpdateBanner,
      icon = {
        Icon(
          imageVector = Icons.Filled.SystemUpdate,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = {
        Text("Actualización disponible (${update.versionTag})")
      },
      text = {
        Text(
          text = if (update.notes.isNotBlank()) {
            "Hay una nueva versión de Pxio Auntenticator lista para descargar.\n\n${update.notes.take(280)}"
          } else {
            "Hay una nueva versión de Pxio Auntenticator lista para descargar desde GitHub Releases."
          },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.dismissUpdateBanner()
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.actionUrl)))
            }.onFailure {
              viewModel.emitMessage("No se pudo abrir el enlace de actualización.")
            }
          },
          modifier = Modifier.testTag("update_confirm_button"),
        ) {
          Text("Actualizar")
        }
      },
      dismissButton = {
        TextButton(onClick = viewModel::dismissUpdateBanner) {
          Text("Más tarde")
        }
      },
    )
  }
}

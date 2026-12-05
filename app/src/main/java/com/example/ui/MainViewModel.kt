package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ThemeMode
import com.example.data.TotpAccountEntity
import com.example.data.TotpRepository
import com.example.data.VaultPreferences
import com.example.data.VaultPreferencesRepository
import com.example.totp.Base32Codec
import com.example.totp.OtpAuthParseResult
import com.example.totp.OtpAuthUriParser
import com.example.totp.TotpAlgorithm
import com.example.totp.TotpGenerator
import com.example.update.AvailableUpdate
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class VaultFilter(val label: String) {
  ALL("Todas"),
  PINNED("Fijadas"),
}

data class TotpCodeItem(
  val entity: TotpAccountEntity,
  val formattedCode: String,
  val rawCode: String,
  val nextFormattedCode: String,
  val remainingSeconds: Int,
  val progress: Float,
  val isRevealed: Boolean,
)

data class VaultUiState(
  val items: List<TotpCodeItem> = emptyList(),
  val totalAccountsCount: Int = 0,
  val searchQuery: String = "",
  val filter: VaultFilter = VaultFilter.ALL,
  val preferences: VaultPreferences = VaultPreferences(),
  val isLoaded: Boolean = false,
)

class MainViewModel @JvmOverloads constructor(
  application: Application,
) : AndroidViewModel(application) {

  private val repository = TotpRepository(AppDatabase.getInstance(application).totpAccountDao())
  private val prefsRepository = VaultPreferencesRepository(application)

  private val searchQuery = MutableStateFlow("")
  private val selectedFilter = MutableStateFlow(VaultFilter.ALL)
  private val nowMillis = MutableStateFlow(System.currentTimeMillis())
  private val revealedIds = MutableStateFlow<Set<Long>>(emptySet())

  private val _isUnlocked = MutableStateFlow<Boolean?>(null)
  val isUnlocked: StateFlow<Boolean?> = _isUnlocked

  private val _prefsLoaded = MutableStateFlow(false)
  val prefsLoaded: StateFlow<Boolean> = _prefsLoaded

  private val _availableUpdate = MutableStateFlow<AvailableUpdate?>(null)
  val availableUpdate: StateFlow<AvailableUpdate?> = _availableUpdate

  private val _isCheckingUpdate = MutableStateFlow(false)
  val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate

  private val _events = MutableSharedFlow<String>()
  val events = _events.asSharedFlow()

  val preferences: StateFlow<VaultPreferences> = prefsRepository.preferences
    .onEach { prefs ->
      if (_isUnlocked.value == null) {
        _isUnlocked.value = !prefs.biometricLockEnabled
      }
      _prefsLoaded.value = true
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = VaultPreferences(),
    )

  val accountCount: StateFlow<Int> = repository.accounts
    .map { it.size }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = 0,
    )

  val uiState: StateFlow<VaultUiState> = combine(
    repository.accounts,
    searchQuery,
    selectedFilter,
    prefsRepository.preferences,
    nowMillis,
    revealedIds,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val accounts = values[0] as List<TotpAccountEntity>
    val query = values[1] as String
    val filter = values[2] as VaultFilter
    val prefs = values[3] as VaultPreferences
    val now = values[4] as Long
    @Suppress("UNCHECKED_CAST")
    val revealed = values[5] as Set<Long>

    val filtered = accounts.filter { account ->
      val matchesFilter = filter == VaultFilter.ALL || account.isPinned
      val matchesQuery = query.isBlank() ||
        account.issuer.contains(query, ignoreCase = true) ||
        account.accountName.contains(query, ignoreCase = true)
      matchesFilter && matchesQuery
    }

    val items = filtered.map { entity ->
      val code = runCatching {
        TotpGenerator.generateCode(
          secret = entity.secret,
          timeMillis = now,
          periodSeconds = entity.period,
          digits = entity.digits,
          algorithm = entity.totpAlgorithm,
        )
      }.getOrDefault("------")

      val nextCode = runCatching {
        TotpGenerator.generateNextCode(
          secret = entity.secret,
          timeMillis = now,
          periodSeconds = entity.period,
          digits = entity.digits,
          algorithm = entity.totpAlgorithm,
        )
      }.getOrDefault("------")

      TotpCodeItem(
        entity = entity,
        formattedCode = TotpGenerator.formatCode(code),
        rawCode = code,
        nextFormattedCode = TotpGenerator.formatCode(nextCode),
        remainingSeconds = TotpGenerator.remainingSeconds(now, entity.period),
        progress = TotpGenerator.progressFraction(now, entity.period),
        isRevealed = !prefs.hideCodesUntilTapped || entity.id in revealed,
      )
    }

    VaultUiState(
      items = items,
      totalAccountsCount = accounts.size,
      searchQuery = query,
      filter = filter,
      preferences = prefs,
      isLoaded = true,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = VaultUiState(),
  )

  init {
    viewModelScope.launch {
      while (isActive) {
        nowMillis.value = System.currentTimeMillis()
        delay(100L)
      }
    }
    checkForUpdates(manual = false)
  }

  fun checkForUpdates(manual: Boolean) {
    if (_isCheckingUpdate.value) return
    viewModelScope.launch {
      _isCheckingUpdate.value = true
      try {
        when (val result = UpdateChecker.checkLatestRelease()) {
          is UpdateCheckResult.UpdateAvailable -> {
            _availableUpdate.value = result.update
          }
          UpdateCheckResult.UpToDate -> {
            if (manual) emitMessage("Pxio Auntenticator ya está actualizado")
          }
          UpdateCheckResult.OfflineOrUnavailable -> {
            if (manual) emitMessage("No se pudo comprobar si hay actualizaciones")
          }
        }
      } finally {
        _isCheckingUpdate.value = false
      }
    }
  }

  fun dismissUpdateBanner() {
    _availableUpdate.value = null
  }

  fun setSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun setFilter(filter: VaultFilter) {
    selectedFilter.value = filter
  }

  fun unlockVault() {
    _isUnlocked.value = true
  }

  fun lockVaultIfEnabled() {
    if (preferences.value.biometricLockEnabled) {
      _isUnlocked.value = false
    }
  }

  fun revealAccountTemporarily(accountId: Long) {
    if (!preferences.value.hideCodesUntilTapped) return
    revealedIds.update { it + accountId }
    viewModelScope.launch {
      delay(10_000L)
      revealedIds.update { it - accountId }
    }
  }

  fun addManualAccount(
    issuer: String,
    accountName: String,
    secret: String,
    algorithm: TotpAlgorithm,
    digits: Int,
    period: Int,
    colorIndex: Int,
    onDone: () -> Unit,
  ) {
    if (!Base32Codec.isValid(secret)) {
      emitMessage("La clave secreta Base32 no es válida.")
      return
    }
    viewModelScope.launch {
      repository.addAccount(
        issuer = issuer,
        accountName = accountName,
        secret = secret,
        algorithm = algorithm,
        digits = digits,
        period = period,
        colorIndex = colorIndex,
      )
      emitMessage("Cuenta ${issuer.ifBlank { "TOTP" }} agregada a la bóveda")
      onDone()
    }
  }

  fun importFromOtpAuthUri(rawUri: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
    when (val result = OtpAuthUriParser.parse(rawUri)) {
      is OtpAuthParseResult.Success -> {
        val data = result.data
        viewModelScope.launch {
          repository.addAccount(
            issuer = data.issuer,
            accountName = data.accountName,
            secret = data.secret,
            algorithm = data.algorithm,
            digits = data.digits,
            period = data.period,
          )
          onSuccess(data.issuer)
        }
      }
      is OtpAuthParseResult.Error -> onError(result.message)
    }
  }

  fun updateAccount(entity: TotpAccountEntity, onDone: () -> Unit) {
    if (!Base32Codec.isValid(entity.secret)) {
      emitMessage("La clave secreta Base32 no es válida.")
      return
    }
    viewModelScope.launch {
      repository.updateAccount(entity)
      emitMessage("Cuenta actualizada")
      onDone()
    }
  }

  fun togglePinned(entity: TotpAccountEntity) {
    viewModelScope.launch {
      repository.togglePinned(entity.id, entity.isPinned)
    }
  }

  fun deleteAccount(entity: TotpAccountEntity) {
    viewModelScope.launch {
      repository.deleteAccount(entity.id)
      emitMessage("Cuenta ${entity.issuer} eliminada")
    }
  }

  fun setHideCodesUntilTapped(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepository.setHideCodesUntilTapped(enabled)
      if (!enabled) revealedIds.value = emptySet()
    }
  }

  fun setBlockScreenshots(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setBlockScreenshots(enabled) }
  }

  fun setBiometricLockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepository.setBiometricLockEnabled(enabled)
      if (!enabled) _isUnlocked.value = true
    }
  }

  fun setShowNextCodePreview(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.setShowNextCodePreview(enabled) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepository.setThemeMode(mode) }
  }

  fun setAppPin(pin: String) {
    viewModelScope.launch {
      prefsRepository.setAppPin(pin)
      _isUnlocked.value = true
      emitMessage("PIN de acceso configurado")
    }
  }

  fun clearAppPin() {
    viewModelScope.launch {
      prefsRepository.clearAppPin()
      emitMessage("PIN de Pxio eliminado")
    }
  }

  fun verifyAndUnlockWithPin(pin: String): Boolean {
    val prefs = preferences.value
    val ok = VaultPreferencesRepository.verifyPin(pin, prefs.appPinHash, prefs.appPinSalt)
    if (ok) {
      _isUnlocked.value = true
    }
    return ok
  }

  suspend fun buildBackupJson(): String = repository.exportAsJson()

  fun importBackupText(rawText: String) {
    viewModelScope.launch {
      repository.importFromText(rawText)
        .onSuccess { count ->
          emitMessage("Se importaron $count cuentas correctamente")
        }
        .onFailure { err ->
          emitMessage(err.message ?: "No se pudo importar el respaldo")
        }
    }
  }

  fun emitMessage(message: String) {
    viewModelScope.launch { _events.emit(message) }
  }
}

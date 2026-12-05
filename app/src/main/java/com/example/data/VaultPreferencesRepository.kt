package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "pxio_vault_prefs")

enum class ThemeMode(val label: String) {
  DARK("Oscuro"),
  LIGHT("Claro"),
  SYSTEM("Sistema");

  companion object {
    fun fromName(name: String?): ThemeMode =
      entries.firstOrNull { it.name == name } ?: DARK
  }
}

data class VaultPreferences(
  val hideCodesUntilTapped: Boolean = false,
  val blockScreenshots: Boolean = true,
  val biometricLockEnabled: Boolean = true,
  val showNextCodePreview: Boolean = true,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val hasAppPin: Boolean = false,
  val appPinHash: String? = null,
  val appPinSalt: String? = null,
)

class VaultPreferencesRepository(private val context: Context) {
  private object Keys {
    val HIDE_CODES = booleanPreferencesKey("hide_codes_until_tapped")
    val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
    val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
    val SHOW_NEXT_CODE = booleanPreferencesKey("show_next_code_preview")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
    val APP_PIN_SALT = stringPreferencesKey("app_pin_salt")
  }

  val preferences: Flow<VaultPreferences> = context.vaultDataStore.data.map { prefs ->
    val hash = prefs[Keys.APP_PIN_HASH]
    val salt = prefs[Keys.APP_PIN_SALT]
    VaultPreferences(
      hideCodesUntilTapped = prefs[Keys.HIDE_CODES] ?: false,
      blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: true,
      biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: true,
      showNextCodePreview = prefs[Keys.SHOW_NEXT_CODE] ?: true,
      themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
      hasAppPin = !hash.isNullOrBlank() && !salt.isNullOrBlank(),
      appPinHash = hash,
      appPinSalt = salt,
    )
  }

  suspend fun setHideCodesUntilTapped(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.HIDE_CODES] = enabled }
  }

  suspend fun setBlockScreenshots(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = enabled }
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
  }

  suspend fun setShowNextCodePreview(enabled: Boolean) {
    context.vaultDataStore.edit { it[Keys.SHOW_NEXT_CODE] = enabled }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.vaultDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setAppPin(pin: String) {
    val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
    val hashHex = hashPin(pin, saltHex)
    context.vaultDataStore.edit {
      it[Keys.APP_PIN_SALT] = saltHex
      it[Keys.APP_PIN_HASH] = hashHex
      it[Keys.BIOMETRIC_LOCK] = true
    }
  }

  suspend fun clearAppPin() {
    context.vaultDataStore.edit {
      it.remove(Keys.APP_PIN_SALT)
      it.remove(Keys.APP_PIN_HASH)
    }
  }

  companion object {
    fun verifyPin(pin: String, expectedHash: String?, salt: String?): Boolean {
      if (expectedHash.isNullOrBlank() || salt.isNullOrBlank()) return false
      return MessageDigest.isEqual(
        hashPin(pin, salt).toByteArray(Charsets.UTF_8),
        expectedHash.toByteArray(Charsets.UTF_8),
      )
    }

    private fun hashPin(pin: String, salt: String): String {
      val digest = MessageDigest.getInstance("SHA-256")
        .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
      return digest.joinToString("") { "%02x".format(it) }
    }
  }
}

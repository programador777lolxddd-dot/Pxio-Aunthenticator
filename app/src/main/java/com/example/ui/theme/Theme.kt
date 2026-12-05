package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

@Immutable
data class PxioExtendedColors(
  val timerSafe: Color,
  val timerWarning: Color,
  val timerCritical: Color,
  val vaultGlow: Color,
  val cardBorder: Color,
  val monoCode: Color,
)

val LocalPxioExtendedColors = staticCompositionLocalOf {
  PxioExtendedColors(
    timerSafe = PxioEmerald,
    timerWarning = PxioAmber,
    timerCritical = PxioCoral,
    vaultGlow = PxioEmerald.copy(alpha = 0.14f),
    cardBorder = VaultObsidianOutlineVariant,
    monoCode = VaultTextPrimary,
  )
}

private val DarkColorScheme = darkColorScheme(
  primary = PxioEmerald,
  onPrimary = PxioOnEmerald,
  primaryContainer = PxioEmeraldContainer,
  onPrimaryContainer = PxioOnEmeraldContainer,
  secondary = PxioCyan,
  onSecondary = PxioOnCyan,
  secondaryContainer = PxioCyanContainer,
  onSecondaryContainer = PxioOnCyanContainer,
  tertiary = PxioAmber,
  error = PxioCoral,
  onError = PxioOnCoral,
  errorContainer = PxioCoralContainer,
  onErrorContainer = PxioOnCoralContainer,
  background = VaultObsidianBg,
  onBackground = VaultTextPrimary,
  surface = VaultObsidianSurface,
  onSurface = VaultTextPrimary,
  surfaceVariant = VaultObsidianSurfaceHigh,
  onSurfaceVariant = VaultTextSecondary,
  surfaceContainerLowest = VaultObsidianBg,
  surfaceContainerLow = VaultObsidianSurfaceLow,
  surfaceContainer = VaultObsidianSurface,
  surfaceContainerHigh = VaultObsidianSurfaceHigh,
  surfaceContainerHighest = VaultObsidianSurfaceHighest,
  outline = VaultObsidianOutline,
  outlineVariant = VaultObsidianOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
  primary = LightPxioEmerald,
  onPrimary = LightPxioOnEmerald,
  primaryContainer = LightPxioEmeraldContainer,
  onPrimaryContainer = LightPxioOnEmeraldContainer,
  secondary = LightPxioCyan,
  onSecondary = LightPxioOnCyan,
  secondaryContainer = LightPxioCyanContainer,
  onSecondaryContainer = LightPxioOnCyanContainer,
  tertiary = PxioAmber,
  error = PxioCoral,
  onError = PxioOnCoral,
  background = LightVaultBg,
  onBackground = LightVaultTextPrimary,
  surface = LightVaultSurface,
  onSurface = LightVaultTextPrimary,
  surfaceVariant = LightVaultSurfaceHigh,
  onSurfaceVariant = LightVaultTextSecondary,
  surfaceContainerLowest = LightVaultSurface,
  surfaceContainerLow = LightVaultSurfaceLow,
  surfaceContainer = LightVaultSurface,
  surfaceContainerHigh = LightVaultSurfaceHigh,
  surfaceContainerHighest = LightVaultSurfaceHighest,
  outline = LightVaultOutline,
  outlineVariant = LightVaultOutlineVariant,
)

private val PxioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PxioAuntenticatorTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> systemDark
  }

  val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
  val extendedColors = if (isDark) {
    PxioExtendedColors(
      timerSafe = PxioEmerald,
      timerWarning = PxioAmber,
      timerCritical = PxioCoral,
      vaultGlow = PxioEmerald.copy(alpha = 0.14f),
      cardBorder = VaultObsidianOutlineVariant,
      monoCode = VaultTextPrimary,
    )
  } else {
    PxioExtendedColors(
      timerSafe = LightPxioEmerald,
      timerWarning = PxioAmber,
      timerCritical = PxioCoral,
      vaultGlow = LightPxioEmerald.copy(alpha = 0.10f),
      cardBorder = LightVaultOutlineVariant,
      monoCode = LightVaultTextPrimary,
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = !isDark
          isAppearanceLightNavigationBars = !isDark
        }
      }
    }
  }

  CompositionLocalProvider(LocalPxioExtendedColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PxioTypography,
      shapes = PxioShapes,
      content = content,
    )
  }
}

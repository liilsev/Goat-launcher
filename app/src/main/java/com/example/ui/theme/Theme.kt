package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.LauncherThemes
import com.example.model.GlassStylePreset
import com.example.model.LauncherPrefs
import com.example.model.LauncherTheme

@Immutable
data class GlassConfig(
  val theme: LauncherTheme,
  val accentPrimary: Color,
  val accentSecondary: Color,
  val preset: GlassStylePreset,
  val blurIntensity: Float,
  val transparency: Float,
  val cornerRadiusDp: Float,
  val dynamicGlass: Boolean,
)

val LocalGlassConfig = staticCompositionLocalOf {
  val defaultTheme = LauncherThemes.auroraDream
  GlassConfig(
    theme = defaultTheme,
    accentPrimary = Color(defaultTheme.accentPrimaryArgb),
    accentSecondary = Color(defaultTheme.accentSecondaryArgb),
    preset = GlassStylePreset.FROSTED,
    blurIntensity = 0.72f,
    transparency = 0.78f,
    cornerRadiusDp = 18f,
    dynamicGlass = true,
  )
}

@Composable
fun GoatLauncherTheme(
  prefs: LauncherPrefs,
  content: @Composable () -> Unit,
) {
  val activeTheme = LauncherThemes.findById(prefs.activeThemeId, prefs.customThemes)
  val accentPrimary = Color(activeTheme.accentPrimaryArgb)
  val accentSecondary = Color(activeTheme.accentSecondaryArgb)

  val colorScheme = darkColorScheme(
    primary = accentPrimary,
    onPrimary = Color.White,
    primaryContainer = accentPrimary.copy(alpha = 0.28f),
    onPrimaryContainer = FrostWhite,
    secondary = accentSecondary,
    onSecondary = MidnightVoid,
    secondaryContainer = accentSecondary.copy(alpha = 0.22f),
    onSecondaryContainer = FrostWhite,
    tertiary = LuminousOrchid,
    background = Color(activeTheme.bgStartArgb),
    onBackground = FrostWhite,
    surface = Color(activeTheme.bgStartArgb).copy(alpha = 0.85f),
    onSurface = FrostWhite,
    surfaceVariant = ObsidianSlate.copy(alpha = 0.65f),
    onSurfaceVariant = FrostSilver,
    outline = GlassRimSubtle,
    outlineVariant = GlassRimLight.copy(alpha = 0.16f),
  )

  val glassConfig = GlassConfig(
    theme = activeTheme,
    accentPrimary = accentPrimary,
    accentSecondary = accentSecondary,
    preset = prefs.glassStyle,
    blurIntensity = prefs.blurIntensity,
    transparency = prefs.transparency,
    cornerRadiusDp = prefs.cornerRadiusDp,
    dynamicGlass = prefs.dynamicGlass,
  )

  val shapes = Shapes(
    small = RoundedCornerShape((prefs.cornerRadiusDp * 0.65f).dp),
    medium = RoundedCornerShape(prefs.cornerRadiusDp.dp),
    large = RoundedCornerShape((prefs.cornerRadiusDp * 1.25f).dp),
  )

  CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = GoatTypography,
      shapes = shapes,
      content = content,
    )
  }
}

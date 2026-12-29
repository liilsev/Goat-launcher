package com.example.data

import com.example.R
import com.example.model.LauncherTheme
import com.example.model.ThemeCategory
import com.example.model.ThemeStyle
import com.example.model.WidgetStyle

object LauncherThemes {
  val auroraDream = LauncherTheme(
    id = "aurora_dream",
    name = "Aurora Dream",
    subtitle = "Feel the Magic",
    category = ThemeCategory.FEATURED,
    wallpaperRes = R.drawable.img_wp_aurora_dream,
    accentPrimaryArgb = 0xFF7B61FF,
    accentSecondaryArgb = 0xFF3BD6FF,
    bgStartArgb = 0xFF070B1E,
    bgMidArgb = 0xFF1A1038,
    bgEndArgb = 0xFF091A2E,
    isFeaturedHero = true,
    style = ThemeStyle(widgets = WidgetStyle.GLASS),
  )

  val glassLife = LauncherTheme(
    id = "glass_life",
    name = "Glass Life",
    subtitle = "Sapphire Fluid",
    category = ThemeCategory.FEATURED,
    wallpaperRes = R.drawable.img_wp_glass_life,
    accentPrimaryArgb = 0xFF3B82F6,
    accentSecondaryArgb = 0xFF38BDF8,
    bgStartArgb = 0xFF040919,
    bgMidArgb = 0xFF0B214A,
    bgEndArgb = 0xFF061530,
    style = ThemeStyle(widgets = WidgetStyle.GLASS),
  )

  val darkInfinity = LauncherTheme(
    id = "dark_infinity",
    name = "Dark Infinity",
    subtitle = "Midnight Horizon",
    category = ThemeCategory.CLASSIC,
    wallpaperRes = null,
    accentPrimaryArgb = 0xFFA855F7,
    accentSecondaryArgb = 0xFF6366F1,
    bgStartArgb = 0xFF05040D,
    bgMidArgb = 0xFF1D1030,
    bgEndArgb = 0xFF080A1A,
    style = ThemeStyle(widgets = WidgetStyle.SOLID),
  )

  val neonGlow = LauncherTheme(
    id = "neon_glow",
    name = "Neon Glow",
    subtitle = "Electric Orchid",
    category = ThemeCategory.FEATURED,
    wallpaperRes = R.drawable.img_wp_neon_glow,
    accentPrimaryArgb = 0xFFEC4899,
    accentSecondaryArgb = 0xFFA855F7,
    bgStartArgb = 0xFF0B0414,
    bgMidArgb = 0xFF3B0E49,
    bgEndArgb = 0xFF0B0C1E,
    style = ThemeStyle(widgets = WidgetStyle.OUTLINE),
  )

  val oceanGlass = LauncherTheme(
    id = "ocean_glass",
    name = "Ocean Glass",
    subtitle = "Arctic Clarity",
    category = ThemeCategory.FEATURED,
    wallpaperRes = R.drawable.img_wp_ocean_glass,
    accentPrimaryArgb = 0xFF0EA5E9,
    accentSecondaryArgb = 0xFF7DD3FC,
    bgStartArgb = 0xFF071525,
    bgMidArgb = 0xFF1E3A5F,
    bgEndArgb = 0xFF0A1D33,
    style = ThemeStyle(widgets = WidgetStyle.GLASS),
  )

  val minimalClear = LauncherTheme(
    id = "minimal_clear",
    name = "Minimal Clear",
    subtitle = "Calm Frosted Slate",
    category = ThemeCategory.CLASSIC,
    wallpaperRes = null,
    accentPrimaryArgb = 0xFF60A5FA,
    accentSecondaryArgb = 0xFFCBD5E1,
    bgStartArgb = 0xFF0F172A,
    bgMidArgb = 0xFF23304A,
    bgEndArgb = 0xFF111827,
    style = ThemeStyle(widgets = WidgetStyle.MINIMAL),
  )

  val purpleVoid = LauncherTheme(
    id = "purple_void",
    name = "Purple Void",
    subtitle = "Deep Twilight",
    category = ThemeCategory.CLASSIC,
    wallpaperRes = null,
    accentPrimaryArgb = 0xFFC084FC,
    accentSecondaryArgb = 0xFF818CF8,
    bgStartArgb = 0xFF090414,
    bgMidArgb = 0xFF2E1065,
    bgEndArgb = 0xFF0A061C,
    style = ThemeStyle(widgets = WidgetStyle.SOLID),
  )

  val builtIn: List<LauncherTheme> = listOf(
    auroraDream,
    glassLife,
    darkInfinity,
    neonGlow,
    oceanGlass,
    minimalClear,
    purpleVoid,
  )

  fun findById(id: String, customThemes: List<LauncherTheme>): LauncherTheme {
    return customThemes.firstOrNull { it.id == id }
      ?: builtIn.firstOrNull { it.id == id }
      ?: auroraDream
  }
}

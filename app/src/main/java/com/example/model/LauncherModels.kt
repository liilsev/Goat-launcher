package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

enum class AppCategory(val label: String) {
  ALL("All"),
  GAMES("Games"),
  SOCIAL("Social"),
  TOOLS("Tools"),
  MEDIA("Media"),
}

enum class IconShapeStyle(val label: String) {
  SQUIRCLE("Squircle"),
  CIRCLE("Circle"),
  SOFT_SQUARE("Rounded"),
  STAR("Star"),
}

enum class GlassStylePreset(
  val label: String,
  val defaultBlur: Float,
  val defaultTransparency: Float,
  val defaultCornerRadius: Float,
) {
  CLEAR("Clear", defaultBlur = 0.25f, defaultTransparency = 0.90f, defaultCornerRadius = 18f),
  FROSTED("Frosted", defaultBlur = 0.65f, defaultTransparency = 0.72f, defaultCornerRadius = 20f),
  BLURRED("Blurred", defaultBlur = 0.85f, defaultTransparency = 0.62f, defaultCornerRadius = 22f),
  CRYSTAL("Crystal", defaultBlur = 0.45f, defaultTransparency = 0.80f, defaultCornerRadius = 14f),
}

enum class PageTransitionStyle(val label: String) {
  SLIDE("Slide"),
  FADE("Fade"),
  DEPTH("Depth"),
}

enum class ThemeCategory(val label: String) {
  FEATURED("Premium"),
  CLASSIC("Classic"),
  CUSTOM("Custom"),
}

enum class GestureAction(val label: String) {
  NONE("None"),
  APP_DRAWER("Open App Drawer"),
  SEARCH("Open Search"),
  NOTIFICATIONS("Expand Notifications"),
  SETTINGS("Launcher Settings"),
  THEME_MANAGER("Theme Manager"),
}

enum class HomeMode(val label: String) {
  DRAWER("With app drawer"),
  ALL_ON_HOME("No drawer"),
}

enum class WidgetStyle(val label: String) {
  GLASS("Glass"),
  SOLID("Solid"),
  OUTLINE("Outline"),
  MINIMAL("Clear"),
}

/** Entries in the home widget list. */
object HomeWidget {
  const val BATTERY = "goat:battery"
  const val CALENDAR = "goat:calendar"
  private const val APP = "app:"

  fun app(id: Int) = "$APP$id"
  fun appWidgetId(entry: String): Int? =
    if (entry.startsWith(APP)) entry.removePrefix(APP).toIntOrNull() else null
}

/** Where app icons come from. Stored as a short string in the settings. */
object IconSource {
  const val DEFAULT = ""
  const val MONO = "style:mono"
  const val TINT = "style:tint"
  const val PACK = "pack:"
  const val MOD = "mod:"
}

/** System apps that Goat draws with its own icon. */
enum class GoatGlyph { PHONE, MESSAGES, CAMERA, SETTINGS, FILES, GALLERY, CONTACTS, APPS }

@Immutable
data class AppEntry(
  val packageName: String,
  val activityName: String,
  val label: String,
  val category: AppCategory,
  val isSystemApp: Boolean,
  val sortLetter: String,
  val glyph: GoatGlyph? = null,
  val iconTag: String = IconSource.DEFAULT,
  val updatedAt: Long = 0L,
) {
  val key: String get() = "$packageName/$activityName"
}

/** The look a theme file carries besides colours and pictures. Null means "leave as it is". */
@Immutable
data class ThemeStyle(
  val glass: GlassStylePreset? = null,
  val blur: Float? = null,
  val transparency: Float? = null,
  val cornerRadius: Float? = null,
  val iconShape: IconShapeStyle? = null,
  val iconSize: Float? = null,
  val labels: Boolean? = null,
  val shadows: Boolean? = null,
  /** "glass", "original", "mono" or "tint". */
  val icons: String? = null,
  val widgets: WidgetStyle? = null,
)

@Immutable
data class LauncherTheme(
  val id: String,
  val name: String,
  val subtitle: String,
  val category: ThemeCategory,
  @DrawableRes val wallpaperRes: Int? = null,
  val customWallpaperUri: String? = null,
  val accentPrimaryArgb: Long,
  val accentSecondaryArgb: Long,
  val bgStartArgb: Long,
  val bgMidArgb: Long,
  val bgEndArgb: Long,
  val isFeaturedHero: Boolean = false,
  val isBuiltIn: Boolean = true,
  val style: ThemeStyle? = null,
)

@Immutable
data class WeatherSnapshot(
  val cityName: String = "Tunis",
  val temperatureC: Int? = null,
  val weatherCode: Int? = null,
  val condition: String = "",
  val isLoading: Boolean = false,
  val hasError: Boolean = false,
)

@Immutable
data class LauncherPrefs(
  val activeThemeId: String = "aurora_dream",
  val customWallpaperUri: String? = null,
  val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
  val iconSizeScale: Float = 1.0f,
  val showIconLabels: Boolean = true,
  val showIconShadows: Boolean = true,
  val adaptiveIcons: Boolean = true,
  val iconSource: String = IconSource.DEFAULT,
  val homeMode: HomeMode = HomeMode.DRAWER,
  val widgetStyle: WidgetStyle = WidgetStyle.GLASS,
  val homeWidgets: List<String> = emptyList(),
  val glassStyle: GlassStylePreset = GlassStylePreset.FROSTED,
  val blurIntensity: Float = 0.72f,
  val transparency: Float = 0.78f,
  val cornerRadiusDp: Float = 18f,
  val dynamicGlass: Boolean = true,
  val homeColumns: Int = 4,
  val drawerColumns: Int = 4,
  val showClockWidget: Boolean = true,
  val showWeatherWidget: Boolean = true,
  val showSearchBar: Boolean = true,
  val showDock: Boolean = true,
  val use24HourClock: Boolean = false,
  val showAZScroller: Boolean = true,
  val showRecentlyUsed: Boolean = true,
  val pageTransition: PageTransitionStyle = PageTransitionStyle.SLIDE,
  val hapticsEnabled: Boolean = true,
  val weatherCity: String = "Tunis",
  val swipeDownAction: GestureAction = GestureAction.NOTIFICATIONS,
  val doubleTapAction: GestureAction = GestureAction.SEARCH,
  val pinnedPackages: List<String> = emptyList(),
  val hiddenPackages: Set<String> = emptySet(),
  val recentPackages: List<String> = emptyList(),
  val customThemes: List<LauncherTheme> = emptyList(),
)

sealed interface LauncherDestination {
  data object Home : LauncherDestination
  data object AppDrawer : LauncherDestination
  data object ThemeManager : LauncherDestination
  data object Customize : LauncherDestination
  data object GlassEngine : LauncherDestination
  data object Settings : LauncherDestination
  data object Gestures : LauncherDestination
  data object HiddenApps : LauncherDestination
  data object About : LauncherDestination
  data object Widgets : LauncherDestination
}

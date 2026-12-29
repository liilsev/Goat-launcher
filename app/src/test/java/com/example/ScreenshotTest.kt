package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.LauncherThemes
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.GoatGlyph
import com.example.model.HomeMode
import com.example.model.HomeWidget
import com.example.model.WidgetStyle
import com.example.model.LauncherPrefs
import com.example.model.WeatherSnapshot
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.GlassEngineScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LauncherSettingsScreen
import com.example.ui.screens.ThemeManagerScreen
import com.example.ui.screens.WidgetsScreen
import com.example.ui.theme.GoatLauncherTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/** Draws every screen and prints it into the build log, to compare with the design. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h860dp-xhdpi")
class ScreenshotTest {
  @get:Rule
  val compose = createAndroidComposeRule<ComponentActivity>()

  private val prefs = LauncherPrefs()

  // Stand-in apps: a coloured square and a letter instead of real app icons.
  private val apps = listOf(
    "Browser" to null, "Calendar" to null, "Camera" to GoatGlyph.CAMERA, "Contacts" to GoatGlyph.CONTACTS,
    "Files" to GoatGlyph.FILES, "Gallery" to GoatGlyph.GALLERY, "Mail" to null, "Maps" to null,
    "Messages" to GoatGlyph.MESSAGES, "Music" to null, "Phone" to GoatGlyph.PHONE, "Settings" to GoatGlyph.SETTINGS,
  ).map { (label, glyph) ->
    AppEntry("test.$label", "Main", label, AppCategory.TOOLS, glyph != null, label.take(1), glyph)
  }

  private fun icon(app: AppEntry): Bitmap {
    val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.HSVToColor(floatArrayOf((app.label.hashCode() and 0xFFF) % 360f, 0.7f, 0.85f)))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      textSize = 76f
      textAlign = Paint.Align.CENTER
      isFakeBoldText = true
    }
    canvas.drawText(app.label.take(1), 72f, 100f, paint)
    return bitmap
  }

  private fun shot(name: String, dim: Float, blur: Float, screen: @Composable () -> Unit) {
    compose.mainClock.autoAdvance = false
    compose.setContent {
      // Inspection mode draws the wallpaper at once instead of waiting for the image loader.
      CompositionLocalProvider(LocalInspectionMode provides true) {
        GoatLauncherTheme(prefs) {
          Box(Modifier.fillMaxSize()) {
            WallpaperBackdrop(LauncherThemes.auroraDream, null, blur, dim)
            screen()
          }
        }
      }
    }
    compose.mainClock.advanceTimeBy(900)
    val view = compose.activity.window.decorView
    val full = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(full))
    val small = Bitmap.createScaledBitmap(full, 400, full.height * 400 / full.width, true)
    val bytes = ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray()
    Base64.encodeToString(bytes, Base64.NO_WRAP).chunked(4000).forEach { println("SHOT $name $it") }
  }

  @Test
  fun home() = shot("home", 0.04f, 0f) {
    HomeScreen(
      apps = apps.filter { it.label in listOf("Browser", "Gallery", "Mail", "Maps", "Settings", "Files", "Music", "Calendar") },
      prefs = prefs,
      weather = WeatherSnapshot(temperatureC = 22, weatherCode = 2),
      batteryPercent = 80,
      searchQuery = "",
      onSearchQueryChange = {},
      onSubmitWebSearch = {},
      onVoiceSearch = {},
      onLaunchApp = {},
      onLaunchDialer = {},
      onLaunchMessages = {},
      onLaunchCamera = {},
      onNavigate = {},
      onPerformGesture = {},
      onTogglePin = {},
      onToggleHide = {},
      onOpenAppInfo = {},
      onUninstallApp = {},
      onUpdateCity = {},
      loadIcon = { icon(it) },
    )
  }

  @Test
  fun nodrawer() = shot("nodrawer", 0.04f, 0f) {
    HomeScreen(
      apps = apps + apps.map { it.copy(packageName = it.packageName + ".two") },
      prefs = prefs.copy(homeMode = HomeMode.ALL_ON_HOME),
      weather = WeatherSnapshot(temperatureC = 22, weatherCode = 2),
      batteryPercent = 80,
      searchQuery = "",
      onSearchQueryChange = {},
      onSubmitWebSearch = {},
      onVoiceSearch = {},
      onLaunchApp = {},
      onLaunchDialer = {},
      onLaunchMessages = {},
      onLaunchCamera = {},
      onNavigate = {},
      onPerformGesture = {},
      onTogglePin = {},
      onToggleHide = {},
      onOpenAppInfo = {},
      onUninstallApp = {},
      onUpdateCity = {},
      loadIcon = { icon(it) },
    )
  }

  @Test
  fun widgets() = shot("widgets", 0.04f, 0f) {
    HomeScreen(
      apps = apps.take(8),
      prefs = prefs.copy(homeWidgets = listOf(HomeWidget.CALENDAR, HomeWidget.BATTERY), widgetStyle = WidgetStyle.OUTLINE),
      weather = WeatherSnapshot(temperatureC = 22, weatherCode = 2),
      batteryPercent = 80,
      searchQuery = "",
      onSearchQueryChange = {},
      onSubmitWebSearch = {},
      onVoiceSearch = {},
      onLaunchApp = {},
      onLaunchDialer = {},
      onLaunchMessages = {},
      onLaunchCamera = {},
      onNavigate = {},
      onPerformGesture = {},
      onTogglePin = {},
      onToggleHide = {},
      onOpenAppInfo = {},
      onUninstallApp = {},
      onUpdateCity = {},
      loadIcon = { icon(it) },
    )
  }

  @Test
  fun picker() = shot("picker", 0.80f, 0.72f) {
    WidgetsScreen(prefs.copy(homeWidgets = listOf(HomeWidget.BATTERY)), emptyList(), { "Battery" }, {}, {}, {}, {}, {})
  }

  @Test
  fun icons() = shot("icons", 0.80f, 0.72f) {
    ThemeManagerScreen(prefs, {}, { _, _, _, _, _, _, _ -> }, {}, {}, {}, startOnIcons = true)
  }

  @Test
  fun drawer() = shot("drawer", 0.66f, 0.72f) {
    AppDrawerScreen(
      apps = apps,
      prefs = prefs,
      query = "",
      selectedCategory = AppCategory.ALL,
      onQueryChange = {},
      onCategorySelected = {},
      onVoiceSearch = {},
      onLaunchApp = {},
      onTogglePin = {},
      onToggleHide = {},
      onOpenAppInfo = {},
      onUninstallApp = {},
      onNavigate = {},
      onBack = {},
      loadIcon = { icon(it) },
    )
  }

  @Test
  fun themes() = shot("themes", 0.80f, 0.72f) {
    ThemeManagerScreen(prefs, {}, { _, _, _, _, _, _, _ -> }, {}, {}, {})
  }

  @Test
  fun customize() = shot("customize", 0.80f, 0.72f) {
    CustomizeScreen(prefs, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
  }

  @Test
  fun engine() = shot("engine", 0.80f, 0.72f) {
    GlassEngineScreen(prefs, {}, {}, {}, {}, {}, {})
  }

  @Test
  fun settings() = shot("settings", 0.80f, 0.72f) {
    LauncherSettingsScreen(true, 0, { android.content.Intent() }, { "" }, {}, {}, {}, {})
  }
}

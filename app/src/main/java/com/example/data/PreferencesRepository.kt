package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GestureAction
import com.example.model.GlassStylePreset
import com.example.model.IconShapeStyle
import com.example.model.LauncherPrefs
import com.example.model.LauncherTheme
import com.example.model.PageTransitionStyle
import com.example.model.ThemeCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "goat_launcher_prefs"
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
    val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val ICON_SIZE_SCALE = floatPreferencesKey("icon_size_scale")
    val SHOW_ICON_LABELS = booleanPreferencesKey("show_icon_labels")
    val SHOW_ICON_SHADOWS = booleanPreferencesKey("show_icon_shadows")
    val ADAPTIVE_ICONS = booleanPreferencesKey("adaptive_icons")
    val GLASS_STYLE = stringPreferencesKey("glass_style")
    val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
    val TRANSPARENCY = floatPreferencesKey("transparency")
    val CORNER_RADIUS = floatPreferencesKey("corner_radius")
    val DYNAMIC_GLASS = booleanPreferencesKey("dynamic_glass")
    val HOME_COLUMNS = intPreferencesKey("home_columns")
    val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
    val SHOW_CLOCK_WIDGET = booleanPreferencesKey("show_clock_widget")
    val SHOW_WEATHER_WIDGET = booleanPreferencesKey("show_weather_widget")
    val SHOW_SEARCH_BAR = booleanPreferencesKey("show_search_bar")
    val SHOW_DOCK = booleanPreferencesKey("show_dock")
    val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
    val SHOW_AZ_SCROLLER = booleanPreferencesKey("show_az_scroller")
    val SHOW_RECENTLY_USED = booleanPreferencesKey("show_recently_used")
    val PAGE_TRANSITION = stringPreferencesKey("page_transition")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val WEATHER_CITY = stringPreferencesKey("weather_city")
    val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
    val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
    val PINNED_PACKAGES_JSON = stringPreferencesKey("pinned_packages_json")
    val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
    val RECENT_PACKAGES_JSON = stringPreferencesKey("recent_packages_json")
    val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
  }

  val prefsFlow: Flow<LauncherPrefs> = context.launcherDataStore.data.map { p ->
    LauncherPrefs(
      activeThemeId = p[Keys.ACTIVE_THEME_ID] ?: "aurora_dream",
      customWallpaperUri = p[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
      iconShape = enumOrDefault(p[Keys.ICON_SHAPE], IconShapeStyle.SQUIRCLE),
      iconSizeScale = (p[Keys.ICON_SIZE_SCALE] ?: 1.0f).coerceIn(0.8f, 1.3f),
      showIconLabels = p[Keys.SHOW_ICON_LABELS] ?: true,
      showIconShadows = p[Keys.SHOW_ICON_SHADOWS] ?: true,
      adaptiveIcons = p[Keys.ADAPTIVE_ICONS] ?: true,
      glassStyle = enumOrDefault(p[Keys.GLASS_STYLE], GlassStylePreset.FROSTED),
      blurIntensity = (p[Keys.BLUR_INTENSITY] ?: 0.72f).coerceIn(0f, 1f),
      transparency = (p[Keys.TRANSPARENCY] ?: 0.78f).coerceIn(0.2f, 0.96f),
      cornerRadiusDp = (p[Keys.CORNER_RADIUS] ?: 18f).coerceIn(4f, 32f),
      dynamicGlass = p[Keys.DYNAMIC_GLASS] ?: true,
      homeColumns = (p[Keys.HOME_COLUMNS] ?: 4).coerceIn(3, 5),
      drawerColumns = (p[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(4, 5),
      showClockWidget = p[Keys.SHOW_CLOCK_WIDGET] ?: true,
      showWeatherWidget = p[Keys.SHOW_WEATHER_WIDGET] ?: true,
      showSearchBar = p[Keys.SHOW_SEARCH_BAR] ?: true,
      showDock = p[Keys.SHOW_DOCK] ?: true,
      use24HourClock = p[Keys.USE_24_HOUR_CLOCK] ?: false,
      showAZScroller = p[Keys.SHOW_AZ_SCROLLER] ?: true,
      showRecentlyUsed = p[Keys.SHOW_RECENTLY_USED] ?: true,
      pageTransition = enumOrDefault(p[Keys.PAGE_TRANSITION], PageTransitionStyle.SLIDE),
      hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
      weatherCity = p[Keys.WEATHER_CITY]?.takeIf { it.isNotBlank() } ?: "Tunis",
      swipeDownAction = enumOrDefault(p[Keys.SWIPE_DOWN_ACTION], GestureAction.NOTIFICATIONS),
      doubleTapAction = enumOrDefault(p[Keys.DOUBLE_TAP_ACTION], GestureAction.SEARCH),
      pinnedPackages = decodeStringList(p[Keys.PINNED_PACKAGES_JSON]),
      hiddenPackages = p[Keys.HIDDEN_PACKAGES] ?: emptySet(),
      recentPackages = decodeStringList(p[Keys.RECENT_PACKAGES_JSON]),
      customThemes = decodeThemes(p[Keys.CUSTOM_THEMES_JSON]),
    )
  }

  suspend fun update(transform: (LauncherPrefs) -> LauncherPrefs) {
    context.launcherDataStore.edit { p ->
      val current = LauncherPrefs(
        activeThemeId = p[Keys.ACTIVE_THEME_ID] ?: "aurora_dream",
        customWallpaperUri = p[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
        iconShape = enumOrDefault(p[Keys.ICON_SHAPE], IconShapeStyle.SQUIRCLE),
        iconSizeScale = (p[Keys.ICON_SIZE_SCALE] ?: 1.0f).coerceIn(0.8f, 1.3f),
        showIconLabels = p[Keys.SHOW_ICON_LABELS] ?: true,
        showIconShadows = p[Keys.SHOW_ICON_SHADOWS] ?: true,
        adaptiveIcons = p[Keys.ADAPTIVE_ICONS] ?: true,
        glassStyle = enumOrDefault(p[Keys.GLASS_STYLE], GlassStylePreset.FROSTED),
        blurIntensity = (p[Keys.BLUR_INTENSITY] ?: 0.72f).coerceIn(0f, 1f),
        transparency = (p[Keys.TRANSPARENCY] ?: 0.78f).coerceIn(0.2f, 0.96f),
        cornerRadiusDp = (p[Keys.CORNER_RADIUS] ?: 18f).coerceIn(4f, 32f),
        dynamicGlass = p[Keys.DYNAMIC_GLASS] ?: true,
        homeColumns = (p[Keys.HOME_COLUMNS] ?: 4).coerceIn(3, 5),
        drawerColumns = (p[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(4, 5),
        showClockWidget = p[Keys.SHOW_CLOCK_WIDGET] ?: true,
        showWeatherWidget = p[Keys.SHOW_WEATHER_WIDGET] ?: true,
        showSearchBar = p[Keys.SHOW_SEARCH_BAR] ?: true,
        showDock = p[Keys.SHOW_DOCK] ?: true,
        use24HourClock = p[Keys.USE_24_HOUR_CLOCK] ?: false,
        showAZScroller = p[Keys.SHOW_AZ_SCROLLER] ?: true,
        showRecentlyUsed = p[Keys.SHOW_RECENTLY_USED] ?: true,
        pageTransition = enumOrDefault(p[Keys.PAGE_TRANSITION], PageTransitionStyle.SLIDE),
        hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
        weatherCity = p[Keys.WEATHER_CITY]?.takeIf { it.isNotBlank() } ?: "Tunis",
        swipeDownAction = enumOrDefault(p[Keys.SWIPE_DOWN_ACTION], GestureAction.NOTIFICATIONS),
        doubleTapAction = enumOrDefault(p[Keys.DOUBLE_TAP_ACTION], GestureAction.SEARCH),
        pinnedPackages = decodeStringList(p[Keys.PINNED_PACKAGES_JSON]),
        hiddenPackages = p[Keys.HIDDEN_PACKAGES] ?: emptySet(),
        recentPackages = decodeStringList(p[Keys.RECENT_PACKAGES_JSON]),
        customThemes = decodeThemes(p[Keys.CUSTOM_THEMES_JSON]),
      )
      writePrefs(p, transform(current))
    }
  }

  private fun writePrefs(
    p: androidx.datastore.preferences.core.MutablePreferences,
    next: LauncherPrefs,
  ) {
    p[Keys.ACTIVE_THEME_ID] = next.activeThemeId
    if (next.customWallpaperUri != null) {
      p[Keys.CUSTOM_WALLPAPER_URI] = next.customWallpaperUri
    } else {
      p.remove(Keys.CUSTOM_WALLPAPER_URI)
    }
    p[Keys.ICON_SHAPE] = next.iconShape.name
    p[Keys.ICON_SIZE_SCALE] = next.iconSizeScale
    p[Keys.SHOW_ICON_LABELS] = next.showIconLabels
    p[Keys.SHOW_ICON_SHADOWS] = next.showIconShadows
    p[Keys.ADAPTIVE_ICONS] = next.adaptiveIcons
    p[Keys.GLASS_STYLE] = next.glassStyle.name
    p[Keys.BLUR_INTENSITY] = next.blurIntensity
    p[Keys.TRANSPARENCY] = next.transparency
    p[Keys.CORNER_RADIUS] = next.cornerRadiusDp
    p[Keys.DYNAMIC_GLASS] = next.dynamicGlass
    p[Keys.HOME_COLUMNS] = next.homeColumns
    p[Keys.DRAWER_COLUMNS] = next.drawerColumns
    p[Keys.SHOW_CLOCK_WIDGET] = next.showClockWidget
    p[Keys.SHOW_WEATHER_WIDGET] = next.showWeatherWidget
    p[Keys.SHOW_SEARCH_BAR] = next.showSearchBar
    p[Keys.SHOW_DOCK] = next.showDock
    p[Keys.USE_24_HOUR_CLOCK] = next.use24HourClock
    p[Keys.SHOW_AZ_SCROLLER] = next.showAZScroller
    p[Keys.SHOW_RECENTLY_USED] = next.showRecentlyUsed
    p[Keys.PAGE_TRANSITION] = next.pageTransition.name
    p[Keys.HAPTICS_ENABLED] = next.hapticsEnabled
    p[Keys.WEATHER_CITY] = next.weatherCity
    p[Keys.SWIPE_DOWN_ACTION] = next.swipeDownAction.name
    p[Keys.DOUBLE_TAP_ACTION] = next.doubleTapAction.name
    p[Keys.PINNED_PACKAGES_JSON] = encodeStringList(next.pinnedPackages)
    p[Keys.HIDDEN_PACKAGES] = next.hiddenPackages
    p[Keys.RECENT_PACKAGES_JSON] = encodeStringList(next.recentPackages.take(12))
    p[Keys.CUSTOM_THEMES_JSON] = encodeThemes(next.customThemes)
  }

  fun exportToJson(prefs: LauncherPrefs): String {
    val root = JSONObject()
    root.put("version", 1)
    root.put("activeThemeId", prefs.activeThemeId)
    root.put("iconShape", prefs.iconShape.name)
    root.put("iconSizeScale", prefs.iconSizeScale.toDouble())
    root.put("showIconLabels", prefs.showIconLabels)
    root.put("showIconShadows", prefs.showIconShadows)
    root.put("adaptiveIcons", prefs.adaptiveIcons)
    root.put("glassStyle", prefs.glassStyle.name)
    root.put("blurIntensity", prefs.blurIntensity.toDouble())
    root.put("transparency", prefs.transparency.toDouble())
    root.put("cornerRadiusDp", prefs.cornerRadiusDp.toDouble())
    root.put("dynamicGlass", prefs.dynamicGlass)
    root.put("homeColumns", prefs.homeColumns)
    root.put("drawerColumns", prefs.drawerColumns)
    root.put("showClockWidget", prefs.showClockWidget)
    root.put("showWeatherWidget", prefs.showWeatherWidget)
    root.put("showSearchBar", prefs.showSearchBar)
    root.put("showDock", prefs.showDock)
    root.put("use24HourClock", prefs.use24HourClock)
    root.put("showAZScroller", prefs.showAZScroller)
    root.put("showRecentlyUsed", prefs.showRecentlyUsed)
    root.put("pageTransition", prefs.pageTransition.name)
    root.put("hapticsEnabled", prefs.hapticsEnabled)
    root.put("weatherCity", prefs.weatherCity)
    root.put("swipeDownAction", prefs.swipeDownAction.name)
    root.put("doubleTapAction", prefs.doubleTapAction.name)
    root.put("pinnedPackages", JSONArray(prefs.pinnedPackages))
    root.put("hiddenPackages", JSONArray(prefs.hiddenPackages.toList()))
    root.put("customThemes", JSONArray(encodeThemes(prefs.customThemes)))
    return root.toString(2)
  }

  fun parseBackupJson(json: String): LauncherPrefs? {
    return runCatching {
      val o = JSONObject(json)
      val hiddenSet = buildSet {
        val arr = o.optJSONArray("hiddenPackages") ?: JSONArray()
        for (i in 0 until arr.length()) add(arr.getString(i))
      }
      val pinned = buildList {
        val arr = o.optJSONArray("pinnedPackages") ?: JSONArray()
        for (i in 0 until arr.length()) add(arr.getString(i))
      }
      LauncherPrefs(
        activeThemeId = o.optString("activeThemeId", "aurora_dream"),
        iconShape = enumOrDefault(o.optString("iconShape"), IconShapeStyle.SQUIRCLE),
        iconSizeScale = o.optDouble("iconSizeScale", 1.0).toFloat().coerceIn(0.8f, 1.3f),
        showIconLabels = o.optBoolean("showIconLabels", true),
        showIconShadows = o.optBoolean("showIconShadows", true),
        adaptiveIcons = o.optBoolean("adaptiveIcons", true),
        glassStyle = enumOrDefault(o.optString("glassStyle"), GlassStylePreset.FROSTED),
        blurIntensity = o.optDouble("blurIntensity", 0.72).toFloat().coerceIn(0f, 1f),
        transparency = o.optDouble("transparency", 0.78).toFloat().coerceIn(0.2f, 0.96f),
        cornerRadiusDp = o.optDouble("cornerRadiusDp", 18.0).toFloat().coerceIn(4f, 32f),
        dynamicGlass = o.optBoolean("dynamicGlass", true),
        homeColumns = o.optInt("homeColumns", 4).coerceIn(3, 5),
        drawerColumns = o.optInt("drawerColumns", 4).coerceIn(4, 5),
        showClockWidget = o.optBoolean("showClockWidget", true),
        showWeatherWidget = o.optBoolean("showWeatherWidget", true),
        showSearchBar = o.optBoolean("showSearchBar", true),
        showDock = o.optBoolean("showDock", true),
        use24HourClock = o.optBoolean("use24HourClock", false),
        showAZScroller = o.optBoolean("showAZScroller", true),
        showRecentlyUsed = o.optBoolean("showRecentlyUsed", true),
        pageTransition = enumOrDefault(o.optString("pageTransition"), PageTransitionStyle.SLIDE),
        hapticsEnabled = o.optBoolean("hapticsEnabled", true),
        weatherCity = o.optString("weatherCity", "Tunis").ifBlank { "Tunis" },
        swipeDownAction = enumOrDefault(o.optString("swipeDownAction"), GestureAction.NOTIFICATIONS),
        doubleTapAction = enumOrDefault(o.optString("doubleTapAction"), GestureAction.SEARCH),
        pinnedPackages = pinned,
        hiddenPackages = hiddenSet,
        customThemes = decodeThemes(o.optJSONArray("customThemes")?.toString()),
      )
    }.getOrNull()
  }

  private fun encodeStringList(list: List<String>): String {
    return JSONArray(list).toString()
  }

  private fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) add(arr.getString(i))
      }
    }.getOrDefault(emptyList())
  }

  private fun encodeThemes(themes: List<LauncherTheme>): String {
    val arr = JSONArray()
    themes.forEach { t ->
      val o = JSONObject()
      o.put("id", t.id)
      o.put("name", t.name)
      o.put("subtitle", t.subtitle)
      o.put("customWallpaperUri", t.customWallpaperUri ?: "")
      o.put("accentPrimaryArgb", t.accentPrimaryArgb)
      o.put("accentSecondaryArgb", t.accentSecondaryArgb)
      o.put("bgStartArgb", t.bgStartArgb)
      o.put("bgMidArgb", t.bgMidArgb)
      o.put("bgEndArgb", t.bgEndArgb)
      arr.put(o)
    }
    return arr.toString()
  }

  private fun decodeThemes(raw: String?): List<LauncherTheme> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            LauncherTheme(
              id = o.getString("id"),
              name = o.getString("name"),
              subtitle = o.optString("subtitle", "Custom Theme"),
              category = ThemeCategory.CUSTOM,
              wallpaperRes = null,
              customWallpaperUri = o.optString("customWallpaperUri").takeIf { it.isNotBlank() },
              accentPrimaryArgb = o.getLong("accentPrimaryArgb"),
              accentSecondaryArgb = o.getLong("accentSecondaryArgb"),
              bgStartArgb = o.getLong("bgStartArgb"),
              bgMidArgb = o.getLong("bgMidArgb"),
              bgEndArgb = o.getLong("bgEndArgb"),
              isBuiltIn = false,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
  }
}

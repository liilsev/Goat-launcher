package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.IconPackInfo
import com.example.data.LauncherThemes
import com.example.data.PreferencesRepository
import com.example.data.WeatherService
import com.example.data.installThemeFile
import com.example.data.themeStyle
import com.example.data.withTheme
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.GestureAction
import com.example.model.GoatGlyph
import com.example.model.HomeMode
import com.example.model.IconSource
import com.example.model.GlassStylePreset
import com.example.model.IconShapeStyle
import com.example.model.LauncherDestination
import com.example.model.LauncherPrefs
import com.example.model.LauncherTheme
import com.example.model.PageTransitionStyle
import com.example.model.ThemeCategory
import com.example.model.WidgetStyle
import com.example.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  val appRepository = AppRepository(application.applicationContext)
  private val prefsRepository = PreferencesRepository(application.applicationContext)
  private val weatherService = WeatherService()

  private val _backStack = MutableStateFlow<List<LauncherDestination>>(listOf(LauncherDestination.Home))
  val backStack: StateFlow<List<LauncherDestination>> = _backStack.asStateFlow()

  private val _allApps = MutableStateFlow<List<AppEntry>>(emptyList())

  private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
  val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

  private val _dockIcons = MutableStateFlow<Map<GoatGlyph, Bitmap>>(emptyMap())
  val dockIcons: StateFlow<Map<GoatGlyph, Bitmap>> = _dockIcons.asStateFlow()

  /** Bumped when Home is pressed, so the home pages slide back to the first one. */
  private val _homeSignal = MutableStateFlow(0)
  val homeSignal: StateFlow<Int> = _homeSignal.asStateFlow()

  /** Bumped by the search gesture when there is no drawer to open. */
  private val _searchSignal = MutableStateFlow(0)
  val searchSignal: StateFlow<Int> = _searchSignal.asStateFlow()

  private var weatherFetchedAt = 0L

  private val _isLoadingApps = MutableStateFlow(true)
  val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

  private val _drawerQuery = MutableStateFlow("")
  val drawerQuery: StateFlow<String> = _drawerQuery.asStateFlow()

  private val _selectedCategory = MutableStateFlow(AppCategory.ALL)
  val selectedCategory: StateFlow<AppCategory> = _selectedCategory.asStateFlow()

  private val _homeSearchQuery = MutableStateFlow("")
  val homeSearchQuery: StateFlow<String> = _homeSearchQuery.asStateFlow()

  private val _weather = MutableStateFlow(WeatherSnapshot(isLoading = true))
  val weather: StateFlow<WeatherSnapshot> = _weather.asStateFlow()

  private val _batteryPercent = MutableStateFlow(appRepository.getBatteryPercent())
  val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

  private val _isDefaultLauncher = MutableStateFlow(appRepository.isDefaultLauncher())
  val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  val prefs: StateFlow<LauncherPrefs> = prefsRepository.prefsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = LauncherPrefs(),
  )

  private var lastFetchedCity: String? = null

  /** Installed apps, marked with where each one's icon should come from. */
  val allApps: StateFlow<List<AppEntry>> = combine(
    _allApps,
    prefs.map { iconTagFor(it) }.distinctUntilChanged(),
  ) { apps, tag -> apps to tag }
    .map { (apps, tag) -> withContext(Dispatchers.IO) { applyIconSource(apps, tag) } }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  init {
    refreshApps()
    viewModelScope.launch {
      allApps.collect { updateDockIcons(it) }
    }
    viewModelScope.launch {
      prefs.collect { current ->
        if (current.weatherCity != lastFetchedCity && current.showWeatherWidget) {
          lastFetchedCity = current.weatherCity
          fetchWeather(current.weatherCity)
        }
      }
    }
  }

  fun refreshApps() {
    viewModelScope.launch {
      _isLoadingApps.value = true
      val loaded = appRepository.loadInstalledApps()
      appRepository.iconPacks.clear()
      _iconPacks.value = withContext(Dispatchers.IO) { appRepository.iconPacks.installed() }
      _allApps.value = loaded
      _isLoadingApps.value = false
      _batteryPercent.value = appRepository.getBatteryPercent()
      _isDefaultLauncher.value = appRepository.isDefaultLauncher()
    }
  }

  fun refreshDeviceStatus() {
    _batteryPercent.value = appRepository.getBatteryPercent()
    _isDefaultLauncher.value = appRepository.isDefaultLauncher()
    // A launcher stays alive for days: fetch again when the weather is old or failed.
    val old = System.currentTimeMillis() - weatherFetchedAt > 30 * 60_000L
    if (prefs.value.showWeatherWidget && lastFetchedCity != null && !_weather.value.isLoading &&
      (old || _weather.value.hasError)
    ) {
      fetchWeather()
    }
  }

  fun fetchWeather(city: String = prefs.value.weatherCity) {
    viewModelScope.launch {
      _weather.value = _weather.value.copy(cityName = city, isLoading = true, hasError = false)
      val snapshot = weatherService.fetchWeatherForCity(city)
      val previous = _weather.value
      // Offline for a moment: keep showing the last reading for the same city.
      _weather.value = if (snapshot.hasError && previous.temperatureC != null &&
        previous.cityName.equals(snapshot.cityName, ignoreCase = true)
      ) {
        previous.copy(isLoading = false, hasError = true)
      } else {
        weatherFetchedAt = System.currentTimeMillis()
        snapshot
      }
    }
  }

  suspend fun loadIcon(app: AppEntry, sizePx: Int = 144): Bitmap? {
    return appRepository.loadAppIcon(app, sizePx)
  }

  fun navigateTo(destination: LauncherDestination) {
    if (destination == LauncherDestination.AppDrawer && prefs.value.homeMode == HomeMode.ALL_ON_HOME) return
    _backStack.update { stack ->
      if (stack.lastOrNull() == destination) stack
      else if (destination == LauncherDestination.Home) listOf(LauncherDestination.Home)
      else stack + destination
    }
  }

  fun navigateBack(): Boolean {
    val current = _backStack.value
    return if (current.size > 1) {
      val popped = current.last()
      if (popped == LauncherDestination.AppDrawer) {
        _drawerQuery.value = ""
      }
      _backStack.value = current.dropLast(1)
      true
    } else {
      false
    }
  }

  fun goHome() {
    _drawerQuery.value = ""
    _homeSearchQuery.value = ""
    _backStack.value = listOf(LauncherDestination.Home)
    _homeSignal.update { it + 1 }
  }

  fun setDrawerQuery(value: String) {
    _drawerQuery.value = value
  }

  fun setSelectedCategory(category: AppCategory) {
    _selectedCategory.value = category
  }

  fun setHomeSearchQuery(value: String) {
    _homeSearchQuery.value = value
  }

  fun launchApp(app: AppEntry) {
    val launched = appRepository.launchApp(app)
    if (launched) {
      viewModelScope.launch {
        prefsRepository.update { current ->
          val updatedRecents = (listOf(app.packageName) + current.recentPackages)
            .distinct()
            .take(12)
          current.copy(recentPackages = updatedRecents)
        }
      }
    } else {
      showMessage("Could not open ${app.label}")
    }
  }

  fun performGesture(action: GestureAction) {
    when (action) {
      GestureAction.NONE -> Unit
      GestureAction.APP_DRAWER -> navigateTo(LauncherDestination.AppDrawer)
      GestureAction.SEARCH ->
        if (prefs.value.homeMode == HomeMode.ALL_ON_HOME) _searchSignal.update { it + 1 }
        else navigateTo(LauncherDestination.AppDrawer)
      GestureAction.NOTIFICATIONS -> appRepository.expandNotificationShade()
      GestureAction.SETTINGS -> navigateTo(LauncherDestination.Settings)
      GestureAction.THEME_MANAGER -> navigateTo(LauncherDestination.ThemeManager)
    }
  }

  fun togglePinApp(packageName: String) {
    viewModelScope.launch {
      prefsRepository.update { current ->
        val next = if (packageName in current.pinnedPackages) {
          current.pinnedPackages - packageName
        } else {
          current.pinnedPackages + packageName
        }
        current.copy(pinnedPackages = next)
      }
    }
  }

  fun toggleHideApp(packageName: String) {
    viewModelScope.launch {
      prefsRepository.update { current ->
        val nextHidden = if (packageName in current.hiddenPackages) {
          current.hiddenPackages - packageName
        } else {
          current.hiddenPackages + packageName
        }
        val nextPinned = if (packageName in nextHidden) {
          current.pinnedPackages - packageName
        } else {
          current.pinnedPackages
        }
        current.copy(hiddenPackages = nextHidden, pinnedPackages = nextPinned)
      }
    }
  }

  fun applyTheme(themeId: String) {
    viewModelScope.launch {
      val hasIcons = themeId.startsWith("mod_") && appRepository.themeMods.hasIcons(themeId)
      var name = ""
      prefsRepository.update { current ->
        name = LauncherThemes.findById(themeId, current.customThemes).name
        current.withTheme(themeId, hasIcons)
      }
      showMessage("$name applied")
    }
  }

  /** `choice` is "glass", "original" or an [IconSource] value. */
  fun selectIcons(choice: String) = updatePrefs {
    when {
      choice == "glass" -> it.copy(iconSource = IconSource.DEFAULT, adaptiveIcons = true)
      choice == "original" -> it.copy(iconSource = IconSource.DEFAULT, adaptiveIcons = false)
      choice.startsWith(IconSource.PACK) || choice.startsWith(IconSource.MOD) ->
        it.copy(iconSource = choice, adaptiveIcons = false)
      else -> it.copy(iconSource = choice, adaptiveIcons = true)
    }
  }

  fun installMod(uri: Uri) {
    viewModelScope.launch {
      runCatching { installThemeFile(getApplication(), appRepository.themeMods, prefsRepository, uri) }
        .onSuccess { showMessage("$it applied") }
        .onFailure { showMessage((it as? IOException)?.message ?: "Could not add this theme") }
    }
  }

  /** Saves the current look as a .goat file. */
  fun exportTheme(uri: Uri) {
    viewModelScope.launch {
      val now = prefs.value
      val ok = withContext(Dispatchers.IO) {
        runCatching {
          val app = getApplication<Application>()
          val theme = LauncherThemes.findById(now.activeThemeId, now.customThemes)
          val picture = now.customWallpaperUri ?: theme.customWallpaperUri
          val wallpaper = when {
            picture != null -> app.contentResolver.openInputStream(Uri.parse(picture))
            else -> theme.wallpaperRes?.let { app.resources.openRawResource(it) }
          }
          wallpaper.use {
            app.contentResolver.openOutputStream(uri, "wt")!!.use { out ->
              appRepository.themeMods.export(
                out,
                theme,
                now.themeStyle(),
                wallpaper,
                now.iconSource.takeIf { s -> s.startsWith(IconSource.MOD) }?.removePrefix(IconSource.MOD),
              )
            }
          }
        }.isSuccess
      }
      showMessage(if (ok) "Theme file saved" else "Could not save the theme file")
    }
  }

  fun setCustomWallpaper(uri: Uri?) {
    if (uri == null) return
    viewModelScope.launch {
      val saved = keepImage(uri)
      if (saved == null) {
        showMessage("Could not read that picture")
        return@launch
      }
      var replaced: String? = null
      var themes = emptyList<LauncherTheme>()
      prefsRepository.update {
        replaced = it.customWallpaperUri
        themes = it.customThemes
        it.copy(customWallpaperUri = saved)
      }
      if (themes.none { it.customWallpaperUri == replaced }) deleteKeptImage(replaced)
      showMessage("Custom wallpaper updated")
    }
  }

  /**
   * Copies a picked picture into the app. The picker's own link stops working
   * after a restart, which would leave a blank wallpaper.
   */
  private suspend fun keepImage(uri: Uri): String? = withContext(Dispatchers.IO) {
    val folder = File(getApplication<Application>().filesDir, "wallpapers").apply { mkdirs() }
    val target = File(folder, "${UUID.randomUUID()}.img")
    val copied = runCatching {
      getApplication<Application>().contentResolver.openInputStream(uri)!!.use { input ->
        target.outputStream().use { input.copyTo(it) }
      }
    }.isSuccess
    if (copied && target.length() > 0) Uri.fromFile(target).toString() else null.also { target.delete() }
  }

  private fun deleteKeptImage(uri: String?) {
    val path = uri?.let { Uri.parse(it) }?.takeIf { it.scheme == "file" }?.path ?: return
    val file = File(path)
    if (file.parentFile == File(getApplication<Application>().filesDir, "wallpapers")) file.delete()
  }

  fun createCustomTheme(
    name: String,
    accentPrimaryArgb: Long,
    accentSecondaryArgb: Long,
    bgStartArgb: Long,
    bgMidArgb: Long,
    bgEndArgb: Long,
    wallpaperUri: String?,
  ) {
    val cleanName = name.trim().ifEmpty { "My Theme" }
    viewModelScope.launch {
      val newTheme = LauncherTheme(
        id = "custom_${UUID.randomUUID().toString().take(8)}",
        name = cleanName,
        subtitle = "Custom Style",
        category = ThemeCategory.CUSTOM,
        wallpaperRes = null,
        customWallpaperUri = wallpaperUri?.let { keepImage(Uri.parse(it)) },
        accentPrimaryArgb = accentPrimaryArgb,
        accentSecondaryArgb = accentSecondaryArgb,
        bgStartArgb = bgStartArgb,
        bgMidArgb = bgMidArgb,
        bgEndArgb = bgEndArgb,
        isBuiltIn = false,
      )
      prefsRepository.update { it.copy(customThemes = listOf(newTheme) + it.customThemes) }
      applyTheme(newTheme.id)
    }
  }

  fun deleteCustomTheme(themeId: String) {
    viewModelScope.launch {
      var wallpaper: String? = null
      var inUse: String? = null
      prefsRepository.update { current ->
        wallpaper = current.customThemes.firstOrNull { it.id == themeId }?.customWallpaperUri
        inUse = current.customWallpaperUri
        val next = current.copy(
          customThemes = current.customThemes.filterNot { it.id == themeId },
          activeThemeId = if (current.activeThemeId == themeId) "aurora_dream" else current.activeThemeId,
        )
        if (current.iconSource == IconSource.MOD + themeId) {
          next.copy(iconSource = IconSource.DEFAULT, adaptiveIcons = true)
        } else {
          next
        }
      }
      if (wallpaper != inUse) deleteKeptImage(wallpaper)
      withContext(Dispatchers.IO) { appRepository.themeMods.delete(themeId) }
    }
  }

  fun setWidgetStyle(style: WidgetStyle) = updatePrefs { it.copy(widgetStyle = style) }
  fun addWidget(entry: String) = updatePrefs { it.copy(homeWidgets = (it.homeWidgets + entry).distinct()) }
  fun removeWidget(entry: String) = updatePrefs { it.copy(homeWidgets = it.homeWidgets - entry) }

  fun setHomeMode(mode: HomeMode) = updatePrefs { it.copy(homeMode = mode) }

  private fun iconTagFor(prefs: LauncherPrefs): String =
    if (prefs.iconSource == IconSource.TINT) {
      val theme = LauncherThemes.findById(prefs.activeThemeId, prefs.customThemes)
      "${IconSource.TINT}:${theme.accentPrimaryArgb}"
    } else {
      prefs.iconSource
    }

  private fun applyIconSource(apps: List<AppEntry>, tag: String): List<AppEntry> = when {
    tag == IconSource.DEFAULT -> apps
    // Recoloured icons replace Goat's own drawings everywhere.
    tag == IconSource.MONO || tag.startsWith(IconSource.TINT) -> apps.map { it.copy(iconTag = tag, glyph = null) }
    else -> apps.map { app ->
      val covered = if (tag.startsWith(IconSource.PACK)) {
        appRepository.iconPacks.covers(tag.removePrefix(IconSource.PACK), app.packageName, app.activityName)
      } else {
        appRepository.themeMods.iconFile(tag.removePrefix(IconSource.MOD), app.packageName) != null
      }
      if (covered) app.copy(iconTag = tag, glyph = null) else app
    }
  }

  private suspend fun updateDockIcons(apps: List<AppEntry>) {
    val wanted = mapOf(
      GoatGlyph.PHONE to Intent(Intent.ACTION_DIAL),
      GoatGlyph.MESSAGES to Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
      GoatGlyph.CAMERA to Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
    )
    _dockIcons.value = buildMap {
      for ((glyph, intent) in wanted) {
        val app = appRepository.defaultAppFor(intent, apps) ?: continue
        // Only a pack or mod changes the dock; otherwise it keeps Goat's drawings.
        if (app.iconTag.startsWith(IconSource.PACK) || app.iconTag.startsWith(IconSource.MOD)) {
          appRepository.loadAppIcon(app)?.let { put(glyph, it) }
        }
      }
    }
  }

  fun setIconShape(shape: IconShapeStyle) = updatePrefs { it.copy(iconShape = shape) }
  fun setIconSizeScale(scale: Float) = updatePrefs { it.copy(iconSizeScale = scale.coerceIn(0.8f, 1.3f)) }
  fun setShowIconLabels(show: Boolean) = updatePrefs { it.copy(showIconLabels = show) }
  fun setShowIconShadows(show: Boolean) = updatePrefs { it.copy(showIconShadows = show) }
  fun setAdaptiveIcons(enabled: Boolean) = updatePrefs { it.copy(adaptiveIcons = enabled) }

  fun selectGlassPreset(preset: GlassStylePreset) = updatePrefs {
    it.copy(
      glassStyle = preset,
      blurIntensity = preset.defaultBlur,
      transparency = preset.defaultTransparency,
      cornerRadiusDp = preset.defaultCornerRadius,
    )
  }

  fun setBlurIntensity(value: Float) = updatePrefs { it.copy(blurIntensity = value.coerceIn(0f, 1f)) }
  fun setTransparency(value: Float) = updatePrefs { it.copy(transparency = value.coerceIn(0.2f, 0.96f)) }
  fun setCornerRadius(value: Float) = updatePrefs { it.copy(cornerRadiusDp = value.coerceIn(4f, 32f)) }
  fun setDynamicGlass(enabled: Boolean) = updatePrefs { it.copy(dynamicGlass = enabled) }

  fun setHomeColumns(cols: Int) = updatePrefs { it.copy(homeColumns = cols.coerceIn(3, 5)) }
  fun setDrawerColumns(cols: Int) = updatePrefs { it.copy(drawerColumns = cols.coerceIn(4, 5)) }
  fun setShowClockWidget(show: Boolean) = updatePrefs { it.copy(showClockWidget = show) }
  fun setShowWeatherWidget(show: Boolean) = updatePrefs { it.copy(showWeatherWidget = show) }
  fun setShowSearchBar(show: Boolean) = updatePrefs { it.copy(showSearchBar = show) }
  fun setShowDock(show: Boolean) = updatePrefs { it.copy(showDock = show) }
  fun setUse24HourClock(use24: Boolean) = updatePrefs { it.copy(use24HourClock = use24) }
  fun setShowAZScroller(show: Boolean) = updatePrefs { it.copy(showAZScroller = show) }
  fun setShowRecentlyUsed(show: Boolean) = updatePrefs { it.copy(showRecentlyUsed = show) }
  fun setPageTransition(style: PageTransitionStyle) = updatePrefs { it.copy(pageTransition = style) }
  fun setHapticsEnabled(enabled: Boolean) = updatePrefs { it.copy(hapticsEnabled = enabled) }
  fun setSwipeDownAction(action: GestureAction) = updatePrefs { it.copy(swipeDownAction = action) }
  fun setDoubleTapAction(action: GestureAction) = updatePrefs { it.copy(doubleTapAction = action) }

  fun setWeatherCity(city: String) {
    val clean = city.trim()
    if (clean.isEmpty()) return
    lastFetchedCity = clean
    updatePrefs { it.copy(weatherCity = clean) }
    fetchWeather(clean)
  }

  fun exportBackupJson(): String = prefsRepository.exportToJson(prefs.value)

  fun restoreBackupJson(json: String): Boolean {
    val parsed = prefsRepository.parseBackupJson(json) ?: run {
      showMessage("Invalid backup file")
      return false
    }
    viewModelScope.launch {
      prefsRepository.update { current -> parsed.copy(
        recentPackages = current.recentPackages,
        homeWidgets = (current.homeWidgets + parsed.homeWidgets).distinct(),
      ) }
      showMessage("Settings restored")
    }
    return true
  }

  fun showMessage(msg: String) {
    _statusBanner.value = msg
  }

  fun clearMessage() {
    _statusBanner.value = null
  }

  private fun updatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) {
    viewModelScope.launch { prefsRepository.update(transform) }
  }
}

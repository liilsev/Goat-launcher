package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.LauncherThemes
import com.example.data.PreferencesRepository
import com.example.data.WeatherService
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.GestureAction
import com.example.model.GlassStylePreset
import com.example.model.IconShapeStyle
import com.example.model.LauncherDestination
import com.example.model.LauncherPrefs
import com.example.model.LauncherTheme
import com.example.model.PageTransitionStyle
import com.example.model.ThemeCategory
import com.example.model.WeatherSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  val appRepository = AppRepository(application.applicationContext)
  private val prefsRepository = PreferencesRepository(application.applicationContext)
  private val weatherService = WeatherService()

  private val _backStack = MutableStateFlow<List<LauncherDestination>>(listOf(LauncherDestination.Home))
  val backStack: StateFlow<List<LauncherDestination>> = _backStack.asStateFlow()

  private val _allApps = MutableStateFlow<List<AppEntry>>(emptyList())
  val allApps: StateFlow<List<AppEntry>> = _allApps.asStateFlow()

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

  init {
    refreshApps()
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
      _allApps.value = loaded
      _isLoadingApps.value = false
      _batteryPercent.value = appRepository.getBatteryPercent()
      _isDefaultLauncher.value = appRepository.isDefaultLauncher()
    }
  }

  fun refreshDeviceStatus() {
    _batteryPercent.value = appRepository.getBatteryPercent()
    _isDefaultLauncher.value = appRepository.isDefaultLauncher()
  }

  fun fetchWeather(city: String = prefs.value.weatherCity) {
    viewModelScope.launch {
      _weather.value = _weather.value.copy(cityName = city, isLoading = true, hasError = false)
      val snapshot = weatherService.fetchWeatherForCity(city)
      _weather.value = snapshot
    }
  }

  suspend fun loadIcon(app: AppEntry, sizePx: Int = 144): Bitmap? {
    return appRepository.loadAppIcon(app, sizePx)
  }

  fun navigateTo(destination: LauncherDestination) {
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
      GestureAction.SEARCH -> {
        navigateTo(LauncherDestination.AppDrawer)
      }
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
      prefsRepository.update { it.copy(activeThemeId = themeId, customWallpaperUri = null) }
      val theme = LauncherThemes.findById(themeId, prefs.value.customThemes)
      showMessage("${theme.name} applied")
    }
  }

  fun setCustomWallpaper(uri: Uri?) {
    if (uri == null) return
    // Persist read permission safely if supported by picker
    runCatching {
      getApplication<Application>().contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    viewModelScope.launch {
      prefsRepository.update { it.copy(customWallpaperUri = uri.toString()) }
      showMessage("Custom wallpaper updated")
    }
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
    val newTheme = LauncherTheme(
      id = "custom_${UUID.randomUUID().toString().take(8)}",
      name = cleanName,
      subtitle = "Custom Style",
      category = ThemeCategory.CUSTOM,
      wallpaperRes = null,
      customWallpaperUri = wallpaperUri,
      accentPrimaryArgb = accentPrimaryArgb,
      accentSecondaryArgb = accentSecondaryArgb,
      bgStartArgb = bgStartArgb,
      bgMidArgb = bgMidArgb,
      bgEndArgb = bgEndArgb,
      isBuiltIn = false,
    )
    viewModelScope.launch {
      prefsRepository.update { current ->
        current.copy(
          customThemes = listOf(newTheme) + current.customThemes,
          activeThemeId = newTheme.id,
          customWallpaperUri = null,
        )
      }
      showMessage("$cleanName created & applied")
    }
  }

  fun deleteCustomTheme(themeId: String) {
    viewModelScope.launch {
      prefsRepository.update { current ->
        val nextThemes = current.customThemes.filterNot { it.id == themeId }
        val nextActive = if (current.activeThemeId == themeId) "aurora_dream" else current.activeThemeId
        current.copy(customThemes = nextThemes, activeThemeId = nextActive)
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
      prefsRepository.update { parsed }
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

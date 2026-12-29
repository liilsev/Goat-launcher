package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LauncherThemes
import com.example.data.WidgetHostController
import com.example.model.HomeWidget
import com.example.model.LauncherDestination
import com.example.ui.components.GlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.GesturesScreen
import com.example.ui.screens.GlassEngineScreen
import com.example.ui.screens.HiddenAppsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LauncherSettingsScreen
import com.example.ui.screens.ThemeManagerScreen
import com.example.ui.screens.WidgetsScreen
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GoatLauncherTheme
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

  private val viewModel: LauncherViewModel by viewModels()

  private val widgets by lazy {
    WidgetHostController(
      activity = this,
      onAdded = { id ->
        viewModel.addWidget(HomeWidget.app(id))
        viewModel.goHome()
      },
      onFailed = viewModel::showMessage,
    )
  }

  private val packageReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      viewModel.refreshApps()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )

    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addDataScheme("package")
    }
    ContextCompat.registerReceiver(
      this,
      packageReceiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )

    setContent {
      GoatLauncherApp(viewModel = viewModel, widgets = widgets)
    }
  }

  override fun onStart() {
    super.onStart()
    widgets.startListening()
  }

  override fun onStop() {
    widgets.stopListening()
    super.onStop()
  }

  @Deprecated("Widget setup screens still answer this way")
  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    if (widgets.handleResult(requestCode, resultCode)) return
    @Suppress("DEPRECATION")
    super.onActivityResult(requestCode, resultCode, data)
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshDeviceStatus()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (intent.hasCategory(Intent.CATEGORY_HOME)) {
      viewModel.goHome()
    }
  }

  override fun onDestroy() {
    runCatching { unregisterReceiver(packageReceiver) }
    super.onDestroy()
  }
}

@Composable
private fun GoatLauncherApp(viewModel: LauncherViewModel, widgets: WidgetHostController) {
  val prefs by viewModel.prefs.collectAsStateWithLifecycle()
  val backStack by viewModel.backStack.collectAsStateWithLifecycle()
  val allApps by viewModel.allApps.collectAsStateWithLifecycle()
  val drawerQuery by viewModel.drawerQuery.collectAsStateWithLifecycle()
  val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
  val dockIcons by viewModel.dockIcons.collectAsStateWithLifecycle()
  val homeSignal by viewModel.homeSignal.collectAsStateWithLifecycle()
  val searchSignal by viewModel.searchSignal.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val homeSearchQuery by viewModel.homeSearchQuery.collectAsStateWithLifecycle()
  val weather by viewModel.weather.collectAsStateWithLifecycle()
  val batteryPercent by viewModel.batteryPercent.collectAsStateWithLifecycle()
  val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

  val currentDestination = backStack.lastOrNull() ?: LauncherDestination.Home
  val activeTheme = LauncherThemes.findById(prefs.activeThemeId, prefs.customThemes)

  // Auto-dismiss transient feedback toast pill
  LaunchedEffect(statusBanner) {
    if (statusBanner != null) {
      delay(2_200L)
      viewModel.clearMessage()
    }
  }

  GoatLauncherTheme(prefs = prefs) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Dynamic full-bleed wallpaper with live blur behind overlays
      val isHome = currentDestination is LauncherDestination.Home
      val backdropBlur = if (isHome) 0f else prefs.blurIntensity.coerceIn(0.32f, 1f)
      val backdropDim = when (currentDestination) {
        LauncherDestination.Home -> 0.04f
        LauncherDestination.AppDrawer -> 0.66f
        else -> 0.80f
      }

      WallpaperBackdrop(
        theme = activeTheme,
        customWallpaperUri = prefs.customWallpaperUri,
        blurFraction = backdropBlur,
        dimFraction = backdropDim,
      )

      AnimatedContent(
        targetState = currentDestination,
        transitionSpec = {
          if (targetState is LauncherDestination.AppDrawer) {
            (fadeIn() + slideInVertically { it / 6 }) togetherWith fadeOut()
          } else if (initialState is LauncherDestination.AppDrawer && targetState is LauncherDestination.Home) {
            fadeIn() togetherWith (fadeOut() + slideOutVertically { it / 6 })
          } else {
            fadeIn() togetherWith fadeOut()
          }
        },
        label = "launcherDestination",
      ) { destination ->
        when (destination) {
          LauncherDestination.Home -> HomeScreen(
            apps = allApps,
            prefs = prefs,
            weather = weather,
            batteryPercent = batteryPercent,
            searchQuery = homeSearchQuery,
            onSearchQueryChange = viewModel::setHomeSearchQuery,
            onSubmitWebSearch = { q -> viewModel.appRepository.launchWebSearch(q) },
            onVoiceSearch = { viewModel.appRepository.launchVoiceSearch() },
            onLaunchApp = viewModel::launchApp,
            onLaunchDialer = { viewModel.appRepository.launchDialer() },
            onLaunchMessages = { viewModel.appRepository.launchMessages() },
            onLaunchCamera = { viewModel.appRepository.launchCamera() },
            onNavigate = viewModel::navigateTo,
            onPerformGesture = viewModel::performGesture,
            onTogglePin = viewModel::togglePinApp,
            onToggleHide = viewModel::toggleHideApp,
            onOpenAppInfo = { pkg -> viewModel.appRepository.openAppInfo(pkg) },
            onUninstallApp = { pkg -> viewModel.appRepository.requestUninstall(pkg) },
            onUpdateCity = viewModel::setWeatherCity,
            loadIcon = { app -> viewModel.loadIcon(app) },
            dockIcons = dockIcons,
            homeSignal = homeSignal,
            searchSignal = searchSignal,
            onOpenClock = { viewModel.appRepository.openClock(allApps) },
            onOpenWeather = { viewModel.appRepository.openWeather(allApps, prefs.weatherCity) },
            onOpenBattery = { viewModel.appRepository.openBatteryUsage() },
            onOpenCalendar = { viewModel.appRepository.openCalendar() },
            hostedWidget = { id, modifier -> HostedWidget(widgets, id, modifier) },
          )

          LauncherDestination.Widgets -> WidgetsScreen(
            prefs = prefs,
            choices = remember(allApps) { widgets.choices() },
            widgetName = { entry ->
              when (entry) {
                HomeWidget.BATTERY -> "Battery"
                HomeWidget.CALENDAR -> "Calendar"
                else -> HomeWidget.appWidgetId(entry)?.let(widgets::label) ?: "Unavailable widget"
              }
            },
            onSetStyle = viewModel::setWidgetStyle,
            onAddGoat = viewModel::addWidget,
            onAddApp = { widgets.add(it.info) },
            onRemove = { entry ->
              HomeWidget.appWidgetId(entry)?.let(widgets::remove)
              viewModel.removeWidget(entry)
            },
            onBack = { viewModel.navigateBack() },
          )

          LauncherDestination.AppDrawer -> AppDrawerScreen(
            apps = allApps,
            prefs = prefs,
            query = drawerQuery,
            selectedCategory = selectedCategory,
            onQueryChange = viewModel::setDrawerQuery,
            onCategorySelected = viewModel::setSelectedCategory,
            onVoiceSearch = { viewModel.appRepository.launchVoiceSearch() },
            onLaunchApp = viewModel::launchApp,
            onTogglePin = viewModel::togglePinApp,
            onToggleHide = viewModel::toggleHideApp,
            onOpenAppInfo = { pkg -> viewModel.appRepository.openAppInfo(pkg) },
            onUninstallApp = { pkg -> viewModel.appRepository.requestUninstall(pkg) },
            onNavigate = viewModel::navigateTo,
            onBack = { viewModel.navigateBack() },
            loadIcon = { app -> viewModel.loadIcon(app) },
          )

          LauncherDestination.ThemeManager -> ThemeManagerScreen(
            prefs = prefs,
            onApplyTheme = viewModel::applyTheme,
            onCreateCustomTheme = viewModel::createCustomTheme,
            onDeleteCustomTheme = viewModel::deleteCustomTheme,
            onPickStandaloneWallpaper = viewModel::setCustomWallpaper,
            onBack = { viewModel.navigateBack() },
            iconPacks = iconPacks,
            onSelectIcons = viewModel::selectIcons,
            onImportMod = viewModel::installMod,
            onExportTheme = viewModel::exportTheme,
          )

          LauncherDestination.Customize -> CustomizeScreen(
            prefs = prefs,
            onSetIconShape = viewModel::setIconShape,
            onSetIconSize = viewModel::setIconSizeScale,
            onSetShowLabels = viewModel::setShowIconLabels,
            onSetShowShadows = viewModel::setShowIconShadows,
            onSetAdaptiveIcons = viewModel::setAdaptiveIcons,
            onSetShowClock = viewModel::setShowClockWidget,
            onSetShowWeather = viewModel::setShowWeatherWidget,
            onSetShowSearch = viewModel::setShowSearchBar,
            onSetShowDock = viewModel::setShowDock,
            onSetUse24Hour = viewModel::setUse24HourClock,
            onSetWeatherCity = viewModel::setWeatherCity,
            onSetHomeColumns = viewModel::setHomeColumns,
            onSetDrawerColumns = viewModel::setDrawerColumns,
            onSetShowAZ = viewModel::setShowAZScroller,
            onSetShowRecents = viewModel::setShowRecentlyUsed,
            onSetTransition = viewModel::setPageTransition,
            onSetHaptics = viewModel::setHapticsEnabled,
            onSetHomeMode = viewModel::setHomeMode,
            onNavigate = viewModel::navigateTo,
            onBack = { viewModel.navigateBack() },
          )

          LauncherDestination.GlassEngine -> GlassEngineScreen(
            prefs = prefs,
            onSelectPreset = viewModel::selectGlassPreset,
            onSetBlur = viewModel::setBlurIntensity,
            onSetTransparency = viewModel::setTransparency,
            onSetCornerRadius = viewModel::setCornerRadius,
            onSetDynamicGlass = viewModel::setDynamicGlass,
            onBack = { viewModel.navigateBack() },
          )

          LauncherDestination.Settings -> LauncherSettingsScreen(
            isDefaultLauncher = isDefaultLauncher,
            hiddenCount = prefs.hiddenPackages.size,
            defaultLauncherIntent = { viewModel.appRepository.buildDefaultLauncherIntent() },
            onExportBackup = viewModel::exportBackupJson,
            onImportBackup = viewModel::restoreBackupJson,
            onNotify = viewModel::showMessage,
            onNavigate = viewModel::navigateTo,
            onBack = { viewModel.navigateBack() },
          )

          LauncherDestination.Gestures -> GesturesScreen(
            prefs = prefs,
            onSetSwipeDown = viewModel::setSwipeDownAction,
            onSetDoubleTap = viewModel::setDoubleTapAction,
            onBack = { viewModel.navigateBack() },
          )

          LauncherDestination.HiddenApps -> HiddenAppsScreen(
            apps = allApps,
            hiddenPackages = prefs.hiddenPackages,
            onUnhide = viewModel::toggleHideApp,
            onBack = { viewModel.navigateBack() },
          )

          LauncherDestination.About -> AboutScreen(
            isDefaultLauncher = isDefaultLauncher,
            defaultLauncherIntent = { viewModel.appRepository.buildDefaultLauncherIntent() },
            onBack = { viewModel.navigateBack() },
          )
        }
      }

      // Transient Glass Toast Pill
      AnimatedVisibility(
        visible = statusBanner != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 104.dp, start = 24.dp, end = 24.dp),
      ) {
        GlassSurface(
          shape = RoundedCornerShape(50),
          highlightAccent = true,
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        ) {
          Text(
            text = statusBanner.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = FrostWhite,
          )
        }
      }
    }
  }
}

/** Another app's widget, kept at the size of the space it sits in. */
@Composable
private fun HostedWidget(widgets: WidgetHostController, id: Int, modifier: Modifier) {
  BoxWithConstraints(modifier) {
    val width = maxWidth.value.toInt()
    val height = maxHeight.value.toInt()
    LaunchedEffect(id, width, height) { widgets.resize(id, width, height) }
    key(id) {
      AndroidView(
        factory = { context ->
          widgets.createView(id) ?: TextView(context).apply {
            text = "This widget is no longer available"
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

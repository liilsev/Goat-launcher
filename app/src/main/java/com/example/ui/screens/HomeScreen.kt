package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.R
import com.example.model.AppEntry
import com.example.model.GestureAction
import com.example.model.GoatGlyph
import com.example.model.HomeMode
import com.example.model.LauncherDestination
import com.example.model.LauncherPrefs
import com.example.model.PageTransitionStyle
import com.example.model.WeatherSnapshot
import com.example.model.WidgetStyle
import com.example.ui.components.WidgetCard
import com.example.ui.components.GlassDockIcon
import com.example.ui.components.GlassSurface
import com.example.ui.components.IllustratedWeatherIcon
import com.example.ui.components.LauncherAppTile
import com.example.ui.components.PrismaticSearchOrb
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalGlassConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

@Composable
fun HomeScreen(
  apps: List<AppEntry>,
  prefs: LauncherPrefs,
  weather: WeatherSnapshot,
  batteryPercent: Int,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onSubmitWebSearch: (String) -> Unit,
  onVoiceSearch: () -> Unit,
  onLaunchApp: (AppEntry) -> Unit,
  onLaunchDialer: () -> Unit,
  onLaunchMessages: () -> Unit,
  onLaunchCamera: () -> Unit,
  onNavigate: (LauncherDestination) -> Unit,
  onPerformGesture: (GestureAction) -> Unit,
  onTogglePin: (String) -> Unit,
  onToggleHide: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onUninstallApp: (String) -> Unit,
  onUpdateCity: (String) -> Unit,
  loadIcon: suspend (AppEntry) -> Bitmap?,
  dockIcons: Map<GoatGlyph, Bitmap> = emptyMap(),
  homeSignal: Int = 0,
  searchSignal: Int = 0,
  onOpenClock: () -> Unit = {},
  onOpenWeather: () -> Unit = {},
  onOpenBattery: () -> Unit = {},
  onOpenCalendar: () -> Unit = {},
  hostedWidget: @Composable (Int, Modifier) -> Unit = { _, _ -> },
) {
  val config = LocalGlassConfig.current
  val haptics = LocalHapticFeedback.current

  var selectedAppForMenu by remember { mutableStateOf<AppEntry?>(null) }
  var showCityDialog by remember { mutableStateOf(false) }
  var showHomeQuickMenu by remember { mutableStateOf(false) }
  var dragAccumulator by remember { mutableFloatStateOf(0f) }

  val noDrawer = prefs.homeMode == HomeMode.ALL_ON_HOME
  val visibleApps = remember(apps, prefs.hiddenPackages, prefs.pinnedPackages, noDrawer, searchQuery) {
    homeApps(apps, prefs.hiddenPackages, prefs.pinnedPackages, noDrawer, searchQuery)
  }

  val columns = prefs.homeColumns
  // Without a drawer the grid fills the screen, so the row count comes from the space left.
  var fittingRows by remember { mutableIntStateOf(4) }
  val rowsPerPage = if (noDrawer) fittingRows else 2
  val itemsPerPage = columns * rowsPerPage
  val pages = remember(visibleApps, itemsPerPage) {
    if (visibleApps.isEmpty()) listOf(emptyList()) else visibleApps.chunked(itemsPerPage)
  }
  val pagerState = rememberPagerState(pageCount = { pages.size })
  val rowHeight = (63f * prefs.iconSizeScale).coerceIn(46f, 76f) + if (prefs.showIconLabels) 36f else 18f

  // Back does nothing on a home screen apart from clearing a search.
  BackHandler { onSearchQueryChange("") }

  var seenHomeSignal by remember { mutableIntStateOf(homeSignal) }
  LaunchedEffect(homeSignal) {
    if (homeSignal != seenHomeSignal) {
      seenHomeSignal = homeSignal
      pagerState.animateScrollToPage(0)
    }
  }
  LaunchedEffect(searchQuery) { if (noDrawer && searchQuery.isNotEmpty()) pagerState.scrollToPage(0) }

  val searchFocus = remember { FocusRequester() }
  var seenSearchSignal by remember { mutableIntStateOf(searchSignal) }
  LaunchedEffect(searchSignal) {
    if (searchSignal != seenSearchSignal) {
      seenSearchSignal = searchSignal
      runCatching { searchFocus.requestFocus() }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(prefs.swipeDownAction, prefs.hapticsEnabled, noDrawer) {
        detectVerticalDragGestures(
          onDragStart = { dragAccumulator = 0f },
          onDragEnd = {
            if (dragAccumulator < -110f && !noDrawer) {
              if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onNavigate(LauncherDestination.AppDrawer)
            } else if (dragAccumulator > 130f) {
              if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onPerformGesture(prefs.swipeDownAction)
            }
            dragAccumulator = 0f
          },
          onVerticalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
        )
      }
      .pointerInput(prefs.doubleTapAction) {
        detectTapGestures(
          onDoubleTap = { onPerformGesture(prefs.doubleTapAction) },
          onLongPress = {
            if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            showHomeQuickMenu = true
          },
        )
      },
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .widthIn(max = 600.dp)
        .align(Alignment.Center)
        .padding(horizontal = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      // Top Clock & Weather Widget Pair
      if (prefs.showClockWidget || prefs.showWeatherWidget) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (prefs.showClockWidget) {
            ClockGlassCard(
              use24Hour = prefs.use24HourClock,
              style = prefs.widgetStyle,
              onClick = onOpenClock,
              modifier = Modifier
                .weight(if (prefs.showWeatherWidget) 1.55f else 1f)
                .height(134.dp),
            )
          }
          if (prefs.showWeatherWidget) {
            WeatherGlassCard(
              weather = weather,
              batteryPercent = batteryPercent,
              style = prefs.widgetStyle,
              // Until a city has a reading there is no forecast to open.
              onClick = { if (weather.temperatureC == null) showCityDialog = true else onOpenWeather() },
              onLongClick = { showCityDialog = true },
              modifier = Modifier
                .weight(1f)
                .height(134.dp),
            )
          }
        }
      }

      // Open wallpaper breathing zone showing aurora mountains & blossom tree
      val shelf: @Composable (Modifier) -> Unit = { shelfModifier ->
        WidgetShelf(prefs, batteryPercent, onOpenBattery, onOpenCalendar, hostedWidget, shelfModifier)
      }
      Spacer(modifier = Modifier.height(14.dp))
      when {
        noDrawer -> if (prefs.homeWidgets.isNotEmpty()) {
          shelf(Modifier.fillMaxWidth().height(150.dp))
          Spacer(modifier = Modifier.height(12.dp))
        }
        prefs.homeWidgets.isEmpty() -> Spacer(modifier = Modifier.weight(1f))
        else -> {
          shelf(Modifier.fillMaxWidth().weight(1f))
          Spacer(modifier = Modifier.height(14.dp))
        }
      }

      // Glossy Liquid-Glass Search Capsule
      if (prefs.showSearchBar) {
        HomeSearchBar(
          query = searchQuery,
          onQueryChange = onSearchQueryChange,
          onSubmit = { q ->
            if (q.isNotBlank()) {
              onSubmitWebSearch(q)
              onSearchQueryChange("")
            } else {
              onNavigate(LauncherDestination.AppDrawer)
            }
          },
          focusRequester = searchFocus,
          onVoiceSearch = onVoiceSearch,
          onOpenQuickSettings = { showHomeQuickMenu = true },
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      // Paged Liquid-Glass App Grid Container
      val density = LocalDensity.current
      GlassSurface(
        modifier = Modifier
          .fillMaxWidth()
          .then(
            if (noDrawer) {
              Modifier
                .weight(1f)
                .onSizeChanged { size ->
                  val inner = with(density) { size.height.toDp().value } - 28f
                  fittingRows = (inner / rowHeight).toInt().coerceIn(1, 7)
                }
            } else {
              Modifier.height(if (prefs.showIconLabels) 244.dp else 200.dp)
            }
          )
          .background(Color(0x59120E4A), RoundedCornerShape((config.cornerRadiusDp + 10f).coerceAtMost(32f).dp)),
        cornerRadius = (config.cornerRadiusDp + 10f).coerceAtMost(32f).dp,
        alphaMultiplier = 0.92f,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
      ) {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
          val pageItems = pages.getOrElse(pageIndex) { emptyList() }
          val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction).absoluteValue
          val transitionModifier = when (prefs.pageTransition) {
            PageTransitionStyle.SLIDE -> Modifier
            PageTransitionStyle.FADE -> Modifier.graphicsLayer {
              alpha = lerp(1f, 0.35f, pageOffset.coerceIn(0f, 1f))
            }
            PageTransitionStyle.DEPTH -> Modifier.graphicsLayer {
              val s = lerp(1f, 0.88f, pageOffset.coerceIn(0f, 1f))
              scaleX = s
              scaleY = s
              alpha = lerp(1f, 0.45f, pageOffset.coerceIn(0f, 1f))
            }
          }

          if (pageItems.isEmpty()) {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Rounded.GridView,
                  contentDescription = null,
                  tint = FrostSilver,
                  modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = when {
                    !noDrawer -> "Swipe up to open App Drawer"
                    searchQuery.isNotBlank() -> "No app with that name. Search the web with the keyboard."
                    else -> "No apps to show"
                  },
                  textAlign = TextAlign.Center,
                  style = MaterialTheme.typography.bodyMedium,
                  color = FrostSilver,
                )
              }
            }
          } else {
            val rowChunks = pageItems.chunked(columns)
            Column(
              modifier = Modifier
                .fillMaxSize()
                .then(transitionModifier),
              verticalArrangement = Arrangement.SpaceEvenly,
            ) {
              for (row in 0 until rowsPerPage) {
                val itemsInRow = rowChunks.getOrNull(row).orEmpty()
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  for (col in 0 until columns) {
                    val entry = itemsInRow.getOrNull(col)
                    if (entry != null) {
                      LauncherAppTile(
                        app = entry,
                        iconShapeStyle = prefs.iconShape,
                        iconScale = (prefs.iconSizeScale * if (columns == 5) 0.86f else 0.98f),
                        showLabel = prefs.showIconLabels,
                        showShadow = prefs.showIconShadows,
                        adaptiveGlassFrame = prefs.adaptiveIcons,
                        loadIcon = loadIcon,
                        onClick = { onLaunchApp(entry) },
                        onLongClick = {
                          if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          selectedAppForMenu = entry
                        },
                        modifier = Modifier.weight(1f),
                      )
                    } else {
                      Spacer(modifier = Modifier.weight(1f))
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Luminous Page Indicator Dots
      Spacer(modifier = Modifier.height(11.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Many pages: smaller dots so they all stay on screen.
        val dotCount = pages.size.coerceIn(1, 20)
        repeat(dotCount) { index ->
          val selected = pagerState.currentPage * dotCount / pages.size.coerceAtLeast(1) == index
          Box(
            modifier = Modifier
              .size(if (selected) 8.dp else 7.dp)
              .then(
                if (selected) Modifier.shadow(6.dp, CircleShape, ambientColor = Color(0xFF38BDF8), spotColor = Color.White)
                else Modifier
              )
              .clip(CircleShape)
              .background(
                if (selected) Color.White else Color.White.copy(alpha = 0.42f)
              )
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Floating Luminous Liquid-Glass Dock
      if (prefs.showDock) {
        GlassSurface(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x66120E4A), RoundedCornerShape(32.dp)),
          shape = RoundedCornerShape(32.dp),
          strongGlow = true,
          alphaMultiplier = 0.88f,
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (noDrawer) Arrangement.SpaceEvenly else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GlassDockIcon(
              glyph = GoatGlyph.PHONE,
              icon = dockIcons[GoatGlyph.PHONE],
              contentDescription = stringResource(R.string.cd_phone),
              onClick = onLaunchDialer,
              testTag = "dock_phone_button",
            )
            GlassDockIcon(
              glyph = GoatGlyph.MESSAGES,
              icon = dockIcons[GoatGlyph.MESSAGES],
              contentDescription = stringResource(R.string.cd_messages),
              onClick = onLaunchMessages,
              testTag = "dock_messages_button",
            )
            GlassDockIcon(
              glyph = GoatGlyph.CAMERA,
              icon = dockIcons[GoatGlyph.CAMERA],
              contentDescription = stringResource(R.string.cd_camera),
              onClick = onLaunchCamera,
              testTag = "dock_camera_button",
            )
            if (!noDrawer) {
              GlassDockIcon(
                glyph = GoatGlyph.APPS,
                contentDescription = stringResource(R.string.cd_app_drawer),
                onClick = { onNavigate(LauncherDestination.AppDrawer) },
                testTag = "dock_drawer_button",
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }

  selectedAppForMenu?.let { app ->
    AppActionDialog(
      app = app,
      isPinned = app.packageName in prefs.pinnedPackages,
      pinLabel = if (noDrawer) "Move to Front" else null,
      onDismiss = { selectedAppForMenu = null },
      onTogglePin = {
        onTogglePin(app.packageName)
        selectedAppForMenu = null
      },
      onHide = {
        onToggleHide(app.packageName)
        selectedAppForMenu = null
      },
      onAppInfo = {
        onOpenAppInfo(app.packageName)
        selectedAppForMenu = null
      },
      onUninstall = {
        onUninstallApp(app.packageName)
        selectedAppForMenu = null
      },
    )
  }

  if (showCityDialog) {
    WeatherCityDialog(
      currentCity = prefs.weatherCity,
      onDismiss = { showCityDialog = false },
      onConfirm = { newCity ->
        onUpdateCity(newCity)
        showCityDialog = false
      },
    )
  }

  if (showHomeQuickMenu) {
    HomeQuickMenuDialog(
      onDismiss = { showHomeQuickMenu = false },
      onSelectWidgets = {
        showHomeQuickMenu = false
        onNavigate(LauncherDestination.Widgets)
      },
      onSelectThemeManager = {
        showHomeQuickMenu = false
        onNavigate(LauncherDestination.ThemeManager)
      },
      onSelectCustomize = {
        showHomeQuickMenu = false
        onNavigate(LauncherDestination.Customize)
      },
      onSelectGlassEngine = {
        showHomeQuickMenu = false
        onNavigate(LauncherDestination.GlassEngine)
      },
      onSelectSettings = {
        showHomeQuickMenu = false
        onNavigate(LauncherDestination.Settings)
      },
    )
  }
}

@Composable
private fun ClockGlassCard(
  use24Hour: Boolean,
  style: WidgetStyle,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
  val context = LocalContext.current
  DisposableEffect(context) {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(received: Context?, intent: Intent?) {
        nowMillis = System.currentTimeMillis()
      }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_TIME_TICK)
      addAction(Intent.ACTION_TIME_CHANGED)
      addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    onDispose { context.unregisterReceiver(receiver) }
  }
  LifecycleResumeEffect(Unit) {
    nowMillis = System.currentTimeMillis()
    onPauseOrDispose {}
  }
  val timePattern = if (use24Hour) "HH:mm" else "h:mm"
  val timeText = remember(nowMillis, timePattern) {
    SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
  }
  val dateText = remember(nowMillis) {
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
  }

  WidgetCard(
    style = style,
    modifier = modifier
      .clip(RoundedCornerShape(28.dp))
      .clickable(onClick = onClick)
      .testTag("home_clock_widget"),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = timeText,
        style = MaterialTheme.typography.displayLarge.copy(
          fontSize = 66.sp,
          lineHeight = 68.sp,
          fontWeight = FontWeight.Light,
        ),
        color = FrostWhite,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = dateText,
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 15.sp,
          fontWeight = FontWeight.Normal,
        ),
        color = FrostWhite.copy(alpha = 0.92f),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun WeatherGlassCard(
  weather: WeatherSnapshot,
  batteryPercent: Int,
  style: WidgetStyle,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  WidgetCard(
    style = style,
    modifier = modifier
      .clip(RoundedCornerShape(28.dp))
      .combinedClickable(onClick = onClick, onLongClick = onLongClick)
      .testTag("home_weather_widget"),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.Start,
    ) {
      IllustratedWeatherIcon(
        weatherCode = weather.weatherCode ?: 2,
        modifier = Modifier.size(44.dp),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = when {
          weather.temperatureC != null -> "${weather.temperatureC}°C"
          batteryPercent >= 0 -> "$batteryPercent%"
          else -> "--°"
        },
        style = MaterialTheme.typography.headlineSmall.copy(
          fontSize = 27.sp,
          fontWeight = FontWeight.Medium,
        ),
        color = FrostWhite,
        maxLines = 1,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = if (weather.temperatureC != null) weather.cityName else stringResource(R.string.weather_tap_city),
          style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Normal,
          ),
          color = FrostWhite.copy(alpha = 0.88f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Icon(
          imageVector = Icons.Rounded.LocationOn,
          contentDescription = null,
          tint = FrostWhite.copy(alpha = 0.85f),
          modifier = Modifier.size(13.dp),
        )
      }
    }
  }
}

@Composable
private fun HomeSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  onSubmit: (String) -> Unit,
  onVoiceSearch: () -> Unit,
  onOpenQuickSettings: () -> Unit,
  focusRequester: FocusRequester,
) {
  val config = LocalGlassConfig.current
  GlassSurface(
    modifier = Modifier
      .fillMaxWidth()
      .height(54.dp)
      .background(Color(0xA6120E4A), RoundedCornerShape(50))
      .testTag("home_search_bar"),
    shape = RoundedCornerShape(50),
    highlightAccent = true,
    alphaMultiplier = 0.90f,
    contentPadding = PaddingValues(horizontal = 6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Spacer(modifier = Modifier.width(8.dp))
      PrismaticSearchOrb(modifier = Modifier.size(26.dp))
      Spacer(modifier = Modifier.width(12.dp))
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.CenterStart,
      ) {
        if (query.isEmpty()) {
          Text(
            text = stringResource(R.string.search_placeholder),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = FrostWhite.copy(alpha = 0.85f),
          )
        }
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.copy(color = FrostWhite),
          cursorBrush = SolidColor(config.accentSecondary),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("home_search_input"),
        )
      }
      IconButton(
        onClick = onVoiceSearch,
        modifier = Modifier.testTag("home_voice_search_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Mic,
          contentDescription = stringResource(R.string.cd_voice_search),
          tint = Color(0xFFFB7185),
          modifier = Modifier.size(21.dp),
        )
      }
      IconButton(
        onClick = onOpenQuickSettings,
        modifier = Modifier.testTag("home_quick_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.CenterFocusWeak,
          contentDescription = stringResource(R.string.cd_settings),
          tint = Color(0xFF60A5FA),
          modifier = Modifier.size(21.dp),
        )
      }
    }
  }
}

@Composable
fun AppActionDialog(
  app: AppEntry,
  isPinned: Boolean,
  onDismiss: () -> Unit,
  onTogglePin: () -> Unit,
  onHide: () -> Unit,
  onAppInfo: () -> Unit,
  onUninstall: () -> Unit,
  pinLabel: String? = null,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1530),
    titleContentColor = FrostWhite,
    textContentColor = FrostSilver,
    title = { Text(text = app.label, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column {
        DialogActionRow(
          icon = Icons.Rounded.PushPin,
          label = when {
            pinLabel != null -> if (isPinned) "Stop Keeping in Front" else pinLabel
            isPinned -> "Remove from Home"
            else -> "Pin to Home"
          },
          onClick = onTogglePin,
        )
        DialogActionRow(
          icon = Icons.Rounded.VisibilityOff,
          label = "Hide App",
          onClick = onHide,
        )
        DialogActionRow(
          icon = Icons.Rounded.Info,
          label = "App Info",
          onClick = onAppInfo,
        )
        if (!app.isSystemApp) {
          DialogActionRow(
            icon = Icons.Rounded.DeleteOutline,
            label = "Uninstall",
            tint = Color(0xFFFCA5A5),
            onClick = onUninstall,
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = FrostWhite) }
    },
  )
}

@Composable
private fun DialogActionRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  tint: Color = FrostWhite,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    Spacer(modifier = Modifier.width(12.dp))
    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
  }
}

@Composable
private fun HomeQuickMenuDialog(
  onDismiss: () -> Unit,
  onSelectWidgets: () -> Unit,
  onSelectThemeManager: () -> Unit,
  onSelectCustomize: () -> Unit,
  onSelectGlassEngine: () -> Unit,
  onSelectSettings: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1530),
    titleContentColor = FrostWhite,
    title = { Text("GOAT Launcher", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column {
        DialogActionRow(Icons.Rounded.Widgets, "Widgets", onSelectWidgets)
        DialogActionRow(Icons.Rounded.Palette, stringResource(R.string.theme_manager), onSelectThemeManager)
        DialogActionRow(Icons.Rounded.Tune, stringResource(R.string.customize), onSelectCustomize)
        DialogActionRow(Icons.Rounded.WbCloudy, stringResource(R.string.glass_engine), onSelectGlassEngine)
        DialogActionRow(Icons.Rounded.Settings, stringResource(R.string.launcher_settings), onSelectSettings)
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Done", color = FrostWhite) }
    },
  )
}

@Composable
private fun WeatherCityDialog(
  currentCity: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember(currentCity) { mutableStateOf(currentCity) }
  val config = LocalGlassConfig.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1530),
    titleContentColor = FrostWhite,
    title = { Text("Weather City", style = MaterialTheme.typography.titleLarge) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        label = { Text("City name") },
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = FrostWhite,
          unfocusedTextColor = FrostWhite,
          focusedBorderColor = config.accentSecondary,
          unfocusedBorderColor = FrostSilver.copy(alpha = 0.4f),
          focusedLabelColor = config.accentSecondary,
          unfocusedLabelColor = FrostSilver,
        ),
      )
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(text) }) {
        Text("Update", color = config.accentSecondary)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = FrostSilver)
      }
    },
  )
}

/**
 * What the home pages show. With a drawer: the pinned apps, or everything when
 * nothing is pinned. Without one: every app, pinned ones first, narrowed by search.
 */
internal fun homeApps(
  apps: List<AppEntry>,
  hidden: Set<String>,
  pinned: List<String>,
  noDrawer: Boolean,
  query: String,
): List<AppEntry> {
  val shown = apps.filterNot { it.packageName in hidden }
  val byPackage = shown.groupBy { it.packageName }
  val front = pinned.flatMap { byPackage[it].orEmpty() }
  if (!noDrawer) return front.ifEmpty { shown }
  val all = front + shown.filterNot { it.packageName in pinned }
  val wanted = query.trim()
  return if (wanted.isEmpty()) all else all.filter { it.label.contains(wanted, ignoreCase = true) }
}

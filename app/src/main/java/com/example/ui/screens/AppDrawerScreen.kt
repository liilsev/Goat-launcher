package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.LauncherDestination
import com.example.model.LauncherPrefs
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.LauncherAppTile
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalGlassConfig
import kotlinx.coroutines.launch

@Composable
fun AppDrawerScreen(
  apps: List<AppEntry>,
  prefs: LauncherPrefs,
  query: String,
  selectedCategory: AppCategory,
  onQueryChange: (String) -> Unit,
  onCategorySelected: (AppCategory) -> Unit,
  onVoiceSearch: () -> Unit,
  onLaunchApp: (AppEntry) -> Unit,
  onTogglePin: (String) -> Unit,
  onToggleHide: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onUninstallApp: (String) -> Unit,
  onNavigate: (LauncherDestination) -> Unit,
  onBack: () -> Unit,
  loadIcon: suspend (AppEntry) -> Bitmap?,
) {
  BackHandler(onBack = onBack)

  val config = LocalGlassConfig.current
  val haptics = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val gridState = rememberLazyGridState()

  var selectedAppForMenu by remember { mutableStateOf<AppEntry?>(null) }
  var activeLetter by remember { mutableStateOf<String?>(null) }

  val filteredApps = remember(apps, prefs.hiddenPackages, query, selectedCategory) {
    val cleanQuery = query.trim().lowercase()
    apps.filter { app ->
      app.packageName !in prefs.hiddenPackages &&
        (selectedCategory == AppCategory.ALL || app.category == selectedCategory) &&
        (cleanQuery.isEmpty() || app.label.lowercase().contains(cleanQuery))
    }
  }

  val recentApps = remember(apps, prefs.recentPackages, prefs.hiddenPackages) {
    val map = apps.associateBy { it.packageName }
    val recents = prefs.recentPackages
      .filterNot { it in prefs.hiddenPackages }
      .mapNotNull { map[it] }
      .take(4)
    if (recents.isNotEmpty()) recents
    else apps.filterNot { it.packageName in prefs.hiddenPackages }.take(4)
  }

  val alphabet = remember { ('A'..'Z').map { it.toString() } }

  fun jumpToLetter(letter: String) {
    val index = filteredApps.indexOfFirst { it.sortLetter == letter }
    if (index >= 0) {
      if (activeLetter != letter && prefs.hapticsEnabled) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
      activeLetter = letter
      coroutineScope.launch { gridState.animateScrollToItem(index) }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .widthIn(max = 640.dp)
        .align(Alignment.Center)
        .padding(top = 8.dp),
    ) {
      // Top Search Pill + Settings gear
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassSurface(
          modifier = Modifier
            .weight(1f)
            .height(50.dp),
          shape = RoundedCornerShape(50),
          highlightAccent = true,
          alphaMultiplier = 0.90f,
          contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = stringResource(R.string.cd_search),
              tint = FrostWhite,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
              if (query.isEmpty()) {
                Text(
                  text = stringResource(R.string.search_apps_placeholder),
                  style = MaterialTheme.typography.bodyLarge,
                  color = FrostWhite.copy(alpha = 0.78f),
                )
              }
              BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = FrostWhite),
                cursorBrush = SolidColor(config.accentSecondary),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("drawer_search_input"),
              )
            }
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.testTag("drawer_clear_search"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                  tint = FrostWhite,
                  modifier = Modifier.size(18.dp),
                )
              }
            } else {
              IconButton(
                onClick = onVoiceSearch,
                modifier = Modifier.testTag("drawer_voice_search"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Mic,
                  contentDescription = stringResource(R.string.cd_voice_search),
                  tint = FrostWhite,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(
          onClick = { onNavigate(LauncherDestination.Settings) },
          modifier = Modifier.testTag("drawer_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.cd_settings),
            tint = FrostWhite,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Exact 4 Category Pills Across (All | Games | Social | Tools)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(AppCategory.ALL, AppCategory.GAMES, AppCategory.SOCIAL, AppCategory.TOOLS).forEach { category ->
          GlassChip(
            label = category.label,
            selected = category == selectedCategory,
            onClick = { onCategorySelected(category) },
            modifier = Modifier.weight(1f),
            testTag = "drawer_category_${category.name.lowercase()}",
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // App Grid + Luminous A-Z Scroller
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        if (filteredApps.isEmpty()) {
          Column(
            modifier = Modifier
              .align(Alignment.Center)
              .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.Apps,
              contentDescription = null,
              tint = FrostSilver.copy(alpha = 0.7f),
              modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = stringResource(R.string.no_apps_found),
              style = MaterialTheme.typography.titleMedium,
              color = FrostWhite,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = stringResource(R.string.no_apps_hint),
              style = MaterialTheme.typography.bodyMedium,
              color = FrostSilver,
              textAlign = TextAlign.Center,
            )
          }
        } else {
          LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(prefs.drawerColumns),
            contentPadding = PaddingValues(
              start = 12.dp,
              end = if (prefs.showAZScroller) 28.dp else 12.dp,
              top = 6.dp,
              bottom = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
              .fillMaxSize()
              .testTag("drawer_app_grid"),
          ) {
            items(filteredApps, key = { it.key }) { app ->
              LauncherAppTile(
                app = app,
                iconShapeStyle = prefs.iconShape,
                iconScale = (prefs.iconSizeScale * if (prefs.drawerColumns == 5) 0.86f else 1f),
                showLabel = prefs.showIconLabels,
                showShadow = prefs.showIconShadows,
                adaptiveGlassFrame = prefs.adaptiveIcons,
                loadIcon = loadIcon,
                onClick = { onLaunchApp(app) },
                onLongClick = {
                  if (prefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  selectedAppForMenu = app
                },
              )
            }
          }
        }

        if (prefs.showAZScroller && filteredApps.isNotEmpty()) {
          AlphabetRail(
            letters = alphabet,
            activeLetter = activeLetter,
            onLetterSelected = ::jumpToLetter,
            onRelease = { activeLetter = null },
            modifier = Modifier
              .align(Alignment.CenterEnd)
              .padding(end = 3.dp, top = 4.dp, bottom = 4.dp),
          )
        }

        androidx.compose.animation.AnimatedVisibility(
          visible = activeLetter != null,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier.align(Alignment.Center),
        ) {
          GlassSurface(
            modifier = Modifier.size(74.dp),
            shape = CircleShape,
            strongGlow = true,
          ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Text(
                text = activeLetter.orEmpty(),
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold),
                color = FrostWhite,
              )
            }
          }
        }
      }

      // Signature Curved "Recently Used →" Glass Tray
      if (prefs.showRecentlyUsed && recentApps.isNotEmpty() && query.isEmpty()) {
        GlassSurface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          shape = RoundedCornerShape(30.dp),
          strongGlow = true,
          alphaMultiplier = 0.88f,
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = stringResource(R.string.recently_used),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                color = FrostWhite,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = FrostWhite,
                modifier = Modifier.size(15.dp),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceAround,
            ) {
              recentApps.forEach { app ->
                LauncherAppTile(
                  app = app,
                  iconShapeStyle = prefs.iconShape,
                  iconScale = 0.86f,
                  showLabel = false,
                  showShadow = prefs.showIconShadows,
                  adaptiveGlassFrame = prefs.adaptiveIcons,
                  loadIcon = loadIcon,
                  onClick = { onLaunchApp(app) },
                  onLongClick = { selectedAppForMenu = app },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      } else {
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }

  selectedAppForMenu?.let { app ->
    AppActionDialog(
      app = app,
      isPinned = app.packageName in prefs.pinnedPackages,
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
}

@Composable
private fun AlphabetRail(
  letters: List<String>,
  activeLetter: String?,
  onLetterSelected: (String) -> Unit,
  onRelease: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var railHeightPx by remember { mutableIntStateOf(1) }
  val config = LocalGlassConfig.current

  Column(
    modifier = modifier
      .width(22.dp)
      .fillMaxHeight()
      .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
      .pointerInput(letters) {
        detectTapGestures { offset ->
          val idx = ((offset.y / railHeightPx) * letters.size).toInt().coerceIn(0, letters.lastIndex)
          onLetterSelected(letters[idx])
          onRelease()
        }
      }
      .pointerInput(letters) {
        detectVerticalDragGestures(
          onDragEnd = { onRelease() },
          onDragCancel = { onRelease() },
          onVerticalDrag = { change, _ ->
            change.consume()
            val idx = ((change.position.y / railHeightPx) * letters.size).toInt().coerceIn(0, letters.lastIndex)
            onLetterSelected(letters[idx])
          },
        )
      },
    verticalArrangement = Arrangement.SpaceEvenly,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    letters.forEach { letter ->
      val isSelected = letter == activeLetter
      Box(
        modifier = Modifier
          .size(16.dp)
          .clip(CircleShape)
          .background(if (isSelected) config.accentPrimary else Color.Transparent),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = letter,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = if (isSelected) 10.sp else 9.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = if (isSelected) Color.White else FrostWhite.copy(alpha = 0.85f),
        )
      }
    }
  }
}

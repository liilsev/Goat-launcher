package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GoatGlyph
import com.example.model.HomeMode
import com.example.model.IconShapeStyle
import com.example.model.LauncherDestination
import com.example.model.LauncherPrefs
import com.example.model.PageTransitionStyle
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDockIcon
import com.example.ui.components.GlassHeaderBar
import com.example.ui.components.GlassSliderRow
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.iconShapeFor
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalGlassConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CustomizeTab(val label: String) {
  ICONS("Icons"),
  WIDGETS("Widgets"),
  LAYOUT("Layout"),
  EFFECTS("Effects"),
}

@Composable
fun CustomizeScreen(
  prefs: LauncherPrefs,
  onSetIconShape: (IconShapeStyle) -> Unit,
  onSetIconSize: (Float) -> Unit,
  onSetShowLabels: (Boolean) -> Unit,
  onSetShowShadows: (Boolean) -> Unit,
  onSetAdaptiveIcons: (Boolean) -> Unit,
  onSetShowClock: (Boolean) -> Unit,
  onSetShowWeather: (Boolean) -> Unit,
  onSetShowSearch: (Boolean) -> Unit,
  onSetShowDock: (Boolean) -> Unit,
  onSetUse24Hour: (Boolean) -> Unit,
  onSetWeatherCity: (String) -> Unit,
  onSetHomeColumns: (Int) -> Unit,
  onSetDrawerColumns: (Int) -> Unit,
  onSetShowAZ: (Boolean) -> Unit,
  onSetShowRecents: (Boolean) -> Unit,
  onSetTransition: (PageTransitionStyle) -> Unit,
  onSetHaptics: (Boolean) -> Unit,
  onNavigate: (LauncherDestination) -> Unit,
  onBack: () -> Unit,
  onSetHomeMode: (HomeMode) -> Unit = {},
) {
  BackHandler(onBack = onBack)

  var activeTab by remember { mutableStateOf(CustomizeTab.ICONS) }
  var cityDraft by remember(prefs.weatherCity) { mutableStateOf(prefs.weatherCity) }
  val config = LocalGlassConfig.current

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .widthIn(max = 640.dp)
      .padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    GlassHeaderBar(
      title = stringResource(R.string.customize),
      onBack = onBack,
      trailingContent = {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("customize_apply_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = stringResource(R.string.cd_apply),
            tint = FrostWhite,
            modifier = Modifier.size(26.dp),
          )
        }
      },
    )

    // 4 Clean Pill Tabs
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CustomizeTab.entries.forEach { tab ->
        GlassChip(
          label = tab.label,
          selected = tab == activeTab,
          onClick = { activeTab = tab },
          modifier = Modifier.weight(1f),
          testTag = "customize_tab_${tab.name.lowercase()}",
        )
      }
    }

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      when (activeTab) {
        CustomizeTab.ICONS -> {
          // Bold open 3D liquid-glass shape selector row matching reference!
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconShapeStyle.entries.forEach { shapeStyle ->
                GlossyShapeSample(
                  style = shapeStyle,
                  selected = prefs.iconShape == shapeStyle,
                  onClick = { onSetIconShape(shapeStyle) },
                )
              }
            }
          }

          item {
            Spacer(modifier = Modifier.height(6.dp))
            GlassSliderRow(
              label = stringResource(R.string.icon_size),
              valueText = "${(prefs.iconSizeScale * 100).roundToInt()}%",
              value = prefs.iconSizeScale,
              valueRange = 0.8f..1.3f,
              onValueChange = onSetIconSize,
              testTag = "icon_size_slider",
            )
          }

          item {
            GlassToggleRow(
              title = stringResource(R.string.icon_labels),
              checked = prefs.showIconLabels,
              onCheckedChange = onSetShowLabels,
              testTag = "toggle_icon_labels",
            )
          }
          item {
            GlassToggleRow(
              title = stringResource(R.string.icon_shadows),
              checked = prefs.showIconShadows,
              onCheckedChange = onSetShowShadows,
              testTag = "toggle_icon_shadows",
            )
          }
          item {
            GlassToggleRow(
              title = stringResource(R.string.adaptive_icons),
              checked = prefs.adaptiveIcons,
              onCheckedChange = onSetAdaptiveIcons,
              testTag = "toggle_adaptive_icons",
            )
          }
        }

        CustomizeTab.WIDGETS -> {
          item {
            GlassSurface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .clickable { onNavigate(LauncherDestination.Widgets) },
              cornerRadius = 24.dp,
              strongGlow = true,
              contentPadding = PaddingValues(16.dp),
            ) {
              Column {
                Text("Add widgets", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                Text("Widgets from your apps, Goat widgets and widget style", style = MaterialTheme.typography.bodyMedium, color = FrostSilver)
              }
            }
          }
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(vertical = 8.dp),
            ) {
              Column {
                GlassToggleRow("Clock Widget", prefs.showClockWidget, onSetShowClock)
                GlassToggleRow("24-Hour Clock Format", prefs.use24HourClock, onSetUse24Hour)
                GlassToggleRow("Weather Widget", prefs.showWeatherWidget, onSetShowWeather, subtitle = "Live Open-Meteo data")
                GlassToggleRow("Search Bar", prefs.showSearchBar, onSetShowSearch)
                GlassToggleRow("Bottom Dock", prefs.showDock, onSetShowDock)
              }
            }
          }
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(16.dp),
            ) {
              Column {
                Text("Weather City", style = MaterialTheme.typography.titleSmall, color = FrostWhite)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = cityDraft,
                    onValueChange = { cityDraft = it },
                    singleLine = true,
                    placeholder = { Text("Tunis, Paris, Tokyo...") },
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedTextColor = FrostWhite,
                      unfocusedTextColor = FrostWhite,
                      focusedBorderColor = config.accentSecondary,
                      unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  TextButton(onClick = { onSetWeatherCity(cityDraft) }) {
                    Text("Save", color = Color(0xFF7DD3FC), fontWeight = FontWeight.SemiBold)
                  }
                }
              }
            }
          }
        }

        CustomizeTab.LAYOUT -> {
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(16.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Home Style", style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
                HomeMode.entries.forEach { mode ->
                  GlassChip(
                    label = mode.label,
                    selected = prefs.homeMode == mode,
                    onClick = { onSetHomeMode(mode) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_mode_${mode.name.lowercase()}",
                  )
                }
                Text(
                  text = if (prefs.homeMode == HomeMode.DRAWER) "Swipe up for all your apps."
                  else "Every app sits on the home pages. Type in the search bar to find one.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = FrostSilver,
                )
              }
            }
          }
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(16.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Home Grid Columns", style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  listOf(3, 4, 5).forEach { cols ->
                    GlassChip(
                      label = "$cols Cols",
                      selected = prefs.homeColumns == cols,
                      onClick = { onSetHomeColumns(cols) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Drawer Grid Columns", style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  listOf(4, 5).forEach { cols ->
                    GlassChip(
                      label = "$cols Cols",
                      selected = prefs.drawerColumns == cols,
                      onClick = { onSetDrawerColumns(cols) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          }
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(vertical = 6.dp),
            ) {
              Column {
                GlassToggleRow("A–Z Fast Scroller", prefs.showAZScroller, onSetShowAZ)
                GlassToggleRow("Recently Used Tray", prefs.showRecentlyUsed, onSetShowRecents)
              }
            }
          }
        }

        CustomizeTab.EFFECTS -> {
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(16.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Page Transition", style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  PageTransitionStyle.entries.forEach { style ->
                    GlassChip(
                      label = style.label,
                      selected = prefs.pageTransition == style,
                      onClick = { onSetTransition(style) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          }
          item {
            GlassSurface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
              cornerRadius = 24.dp,
              contentPadding = PaddingValues(vertical = 6.dp),
            ) {
              GlassToggleRow("Haptic Feedback", prefs.hapticsEnabled, onSetHaptics)
            }
          }
          item {
            GlassSurface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .clickable { onNavigate(LauncherDestination.GlassEngine) },
              cornerRadius = 24.dp,
              strongGlow = true,
              contentPadding = PaddingValues(16.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF7DD3FC))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text("Open Glass Engine", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                  Text("Fine-tune blur, transparency & corner radius", style = MaterialTheme.typography.bodyMedium, color = FrostSilver)
                }
              }
            }
          }
        }
      }
    }

    // Bottom Live Floating Glossy Dock Preview
    val previewShape = remember(prefs.iconShape) { iconShapeFor(prefs.iconShape) }
    val previewSize = (48f * prefs.iconSizeScale).coerceIn(40f, 58f).dp
    GlassSurface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      shape = RoundedCornerShape(30.dp),
      strongGlow = true,
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassDockIcon(
          glyph = GoatGlyph.PHONE,
          contentDescription = "Phone preview",
          sizeDp = previewSize,
          shape = previewShape,
          onClick = {},
        )
        GlassDockIcon(
          glyph = GoatGlyph.MESSAGES,
          contentDescription = "Messages preview",
          sizeDp = previewSize,
          shape = previewShape,
          onClick = {},
        )
        GlassDockIcon(
          glyph = GoatGlyph.CAMERA,
          contentDescription = "Camera preview",
          sizeDp = previewSize,
          shape = previewShape,
          onClick = {},
        )
        GlassDockIcon(
          glyph = GoatGlyph.APPS,
          contentDescription = "Drawer preview",
          sizeDp = previewSize,
          shape = previewShape,
          onClick = {},
        )
      }
    }
  }
}

@Composable
private fun GlossyShapeSample(
  style: IconShapeStyle,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val shape = remember(style) { iconShapeFor(style) }
  Box(
    modifier = Modifier
      .size(68.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("icon_shape_${style.name.lowercase()}"),
    contentAlignment = Alignment.Center,
  ) {
    if (style == IconShapeStyle.STAR) {
      Canvas(modifier = Modifier.size(58.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = min(size.width, size.height) * 0.46f
        val inner = outer * 0.48f
        val path = Path()
        for (i in 0 until 10) {
          val r = if (i % 2 == 0) outer else inner
          val a = -PI / 2.0 + (i * PI / 5.0)
          val x = cx + (r * cos(a)).toFloat()
          val y = cy + (r * sin(a)).toFloat()
          if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
          path = path,
          brush = Brush.linearGradient(
            if (selected) listOf(Color(0xFF38BDF8), Color(0xFF6366F1))
            else listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
          ),
        )
        drawPath(
          path = path,
          brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.92f), Color(0xFF7DD3FC).copy(alpha = 0.72f))
          ),
          style = Stroke(width = if (selected) 5f else 3.5f, join = StrokeJoin.Round),
        )
      }
    } else {
      val fillBrush = when {
        selected -> Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFF4F46E5)))
        style == IconShapeStyle.CIRCLE -> Brush.radialGradient(
          colors = listOf(Color(0xFFE879F9), Color(0xFF6D28D9), Color(0xFF1E1B4B)),
          center = Offset(24f, 22f),
          radius = 96f,
        )
        else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.36f), Color(0xFF1E293B).copy(alpha = 0.65f)))
      }
      Box(
        modifier = Modifier
          .size(56.dp)
          .then(
            if (selected) Modifier.shadow(16.dp, shape, ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF2563EB))
            else Modifier.shadow(8.dp, shape)
          )
          .clip(shape)
          .background(fillBrush)
          .border(
            width = if (selected) 2.dp else 1.2.dp,
            brush = Brush.linearGradient(
              if (selected) listOf(Color.White, Color(0xFF7DD3FC))
              else listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.16f))
            ),
            shape = shape,
          )
      )
    }
  }
}

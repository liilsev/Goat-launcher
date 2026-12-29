package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppEntry
import com.example.model.GestureAction
import com.example.model.LauncherDestination
import com.example.model.LauncherPrefs
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassHeaderBar
import com.example.ui.components.GlassSurface
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.SolarGold

private data class SettingsItemModel(
  val icon: ImageVector,
  val title: String,
  val subtitle: String,
  val testTag: String,
  val onClick: () -> Unit,
)

/** Android only shows the "default home app" question to a request made for a result. */
@Composable
private fun rememberDefaultHomeRequest() =
  rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

@Composable
fun LauncherSettingsScreen(
  isDefaultLauncher: Boolean,
  hiddenCount: Int,
  defaultLauncherIntent: () -> Intent,
  onExportBackup: () -> String,
  onImportBackup: (String) -> Unit,
  onNotify: (String) -> Unit,
  onNavigate: (LauncherDestination) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val setDefault = rememberDefaultHomeRequest()

  val context = LocalContext.current
  val config = LocalGlassConfig.current
  var showSearch by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var showBackupDialog by remember { mutableStateOf(false) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      val ok = runCatching {
        // "wt" empties an existing file first, so no old text is left after the new.
        context.contentResolver.openOutputStream(uri, "wt")!!.use { out ->
          out.write(onExportBackup().toByteArray(Charsets.UTF_8))
        }
      }.isSuccess
      onNotify(if (ok) "Backup saved" else "Could not save backup")
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      val json = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
          input.readBytes().toString(Charsets.UTF_8)
        }
      }.getOrNull()
      if (json != null) onImportBackup(json)
      else onNotify("Could not read backup file")
    }
  }

  // Exact 8 stacked glossy capsule rows matching the reference Launcher Settings screen!
  val allItems = listOf(
    SettingsItemModel(
      icon = Icons.Rounded.Home,
      title = "Appearance",
      subtitle = "Theme, colors, effects",
      testTag = "settings_appearance",
      onClick = { onNavigate(LauncherDestination.GlassEngine) },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Palette,
      title = "Theme Manager",
      subtitle = "Manage your themes",
      testTag = "settings_theme_manager",
      onClick = { onNavigate(LauncherDestination.ThemeManager) },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Home,
      title = "Home Screen",
      subtitle = "Grid, widgets, wallpaper",
      testTag = "settings_home_screen",
      onClick = { onNavigate(LauncherDestination.Customize) },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Apps,
      title = "App Drawer",
      subtitle = if (hiddenCount == 0) "Layout, search, categories" else "$hiddenCount hidden apps",
      testTag = "settings_app_drawer",
      onClick = { onNavigate(LauncherDestination.HiddenApps) },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Gesture,
      title = "Gestures",
      subtitle = "Swipe, actions, shortcuts",
      testTag = "settings_gestures",
      onClick = { onNavigate(LauncherDestination.Gestures) },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Widgets,
      title = "Widgets",
      subtitle = "Add and manage widgets",
      testTag = "settings_widgets",
      onClick = { onNavigate(LauncherDestination.Customize) },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Backup,
      title = "Backup & Restore",
      subtitle = "Export and import settings",
      testTag = "settings_backup",
      onClick = { showBackupDialog = true },
    ),
    SettingsItemModel(
      icon = Icons.Rounded.Info,
      title = "About",
      subtitle = stringResource(R.string.about_version),
      testTag = "settings_about",
      onClick = { onNavigate(LauncherDestination.About) },
    ),
  )

  val visibleItems = remember(allItems, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) allItems
    else allItems.filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .widthIn(max = 640.dp)
      .padding(horizontal = 4.dp),
  ) {
    GlassHeaderBar(
      title = stringResource(R.string.launcher_settings),
      onBack = onBack,
      trailingContent = {
        IconButton(
          onClick = {
            showSearch = !showSearch
            if (!showSearch) searchQuery = ""
          },
          modifier = Modifier.testTag("settings_search_toggle"),
        ) {
          Icon(
            imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
            contentDescription = stringResource(R.string.cd_search),
            tint = FrostWhite,
            modifier = Modifier.size(24.dp),
          )
        }
      },
    )

    AnimatedVisibility(visible = showSearch) {
      GlassSurface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp)
          .height(48.dp),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.Search, contentDescription = null, tint = FrostSilver, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(10.dp))
          Box(modifier = Modifier.weight(1f)) {
            if (searchQuery.isEmpty()) {
              Text("Search settings...", style = MaterialTheme.typography.bodyMedium, color = FrostSilver)
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(color = FrostWhite),
              cursorBrush = SolidColor(config.accentSecondary),
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      items(visibleItems, key = { it.title }) { item ->
        SettingsRowCard(
          icon = item.icon,
          title = item.title,
          subtitle = item.subtitle,
          onClick = item.onClick,
          testTag = item.testTag,
        )
      }

      if (!isDefaultLauncher && searchQuery.isEmpty()) {
        item {
          Spacer(modifier = Modifier.height(4.dp))
          GlassSurface(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { runCatching { setDefault.launch(defaultLauncherIntent()) } }
              .testTag("set_default_launcher_card"),
            shape = RoundedCornerShape(50),
            strongGlow = true,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Home, contentDescription = null, tint = SolarGold, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.set_default_launcher),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = FrostWhite,
              )
            }
          }
        }
      }
    }
  }

  if (showBackupDialog) {
    AlertDialog(
      onDismissRequest = { showBackupDialog = false },
      containerColor = Color(0xFF0E1530),
      titleContentColor = FrostWhite,
      title = { Text("Backup & Restore", style = MaterialTheme.typography.titleLarge) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Save or restore your themes, glass engine settings, icon layout, and hidden apps as a local JSON file.",
            style = MaterialTheme.typography.bodyMedium,
            color = FrostSilver,
          )
          OutlinedButton(
            onClick = {
              showBackupDialog = false
              exportLauncher.launch("goat_launcher_backup.json")
            },
            modifier = Modifier.fillMaxWidth().testTag("export_backup_button"),
          ) {
            Icon(Icons.Rounded.Backup, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export Backup JSON", color = FrostWhite)
          }
          OutlinedButton(
            onClick = {
              showBackupDialog = false
              importLauncher.launch(arrayOf("application/json", "text/*"))
            },
            modifier = Modifier.fillMaxWidth().testTag("import_backup_button"),
          ) {
            Icon(Icons.Rounded.Restore, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restore from JSON", color = FrostWhite)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showBackupDialog = false }) { Text("Close", color = FrostWhite) }
      },
    )
  }
}

@Composable
private fun SettingsRowCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  GlassSurface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(testTag),
    shape = RoundedCornerShape(22.dp),
    alphaMultiplier = 0.88f,
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.16f))
          .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = FrostWhite,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = FrostWhite,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = FrostSilver.copy(alpha = 0.86f),
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = FrostWhite.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
fun GesturesScreen(
  prefs: LauncherPrefs,
  onSetSwipeDown: (GestureAction) -> Unit,
  onSetDoubleTap: (GestureAction) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .widthIn(max = 640.dp)
      .padding(horizontal = 4.dp),
  ) {
    GlassHeaderBar(title = "Gestures", onBack = onBack)

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 22.dp,
          contentPadding = PaddingValues(16.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Swipe Down on Home", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
            GestureAction.entries.forEach { action ->
              GlassChip(
                label = action.label,
                selected = prefs.swipeDownAction == action,
                onClick = { onSetSwipeDown(action) },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
      item {
        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 22.dp,
          contentPadding = PaddingValues(16.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Double Tap Empty Space", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
            GestureAction.entries.forEach { action ->
              GlassChip(
                label = action.label,
                selected = prefs.doubleTapAction == action,
                onClick = { onSetDoubleTap(action) },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun HiddenAppsScreen(
  apps: List<AppEntry>,
  hiddenPackages: Set<String>,
  onUnhide: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val hiddenApps = apps.filter { it.packageName in hiddenPackages }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .widthIn(max = 640.dp)
      .padding(horizontal = 4.dp),
  ) {
    GlassHeaderBar(title = "Hidden Apps", onBack = onBack)

    if (hiddenApps.isEmpty()) {
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(Icons.Rounded.Visibility, contentDescription = null, tint = FrostSilver, modifier = Modifier.size(44.dp))
          Spacer(modifier = Modifier.height(10.dp))
          Text("No hidden apps", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
          Spacer(modifier = Modifier.height(4.dp))
          Text("Long-press any app to hide it from the drawer.", style = MaterialTheme.typography.bodyMedium, color = FrostSilver)
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(hiddenApps, key = { it.key }) { app ->
          GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.GridView, contentDescription = null, tint = FrostSilver, modifier = Modifier.size(22.dp))
              Spacer(modifier = Modifier.width(12.dp))
              Text(app.label, style = MaterialTheme.typography.bodyLarge, color = FrostWhite, modifier = Modifier.weight(1f))
              Button(onClick = { onUnhide(app.packageName) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Unhide")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AboutScreen(
  isDefaultLauncher: Boolean,
  defaultLauncherIntent: () -> Intent,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val setDefault = rememberDefaultHomeRequest()

  val context = LocalContext.current
  val config = LocalGlassConfig.current
  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.app_icon_goat_fg)
  } else null

  val features = listOf(
    "Liquid Glass Design",
    "Ultra Smooth Performance",
    "Powerful Theme Manager",
    "Deep Customization",
    "Privacy Focused",
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .widthIn(max = 640.dp)
      .padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    GlassHeaderBar(title = "About", onBack = onBack)

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        AsyncImage(
          model = R.drawable.app_icon_goat_fg,
          contentDescription = stringResource(R.string.app_name),
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(120.dp)
            .clip(CircleShape)
            .border(2.dp, Color(0xFF7DD3FC).copy(alpha = 0.85f), CircleShape),
        )
      }
      item {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold),
            color = FrostWhite,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.labelLarge,
            color = FrostSilver,
          )
        }
      }
      item {
        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 24.dp,
          contentPadding = PaddingValues(20.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            features.forEach { feature ->
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(feature, style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
              }
            }
          }
        }
      }
      item {
        GlassSurface(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 26.dp,
          strongGlow = true,
          contentPadding = PaddingValues(18.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "Your Phone. Your Style.",
              style = MaterialTheme.typography.titleMedium,
              color = SolarGold,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = { runCatching { setDefault.launch(defaultLauncherIntent()) } },
              colors = ButtonDefaults.buttonColors(containerColor = config.accentPrimary),
            ) {
              Text(
                text = if (isDefaultLauncher) "Default Home Active" else stringResource(R.string.set_default_launcher),
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

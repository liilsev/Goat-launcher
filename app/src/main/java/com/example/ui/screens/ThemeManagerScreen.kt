package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.IconPackInfo
import com.example.data.LauncherThemes
import com.example.model.IconSource
import com.example.model.LauncherPrefs
import com.example.model.LauncherTheme
import com.example.model.ThemeCategory
import com.example.ui.components.GoatCrown
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassHeaderBar
import com.example.ui.components.GlassSurface
import com.example.ui.components.ProceduralThemeWallpaper
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.SolarGold

@Composable
fun ThemeManagerScreen(
  prefs: LauncherPrefs,
  onApplyTheme: (String) -> Unit,
  onCreateCustomTheme: (
    name: String,
    accentPrimary: Long,
    accentSecondary: Long,
    bgStart: Long,
    bgMid: Long,
    bgEnd: Long,
    wallpaperUri: String?,
  ) -> Unit,
  onDeleteCustomTheme: (String) -> Unit,
  onPickStandaloneWallpaper: (Uri?) -> Unit,
  onBack: () -> Unit,
  iconPacks: List<IconPackInfo> = emptyList(),
  onSelectIcons: (String) -> Unit = {},
  onImportMod: (Uri) -> Unit = {},
  startOnIcons: Boolean = false,
  onExportTheme: (Uri) -> Unit = {},
) {
  BackHandler(onBack = onBack)

  var selectedTab by remember { mutableStateOf(ThemeCategory.FEATURED) }
  var iconsTab by remember { mutableStateOf(startOnIcons) }
  val themeSaver = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    onResult = { uri -> if (uri != null) onExportTheme(uri) },
  )
  val modPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri -> if (uri != null) onImportMod(uri) },
  )
  var showCreateDialog by remember { mutableStateOf(false) }

  val standaloneWallpaperPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) onPickStandaloneWallpaper(uri) },
  )

  val themesToShow = remember(selectedTab, prefs.customThemes) {
    when (selectedTab) {
      // Show ALL 6 grid cards beneath the Aurora Dream hero card matching the exact reference 2x3 grid!
      ThemeCategory.FEATURED -> LauncherThemes.builtIn.filter { !it.isFeaturedHero }
      ThemeCategory.CLASSIC -> LauncherThemes.builtIn.filter { it.category == ThemeCategory.CLASSIC }
      ThemeCategory.CUSTOM -> prefs.customThemes
    }
  }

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
      title = stringResource(R.string.theme_manager),
      onBack = onBack,
      trailingContent = {
        IconButton(
          onClick = {
            standaloneWallpaperPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier.testTag("pick_wallpaper_button"),
        ) {
          Icon(
            imageVector = GoatCrown,
            contentDescription = "Pick custom wallpaper",
            tint = SolarGold,
            modifier = Modifier.size(26.dp),
          )
        }
      },
    )

    // Filter Tabs Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      ThemeCategory.entries.forEach { category ->
        GlassChip(
          label = category.label,
          selected = !iconsTab && selectedTab == category,
          onClick = {
            selectedTab = category
            iconsTab = false
          },
          modifier = Modifier.weight(1f),
          testTag = "theme_tab_${category.name.lowercase()}",
        )
      }
      GlassChip(
        label = "Icons",
        selected = iconsTab,
        onClick = { iconsTab = true },
        modifier = Modifier.weight(1f),
        testTag = "theme_tab_icons",
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (iconsTab) {
        val current = when {
          prefs.iconSource.isNotEmpty() -> prefs.iconSource
          prefs.adaptiveIcons -> "glass"
          else -> "original"
        }
        val choices = buildList {
          add(Triple("glass", "Goat Glass", "Goat's own icons in glass tiles"))
          add(Triple("original", "Original", "Every app's icon as it comes"))
          add(Triple(IconSource.MONO, "Mono", "Black and white icons"))
          add(Triple(IconSource.TINT, "Theme Tint", "Icons in your theme's colour"))
          prefs.customThemes.firstOrNull { IconSource.MOD + it.id == current }?.let {
            add(Triple(current, "${it.name} icons", "From your theme mod"))
          }
          iconPacks.forEach {
            add(Triple(IconSource.PACK + it.packageName, it.label, "Installed icon pack"))
          }
        }
        items(choices.size) { index ->
          val (id, title, subtitle) = choices[index]
          IconChoiceRow(title, subtitle, selected = current == id, onClick = { onSelectIcons(id) })
        }
        if (iconPacks.isEmpty()) {
          item {
            Text(
              text = "Icon packs you install from your app store show up here.",
              style = MaterialTheme.typography.bodyMedium,
              color = FrostSilver,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (!iconsTab && selectedTab == ThemeCategory.FEATURED) {
        item {
          FeaturedThemeHeroCard(
            theme = LauncherThemes.auroraDream,
            isActive = prefs.activeThemeId == LauncherThemes.auroraDream.id && prefs.customWallpaperUri == null,
            onApply = { onApplyTheme(LauncherThemes.auroraDream.id) },
          )
        }
      }

      if (!iconsTab && selectedTab == ThemeCategory.CUSTOM) {
        item {
          IconChoiceRow(
            title = "Save my look",
            subtitle = "Wallpaper, colours and style as a .goat file",
            selected = false,
            onClick = {
              val name = LauncherThemes.findById(prefs.activeThemeId, prefs.customThemes).name
              themeSaver.launch("$name.goat")
            },
          )
        }
      }

      if (iconsTab) {
        // Already listed above.
      } else if (themesToShow.isEmpty() && selectedTab == ThemeCategory.CUSTOM) {
        item {
          GlassSurface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 24.dp),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(28.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = FrostSilver,
                modifier = Modifier.size(40.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = stringResource(R.string.no_custom_themes),
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.no_custom_themes_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = FrostSilver,
              )
            }
          }
        }
      } else {
        val pairs = themesToShow.chunked(2)
        items(pairs.size) { rowIdx ->
          val pair = pairs[rowIdx]
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            pair.forEach { theme ->
              ThemeGridCard(
                theme = theme,
                isActive = prefs.activeThemeId == theme.id && prefs.customWallpaperUri == null,
                onApply = { onApplyTheme(theme.id) },
                onDelete = if (!theme.isBuiltIn) {
                  { onDeleteCustomTheme(theme.id) }
                } else null,
                modifier = Modifier.weight(1f),
              )
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(4.dp)) }
    }

    // Bottom Glowing Pills
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      ActionPill(
        label = stringResource(R.string.create_theme),
        icon = Icons.Rounded.Palette,
        onClick = { showCreateDialog = true },
        modifier = Modifier.weight(1f).testTag("create_theme_button"),
      )
      ActionPill(
        label = "Open .goat",
        icon = Icons.Rounded.Extension,
        onClick = {
          // Phones don't know the .goat type, so every file is offered and checked on open.
          modPicker.launch(arrayOf("*/*"))
        },
        modifier = Modifier.weight(1f).testTag("import_mod_button"),
      )
    }
  }

  if (showCreateDialog) {
    CreateThemeDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name, primary, secondary, bgStart, bgMid, bgEnd, uri ->
        onCreateCustomTheme(name, primary, secondary, bgStart, bgMid, bgEnd, uri)
        selectedTab = ThemeCategory.CUSTOM
        showCreateDialog = false
      },
    )
  }
}

@Composable
private fun ActionPill(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
  GlassSurface(
    modifier = modifier
      .height(54.dp)
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    strongGlow = true,
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = FrostWhite,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun IconChoiceRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
  GlassSurface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    cornerRadius = 22.dp,
    strongGlow = selected,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = FrostWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FrostSilver)
      }
      if (selected) {
        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = SolarGold, modifier = Modifier.size(24.dp))
      }
    }
  }
}

@Composable
private fun FeaturedThemeHeroCard(
  theme: LauncherTheme,
  isActive: Boolean,
  onApply: () -> Unit,
) {
  val previewPainter = if (LocalInspectionMode.current && theme.wallpaperRes != null) {
    painterResource(theme.wallpaperRes)
  } else null

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(172.dp)
      .shadow(
        elevation = 16.dp,
        shape = RoundedCornerShape(24.dp),
        ambientColor = Color(theme.accentPrimaryArgb).copy(alpha = 0.6f),
      )
      .clip(RoundedCornerShape(24.dp))
      .border(
        width = if (isActive) 2.dp else 1.2.dp,
        brush = Brush.linearGradient(
          if (isActive) listOf(Color.White, Color(theme.accentSecondaryArgb), Color(theme.accentPrimaryArgb))
          else listOf(Color.White.copy(alpha = 0.72f), Color(theme.accentPrimaryArgb).copy(alpha = 0.55f))
        ),
        shape = RoundedCornerShape(24.dp),
      )
      .clickable(onClick = onApply)
      .testTag("theme_card_${theme.id}"),
  ) {
    if (theme.wallpaperRes != null) {
      AsyncImage(
        model = theme.wallpaperRes,
        contentDescription = theme.name,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      ProceduralThemeWallpaper(theme = theme)
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
          )
        )
    )

    Icon(
      imageVector = GoatCrown,
      contentDescription = stringResource(R.string.cd_theme_badge),
      tint = SolarGold,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(12.dp)
        .size(26.dp),
    )

    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = theme.name,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
          color = FrostWhite,
        )
        Text(
          text = theme.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = FrostWhite.copy(alpha = 0.88f),
        )
      }
      Box(
        modifier = Modifier
          .shadow(10.dp, RoundedCornerShape(50), ambientColor = Color(theme.accentPrimaryArgb))
          .clip(RoundedCornerShape(50))
          .background(
            Brush.horizontalGradient(
              listOf(Color(0xFF6D28D9), Color(0xFF7C3AED), Color(0xFF4F46E5))
            )
          )
          .border(1.2.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(50))
          .padding(horizontal = 22.dp, vertical = 9.dp),
      ) {
        Text(
          text = if (isActive) stringResource(R.string.applied) else stringResource(R.string.apply),
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
        )
      }
    }
  }
}

@Composable
private fun ThemeGridCard(
  theme: LauncherTheme,
  isActive: Boolean,
  onApply: () -> Unit,
  onDelete: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val previewPainter = if (LocalInspectionMode.current && theme.wallpaperRes != null) {
    painterResource(theme.wallpaperRes)
  } else null

  Box(
    modifier = modifier
      .aspectRatio(1.36f)
      .clip(RoundedCornerShape(20.dp))
      .border(
        width = if (isActive) 2.dp else 1.1.dp,
        brush = Brush.linearGradient(
          if (isActive) listOf(Color.White, Color(theme.accentSecondaryArgb))
          else listOf(Color.White.copy(alpha = 0.58f), Color(theme.accentSecondaryArgb).copy(alpha = 0.25f))
        ),
        shape = RoundedCornerShape(20.dp),
      )
      .clickable(onClick = onApply)
      .testTag("theme_card_${theme.id}"),
  ) {
    when {
      theme.customWallpaperUri != null -> {
        AsyncImage(
          model = Uri.parse(theme.customWallpaperUri),
          contentDescription = theme.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      theme.wallpaperRes != null -> {
        AsyncImage(
          model = theme.wallpaperRes,
          contentDescription = theme.name,
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          // The wallpapers keep their light in the lower half.
          alignment = BiasAlignment(0f, 0.3f),
          modifier = Modifier.fillMaxSize(),
        )
      }
      else -> ProceduralThemeWallpaper(theme = theme)
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.60f))
          )
        )
    )

    if (isActive) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(8.dp)
          .size(24.dp)
          .clip(CircleShape)
          .background(Color(theme.accentPrimaryArgb))
          .border(1.2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = stringResource(R.string.applied),
          tint = Color.White,
          modifier = Modifier.size(14.dp),
        )
      }
    } else if (onDelete != null) {
      IconButton(
        onClick = onDelete,
        modifier = Modifier.align(Alignment.TopEnd),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Delete custom theme",
          tint = Color.White.copy(alpha = 0.85f),
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Text(
      text = theme.name,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
      color = FrostWhite,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    )
  }
}

private data class AccentPaletteOption(
  val name: String,
  val primary: Long,
  val secondary: Long,
  val bgStart: Long,
  val bgMid: Long,
  val bgEnd: Long,
)

private val customPalettes = listOf(
  AccentPaletteOption("Violet", 0xFF7B61FF, 0xFF3BD6FF, 0xFF070B1E, 0xFF1F1147, 0xFF091A2E),
  AccentPaletteOption("Cobalt", 0xFF3B82F6, 0xFF67E8F9, 0xFF040A1C, 0xFF0F2958, 0xFF06162B),
  AccentPaletteOption("Orchid", 0xFFEC4899, 0xFFA855F7, 0xFF0D0417, 0xFF3B0E49, 0xFF0B0B1E),
  AccentPaletteOption("Emerald", 0xFF10B981, 0xFF38BDF8, 0xFF041414, 0xFF0A3234, 0xFF061224),
  AccentPaletteOption("Amber", 0xFFF59E0B, 0xFFFB7185, 0xFF140908, 0xFF381A20, 0xFF0E0B1A),
)

@Composable
private fun CreateThemeDialog(
  onDismiss: () -> Unit,
  onCreate: (String, Long, Long, Long, Long, Long, String?) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var selectedPaletteIdx by remember { mutableIntStateOf(0) }
  var pickedUri by remember { mutableStateOf<String?>(null) }
  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) pickedUri = uri.toString() },
  )
  val palette = customPalettes[selectedPaletteIdx]

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color(0xFF0E1530),
    titleContentColor = FrostWhite,
    title = { Text("Create Custom Theme", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          singleLine = true,
          label = { Text("Theme name") },
          placeholder = { Text("e.g. Midnight Glass") },
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = FrostWhite,
            unfocusedTextColor = FrostWhite,
            focusedBorderColor = Color(palette.secondary),
            unfocusedBorderColor = FrostSilver.copy(alpha = 0.4f),
            focusedLabelColor = Color(palette.secondary),
            unfocusedLabelColor = FrostSilver,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Accent Palette", style = MaterialTheme.typography.labelLarge, color = FrostSilver)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          customPalettes.forEachIndexed { idx, opt ->
            val selected = idx == selectedPaletteIdx
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(opt.primary), Color(opt.secondary))))
                .border(
                  border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                  ),
                  shape = CircleShape,
                )
                .clickable { selectedPaletteIdx = idx },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = opt.name, tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
        OutlinedButton(
          onClick = {
            photoPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier.fillMaxWidth(),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
        ) {
          Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(palette.secondary))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (pickedUri != null) "Wallpaper Selected" else "Choose Wallpaper Photo",
            color = FrostWhite,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreate(
            name.ifBlank { "${palette.name} Glass" },
            palette.primary,
            palette.secondary,
            palette.bgStart,
            palette.bgMid,
            palette.bgEnd,
            pickedUri,
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = Color(palette.primary)),
      ) { Text("Create & Apply", color = Color.White) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = FrostSilver) }
    },
  )
}

package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LauncherThemes
import com.example.model.GlassStylePreset
import com.example.model.LauncherPrefs
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassHeaderBar
import com.example.ui.components.GlassSliderRow
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.ProceduralThemeWallpaper
import com.example.ui.theme.FrostWhite
import kotlin.math.roundToInt

@Composable
fun GlassEngineScreen(
  prefs: LauncherPrefs,
  onSelectPreset: (GlassStylePreset) -> Unit,
  onSetBlur: (Float) -> Unit,
  onSetTransparency: (Float) -> Unit,
  onSetCornerRadius: (Float) -> Unit,
  onSetDynamicGlass: (Boolean) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val theme = LauncherThemes.findById(prefs.activeThemeId, prefs.customThemes)
  val previewPainter = if (LocalInspectionMode.current && theme.wallpaperRes != null) {
    painterResource(theme.wallpaperRes)
  } else null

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
      title = stringResource(R.string.glass_engine),
      onBack = onBack,
    )

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Hero Glass Preview Artwork Banner
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = Color(theme.accentSecondaryArgb).copy(alpha = 0.45f))
            .clip(RoundedCornerShape(26.dp))
            .border(
              width = 1.4.dp,
              brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.85f), Color(theme.accentSecondaryArgb).copy(alpha = 0.5f))
              ),
              shape = RoundedCornerShape(26.dp),
            ),
        ) {
          val bgBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (prefs.blurIntensity * 14f).dp
          } else 0.dp
          val uriString = prefs.customWallpaperUri ?: theme.customWallpaperUri
          val mediaMod = Modifier
            .fillMaxSize()
            .then(if (bgBlur > 0.dp) Modifier.blur(bgBlur) else Modifier)

          when {
            uriString != null -> AsyncImage(
              model = Uri.parse(uriString),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = mediaMod,
            )
            theme.wallpaperRes != null -> AsyncImage(
              model = theme.wallpaperRes,
              contentDescription = null,
              placeholder = previewPainter,
              error = previewPainter,
              contentScale = ContentScale.Crop,
              modifier = mediaMod,
            )
            else -> ProceduralThemeWallpaper(theme = theme, modifier = mediaMod)
          }

          // Floating rounded glass sample overlay reflecting cornerRadius & transparency live!
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 14.dp)
              .fillMaxWidth(0.86f)
              .height(48.dp)
              .clip(RoundedCornerShape(prefs.cornerRadiusDp.dp))
              .border(
                1.dp,
                Color.White.copy(alpha = (0.35f + prefs.transparency * 0.45f).coerceAtMost(0.9f)),
                RoundedCornerShape(prefs.cornerRadiusDp.dp),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${prefs.glassStyle.label}  ·  Blur ${(prefs.blurIntensity * 100).roundToInt()}%  ·  ${prefs.cornerRadiusDp.roundToInt()}px",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              color = Color.White,
            )
          }
        }
      }

      // Glass Style Pills
      item {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.glass_style),
          style = MaterialTheme.typography.titleMedium,
          color = FrostWhite,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GlassStylePreset.entries.forEach { preset ->
            GlassChip(
              label = preset.label,
              selected = prefs.glassStyle == preset,
              onClick = { onSelectPreset(preset) },
              modifier = Modifier.weight(1f),
              testTag = "glass_preset_${preset.name.lowercase()}",
            )
          }
        }
      }

      // Clean Open Luminous Sliders matching reference
      item {
        Spacer(modifier = Modifier.height(4.dp))
        GlassSliderRow(
          label = stringResource(R.string.blur_intensity),
          valueText = "${(prefs.blurIntensity * 100).roundToInt()}%",
          value = prefs.blurIntensity,
          valueRange = 0f..1f,
          onValueChange = onSetBlur,
          testTag = "glass_blur_slider",
        )
      }
      item {
        GlassSliderRow(
          label = stringResource(R.string.transparency),
          valueText = "${(prefs.transparency * 100).roundToInt()}%",
          value = prefs.transparency,
          valueRange = 0.2f..0.96f,
          onValueChange = onSetTransparency,
          testTag = "glass_transparency_slider",
        )
      }
      item {
        GlassSliderRow(
          label = stringResource(R.string.corner_radius),
          valueText = "${prefs.cornerRadiusDp.roundToInt()}px",
          value = prefs.cornerRadiusDp,
          valueRange = 4f..32f,
          onValueChange = onSetCornerRadius,
          testTag = "glass_corner_slider",
        )
      }

      // Bottom Dynamic Glass Toggle Row
      item {
        Spacer(modifier = Modifier.height(4.dp))
        GlassToggleRow(
          title = stringResource(R.string.dynamic_glass),
          leadingIcon = Icons.Rounded.AutoAwesome,
          leadingTint = Color(0xFF7DD3FC),
          checked = prefs.dynamicGlass,
          onCheckedChange = onSetDynamicGlass,
          testTag = "toggle_dynamic_glass",
        )
      }
    }
  }
}

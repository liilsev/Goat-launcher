package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.WidgetStyle
import com.example.ui.theme.LocalGlassConfig

/** The background every home widget sits on; the theme picks which one. */
@Composable
fun WidgetCard(
  style: WidgetStyle,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(12.dp),
  content: @Composable () -> Unit,
) {
  val config = LocalGlassConfig.current
  val shape = RoundedCornerShape(28.dp)
  when (style) {
    WidgetStyle.GLASS -> GlassSurface(
      modifier = modifier,
      cornerRadius = 28.dp,
      highlightAccent = true,
      alphaMultiplier = 0.78f,
      contentPadding = contentPadding,
    ) { content() }

    WidgetStyle.SOLID -> Box(
      modifier
        .clip(shape)
        .background(
          Brush.linearGradient(
            listOf(Color(config.theme.bgMidArgb), Color(config.theme.bgStartArgb))
          )
        )
        .padding(contentPadding),
    ) { content() }

    WidgetStyle.OUTLINE -> Box(
      modifier
        .clip(shape)
        .background(Color.Black.copy(alpha = 0.18f))
        .border(BorderStroke(1.8.dp, Brush.linearGradient(listOf(config.accentPrimary, config.accentSecondary))), shape)
        .padding(contentPadding),
    ) { content() }

    WidgetStyle.MINIMAL -> Box(modifier.padding(contentPadding)) { content() }
  }
}

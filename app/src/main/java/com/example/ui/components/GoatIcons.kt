package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.GoatGlyph

/**
 * The glass block every icon sits in: a deep blue plate, the artwork set a little
 * inside it, then a gloss over the top half and a bright rim.
 */
@Composable
fun GlassIconTile(
  shape: Shape,
  size: Dp,
  shadow: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .size(size)
      .then(
        if (shadow) {
          Modifier.shadow(14.dp, shape, ambientColor = Color(0xFF3B5BFF), spotColor = Color(0xFF120A52))
        } else {
          Modifier
        },
      )
      .clip(shape)
      .background(
        Brush.linearGradient(listOf(Color(0xCC5B7CFF), Color(0xE60E1B52), Color(0xE61A1260), Color(0xCC7C4DFF))),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(size * 0.07f)
        .clip(shape),
      contentAlignment = Alignment.Center,
      content = content,
    )
    // Light catching the top of the glass.
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .fillMaxHeight(0.46f)
        .padding(horizontal = size * 0.05f, vertical = size * 0.035f)
        .clip(RoundedCornerShape(topStartPercent = 45, topEndPercent = 45, bottomStartPercent = 100, bottomEndPercent = 100))
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.04f)))),
    )
    // And the glow that pools along its bottom edge.
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .fillMaxHeight(0.22f)
        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x559FC2FF)))),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .border(
          width = 1.4.dp,
          brush = Brush.linearGradient(
            listOf(Color(0xF2FFFFFF), Color(0x556FA8FF), Color(0x44B794FF), Color(0xD9CFE0FF)),
          ),
          shape = shape,
        ),
    )
  }
}

/** Goat's own artwork for the everyday system apps. */
@Composable
fun BoxScope.GoatGlyphArt(glyph: GoatGlyph, size: Dp) {
  when (glyph) {
    GoatGlyph.PHONE -> Plate(size, Icons.Rounded.Call, Color(0xFF6BF28E), Color(0xFF0E9F45))
    GoatGlyph.MESSAGES -> Plate(size, Icons.Rounded.ChatBubble, Color(0xFF6FD6FF), Color(0xFF1F5BEA))
    GoatGlyph.CONTACTS -> Plate(size, Icons.Rounded.Person, Color(0xFF58B8FF), Color(0xFF153E9E))
    GoatGlyph.APPS -> Plate(size, Icons.Rounded.Apps, Color(0xFF4A63D8), Color(0xFF141D63), glyphScale = 0.62f)
    GoatGlyph.SETTINGS -> Icon(
      imageVector = Icons.Rounded.Settings,
      contentDescription = null,
      tint = Color(0xFFE3EAF8),
      modifier = Modifier.size(size * 0.66f),
    )
    GoatGlyph.CAMERA -> Canvas(Modifier.fillMaxSize()) { lens() }
    GoatGlyph.FILES -> Canvas(Modifier.fillMaxSize()) { folder() }
    GoatGlyph.GALLERY -> Canvas(Modifier.fillMaxSize()) { landscape() }
  }
}

@Composable
private fun BoxScope.Plate(size: Dp, icon: ImageVector, top: Color, bottom: Color, glyphScale: Float = 0.54f) {
  Box(
    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(top, bottom))),
    contentAlignment = Alignment.Center,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * glyphScale))
  }
}

private fun DrawScope.lens() {
  val s = size.minDimension
  drawRect(Brush.verticalGradient(listOf(Color(0xFFD9E1F2), Color(0xFF7D88A8))))
  drawCircle(Color(0xFF10162B), s * 0.36f)
  drawCircle(Color(0xFF8B96B8), s * 0.36f, style = Stroke(s * 0.035f))
  drawCircle(Brush.radialGradient(listOf(Color(0xFF3E6BD6), Color(0xFF0A1238)), center, s * 0.22f), s * 0.22f)
  drawCircle(Color(0xFF05081A), s * 0.09f)
  drawCircle(Color.White.copy(alpha = 0.85f), s * 0.035f, Offset(center.x - s * 0.08f, center.y - s * 0.09f))
  drawCircle(Color(0xFF232B4A), s * 0.045f, Offset(size.width * 0.82f, size.height * 0.18f))
}

private fun DrawScope.folder() {
  val w = size.width
  val h = size.height
  val tab = Path().apply {
    moveTo(w * 0.14f, h * 0.40f)
    lineTo(w * 0.14f, h * 0.24f)
    quadraticTo(w * 0.14f, h * 0.18f, w * 0.21f, h * 0.18f)
    lineTo(w * 0.40f, h * 0.18f)
    lineTo(w * 0.50f, h * 0.28f)
    lineTo(w * 0.79f, h * 0.28f)
    quadraticTo(w * 0.86f, h * 0.28f, w * 0.86f, h * 0.35f)
    lineTo(w * 0.86f, h * 0.40f)
    close()
  }
  drawPath(tab, Color(0xFF2F63D9))
  drawRoundRect(
    Brush.verticalGradient(listOf(Color(0xFF7FC4FF), Color(0xFF2F6BF0)), h * 0.34f, h * 0.82f),
    Offset(w * 0.12f, h * 0.34f),
    Size(w * 0.76f, h * 0.48f),
    CornerRadius(w * 0.09f),
  )
}

private fun DrawScope.landscape() {
  val w = size.width
  val h = size.height
  drawRect(Brush.verticalGradient(listOf(Color(0xFF9D7BFF), Color(0xFF3457E8))))
  drawCircle(Color(0xFFFFE3F4), w * 0.10f, Offset(w * 0.70f, h * 0.28f))
  val far = Path().apply {
    moveTo(0f, h * 0.78f)
    lineTo(w * 0.36f, h * 0.38f)
    lineTo(w * 0.74f, h * 0.78f)
    close()
  }
  val near = Path().apply {
    moveTo(w * 0.22f, h * 0.80f)
    lineTo(w * 0.66f, h * 0.50f)
    lineTo(w, h * 0.78f)
    lineTo(w, h * 0.80f)
    close()
  }
  drawPath(far, Color(0xFFF4EEFF))
  drawPath(near, Color(0xFFFF8FCB))
  drawRect(Color(0xFF2438A8), Offset(0f, h * 0.77f), Size(w, h * 0.23f))
}

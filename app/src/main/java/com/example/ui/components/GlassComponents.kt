package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppEntry
import com.example.model.GlassStylePreset
import com.example.model.IconShapeStyle
import com.example.model.LauncherTheme
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalGlassConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class StarBadgeShape : Shape {
  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
  ): Outline {
    val path = Path()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outer = min(size.width, size.height) * 0.49f
    val inner = outer * 0.54f
    val points = 5
    for (i in 0 until points * 2) {
      val radius = if (i % 2 == 0) outer else inner
      val angle = -PI / 2.0 + (i * PI / points)
      val x = cx + (radius * cos(angle)).toFloat()
      val y = cy + (radius * sin(angle)).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return Outline.Generic(path)
  }
}

fun iconShapeFor(style: IconShapeStyle): Shape = when (style) {
  IconShapeStyle.SQUIRCLE -> RoundedCornerShape(26)
  IconShapeStyle.CIRCLE -> CircleShape
  IconShapeStyle.SOFT_SQUARE -> RoundedCornerShape(18)
  IconShapeStyle.STAR -> StarBadgeShape()
}

@Composable
fun WallpaperBackdrop(
  theme: LauncherTheme,
  customWallpaperUri: String?,
  blurFraction: Float,
  dimFraction: Float = 0.08f,
  modifier: Modifier = Modifier,
) {
  val blurDp: Dp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    (blurFraction * 24f).dp
  } else {
    0.dp
  }
  val uriString = customWallpaperUri ?: theme.customWallpaperUri
  val previewPainter = if (LocalInspectionMode.current && theme.wallpaperRes != null) {
    painterResource(theme.wallpaperRes)
  } else {
    null
  }

  Box(modifier = modifier.fillMaxSize()) {
    val mediaModifier = Modifier
      .fillMaxSize()
      .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)

    when {
      uriString != null -> {
        AsyncImage(
          model = Uri.parse(uriString),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = mediaModifier,
        )
      }
      theme.wallpaperRes != null -> {
        AsyncImage(
          model = theme.wallpaperRes,
          contentDescription = null,
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          modifier = mediaModifier,
        )
      }
      else -> {
        ProceduralThemeWallpaper(
          theme = theme,
          modifier = mediaModifier,
        )
      }
    }

    val effectiveDim = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      (dimFraction + blurFraction * 0.44f).coerceIn(0f, 0.72f)
    } else {
      dimFraction.coerceIn(0f, 0.52f)
    }
    if (effectiveDim > 0.01f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(theme.bgStartArgb).copy(alpha = (effectiveDim * 0.78f).coerceIn(0f, 0.72f)),
                Color(theme.bgMidArgb).copy(alpha = (effectiveDim * 0.55f).coerceIn(0f, 0.65f)),
                Color.Black.copy(alpha = (effectiveDim * 0.92f).coerceIn(0f, 0.78f)),
              )
            )
          )
      )
    }
  }
}

@Composable
fun ProceduralThemeWallpaper(
  theme: LauncherTheme,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val primary = Color(theme.accentPrimaryArgb)
    val secondary = Color(theme.accentSecondaryArgb)
    val start = Color(theme.bgStartArgb)
    val mid = Color(theme.bgMidArgb)
    val end = Color(theme.bgEndArgb)

    // Deep atmospheric twilight sky
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(start, mid, end)
      )
    )

    // Upper luminous aurora bloom
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          primary.copy(alpha = 0.55f),
          secondary.copy(alpha = 0.22f),
          Color.Transparent,
        ),
        center = Offset(w * 0.68f, h * 0.24f),
        radius = w * 0.85f,
      ),
      radius = w * 0.85f,
      center = Offset(w * 0.68f, h * 0.24f),
    )

    // Sweeping liquid light ribbon across mid-frame
    val ribbon = Path().apply {
      moveTo(-w * 0.1f, h * 0.58f)
      cubicTo(w * 0.22f, h * 0.36f, w * 0.58f, h * 0.72f, w * 1.1f, h * 0.44f)
      lineTo(w * 1.1f, h * 0.62f)
      cubicTo(w * 0.62f, h * 0.86f, w * 0.24f, h * 0.50f, -w * 0.1f, h * 0.72f)
      close()
    }
    drawPath(
      path = ribbon,
      brush = Brush.horizontalGradient(
        colors = listOf(
          primary.copy(alpha = 0.45f),
          Color.White.copy(alpha = 0.22f),
          secondary.copy(alpha = 0.48f),
        )
      ),
    )
    drawPath(
      path = ribbon,
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.48f),
          secondary.copy(alpha = 0.55f),
          primary.copy(alpha = 0.35f),
        )
      ),
      style = Stroke(width = 2.5f),
    )

    // Layered alpine mountain silhouette
    val farMountain = Path().apply {
      moveTo(0f, h)
      lineTo(0f, h * 0.72f)
      lineTo(w * 0.22f, h * 0.58f)
      lineTo(w * 0.46f, h * 0.67f)
      lineTo(w * 0.72f, h * 0.52f)
      lineTo(w, h * 0.66f)
      lineTo(w, h)
      close()
    }
    drawPath(
      path = farMountain,
      brush = Brush.verticalGradient(
        colors = listOf(
          primary.copy(alpha = 0.38f),
          start.copy(alpha = 0.92f),
        ),
        startY = h * 0.52f,
        endY = h,
      ),
    )

    val nearRidge = Path().apply {
      moveTo(0f, h)
      lineTo(0f, h * 0.79f)
      lineTo(w * 0.32f, h * 0.69f)
      lineTo(w * 0.58f, h * 0.76f)
      lineTo(w * 0.85f, h * 0.64f)
      lineTo(w, h * 0.74f)
      lineTo(w, h)
      close()
    }
    drawPath(
      path = nearRidge,
      brush = Brush.verticalGradient(
        colors = listOf(
          secondary.copy(alpha = 0.28f),
          Color.Black.copy(alpha = 0.85f),
        ),
        startY = h * 0.64f,
        endY = h,
      ),
    )

    // Crisp floating glass orb accent
    val orbCenter = Offset(w * 0.80f, h * 0.34f)
    val orbR = min(w, h) * 0.085f
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.32f),
          secondary.copy(alpha = 0.16f),
          Color.Transparent,
        ),
        center = Offset(orbCenter.x - orbR * 0.3f, orbCenter.y - orbR * 0.35f),
        radius = orbR * 1.15f,
      ),
      radius = orbR,
      center = orbCenter,
    )
    drawCircle(
      brush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.65f), primary.copy(alpha = 0.25f)),
        start = Offset(orbCenter.x - orbR, orbCenter.y - orbR),
        end = Offset(orbCenter.x + orbR, orbCenter.y + orbR),
      ),
      radius = orbR,
      center = orbCenter,
      style = Stroke(width = 1.6f),
    )
  }
}

@Composable
fun GlassSurface(
  modifier: Modifier = Modifier,
  cornerRadius: Dp? = null,
  shape: Shape? = null,
  highlightAccent: Boolean = false,
  strongGlow: Boolean = false,
  alphaMultiplier: Float = 1f,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val config = LocalGlassConfig.current
  val resolvedShape = shape ?: RoundedCornerShape(cornerRadius ?: config.cornerRadiusDp.dp)

  val baseFillAlpha = ((1f - config.transparency * 0.72f) * alphaMultiplier).coerceIn(0.10f, 0.58f)
  val presetBoost = when (config.preset) {
    GlassStylePreset.CLEAR -> -0.05f
    GlassStylePreset.FROSTED -> 0.04f
    GlassStylePreset.BLURRED -> 0.10f
    GlassStylePreset.CRYSTAL -> 0.02f
  }
  val fillAlpha = (baseFillAlpha + presetBoost).coerceIn(0.10f, 0.62f)

  val bgTop = if (config.dynamicGlass || highlightAccent) {
    Color.White.copy(alpha = (fillAlpha * 0.55f).coerceAtMost(0.28f))
  } else {
    Color.White.copy(alpha = (fillAlpha * 0.42f).coerceAtMost(0.22f))
  }
  val bgMid = if (config.dynamicGlass) {
    config.accentPrimary.copy(alpha = (fillAlpha * 0.34f).coerceAtMost(0.24f))
  } else {
    Color(0xFF151C36).copy(alpha = fillAlpha * 0.8f)
  }
  val bgBottom = Color(config.theme.bgStartArgb).copy(alpha = (fillAlpha * 1.18f).coerceIn(0.18f, 0.68f))

  val borderColors = when {
    strongGlow -> listOf(
      Color.White.copy(alpha = 0.92f),
      config.accentSecondary.copy(alpha = 0.85f),
      config.accentPrimary.copy(alpha = 0.72f),
      Color.White.copy(alpha = 0.55f),
    )
    highlightAccent -> listOf(
      Color.White.copy(alpha = 0.86f),
      config.accentSecondary.copy(alpha = 0.78f),
      config.accentPrimary.copy(alpha = 0.62f),
    )
    config.preset == GlassStylePreset.CRYSTAL -> listOf(
      Color.White.copy(alpha = 0.78f),
      if (config.dynamicGlass) config.accentSecondary.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.32f),
      Color.White.copy(alpha = 0.28f),
      Color.White.copy(alpha = 0.52f),
    )
    config.dynamicGlass -> listOf(
      Color.White.copy(alpha = 0.68f),
      config.accentSecondary.copy(alpha = 0.38f),
      config.accentPrimary.copy(alpha = 0.34f),
      Color.White.copy(alpha = 0.26f),
    )
    else -> listOf(
      Color.White.copy(alpha = 0.58f),
      Color.White.copy(alpha = 0.22f),
      Color.White.copy(alpha = 0.16f),
      Color.White.copy(alpha = 0.36f),
    )
  }

  val borderWidth = if (strongGlow) 1.6.dp else if (highlightAccent) 1.35.dp else 1.15.dp

  Box(
    modifier = modifier
      .then(
        if (strongGlow || highlightAccent) {
          Modifier.shadow(
            elevation = if (strongGlow) 18.dp else 10.dp,
            shape = resolvedShape,
            ambientColor = config.accentPrimary.copy(alpha = 0.55f),
            spotColor = config.accentSecondary.copy(alpha = 0.48f),
          )
        } else {
          Modifier.shadow(
            elevation = 8.dp,
            shape = resolvedShape,
            ambientColor = Color.Black.copy(alpha = 0.45f),
            spotColor = config.accentPrimary.copy(alpha = 0.20f),
          )
        }
      )
      .clip(resolvedShape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(bgTop, bgMid, bgBottom)
        )
      )
      .drawBehind {
        // Subtle specular top glass reflection line
        drawLine(
          brush = Brush.horizontalGradient(
            listOf(
              Color.Transparent,
              Color.White.copy(alpha = 0.42f),
              Color.White.copy(alpha = 0.18f),
              Color.Transparent,
            )
          ),
          start = Offset(size.width * 0.10f, 1.5f),
          end = Offset(size.width * 0.90f, 1.5f),
          strokeWidth = 2f,
        )
      }
      .border(
        border = BorderStroke(
          width = borderWidth,
          brush = Brush.linearGradient(borderColors),
        ),
        shape = resolvedShape,
      )
      .padding(contentPadding),
    content = content,
  )
}

@Composable
fun GlassHeaderBar(
  title: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  trailingContent: @Composable (() -> Unit)? = null,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onBack,
      modifier = Modifier.testTag("header_back_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = stringResource(R.string.cd_back),
        tint = FrostWhite,
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge.copy(
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
      ),
      color = FrostWhite,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (trailingContent != null) {
      trailingContent()
    }
  }
}

@Composable
fun GlassChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  leadingTint: Color? = null,
  testTag: String? = null,
) {
  val config = LocalGlassConfig.current
  val pillShape = RoundedCornerShape(50)
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(36.dp)
      .then(
        if (selected) {
          Modifier.shadow(
            elevation = 10.dp,
            shape = pillShape,
            ambientColor = Color(0xFF2563EB),
            spotColor = config.accentSecondary.copy(alpha = 0.65f),
          )
        } else Modifier
      )
      .clip(pillShape)
      .background(
        brush = if (selected) {
          Brush.horizontalGradient(
            listOf(
              Color(0xFF2563EB),
              config.accentPrimary,
              Color(0xFF38BDF8),
            )
          )
        } else {
          Brush.verticalGradient(
            listOf(
              Color.White.copy(alpha = 0.16f),
              Color(0xFF0A1026).copy(alpha = 0.45f),
            )
          )
        }
      )
      .border(
        width = if (selected) 1.3.dp else 1.dp,
        brush = Brush.linearGradient(
          if (selected) {
            listOf(Color.White.copy(alpha = 0.92f), Color(0xFF7DD3FC))
          } else {
            listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.14f))
          }
        ),
        shape = pillShape,
      )
      .clickable(onClick = onClick)
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .padding(horizontal = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = leadingTint ?: if (selected) Color.White else FrostSilver,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
        color = if (selected) Color.White else FrostWhite.copy(alpha = 0.90f),
        maxLines = 1,
      )
    }
  }
}

@Composable
fun GlassToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  leadingIcon: ImageVector? = null,
  leadingTint: Color? = null,
  testTag: String? = null,
) {
  val config = LocalGlassConfig.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clickable { onCheckedChange(!checked) }
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
      .padding(horizontal = 16.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (leadingIcon != null) {
      Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        tint = leadingTint ?: config.accentSecondary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        color = FrostWhite,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = FrostSilver.copy(alpha = 0.85f),
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    GlossSwitch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
fun GlossSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val thumbOffset by animateDpAsState(
    targetValue = if (checked) 24.dp else 3.dp,
    animationSpec = spring(stiffness = 550f, dampingRatio = 0.72f),
    label = "thumbOffset",
  )
  val trackStart by animateColorAsState(
    targetValue = if (checked) Color(0xFF0EA5E9) else Color.White.copy(alpha = 0.16f),
    label = "trackStart",
  )
  val trackEnd by animateColorAsState(
    targetValue = if (checked) Color(0xFF2563EB) else Color(0xFF0B1126).copy(alpha = 0.65f),
    label = "trackEnd",
  )

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .width(52.dp)
      .height(30.dp)
      .clip(CircleShape)
      .background(Brush.horizontalGradient(listOf(trackStart, trackEnd)))
      .border(
        width = 1.dp,
        brush = Brush.linearGradient(
          if (checked) listOf(Color(0xFFBAE6FD), Color(0xFF60A5FA))
          else listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.14f))
        ),
        shape = CircleShape,
      )
      .clickable { onCheckedChange(!checked) },
    contentAlignment = Alignment.CenterStart,
  ) {
    Box(
      modifier = Modifier
        .offset(x = thumbOffset)
        .size(24.dp)
        .shadow(6.dp, CircleShape, ambientColor = Color.White, spotColor = Color(0xFF38BDF8))
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            listOf(Color.White, Color(0xFFE0F2FE))
          )
        )
    )
  }
}

@Composable
fun GlassSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
    .coerceIn(0f, 1f)
  var widthPx by remember { mutableIntStateOf(1) }
  var currentFraction by remember(fraction) { mutableFloatStateOf(fraction) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
        color = FrostWhite,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = FrostWhite.copy(alpha = 0.94f),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(34.dp)
        .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
        .pointerInput(valueRange) {
          detectTapGestures { offset ->
            val f = (offset.x / widthPx).coerceIn(0f, 1f)
            currentFraction = f
            onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
          }
        }
        .pointerInput(valueRange) {
          detectHorizontalDragGestures { change, _ ->
            change.consume()
            val f = (change.position.x / widthPx).coerceIn(0f, 1f)
            currentFraction = f
            onValueChange(valueRange.start + f * (valueRange.endInclusive - valueRange.start))
          }
        }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cy = size.height / 2f
        val trackH = 7.dp.toPx()
        val thumbR = 10.dp.toPx()
        val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
        val thumbX = thumbR + currentFraction * usableW

        // Inactive glossy glass track
        drawRoundRect(
          color = Color.White.copy(alpha = 0.18f),
          topLeft = Offset(thumbR, cy - trackH / 2f),
          size = Size(usableW, trackH),
          cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
        )
        // Outer glow behind active fill
        drawRoundRect(
          brush = Brush.horizontalGradient(
            listOf(Color(0xFF0EA5E9).copy(alpha = 0.45f), Color(0xFF38BDF8).copy(alpha = 0.55f)),
            startX = thumbR,
            endX = thumbX,
          ),
          topLeft = Offset(thumbR, cy - trackH),
          size = Size((thumbX - thumbR).coerceAtLeast(trackH), trackH * 2f),
          cornerRadius = CornerRadius(trackH, trackH),
        )
        // Crisp glowing active gradient fill
        drawRoundRect(
          brush = Brush.horizontalGradient(
            listOf(Color(0xFF2563EB), Color(0xFF0EA5E9), Color(0xFF7DD3FC)),
            startX = thumbR,
            endX = thumbX,
          ),
          topLeft = Offset(thumbR, cy - trackH / 2f),
          size = Size((thumbX - thumbR).coerceAtLeast(trackH), trackH),
          cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
        )
        // Luminous white orb thumb halo
        drawCircle(
          brush = Brush.radialGradient(
            listOf(Color(0xFF38BDF8).copy(alpha = 0.65f), Color.Transparent),
            center = Offset(thumbX, cy),
            radius = thumbR * 1.9f,
          ),
          radius = thumbR * 1.9f,
          center = Offset(thumbX, cy),
        )
        drawCircle(
          brush = Brush.radialGradient(
            listOf(Color.White, Color(0xFFE0F2FE)),
            center = Offset(thumbX - thumbR * 0.25f, cy - thumbR * 0.25f),
            radius = thumbR * 1.1f,
          ),
          radius = thumbR,
          center = Offset(thumbX, cy),
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherAppTile(
  app: AppEntry,
  iconShapeStyle: IconShapeStyle,
  iconScale: Float,
  showLabel: Boolean,
  showShadow: Boolean,
  adaptiveGlassFrame: Boolean,
  loadIcon: suspend (AppEntry) -> Bitmap?,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var bitmap by remember(app.key) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(app.key) {
    bitmap = loadIcon(app)
  }

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.88f else 1f,
    animationSpec = spring(stiffness = 620f, dampingRatio = 0.65f),
    label = "iconPressScale",
  )

  val config = LocalGlassConfig.current
  val shape = remember(iconShapeStyle) { iconShapeFor(iconShapeStyle) }
  val baseIconDp = (58f * iconScale).coerceIn(44f, 70f).dp

  Column(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .scale(pressScale)
      .clip(RoundedCornerShape(16.dp))
      .combinedClickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .padding(vertical = 4.dp, horizontal = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(baseIconDp)
        .then(
          if (showShadow) {
            Modifier.shadow(
              elevation = 12.dp,
              shape = shape,
              ambientColor = config.accentPrimary.copy(alpha = 0.45f),
              spotColor = Color.Black.copy(alpha = 0.72f),
            )
          } else {
            Modifier
          }
        )
        .clip(shape)
        .background(
          Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.14f), Color(0xFF0E1630).copy(alpha = 0.35f))
          )
        ),
      contentAlignment = Alignment.Center,
    ) {
      val currentBitmap = bitmap
      if (currentBitmap != null) {
        Image(
          bitmap = currentBitmap.asImageBitmap(),
          contentDescription = app.label,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Text(
          text = app.label.take(1).uppercase(),
          style = MaterialTheme.typography.titleLarge,
          color = FrostWhite,
        )
      }

      // Glossy diagonal liquid-glass sheen overlay (full-bleed, zero ugly padding box)
      if (adaptiveGlassFrame) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.linearGradient(
                colors = listOf(
                  Color.White.copy(alpha = 0.24f),
                  Color.White.copy(alpha = 0.04f),
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.12f),
                )
              )
            )
            .border(
              width = 1.dp,
              brush = Brush.linearGradient(
                listOf(
                  Color.White.copy(alpha = 0.62f),
                  Color.White.copy(alpha = 0.12f),
                  config.accentSecondary.copy(alpha = 0.28f),
                )
              ),
              shape = shape,
            )
        )
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = app.label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Medium,
          shadow = if (showShadow) {
            Shadow(
              color = Color.Black.copy(alpha = 0.88f),
              offset = Offset(0f, 1.5f),
              blurRadius = 5f,
            )
          } else null,
        ),
        color = FrostWhite,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
fun GlassDockIcon(
  icon: ImageVector,
  contentDescription: String,
  tint: Color = Color.White,
  containerGradient: List<Color>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  sizeDp: Dp = 56.dp,
  shape: Shape = RoundedCornerShape(17.dp),
  testTag: String? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.88f else 1f,
    animationSpec = spring(stiffness = 620f, dampingRatio = 0.65f),
    label = "dockPress",
  )

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(sizeDp)
      .scale(scale)
      .shadow(
        elevation = 14.dp,
        shape = shape,
        ambientColor = containerGradient.first().copy(alpha = 0.65f),
        spotColor = Color.Black.copy(alpha = 0.72f),
      )
      .clip(shape)
      .background(Brush.verticalGradient(containerGradient))
      .drawBehind {
        // Glossy top-half bubble highlight just like the reference dock tiles
        drawRoundRect(
          brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.54f,
          ),
          topLeft = Offset(size.width * 0.06f, size.height * 0.04f),
          size = Size(size.width * 0.88f, size.height * 0.48f),
          cornerRadius = CornerRadius(size.width * 0.24f, size.width * 0.24f),
        )
      }
      .border(
        width = 1.2.dp,
        brush = Brush.linearGradient(
          listOf(
            Color.White.copy(alpha = 0.82f),
            Color.White.copy(alpha = 0.22f),
            containerGradient.last().copy(alpha = 0.45f),
          )
        ),
        shape = shape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
      )
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = Modifier.size(sizeDp * 0.50f),
    )
  }
}

@Composable
fun IllustratedWeatherIcon(
  weatherCode: Int?,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.size(44.dp)) {
    val w = size.width
    val h = size.height
    val isRain = weatherCode in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82)
    val isStorm = weatherCode in listOf(95, 96, 99)
    val isCloudOnly = weatherCode in listOf(3, 45, 48)

    if (!isCloudOnly && !isStorm) {
      // Glowing sun orb
      val sunCenter = Offset(w * 0.40f, h * 0.36f)
      val sunR = w * 0.24f
      drawCircle(
        brush = Brush.radialGradient(
          listOf(Color(0xFFFDE047).copy(alpha = 0.65f), Color.Transparent),
          center = sunCenter,
          radius = sunR * 1.75f,
        ),
        radius = sunR * 1.75f,
        center = sunCenter,
      )
      drawCircle(
        brush = Brush.radialGradient(
          listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
          center = Offset(sunCenter.x - sunR * 0.25f, sunCenter.y - sunR * 0.25f),
          radius = sunR * 1.1f,
        ),
        radius = sunR,
        center = sunCenter,
      )
    }

    if (weatherCode != 0) {
      // Soft glossy 3D white cloud
      val cloudColorTop = Color(0xFFFFFFFF)
      val cloudColorBottom = if (isStorm) Color(0xFF94A3B8) else Color(0xFFCBD5E1)
      drawCircle(
        brush = Brush.verticalGradient(listOf(cloudColorTop, cloudColorBottom)),
        radius = w * 0.20f,
        center = Offset(w * 0.42f, h * 0.56f),
      )
      drawCircle(
        brush = Brush.verticalGradient(listOf(cloudColorTop, cloudColorBottom)),
        radius = w * 0.23f,
        center = Offset(w * 0.60f, h * 0.52f),
      )
      drawCircle(
        brush = Brush.verticalGradient(listOf(cloudColorTop, cloudColorBottom)),
        radius = w * 0.16f,
        center = Offset(w * 0.76f, h * 0.60f),
      )
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(cloudColorTop, cloudColorBottom)),
        topLeft = Offset(w * 0.26f, h * 0.56f),
        size = Size(w * 0.58f, h * 0.20f),
        cornerRadius = CornerRadius(h * 0.10f, h * 0.10f),
      )
    }

    if (isRain || isStorm) {
      listOf(0.38f, 0.55f, 0.72f).forEach { xf ->
        drawLine(
          color = Color(0xFF38BDF8),
          start = Offset(w * xf, h * 0.80f),
          end = Offset(w * (xf - 0.05f), h * 0.94f),
          strokeWidth = 3f,
          cap = StrokeCap.Round,
        )
      }
    }
  }
}

@Composable
fun PrismaticSearchOrb(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(26.dp)) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.44f
    val strokeW = size.minDimension * 0.18f
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -20f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2, r * 2),
      style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 75f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2, r * 2),
      style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 170f,
      sweepAngle = 75f,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2, r * 2),
      style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = 245f,
      sweepAngle = 85f,
      useCenter = false,
      topLeft = Offset(cx - r, cy - r),
      size = Size(r * 2, r * 2),
      style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(cx, cy),
      end = Offset(cx + r * 0.92f, cy),
      strokeWidth = strokeW,
      cap = StrokeCap.Round,
    )
  }
}

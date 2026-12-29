package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HomeWidget
import com.example.model.LauncherPrefs
import com.example.ui.components.WidgetCard
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.LocalGlassConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The user's added widgets, one per page, in the free space on the home screen. */
@Composable
fun WidgetShelf(
  prefs: LauncherPrefs,
  batteryPercent: Int,
  onOpenBattery: () -> Unit,
  onOpenCalendar: () -> Unit,
  hostedWidget: @Composable (Int, Modifier) -> Unit,
  modifier: Modifier = Modifier,
) {
  val widgets = prefs.homeWidgets
  if (widgets.isEmpty()) return
  val pager = rememberPagerState(pageCount = { widgets.size })
  Column(modifier = modifier.testTag("home_widget_shelf"), horizontalAlignment = Alignment.CenterHorizontally) {
    HorizontalPager(
      state = pager,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      pageSpacing = 12.dp,
      key = { widgets.getOrElse(it) { "" } },
    ) { page ->
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val widget = widgets.getOrNull(page) ?: return@Box
        val cardSize = Modifier.fillMaxWidth().heightIn(max = 190.dp).fillMaxSize()
        when {
          widget == HomeWidget.BATTERY -> WidgetCard(prefs.widgetStyle, cardSize.clickable(onClick = onOpenBattery)) {
            BatteryWidget(batteryPercent)
          }
          widget == HomeWidget.CALENDAR -> WidgetCard(prefs.widgetStyle, cardSize.clickable(onClick = onOpenCalendar)) {
            CalendarWidget()
          }
          else -> HomeWidget.appWidgetId(widget)?.let { id ->
            WidgetCard(prefs.widgetStyle, Modifier.fillMaxSize(), PaddingValues(6.dp)) {
              hostedWidget(id, Modifier.fillMaxSize())
            }
          }
        }
      }
    }
    if (widgets.size > 1) {
      Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(widgets.size) { index ->
          Box(
            Modifier
              .size(5.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = if (index == pager.currentPage) 0.95f else 0.35f))
          )
        }
      }
    }
  }
}

@Composable
private fun BatteryWidget(percent: Int) {
  val config = LocalGlassConfig.current
  Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
    Text("Battery", style = MaterialTheme.typography.labelLarge, color = FrostSilver)
    Text(
      text = if (percent >= 0) "$percent%" else "--",
      style = MaterialTheme.typography.headlineSmall.copy(fontSize = 34.sp, fontWeight = FontWeight.Medium),
      color = FrostWhite,
    )
    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f))) {
      Box(
        Modifier
          .fillMaxWidth(percent.coerceIn(0, 100) / 100f)
          .height(10.dp)
          .clip(CircleShape)
          .background(if (percent in 0..15) Color(0xFFFB7185) else config.accentSecondary)
      )
    }
  }
}

@Composable
private fun CalendarWidget() {
  val config = LocalGlassConfig.current
  val now = remember { Date() }
  val month = remember(now) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now) }
  val weekDay = remember(now) { SimpleDateFormat("EEEE", Locale.getDefault()).format(now) }
  val day = remember(now) { Calendar.getInstance().apply { time = now }.get(Calendar.DAY_OF_MONTH) }
  Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = day.toString(),
      style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, fontWeight = FontWeight.Light),
      color = config.accentSecondary,
    )
    Spacer(Modifier.width(18.dp))
    Column {
      Text(weekDay, style = MaterialTheme.typography.titleLarge, color = FrostWhite)
      Text(month, style = MaterialTheme.typography.bodyLarge, color = FrostSilver)
    }
  }
}

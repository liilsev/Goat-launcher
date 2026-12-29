package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.WidgetChoice
import com.example.model.HomeWidget
import com.example.model.LauncherPrefs
import com.example.model.WidgetStyle
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassHeaderBar
import com.example.ui.components.GlassSurface
import com.example.ui.theme.FrostSilver
import com.example.ui.theme.FrostWhite

@Composable
fun WidgetsScreen(
  prefs: LauncherPrefs,
  choices: List<WidgetChoice>,
  widgetName: (String) -> String,
  onSetStyle: (WidgetStyle) -> Unit,
  onAddGoat: (String) -> Unit,
  onAddApp: (WidgetChoice) -> Unit,
  onRemove: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  Column(
    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 4.dp),
  ) {
    GlassHeaderBar(title = "Widgets", onBack = onBack)
    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      item { Heading("Widget style") }
      item {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          WidgetStyle.entries.forEach { style ->
            GlassChip(
              label = style.label,
              selected = prefs.widgetStyle == style,
              onClick = { onSetStyle(style) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
      if (prefs.homeWidgets.isNotEmpty()) {
        item { Heading("On your home screen") }
        items(prefs.homeWidgets, key = { "added-$it" }) { widget ->
          Entry(title = widgetName(widget), subtitle = null) {
            IconButton(onClick = { onRemove(widget) }) {
              Icon(Icons.Rounded.Close, contentDescription = "Remove widget", tint = FrostWhite)
            }
          }
        }
      }
      val goat = listOf(HomeWidget.BATTERY, HomeWidget.CALENDAR).filterNot { it in prefs.homeWidgets }
      if (goat.isNotEmpty()) {
        item { Heading("Goat widgets") }
        items(goat, key = { "goat-$it" }) { widget ->
          Entry(title = widgetName(widget), subtitle = "Follows your theme", onClick = { onAddGoat(widget) }) { AddMark() }
        }
      }
      item { Heading("Widgets from your apps") }
      if (choices.isEmpty()) {
        item { Text("None of your apps offers a widget.", color = FrostSilver) }
      }
      items(choices, key = { "app-${it.info.provider.flattenToString()}-${it.info.profile.hashCode()}" }) { choice ->
        val icon = remember(choice) { choice.icon?.let { runCatching { it.toBitmap(96, 96).asImageBitmap() }.getOrNull() } }
        Entry(
          title = choice.label,
          subtitle = choice.appName,
          onClick = { onAddApp(choice) },
          leading = icon?.let { bitmap ->
            {
              Image(bitmap, contentDescription = null, modifier = Modifier.size(36.dp))
              Spacer(Modifier.width(12.dp))
            }
          },
        ) { AddMark() }
      }
    }
  }
}

@Composable
private fun Heading(text: String) {
  Text(text, style = MaterialTheme.typography.titleSmall, color = FrostSilver, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun AddMark() {
  Icon(Icons.Rounded.Add, contentDescription = "Add", tint = FrostWhite, modifier = Modifier.size(24.dp))
}

@Composable
private fun Entry(
  title: String,
  subtitle: String?,
  onClick: (() -> Unit)? = null,
  leading: (@Composable () -> Unit)? = null,
  trailing: @Composable () -> Unit,
) {
  GlassSurface(
    modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    cornerRadius = 20.dp,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      leading?.invoke()
      Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = FrostSilver)
      }
      trailing()
    }
  }
}

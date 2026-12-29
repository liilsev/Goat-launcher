package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Unpacks a .goat file, adds it to the user's themes and applies it. Returns its name. */
suspend fun installThemeFile(
  context: Context,
  mods: ThemeMods,
  prefs: PreferencesRepository,
  uri: Uri,
): String {
  val installed = withContext(Dispatchers.IO) {
    val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Could not open the file")
    input.use { mods.install(it) }
  }
  prefs.update {
    it.copy(customThemes = listOf(installed.theme) + it.customThemes)
      .withTheme(installed.theme.id, installed.iconCount > 0)
  }
  return installed.theme.name
}

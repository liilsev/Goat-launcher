package com.example

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.example.data.PreferencesRepository
import com.example.data.ThemeMods
import com.example.data.installThemeFile
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

/** Asks before adding a theme that was opened from outside the launcher. */
class ImportThemeActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val uri = intent?.data
    if (uri == null || uri.scheme != "content") {
      finish()
      return
    }
    AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
      .setTitle("Add theme to GOAT Launcher?")
      .setMessage(fileName(uri))
      .setPositiveButton("Add") { _, _ -> add(uri) }
      .setNegativeButton("Cancel") { _, _ -> finish() }
      .setOnCancelListener { finish() }
      .show()
  }

  private fun add(uri: Uri) {
    lifecycleScope.launch {
      val message = try {
        val name = installThemeFile(
          applicationContext,
          ThemeMods(File(filesDir, "mods")),
          PreferencesRepository(applicationContext),
          uri,
        )
        startActivity(Intent(this@ImportThemeActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        "$name applied"
      } catch (e: IOException) {
        e.message ?: "Could not add this theme"
      } catch (_: SecurityException) {
        "Could not open the file"
      }
      Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
      finish()
    }
  }

  private fun fileName(uri: Uri): String = runCatching {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
      if (it.moveToFirst()) it.getString(0) else null
    }
  }.getOrNull() ?: "Theme file"
}

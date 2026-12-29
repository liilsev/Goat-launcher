package com.example.data

import com.example.model.LauncherTheme
import com.example.model.ThemeCategory
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

data class InstalledMod(val theme: LauncherTheme, val iconCount: Int)

/**
 * Goat theme mods: a zip with theme.json, an optional wallpaper and optional
 * icons named after app packages (icons/com.example.app.png).
 */
class ThemeMods(private val root: File) {

  private val entryName =
    Regex("""theme\.json|wallpaper\.(jpg|jpeg|png|webp)|icons/[A-Za-z0-9_.]+\.(png|jpg|webp)""")

  /** Unpacks a mod. Throws IOException with a message fit to show when the file is no good. */
  fun install(input: InputStream): InstalledMod {
    val id = "mod_${UUID.randomUUID().toString().take(8)}"
    val folder = File(root, id)
    try {
      unpack(input, folder)
      val manifest = File(folder, "theme.json")
      if (!manifest.isFile) throw IOException("No theme.json in this file")
      val json = runCatching { JSONObject(manifest.readText()) }
        .getOrElse { throw IOException("theme.json is not valid") }
      val wallpaper = folder.listFiles()?.firstOrNull { it.name.startsWith("wallpaper.") }
      val icons = File(folder, "icons").listFiles()?.size ?: 0
      val theme = LauncherTheme(
        id = id,
        name = json.optString("name").trim().take(40).ifEmpty { "Theme Mod" },
        subtitle = json.optString("author").trim().take(40).ifEmpty { "Theme Mod" },
        category = ThemeCategory.CUSTOM,
        customWallpaperUri = wallpaper?.let { "file://${it.absolutePath}" },
        accentPrimaryArgb = color(json, "accentPrimary", 0xFF7B61FF),
        accentSecondaryArgb = color(json, "accentSecondary", 0xFF3BD6FF),
        bgStartArgb = color(json, "backgroundStart", 0xFF070B1E),
        bgMidArgb = color(json, "backgroundMiddle", 0xFF1F1147),
        bgEndArgb = color(json, "backgroundEnd", 0xFF091A2E),
        isBuiltIn = false,
      )
      return InstalledMod(theme, icons)
    } catch (e: Exception) {
      folder.deleteRecursively()
      if (e is IOException) throw e
      throw IOException("This mod could not be read")
    }
  }

  fun iconFile(modId: String, packageName: String): File? =
    listOf("png", "webp", "jpg")
      .map { File(root, "$modId/icons/$packageName.$it") }
      .firstOrNull { it.isFile }

  fun hasIcons(modId: String): Boolean = !File(root, "$modId/icons").list().isNullOrEmpty()

  fun delete(modId: String) {
    if (modId.startsWith("mod_")) File(root, modId).deleteRecursively()
  }

  private fun unpack(input: InputStream, folder: File) {
    var total = 0L
    var files = 0
    val buffer = ByteArray(16 * 1024)
    ZipInputStream(input).use { zip ->
      while (true) {
        val entry = zip.nextEntry ?: break
        if (entry.isDirectory) continue
        // A zipped folder puts everything one level down; that is fine too.
        var name = entry.name
        if (!entryName.matches(name)) name = name.substringAfter('/')
        // Only known names are written, so nothing can land outside the mod's folder.
        if (!entryName.matches(name)) continue
        if (++files > MAX_FILES) throw IOException("This mod has too many files")
        val target = File(folder, name)
        target.parentFile?.mkdirs()
        target.outputStream().use { out ->
          while (true) {
            val read = zip.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_BYTES) throw IOException("This mod is too big")
            out.write(buffer, 0, read)
          }
        }
      }
    }
    if (files == 0) throw IOException("This is not a Goat theme mod")
  }

  private fun color(json: JSONObject, key: String, fallback: Long): Long {
    val hex = json.optString(key).trim().removePrefix("#")
    if (hex.length != 6) return fallback
    return hex.toLongOrNull(16)?.let { 0xFF000000L or it } ?: fallback
  }

  private companion object {
    const val MAX_FILES = 800
    const val MAX_BYTES = 60L * 1024 * 1024
  }
}

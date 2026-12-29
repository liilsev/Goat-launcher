package com.example.data

import com.example.model.GlassStylePreset
import com.example.model.IconShapeStyle
import com.example.model.IconSource
import com.example.model.LauncherPrefs
import com.example.model.LauncherTheme
import com.example.model.ThemeCategory
import com.example.model.ThemeStyle
import com.example.model.WidgetStyle
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class InstalledMod(val theme: LauncherTheme, val iconCount: Int)

/**
 * Goat theme files (.goat): a zip with theme.json (name, colours, style), an
 * optional wallpaper and optional icons named after app packages
 * (icons/com.example.app.png).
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
        style = json.optJSONObject("style")?.let(::styleFromJson),
      )
      return InstalledMod(theme, icons)
    } catch (e: Exception) {
      folder.deleteRecursively()
      if (e is IOException) throw e
      throw IOException("This mod could not be read")
    }
  }

  /** Writes a .goat file. [modIconsFrom] is the installed theme whose icons come along. */
  fun export(
    out: OutputStream,
    theme: LauncherTheme,
    style: ThemeStyle,
    wallpaper: InputStream?,
    modIconsFrom: String?,
  ) {
    ZipOutputStream(out).use { zip ->
      fun add(name: String, data: InputStream) {
        zip.putNextEntry(ZipEntry(name))
        data.copyTo(zip)
        zip.closeEntry()
      }
      val json = JSONObject()
        .put("format", 1)
        .put("name", theme.name)
        .put("author", theme.subtitle)
        .put("accentPrimary", hex(theme.accentPrimaryArgb))
        .put("accentSecondary", hex(theme.accentSecondaryArgb))
        .put("backgroundStart", hex(theme.bgStartArgb))
        .put("backgroundMiddle", hex(theme.bgMidArgb))
        .put("backgroundEnd", hex(theme.bgEndArgb))
        .put("style", styleToJson(style))
      add("theme.json", json.toString(2).byteInputStream())
      if (wallpaper != null) add("wallpaper.jpg", wallpaper)
      if (modIconsFrom != null) {
        File(root, "$modIconsFrom/icons").listFiles()?.forEach { icon ->
          icon.inputStream().use { add("icons/${icon.name}", it) }
        }
      }
    }
  }

  private fun hex(argb: Long): String = "#%06X".format(argb and 0xFFFFFF)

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

fun styleToJson(style: ThemeStyle): JSONObject = JSONObject().apply {
  putOpt("glass", style.glass?.name)
  putOpt("blur", style.blur?.toDouble())
  putOpt("transparency", style.transparency?.toDouble())
  putOpt("cornerRadius", style.cornerRadius?.toDouble())
  putOpt("iconShape", style.iconShape?.name)
  putOpt("iconSize", style.iconSize?.toDouble())
  putOpt("labels", style.labels)
  putOpt("shadows", style.shadows)
  putOpt("icons", style.icons)
  putOpt("widgets", style.widgets?.name)
}

fun styleFromJson(json: JSONObject): ThemeStyle {
  fun number(key: String, min: Float, max: Float): Float? =
    json.optDouble(key).takeUnless { it.isNaN() }?.toFloat()?.coerceIn(min, max)
  fun flag(key: String): Boolean? = if (json.has(key)) json.optBoolean(key) else null
  return ThemeStyle(
    glass = GlassStylePreset.entries.firstOrNull { it.name.equals(json.optString("glass"), true) },
    blur = number("blur", 0f, 1f),
    transparency = number("transparency", 0.2f, 0.96f),
    cornerRadius = number("cornerRadius", 4f, 32f),
    iconShape = IconShapeStyle.entries.firstOrNull { it.name.equals(json.optString("iconShape"), true) },
    iconSize = number("iconSize", 0.8f, 1.3f),
    labels = flag("labels"),
    shadows = flag("shadows"),
    icons = json.optString("icons").takeIf { it in setOf("glass", "original", "mono", "tint") },
    widgets = WidgetStyle.entries.firstOrNull { it.name.equals(json.optString("widgets"), true) },
  )
}

/** The current settings as a theme's style. */
fun LauncherPrefs.themeStyle() = ThemeStyle(
  glass = glassStyle,
  blur = blurIntensity,
  transparency = transparency,
  cornerRadius = cornerRadiusDp,
  iconShape = iconShape,
  iconSize = iconSizeScale,
  labels = showIconLabels,
  shadows = showIconShadows,
  widgets = widgetStyle,
  icons = when {
    iconSource == IconSource.MONO -> "mono"
    iconSource == IconSource.TINT -> "tint"
    adaptiveIcons -> "glass"
    else -> "original"
  },
)

/** The settings after applying a theme. [hasIcons] says the theme brings its own icons. */
fun LauncherPrefs.withTheme(themeId: String, hasIcons: Boolean): LauncherPrefs {
  val style = LauncherThemes.findById(themeId, customThemes).style
  var next = copy(activeThemeId = themeId, customWallpaperUri = null)
  // A theme's own icons leave with it.
  if (next.iconSource.startsWith(IconSource.MOD)) {
    next = next.copy(iconSource = IconSource.DEFAULT, adaptiveIcons = true)
  }
  if (style != null) {
    next = next.copy(
      glassStyle = style.glass ?: next.glassStyle,
      blurIntensity = style.blur ?: next.blurIntensity,
      transparency = style.transparency ?: next.transparency,
      cornerRadiusDp = style.cornerRadius ?: next.cornerRadiusDp,
      iconShape = style.iconShape ?: next.iconShape,
      iconSizeScale = style.iconSize ?: next.iconSizeScale,
      showIconLabels = style.labels ?: next.showIconLabels,
      showIconShadows = style.shadows ?: next.showIconShadows,
      widgetStyle = style.widgets ?: next.widgetStyle,
    )
    next = when (style.icons) {
      "glass" -> next.copy(iconSource = IconSource.DEFAULT, adaptiveIcons = true)
      "original" -> next.copy(iconSource = IconSource.DEFAULT, adaptiveIcons = false)
      "mono" -> next.copy(iconSource = IconSource.MONO, adaptiveIcons = true)
      "tint" -> next.copy(iconSource = IconSource.TINT, adaptiveIcons = true)
      else -> next
    }
  }
  if (hasIcons) {
    next = next.copy(iconSource = IconSource.MOD + themeId, adaptiveIcons = style?.icons == "glass")
  }
  return next
}

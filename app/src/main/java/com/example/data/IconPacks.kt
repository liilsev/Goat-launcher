package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class IconPackInfo(val packageName: String, val label: String)

/** Reads the common Android icon pack format (appfilter.xml) used by ADW, Nova and others. */
class IconPacks(private val context: Context) {

  private val packageManager = context.packageManager
  private val mappings = HashMap<String, Map<String, String>>()

  fun installed(): List<IconPackInfo> {
    val intents = listOf(
      Intent("org.adw.launcher.THEMES"),
      Intent("com.novalauncher.THEME"),
      Intent("com.gau.go.launcherex.theme"),
      Intent(Intent.ACTION_MAIN).addCategory("com.anddoes.launcher.THEME"),
    )
    return intents
      .flatMap { runCatching { packageManager.queryIntentActivities(it, 0) }.getOrDefault(emptyList()) }
      .mapNotNull { info ->
        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
        IconPackInfo(pkg, info.activityInfo.applicationInfo.loadLabel(packageManager).toString())
      }
      .distinctBy { it.packageName }
      .sortedBy { it.label.lowercase() }
  }

  /** Forgets what was read, so an updated pack is read again. */
  @Synchronized
  fun clear() = mappings.clear()

  fun covers(pack: String, packageName: String, activityName: String): Boolean =
    "$packageName/$activityName" in mapping(pack)

  @SuppressLint("DiscouragedApi")
  fun drawable(pack: String, packageName: String, activityName: String): Drawable? {
    val name = mapping(pack)["$packageName/$activityName"] ?: return null
    return runCatching {
      val resources = packageManager.getResourcesForApplication(pack)
      var id = resources.getIdentifier(name, "drawable", pack)
      if (id == 0) id = resources.getIdentifier(name, "mipmap", pack)
      if (id == 0) null else resources.getDrawable(id, null)
    }.getOrNull()
  }

  @Synchronized
  private fun mapping(pack: String): Map<String, String> = mappings.getOrPut(pack) { read(pack) }

  @SuppressLint("DiscouragedApi")
  private fun read(pack: String): Map<String, String> = try {
    val resources = packageManager.getResourcesForApplication(pack)
    val id = resources.getIdentifier("appfilter", "xml", pack)
    if (id != 0) {
      parseAppFilter(resources.getXml(id))
    } else {
      resources.assets.open("appfilter.xml").use { stream ->
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(stream, null)
        parseAppFilter(parser)
      }
    }
  } catch (_: PackageManager.NameNotFoundException) {
    emptyMap()
  } catch (_: Exception) {
    emptyMap()
  }

  companion object {
    /** Turns `<item component="ComponentInfo{pkg/activity}" drawable="name"/>` into a lookup. */
    fun parseAppFilter(parser: XmlPullParser): Map<String, String> {
      val result = HashMap<String, String>()
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG && parser.name == "item") {
          val component = parser.getAttributeValue(null, "component").orEmpty()
          val drawable = parser.getAttributeValue(null, "drawable").orEmpty()
          val inner = component.substringAfter('{', "").substringBefore('}', "")
          val pkg = inner.substringBefore('/', "")
          var activity = inner.substringAfter('/', "")
          if (activity.startsWith(".")) activity = pkg + activity
          if (pkg.isNotEmpty() && activity.isNotEmpty() && drawable.isNotEmpty()) {
            result["$pkg/$activity"] = drawable
          }
        }
        event = parser.next()
      }
      return result
    }
  }
}

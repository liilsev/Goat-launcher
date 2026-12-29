package com.example

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.example.data.IconPacks
import com.example.data.PreferencesRepository
import com.example.data.ThemeMods
import com.example.data.themeStyle
import com.example.data.withTheme
import com.example.model.GlassStylePreset
import com.example.model.IconShapeStyle
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.HomeMode
import com.example.model.IconSource
import com.example.model.LauncherPrefs
import com.example.ui.screens.homeApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LauncherLogicTest {
  private fun app(name: String, activity: String = "Main") =
    AppEntry("pkg.$name", activity, name, AppCategory.TOOLS, false, name.take(1))

  private val apps = listOf(app("Alpha"), app("Beta"), app("Phone", "Contacts"), app("Phone", "Dialer"), app("Zed"))

  private fun labels(list: List<AppEntry>) = list.map { "${it.label}/${it.activityName}" }

  @Test
  fun drawerHomeShowsPinnedOrEverything() {
    assertEquals(5, homeApps(apps, emptySet(), emptyList(), false, "").size)
    assertEquals(
      listOf("Zed/Main", "Phone/Contacts", "Phone/Dialer"),
      labels(homeApps(apps, emptySet(), listOf("pkg.Zed", "pkg.Phone"), false, "")),
    )
    // A pin left over from an uninstalled app must not leave the home empty.
    assertEquals(5, homeApps(apps, emptySet(), listOf("pkg.gone"), false, "").size)
  }

  @Test
  fun noDrawerHomeKeepsEveryAppAndSearches() {
    val all = homeApps(apps, setOf("pkg.Beta"), listOf("pkg.Zed"), true, "")
    assertEquals(listOf("Zed/Main", "Alpha/Main", "Phone/Contacts", "Phone/Dialer"), labels(all))
    assertEquals(listOf("Alpha/Main"), labels(homeApps(apps, emptySet(), emptyList(), true, " alp ")))
  }

  @Test
  fun readsIconPackFilter() {
    val xml = """<resources>
      <item component="ComponentInfo{com.a/com.a.Main}" drawable="a"/>
      <item component="ComponentInfo{com.b/.Start}" drawable="b"/>
      <item component=":BROWSER" drawable="c"/>
      <calendar component="ComponentInfo{com.c/x}" prefix="d"/>
    </resources>"""
    val parser = XmlPullParserFactory.newInstance().newPullParser()
    parser.setInput(xml.reader())
    assertEquals(mapOf("com.a/com.a.Main" to "a", "com.b/com.b.Start" to "b"), IconPacks.parseAppFilter(parser))
  }

  private fun zip(vararg entries: Pair<String, String>): ByteArrayInputStream {
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { z ->
      entries.forEach { (name, text) ->
        z.putNextEntry(ZipEntry(name))
        z.write(text.toByteArray())
        z.closeEntry()
      }
    }
    return ByteArrayInputStream(out.toByteArray())
  }

  private fun modFolder() =
    File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "mods-test").apply { deleteRecursively() }

  @Test
  fun installsAThemeMod() {
    val root = modFolder()
    val mods = ThemeMods(root)
    val installed = mods.install(
      zip(
        "My Mod/theme.json" to """{"name":"Sunset","author":"me","accentPrimary":"#FF8800"}""",
        "My Mod/wallpaper.png" to "w",
        "My Mod/icons/com.a.png" to "i",
        "../escape.txt" to "no",
        "icons/../../escape.png" to "no",
      )
    )
    val theme = installed.theme
    assertEquals("Sunset", theme.name)
    assertEquals(0xFFFF8800, theme.accentPrimaryArgb)
    assertEquals(1, installed.iconCount)
    assertTrue(theme.customWallpaperUri!!.endsWith("wallpaper.png"))
    assertTrue(mods.iconFile(theme.id, "com.a") != null)
    assertNull(mods.iconFile(theme.id, "com.b"))
    assertFalse(File(root.parentFile, "escape.txt").exists())
    assertFalse(File(root, "escape.png").exists())
    mods.delete(theme.id)
    assertFalse(File(root, theme.id).exists())
  }

  @Test
  fun refusesAZipThatIsNotAMod() {
    val root = modFolder()
    val result = runCatching { ThemeMods(root).install(zip("photo.png" to "x")) }
    assertTrue(result.exceptionOrNull() is IOException)
    assertTrue(root.list().isNullOrEmpty())
  }

  @Test
  fun backupKeepsNewSettingsAndRefusesOtherJson() {
    val repo = PreferencesRepository(ApplicationProvider.getApplicationContext())
    val prefs = LauncherPrefs(homeMode = HomeMode.ALL_ON_HOME, iconSource = IconSource.MONO)
    val back = repo.parseBackupJson(repo.exportToJson(prefs))!!
    assertEquals(HomeMode.ALL_ON_HOME, back.homeMode)
    assertEquals(IconSource.MONO, back.iconSource)
    assertNull(repo.parseBackupJson("""{"hello":1}"""))
  }

  @Test
  fun savedThemeFileOpensWithTheSameLook() {
    val root = modFolder()
    val mods = ThemeMods(root)
    val first = mods.install(zip("theme.json" to """{"name":"Sunset"}""", "icons/com.a.png" to "i")).theme
    val style = LauncherPrefs(glassStyle = GlassStylePreset.CRYSTAL, iconShape = IconShapeStyle.CIRCLE).themeStyle()
    val out = ByteArrayOutputStream()
    mods.export(out, first, style, "w".byteInputStream(), first.id)

    val second = mods.install(ByteArrayInputStream(out.toByteArray()))
    assertEquals("Sunset", second.theme.name)
    assertEquals(first.accentPrimaryArgb, second.theme.accentPrimaryArgb)
    assertEquals(style, second.theme.style)
    assertEquals(1, second.iconCount)

    val applied = LauncherPrefs(customThemes = listOf(second.theme)).withTheme(second.theme.id, true)
    assertEquals(GlassStylePreset.CRYSTAL, applied.glassStyle)
    assertEquals(IconShapeStyle.CIRCLE, applied.iconShape)
    assertEquals(IconSource.MOD + second.theme.id, applied.iconSource)
    assertTrue(applied.adaptiveIcons)
    // Its icons leave with it when another theme is chosen.
    assertEquals(IconSource.DEFAULT, applied.withTheme("aurora_dream", false).iconSource)
  }
}

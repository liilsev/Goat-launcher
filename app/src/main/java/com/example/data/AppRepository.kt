package com.example.data

import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import androidx.core.graphics.createBitmap
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.GoatGlyph
import com.example.model.IconSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.max

class AppRepository(private val context: Context) {

  private companion object {
    val CLOCK_APPS = listOf("com.android.deskclock", "com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.coloros.alarmclock")
    val WEATHER_APPS = listOf("com.miui.weather2", "com.sec.android.daemonapp", "com.coloros.weather2", "net.oneplus.weather", "com.google.android.apps.weather")
    val PHONE_APPS = setOf("com.google.android.dialer", "com.android.dialer", "com.android.contacts", "com.samsung.android.dialer")
    val CONTACTS_APPS = setOf("com.google.android.contacts", "com.android.contacts", "com.samsung.android.app.contacts")
    val MESSAGE_APPS = setOf("com.google.android.apps.messaging", "com.android.mms", "com.android.messaging", "com.samsung.android.messaging")
    val CAMERA_APPS = setOf("com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera", "com.sec.android.app.camera")
    val FILE_APPS = setOf("com.mi.android.globalFileexplorer", "com.android.fileexplorer", "com.android.documentsui", "com.google.android.documentsui", "com.sec.android.app.myfiles")
    val GALLERY_APPS = setOf("com.miui.gallery", "com.android.gallery3d", "com.sec.android.gallery3d")
  }

  private val packageManager: PackageManager = context.packageManager
  private val iconCache = LruCache<String, Bitmap>(400)
  val iconPacks = IconPacks(context)
  val themeMods = ThemeMods(File(context.filesDir, "mods"))

  suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.queryIntentActivities(
        launcherIntent,
        PackageManager.ResolveInfoFlags.of(0L),
      )
    } else {
      @Suppress("DEPRECATION")
      packageManager.queryIntentActivities(launcherIntent, 0)
    }

    val selfPackage = context.packageName
    resolveInfos
      .asSequence()
      .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
      .map { info ->
        val activityInfo = info.activityInfo
        val appInfo = activityInfo.applicationInfo
        val rawLabel = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
        val label = rawLabel.ifEmpty { activityInfo.packageName.substringAfterLast('.') }
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val firstChar = label.firstOrNull()?.uppercaseChar()
        val sortLetter = if (firstChar != null && firstChar in 'A'..'Z') {
          firstChar.toString()
        } else {
          "#"
        }
        AppEntry(
          packageName = activityInfo.packageName,
          activityName = activityInfo.name,
          label = label,
          category = classifyApp(activityInfo.packageName, label, appInfo),
          isSystemApp = isSystem,
          sortLetter = sortLetter,
          glyph = if (isSystem) glyphFor(activityInfo.packageName, activityInfo.name) else null,
          updatedAt = appInfo.sourceDir?.let { File(it).lastModified() } ?: 0L,
        )
      }
      .distinctBy { it.key }
      .sortedBy { it.label.lowercase(Locale.getDefault()) }
      .toList()
  }

  /** Which of Goat's own icons suits this system app, if any. */
  private fun glyphFor(packageName: String, activityName: String): GoatGlyph? {
    val activity = activityName.lowercase()
    return when {
      packageName == "com.android.settings" -> GoatGlyph.SETTINGS.takeIf { activity.endsWith(".settings") }
      // Some phones keep the dialer and the contacts in one package.
      packageName in CONTACTS_APPS && ("contact" in activity || "people" in activity) -> GoatGlyph.CONTACTS
      packageName in PHONE_APPS -> GoatGlyph.PHONE
      packageName in CONTACTS_APPS -> GoatGlyph.CONTACTS
      packageName in MESSAGE_APPS -> GoatGlyph.MESSAGES
      packageName in CAMERA_APPS -> GoatGlyph.CAMERA
      packageName in FILE_APPS -> GoatGlyph.FILES
      packageName in GALLERY_APPS -> GoatGlyph.GALLERY
      else -> null
    }
  }

  private fun classifyApp(
    packageName: String,
    label: String,
    appInfo: ApplicationInfo,
  ): AppCategory {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      when (appInfo.category) {
        ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
        ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_IMAGE,
        -> return AppCategory.MEDIA
        ApplicationInfo.CATEGORY_PRODUCTIVITY,
        ApplicationInfo.CATEGORY_MAPS,
        ApplicationInfo.CATEGORY_NEWS,
        -> return AppCategory.TOOLS
      }
    }
    val token = "${packageName.lowercase()} ${label.lowercase()}"
    return when {
      listOf("game", "playgames", "clash", "pubg", "roblox", "minecraft", "chess", "candy")
        .any { token.contains(it) } -> AppCategory.GAMES
      listOf("whatsapp", "telegram", "instagram", "facebook", "snap", "tiktok", "twitter", "x.", "discord", "reddit", "messenger", "signal", "sms", "mms", "dialer", "contacts", "phone", "message")
        .any { token.contains(it) } -> AppCategory.SOCIAL
      listOf("youtube", "spotify", "netflix", "music", "audio", "video", "gallery", "photos", "camera", "podcast", "vlc", "twitch", "movie")
        .any { token.contains(it) } -> AppCategory.MEDIA
      else -> AppCategory.TOOLS
    }
  }

  suspend fun loadAppIcon(app: AppEntry, sizePx: Int = 144): Bitmap? = withContext(Dispatchers.IO) {
    val cacheKey = "${app.key}@$sizePx#${app.iconTag}#${app.updatedAt}"
    iconCache.get(cacheKey)?.let { return@withContext it }

    var bitmap = sourceIcon(app, sizePx) ?: run {
      val drawable = try {
        packageManager.getActivityIcon(ComponentName(app.packageName, app.activityName))
      } catch (_: Exception) {
        try {
          packageManager.getApplicationIcon(app.packageName)
        } catch (_: Exception) {
          return@withContext null
        }
      }
      drawableToBitmap(drawable, sizePx)
    }

    if (app.iconTag == IconSource.MONO) {
      bitmap = recolor(bitmap, null)
    } else if (app.iconTag.startsWith(IconSource.TINT)) {
      val tint = app.iconTag.substringAfterLast(':').toLongOrNull()
      if (tint != null) bitmap = recolor(bitmap, tint.toInt())
    }
    iconCache.put(cacheKey, bitmap)
    bitmap
  }

  /** The icon from the chosen pack or mod, if it has one for this app. */
  private fun sourceIcon(app: AppEntry, sizePx: Int): Bitmap? = runCatching {
    when {
      app.iconTag.startsWith(IconSource.PACK) -> iconPacks
        .drawable(app.iconTag.removePrefix(IconSource.PACK), app.packageName, app.activityName)
        ?.let { drawableToBitmap(it, sizePx) }
      app.iconTag.startsWith(IconSource.MOD) -> themeMods
        .iconFile(app.iconTag.removePrefix(IconSource.MOD), app.packageName)
        ?.let { decodeScaled(it, sizePx) }
      else -> null
    }
  }.getOrNull()

  private fun decodeScaled(file: File, sizePx: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= sizePx) sample *= 2
    val decoded = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
      ?: return null
    return Bitmap.createScaledBitmap(decoded, sizePx, sizePx, true)
  }

  /** Grey icons, optionally washed with the theme's colour. */
  private fun recolor(source: Bitmap, tint: Int?): Bitmap {
    val matrix = ColorMatrix().apply { setSaturation(0f) }
    if (tint != null) {
      val scale = ColorMatrix()
      // Lift the tint a little so dark icons stay readable.
      scale.setScale(
        0.35f + Color.red(tint) / 255f * 0.75f,
        0.35f + Color.green(tint) / 255f * 0.75f,
        0.35f + Color.blue(tint) / 255f * 0.75f,
        1f,
      )
      matrix.postConcat(scale)
    }
    val result = createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) }
    Canvas(result).drawBitmap(source, 0f, 0f, paint)
    return result
  }

  /** The app that opens for this intent, so the dock can wear its pack icon. */
  fun defaultAppFor(intent: Intent, apps: List<AppEntry>): AppEntry? {
    val pkg = runCatching {
      packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }.getOrNull() ?: return null
    return apps.firstOrNull { it.packageName == pkg }
  }

  /**
   * A full square of artwork. Adaptive icons are painted layer by layer, so the
   * phone's own circle mask does not end up floating inside Goat's glass tile.
   */
  private fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
    val bitmap = createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
      // The layers are drawn oversized; only the middle two thirds are meant to show.
      val extra = targetSize / 4
      listOfNotNull(drawable.background, drawable.foreground).forEach {
        it.setBounds(-extra, -extra, targetSize + extra, targetSize + extra)
        it.draw(canvas)
      }
    } else {
      drawable.setBounds(0, 0, targetSize, targetSize)
      drawable.draw(canvas)
    }
    return bitmap
  }

  fun launchApp(app: AppEntry): Boolean {
    return try {
      val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = ComponentName(app.packageName, app.activityName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
      }
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      val fallback = packageManager.getLaunchIntentForPackage(app.packageName)
      if (fallback != null) {
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }.isSuccess
      } else {
        false
      }
    }
  }

  fun openAppInfo(packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun requestUninstall(packageName: String) {
    val intent = Intent(Intent.ACTION_DELETE).apply {
      data = Uri.fromParts("package", packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }

  fun launchDialer(): Boolean {
    val intent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return startSafely(intent)
  }

  fun launchMessages(): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return startSafely(intent)
  }

  fun launchCamera(): Boolean {
    val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return startSafely(intent)
  }

  fun launchWebSearch(query: String? = null): Boolean {
    if (!query.isNullOrBlank()) {
      val webSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
        putExtra("query", query)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (startSafely(webSearch)) return true
      val browser = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return startSafely(browser)
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return startSafely(intent)
  }

  fun launchVoiceSearch(): Boolean {
    val voiceIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
      action = "android.speech.action.WEB_SEARCH"
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return startSafely(voiceIntent) || launchWebSearch()
  }

  @SuppressLint("WrongConstant")
  fun expandNotificationShade() {
    runCatching {
      val statusBarService = context.getSystemService("statusbar") ?: return
      val statusBarManager = Class.forName("android.app.StatusBarManager")
      val method = statusBarManager.getMethod("expandNotificationsPanel")
      method.invoke(statusBarService)
    }
  }

  fun isDefaultLauncher(): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      packageManager.resolveActivity(
        intent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
      )
    } else {
      @Suppress("DEPRECATION")
      packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    return resolveInfo?.activityInfo?.packageName == context.packageName
  }

  fun buildDefaultLauncherIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
      } else {
        Intent(Settings.ACTION_HOME_SETTINGS)
      }
    } else {
      Intent(Settings.ACTION_HOME_SETTINGS)
    }
  }

  fun getBatteryPercent(): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level >= 0 && scale > 0) (level * 100) / scale else -1
  }

  fun openClock(apps: List<AppEntry>): Boolean {
    if (startSafely(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
    val clock = findApp(apps, CLOCK_APPS, listOf("clock", "horloge"))
    return clock != null && launchApp(clock)
  }

  /** The phone's weather app, or a web forecast when it has none. */
  fun openWeather(apps: List<AppEntry>, city: String): Boolean {
    val weather = findApp(apps, WEATHER_APPS, listOf("weather", "météo", "meteo", "طقس"))
    if (weather != null && launchApp(weather)) return true
    return launchWebSearch("weather $city")
  }

  fun openCalendar(): Boolean = startSafely(
    Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  )

  fun openBatteryUsage(): Boolean =
    startSafely(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

  private fun findApp(apps: List<AppEntry>, known: List<String>, words: List<String>): AppEntry? =
    known.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
      ?: apps.firstOrNull { app ->
        words.any { app.label.contains(it, ignoreCase = true) || app.packageName.contains(it, ignoreCase = true) }
      }

  private fun startSafely(intent: Intent): Boolean {
    return try {
      context.startActivity(intent)
      true
    } catch (_: ActivityNotFoundException) {
      false
    } catch (_: Exception) {
      false
    }
  }
}

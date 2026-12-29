package com.example.data

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View

/** A widget another app offers. */
data class WidgetChoice(
  val info: AppWidgetProviderInfo,
  val label: String,
  val appName: String,
  val icon: Drawable?,
)

/**
 * Puts other apps' widgets on the Goat home screen. Android asks the user to
 * allow it the first time, and some widgets open their own setup screen.
 */
class WidgetHostController(
  private val activity: Activity,
  private val onAdded: (Int) -> Unit,
  private val onFailed: (String) -> Unit,
) {
  private val manager = AppWidgetManager.getInstance(activity)
  private val host = AppWidgetHost(activity.applicationContext, HOST_ID)

  private var pendingId = AppWidgetManager.INVALID_APPWIDGET_ID

  fun startListening() {
    runCatching { host.startListening() }
  }

  fun stopListening() {
    runCatching { host.stopListening() }
  }

  fun choices(): List<WidgetChoice> {
    val packages = activity.packageManager
    return runCatching { manager.installedProviders }.getOrDefault(emptyList())
      .map { info ->
        val appName = runCatching {
          packages.getApplicationInfo(info.provider.packageName, 0).loadLabel(packages).toString()
        }.getOrDefault(info.provider.packageName)
        WidgetChoice(
          info = info,
          label = info.loadLabel(packages),
          appName = appName,
          icon = runCatching { info.loadIcon(activity, 0) }.getOrNull(),
        )
      }
      .sortedWith(compareBy({ it.appName.lowercase() }, { it.label.lowercase() }))
  }

  fun add(info: AppWidgetProviderInfo) {
    discardPending()
    pendingId = host.allocateAppWidgetId()
    if (manager.bindAppWidgetIdIfAllowed(pendingId, info.profile, info.provider, null)) {
      configure()
      return
    }
    val ask = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
      .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingId)
      .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
      .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
    try {
      @Suppress("DEPRECATION")
      activity.startActivityForResult(ask, REQUEST_BIND)
    } catch (_: ActivityNotFoundException) {
      fail("This phone does not allow adding that widget")
    }
  }

  /** Returns true when the result belonged to adding a widget. */
  fun handleResult(requestCode: Int, resultCode: Int): Boolean {
    if (requestCode != REQUEST_BIND && requestCode != REQUEST_CONFIGURE) return false
    if (pendingId == AppWidgetManager.INVALID_APPWIDGET_ID) return true
    when {
      resultCode != Activity.RESULT_OK -> discardPending()
      requestCode == REQUEST_BIND -> configure()
      else -> finish()
    }
    return true
  }

  private fun configure() {
    val info = manager.getAppWidgetInfo(pendingId)
    if (info?.configure == null) {
      finish()
      return
    }
    try {
      host.startAppWidgetConfigureActivityForResult(activity, pendingId, 0, REQUEST_CONFIGURE, null)
    } catch (_: Exception) {
      // Some setup screens are private to their app; the widget still works without.
      finish()
    }
  }

  private fun finish() {
    val id = pendingId
    pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
    onAdded(id)
  }

  private fun fail(message: String) {
    discardPending()
    onFailed(message)
  }

  private fun discardPending() {
    if (pendingId != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pendingId)
    pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
  }

  fun remove(id: Int) {
    runCatching { host.deleteAppWidgetId(id) }
  }

  fun label(id: Int): String? = manager.getAppWidgetInfo(id)?.loadLabel(activity.packageManager)

  /** The live widget, or null when its app is gone. */
  fun createView(id: Int): View? {
    val info = manager.getAppWidgetInfo(id) ?: return null
    return runCatching { host.createView(activity, id, info) }.getOrNull()
  }

  /** Tells the widget how much room it has, so it can pick a fitting layout. */
  fun resize(id: Int, widthDp: Int, heightDp: Int) {
    runCatching {
      val options = Bundle(manager.getAppWidgetOptions(id)).apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
      }
      manager.updateAppWidgetOptions(id, options)
    }
  }

  private companion object {
    const val HOST_ID = 7421
    const val REQUEST_BIND = 4201
    const val REQUEST_CONFIGURE = 4202
  }
}

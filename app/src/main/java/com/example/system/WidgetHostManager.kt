package com.example.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.SizeF

data class AvailableWidgetInfo(
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val packageName: String,
    val previewDrawable: Drawable?,
    val minWidthDp: Int,
    val minHeightDp: Int
)

class WidgetHostManager(private val context: Context) {
    companion object {
        private const val HOST_ID = 14406
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)
    private var listening = false

    fun startListening() {
        if (!listening) {
            runCatching {
                appWidgetHost.startListening()
                listening = true
            }
        }
    }

    fun stopListening() {
        if (listening) {
            runCatching {
                appWidgetHost.stopListening()
                listening = false
            }
        }
    }

    fun loadAvailableWidgets(): List<AvailableWidgetInfo> {
        val pm = context.packageManager
        val density = context.resources.displayMetrics.density
        return appWidgetManager.installedProviders.map { info ->
            val label = runCatching { info.loadLabel(pm) }.getOrDefault(info.provider.shortClassName)
            val preview = runCatching {
                info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0)
            }.getOrNull()
            AvailableWidgetInfo(
                providerInfo = info,
                label = label,
                packageName = info.provider.packageName,
                previewDrawable = preview,
                minWidthDp = (info.minWidth / density).toInt().coerceAtLeast(110),
                minHeightDp = (info.minHeight / density).toInt().coerceAtLeast(70)
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId >= 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        }
    }

    fun tryBindWidget(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
        }
    }

    fun createConfigureIntentIfNeeded(appWidgetId: Int, info: AppWidgetProviderInfo): Intent? {
        val config = info.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = config
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun createHostView(appWidgetId: Int, widthDp: Int, heightDp: Int): AppWidgetHostView? {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            val view = appWidgetHost.createView(context, appWidgetId, info)
            view.setAppWidget(appWidgetId, info)
            updateWidgetSize(view, widthDp, heightDp)
            view
        }.getOrNull()
    }

    fun updateWidgetSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetSize(
                    Bundle(),
                    listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(null, widthDp, heightDp, widthDp, heightDp)
            }
        }
    }
}

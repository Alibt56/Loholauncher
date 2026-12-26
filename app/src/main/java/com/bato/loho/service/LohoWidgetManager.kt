package com.bato.loho.service

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class LohoWidgetManager(private val context: Context) {
    companion object {
        const val HOST_ID = 1024
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context.applicationContext)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, HOST_ID)

    fun startListening() {
        try { appWidgetHost.startListening() } catch (_: Exception) {}
    }

    fun stopListening() {
        try { appWidgetHost.stopListening() } catch (_: Exception) {}
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        try { appWidgetHost.deleteAppWidgetId(appWidgetId) } catch (_: Exception) {}
    }

    fun getInstalledWidgets(): List<AppWidgetProviderInfo> {
        return try {
            appWidgetManager.installedProviders.sortedBy {
                try { it.loadLabel(context.packageManager).lowercase() } catch (_: Exception) { "" }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun createHostView(ctx: Context, appWidgetId: Int): AppWidgetHostView? {
        return try {
            val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
            val view = appWidgetHost.createView(ctx.applicationContext, appWidgetId, info)
            view.setAppWidget(appWidgetId, info)
            view.updateAppWidgetOptions(Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 360)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)
            })
            view
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun LohoRealWidgetCard(
    appWidgetId: Int,
    widgetManager: LohoWidgetManager,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(0.10f))
            .border(0.6.dp, Color.White.copy(0.22f), RoundedCornerShape(22.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                val view = widgetManager.createHostView(ctx, appWidgetId)
                if (view != null) {
                    (view.parent as? ViewGroup)?.removeView(view)
                    view
                } else {
                    android.widget.FrameLayout(ctx)
                }
            },
            modifier = Modifier.fillMaxSize().padding(6.dp)
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(0.65f))
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Kaldır", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

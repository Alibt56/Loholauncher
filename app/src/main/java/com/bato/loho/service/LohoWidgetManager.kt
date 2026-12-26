package com.bato.loho.service

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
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
import androidx.compose.runtime.remember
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

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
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
                it.loadLabel(context.packageManager).lowercase()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun createHostView(appWidgetId: Int): AppWidgetHostView? {
        return try {
            val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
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
    val hostView = remember(appWidgetId) { widgetManager.createHostView(appWidgetId) }
    if (hostView != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(0.10f))
                .border(0.6.dp, Color.White.copy(0.22f), RoundedCornerShape(22.dp))
        ) {
            AndroidView(
                factory = { hostView },
                modifier = Modifier.fillMaxSize().padding(6.dp)
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(0.6f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Kaldır", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

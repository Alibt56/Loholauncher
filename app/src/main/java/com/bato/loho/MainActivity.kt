package com.bato.loho

import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.TrafficStats
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.bato.loho.data.LohoIconPackManager
import com.bato.loho.data.LohoStorage
import com.bato.loho.data.SavedHomeItem
import com.bato.loho.data.WeatherData
import com.bato.loho.data.WeatherService
import com.bato.loho.service.LohoAccessibilityService
import com.bato.loho.service.LohoRealWidgetCard
import com.bato.loho.service.LohoWidgetManager
import com.bato.loho.service.NotificationRepository
import com.bato.loho.ui.LohoAnimatedPageIndicator
import com.bato.loho.ui.LohoAodScreen
import com.bato.loho.ui.LohoCalendarAppV2
import com.bato.loho.ui.LohoClockAppV2
import com.bato.loho.ui.LohoClockWidget
import com.bato.loho.ui.LohoEdgeLightingOverlay
import com.bato.loho.ui.LohoFileManagerAppV2
import com.bato.loho.ui.LohoFolderDialog
import com.bato.loho.ui.LohoFolderMiniPreview
import com.bato.loho.ui.LohoGameModePanel
import com.bato.loho.ui.LohoMediaControlBar
import com.bato.loho.ui.LohoNotificationCenterPanel
import com.bato.loho.ui.LohoOnboardingScreen
import com.bato.loho.ui.LohoSettingsV2Screen
import com.bato.loho.ui.LohoSmartPanelOverlay
import com.bato.loho.ui.LohoSpringBox
import com.bato.loho.ui.LohoUniversalSearchOverlay
import com.bato.loho.ui.LohoVerticalCapsuleSlider
import com.bato.loho.ui.LohoWeatherAppV2
import com.bato.loho.ui.LohoZeroScreen
import com.bato.loho.ui.getLohoIconShape
import com.bato.loho.ui.getLohoThemeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

data class AppInfo(val label: String, val packageName: String, val icon: ImageBitmap)

data class HomeItem(
    val id: String,
    val title: String,
    val packageName: String? = null,
    val isFolder: Boolean = false,
    val folderApps: List<String> = emptyList(),
    val pageIndex: Int = 0,
    val cellIndex: Int = -1
)

data class QuickTileData(val id: String, val title: String, val icon: ImageVector, val activeColor: Color)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LohoLauncherRoot(activity = this)
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LohoLauncherRoot(activity: FragmentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = remember { LohoStorage(context) }
    val widgetManager = remember { LohoWidgetManager(context) }
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(LocalDensity.current) { configuration.screenWidthDp.dp.toPx() }

    DisposableEffect(widgetManager) {
        widgetManager.startListening()
        onDispose { widgetManager.stopListening() }
    }

    var onboardingDone by remember { mutableStateOf(storage.onboardingDone) }
    var iconPackPkg by remember { mutableStateOf(storage.iconPackPkg) }
    var drawerHorizontal by remember { mutableStateOf(storage.drawerHorizontal) }
    var widgetIds by remember { mutableStateOf(storage.savedWidgetIds.mapNotNull { it.toIntOrNull() }) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showPinchMenu by remember { mutableStateOf(false) }
    var showIconStyleQuickDialog by remember { mutableStateOf(false) }
    var pendingWidgetId by remember { mutableStateOf<Int?>(null) }

    val widgetBindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val id = pendingWidgetId
        if (res.resultCode == Activity.RESULT_OK && id != null) {
            val updated = (widgetIds + id).distinct()
            widgetIds = updated
            storage.savedWidgetIds = updated.map { it.toString() }.toSet()
            Toast.makeText(context, "Widget ana ekrana eklendi!", Toast.LENGTH_SHORT).show()
        } else if (id != null) {
            widgetManager.deleteWidgetId(id)
        }
        pendingWidgetId = null
    }

    val exportFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(storage.exportBackupJson().toByteArray()) }
                Toast.makeText(context, "Yedek .loho dosyası olarak kaydedildi!", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(context, "Kaydetme hatası", Toast.LENGTH_SHORT).show() }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        WallpaperManager.getInstance(context).setBitmap(bmp)
                        storage.wallpaperPreset = 0
                        Toast.makeText(context, "Duvar kağıdı uygulandı!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) { Toast.makeText(context, "Duvar kağıdı uygulanamadı", Toast.LENGTH_SHORT).show() }
        }
    }

    val liveNotifications by NotificationRepository.notifications.collectAsState()
    val badgeCounts by NotificationRepository.badgeCounts.collectAsState()

    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    val appMap by remember { derivedStateOf { installedApps.associateBy { it.packageName } } }
    var weatherData by remember { mutableStateOf(WeatherData()) }

    var showDrawer by remember { mutableStateOf(false) }
    var showUniversalSearch by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showHiddenVault by remember { mutableStateOf(false) }
    var activeBuiltInApp by remember { mutableStateOf<String?>(null) }

    var pageCount by remember { mutableStateOf(3) }
    var homeItems by remember { mutableStateOf<List<HomeItem>>(emptyList()) }
    var dockSlots by remember { mutableStateOf(storage.loadDockSlots()) }
    var customLabels by remember { mutableStateOf(storage.loadCustomLabels()) }
    var lockedApps by remember { mutableStateOf(storage.lockedApps) }
    var hiddenApps by remember { mutableStateOf(storage.hiddenApps) }

    var selectedItemForMenu by remember { mutableStateOf<HomeItem?>(null) }
    var renameTargetPkg by remember { mutableStateOf<String?>(null) }
    var dockEditIndex by remember { mutableStateOf<Int?>(null) }
    var openFolderId by remember { mutableStateOf<String?>(null) }

    var showClockWidget by remember { mutableStateOf(true) }
    var showSearchWidget by remember { mutableStateOf(true) }

    var iconCornerRadius by remember { mutableStateOf(storage.iconCornerRadius) }
    var iconSizeDp by remember { mutableStateOf(storage.iconSizeDp) }
    var iconShapeName by remember { mutableStateOf(storage.iconShape) }
    var hideLabels by remember { mutableStateOf(storage.hideLabels) }
    var gridColumns by remember { mutableStateOf(storage.gridColumns) }
    var wallpaperPreset by remember { mutableStateOf(storage.wallpaperPreset) }
    var overlayAlpha by remember { mutableStateOf(storage.overlayAlpha) }
    var fontScale by remember { mutableStateOf(storage.fontScale) }
    var pageTransition by remember { mutableStateOf(storage.pageTransition) }
    var clockStyle by remember { mutableStateOf(storage.clockStyle) }
    var themeMode by remember { mutableStateOf(storage.themeMode) }
    var showFpsOverlay by remember { mutableStateOf(storage.showFpsOverlay) }
    var accentColorHex by remember { mutableStateOf(storage.accentColorHex) }
    var badgeStyle by remember { mutableStateOf(storage.badgeStyle) }
    var badgeColorHex by remember { mutableStateOf(storage.badgeColorHex) }
    var showNetSpeed by remember { mutableStateOf(storage.showNetSpeed) }

    var smartPanelEnabled by remember { mutableStateOf(storage.smartPanelEnabled) }
    var smartPanelSide by remember { mutableStateOf(storage.smartPanelSide) }
    var edgeLightingEnabled by remember { mutableStateOf(storage.edgeLightingEnabled) }
    var edgeLightingColorHex by remember { mutableStateOf(storage.edgeLightingColorHex) }
    var zeroScreenEnabled by remember { mutableStateOf(storage.zeroScreenEnabled) }
    var lockDesktop by remember { mutableStateOf(storage.lockDesktop) }
    var doubleTapAction by remember { mutableStateOf(storage.doubleTapAction) }
    var swipeUpAction by remember { mutableStateOf(storage.swipeUpAction) }
    var swipeDownAction by remember { mutableStateOf(storage.swipeDownAction) }

    fun syncAdvancedSettings() {
        smartPanelEnabled = storage.smartPanelEnabled; smartPanelSide = storage.smartPanelSide
        edgeLightingEnabled = storage.edgeLightingEnabled; edgeLightingColorHex = storage.edgeLightingColorHex
        zeroScreenEnabled = storage.zeroScreenEnabled; lockDesktop = storage.lockDesktop
        drawerHorizontal = storage.drawerHorizontal; doubleTapAction = storage.doubleTapAction
        swipeUpAction = storage.swipeUpAction; swipeDownAction = storage.swipeDownAction
    }

    val importFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (storage.importBackupJson(json)) {
                    iconCornerRadius = storage.iconCornerRadius; iconSizeDp = storage.iconSizeDp
                    iconShapeName = storage.iconShape; iconPackPkg = storage.iconPackPkg
                    gridColumns = storage.gridColumns; wallpaperPreset = storage.wallpaperPreset
                    overlayAlpha = storage.overlayAlpha; pageTransition = storage.pageTransition
                    clockStyle = storage.clockStyle; themeMode = storage.themeMode
                    accentColorHex = storage.accentColorHex; badgeStyle = storage.badgeStyle
                    badgeColorHex = storage.badgeColorHex; dockSlots = storage.loadDockSlots()
                    customLabels = storage.loadCustomLabels(); syncAdvancedSettings()
                    Toast.makeText(context, "Yedek dosyadan geri yüklendi!", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(context, "Geçersiz .loho dosyası", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(context, "Dosya okunamadı", Toast.LENGTH_SHORT).show() }
        }
    }

    val themeColors = remember(themeMode) { getLohoThemeColors(themeMode) }
    val activeIconShape = remember(iconShapeName, iconCornerRadius) { getLohoIconShape(iconShapeName, iconCornerRadius) }
    val accentColor = Color(accentColorHex)

    fun getAppLabel(pkg: String): String = customLabels[pkg] ?: appMap[pkg]?.label ?: pkg

    fun nextFreeCell(page: Int, items: List<HomeItem>, cols: Int, rows: Int = 5): Int {
        val total = cols * rows
        val start = if (page == 0) 4 else 0
        val occupied = items.filter { it.pageIndex == page }.map { it.cellIndex }.toSet()
        for (c in start until total) {
            if (c !in occupied) return c
        }
        return start
    }

    fun normalizeCells(items: List<HomeItem>, cols: Int): List<HomeItem> {
        val result = mutableListOf<HomeItem>()
        items.forEach { item ->
            val minCell = if (item.pageIndex == 0) 4 else 0
            val cell = if (item.cellIndex >= minCell && result.none { it.pageIndex == item.pageIndex && it.cellIndex == item.cellIndex }) {
                item.cellIndex
            } else {
                nextFreeCell(item.pageIndex, result, cols)
            }
            result.add(item.copy(cellIndex = cell))
        }
        return result
    }

    fun updateAndSaveHomeItems(newItems: List<HomeItem>) {
        homeItems = newItems
        storage.saveHomeItems(newItems.map { SavedHomeItem(it.id, it.title, it.packageName, it.isFolder, it.folderApps, it.pageIndex, it.cellIndex) })
    }

    val allQuickTiles = remember {
        listOf(
            QuickTileData("wifi", "Wi-Fi", Icons.Rounded.Wifi, Color(0xFF0A84FF)),
            QuickTileData("bt", "Bluetooth", Icons.Rounded.Bluetooth, Color(0xFF0A84FF)),
            QuickTileData("data", "Mobil Veri", Icons.Rounded.NetworkCell, Color(0xFF30D158)),
            QuickTileData("airplane", "Uçak Modu", Icons.Rounded.AirplanemodeActive, Color(0xFFFF9F0A)),
            QuickTileData("flash", "Fener", Icons.Rounded.FlashlightOn, Color(0xFFFFD60A)),
            QuickTileData("game", "Oyun Modu", Icons.Rounded.SportsEsports, Color(0xFF0A84FF)),
            QuickTileData("aod", "AOD Ekran", Icons.Rounded.NightlightRound, Color(0xFF5E5CE6)),
            QuickTileData("dnd", "Rahatsız Etme", Icons.Rounded.Bedtime, Color(0xFF5E5CE6)),
            QuickTileData("rotate", "Döndürme", Icons.Rounded.ScreenRotation, Color(0xFF0A84FF)),
            QuickTileData("location", "Konum", Icons.Rounded.LocationOn, Color(0xFF30D158)),
            QuickTileData("dark", "Karanlık Mod", Icons.Rounded.DarkMode, Color(0xFF5E5CE6)),
            QuickTileData("hotspot", "Hotspot", Icons.Rounded.WifiTethering, Color(0xFF30D158)),
            QuickTileData("calc", "Hesap Mak.", Icons.Rounded.Calculate, Color(0xFF636366))
        )
    }
    var visibleTileIds by remember { mutableStateOf(allQuickTiles.take(9).map { it.id }.toSet()) }
    var tileStates by remember { mutableStateOf(mapOf("wifi" to true, "data" to true, "rotate" to true, "location" to true, "dark" to true)) }
    var brightnessLevel by remember { mutableStateOf(0.75f) }
    var volumeLevel by remember { mutableStateOf(0.65f) }

    var currentHour by remember { mutableStateOf("20") }
    var currentMin by remember { mutableStateOf("13") }
    var currentDateShort by remember { mutableStateOf("26 Ara, Cmt") }
    var batteryPct by remember { mutableStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var netSpeedText by remember { mutableStateOf("0 KB/s") }
    var dynamicPillExpanded by remember { mutableStateOf(false) }

    val totalPagerPages = if (zeroScreenEnabled) pageCount + 1 else pageCount
    val pagerState = rememberPagerState(initialPage = if (zeroScreenEnabled) 1 else 0, pageCount = { totalPagerPages.coerceAtLeast(1) })

    fun openAppWithLockCheck(pkg: String) {
        if (pkg in lockedApps) authenticateBiometric(activity, onSuccess = { launchApp(context, pkg) })
        else launchApp(context, pkg)
    }

    fun runGestureAction(action: String) {
        when (action) {
            "Ekranı Kilitle" -> {
                if (!LohoAccessibilityService.lockScreen()) {
                    Toast.makeText(context, "Çift tıkla kilit için Loho Ekran Kilidi iznini açın", Toast.LENGTH_LONG).show()
                    openIntentSafe(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
            "Arama" -> { showControlCenter = false; showNotifications = false; showUniversalSearch = true }
            "Bildirimler" -> { showControlCenter = false; showNotifications = true }
            "Hızlı Panel" -> { showNotifications = false; showControlCenter = true }
            "Çekmece" -> { showControlCenter = false; showNotifications = false; showDrawer = true }
            "AOD" -> activeBuiltInApp = "aod"
            "Fener" -> tileStates = tileStates + ("flash" to toggleFlashlight(context, tileStates["flash"] != true))
        }
    }

    LaunchedEffect(iconPackPkg) {
        val loaded = withContext(Dispatchers.IO) { loadInstalledApps(context, iconPackPkg) }
        installedApps = loaded
        if (homeItems.isEmpty()) {
            val saved = storage.loadHomeItems()
            if (saved.isNotEmpty()) {
                homeItems = normalizeCells(saved.map { HomeItem(it.id, it.title, it.packageName, it.isFolder, it.folderApps, it.pageIndex, it.cellIndex) }, gridColumns)
            } else if (loaded.isNotEmpty()) {
                val initial = loaded.take(8).mapIndexed { i, app -> HomeItem(app.packageName, app.label, app.packageName, pageIndex = 0, cellIndex = 4 + i) }
                updateAndSaveHomeItems(initial)
            }
        }
    }

    DisposableEffect(context, iconPackPkg) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                scope.launch { installedApps = withContext(Dispatchers.IO) { loadInstalledApps(context, iconPackPkg) } }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose { try { context.unregisterReceiver(receiver) } catch (_: Exception) {} }
    }

    LaunchedEffect(showNetSpeed) {
        if (showNetSpeed) {
            var lastRx = TrafficStats.getTotalRxBytes()
            while (showNetSpeed) {
                delay(2000)
                val nowRx = TrafficStats.getTotalRxBytes()
                val diffKb = ((nowRx - lastRx).coerceAtLeast(0L) / 2048L)
                netSpeedText = if (diffKb >= 1024) String.format("%.1f MB/s", diffKb / 1024f) else "$diffKb KB/s"
                lastRx = nowRx
            }
        }
    }

    LaunchedEffect(Unit) {
        weatherData = WeatherService.fetchIstanbulWeather()
        while (true) {
            val now = Date()
            currentHour = SimpleDateFormat("HH", Locale("tr")).format(now)
            currentMin = SimpleDateFormat("mm", Locale("tr")).format(now)
            currentDateShort = SimpleDateFormat("d MMM, EEE", Locale("tr")).format(now)
            batteryPct = getBatteryPercentage(context)
            isCharging = isDeviceCharging(context)
            delay(10000)
        }
    }

    if (!onboardingDone) {
        LohoOnboardingScreen(
            context = context, initialTheme = themeMode, initialGrid = gridColumns,
            onSelectTheme = { themeMode = it; storage.themeMode = it },
            onSelectGrid = { gridColumns = it; storage.gridColumns = it },
            onComplete = { onboardingDone = true; storage.onboardingDone = true }
        )
        return
    }

    val wallpaperBrush = when (wallpaperPreset) {
        1 -> Brush.verticalGradient(listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF1F1C2C), Color(0xFF928DAB)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF232526), Color(0xFF414345)))
        4 -> Brush.verticalGradient(listOf(Color(0xFF000428), Color(0xFF004E92)))
        5 -> Brush.verticalGradient(listOf(Color(0xFF4A00E0), Color(0xFF8E2DE2)))
        6 -> Brush.verticalGradient(listOf(Color(0xFF093028), Color(0xFF237A57)))
        7 -> Brush.verticalGradient(listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFFFFAF7B)))
        8 -> Brush.verticalGradient(listOf(Color(0xFF141E30), Color(0xFF243B55)))
        9 -> Brush.verticalGradient(listOf(Color(0xFF200122), Color(0xFF6F0000)))
        else -> Brush.verticalGradient(listOf(Color.Black.copy(alpha = overlayAlpha), Color.Black.copy(alpha = overlayAlpha)))
    }

    val blurHome = showControlCenter || showNotifications || showDrawer || showUniversalSearch || selectedItemForMenu != null
    val pinchScale by animateFloatAsState(targetValue = if (showPinchMenu) 0.74f else 1f, label = "pinch_scale")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpaperBrush)
            // İki Parmakla Ekranı Kıstırma (Pinch-to-Zoom)
            .pointerInput(activeBuiltInApp, showSettings, showDrawer) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size >= 2) {
                            val zoom = event.calculateZoom()
                            if (zoom < 0.88f && activeBuiltInApp == null && !showSettings && !showDrawer) {
                                showPinchMenu = true
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(doubleTapAction, activeBuiltInApp, showSettings, showPinchMenu) {
                detectTapGestures(
                    onTap = { if (showPinchMenu) showPinchMenu = false },
                    onDoubleTap = {
                        if (!showPinchMenu && activeBuiltInApp == null && !showSettings && !showDrawer && !showControlCenter && !showNotifications) {
                            runGestureAction(doubleTapAction)
                        }
                    }
                )
            }
            .pointerInput(screenWidthPx, swipeUpAction, swipeDownAction, showPinchMenu) {
                var startX = 0f
                detectVerticalDragGestures(
                    onDragStart = { offset -> startX = offset.x },
                    onVerticalDrag = { _, dragAmount ->
                        if (!showPinchMenu && activeBuiltInApp == null && !showSettings && selectedItemForMenu == null && !showUniversalSearch) {
                            if (dragAmount > 30 && !showDrawer) {
                                if (startX < screenWidthPx * 0.35f) { showControlCenter = false; showNotifications = true }
                                else if (startX > screenWidthPx * 0.65f) { showNotifications = false; showControlCenter = true }
                                else runGestureAction(swipeDownAction)
                            } else if (dragAmount < -30) runGestureAction(swipeUpAction)
                        }
                    }
                )
            }
    ) {
        Box(modifier = Modifier.fillMaxSize().blur(if (blurHome) 16.dp else 0.dp)) {
            // 1. Üst Durum Çubuğu + Dinamik Kapsül
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showControlCenter = false; showNotifications = true }.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$currentHour:$currentMin", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (showNetSpeed) { Spacer(Modifier.width(6.dp)); Text(netSpeedText, color = Color(0xFF64D2FF), fontSize = 10.sp) }
                    if (showFpsOverlay) { Spacer(Modifier.width(5.dp)); Text("120", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }

                val latestNotif = liveNotifications.firstOrNull()
                Surface(
                    color = Color.Black.copy(0.88f), shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.animateContentSize().border(0.6.dp, if (isCharging) Color(0xFF30D158) else accentColor.copy(0.6f), RoundedCornerShape(22.dp)).clickable { dynamicPillExpanded = !dynamicPillExpanded }
                ) {
                    Row(modifier = Modifier.padding(horizontal = if (dynamicPillExpanded) 16.dp else 10.dp, vertical = if (dynamicPillExpanded) 7.dp else 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(when { isCharging -> Icons.Rounded.BatteryChargingFull; latestNotif != null -> Icons.Rounded.NotificationsActive; else -> Icons.Rounded.Bolt }, null, tint = if (isCharging) Color(0xFF30D158) else accentColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = when {
                                isCharging -> "Şarj Oluyor • %$batteryPct"
                                dynamicPillExpanded && latestNotif != null -> "${latestNotif.title}: ${latestNotif.text}"
                                latestNotif != null -> "${liveNotifications.size} Bildirim"
                                else -> "${weatherData.currentTemp}° • %$batteryPct"
                            },
                            color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = if (dynamicPillExpanded) 180.dp else 125.dp)
                        )
                    }
                }

                Row(modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showNotifications = false; showControlCenter = true }.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (tileStates["wifi"] == true) Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("%$batteryPct", color = if (isCharging) Color(0xFF30D158) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }

            // 2. Ana Ekran Sayfaları (Kıstırma Modunda Küçülür + Serbest Hücreli Izgara)
            Column(
                modifier = Modifier.fillMaxSize().padding(top = 56.dp, bottom = 18.dp, start = 14.dp, end = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = pinchScale
                            scaleY = pinchScale
                            translationY = if (showPinchMenu) -45f else 0f
                        }
                        .then(
                            if (showPinchMenu) Modifier
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White.copy(0.10f))
                                .border(1.2.dp, Color.White.copy(0.35f), RoundedCornerShape(28.dp))
                                .padding(10.dp)
                            else Modifier
                        )
                ) { pagerIdx ->
                    if (zeroScreenEnabled && pagerIdx == 0) {
                        LohoZeroScreen(context, weatherData, batteryPct, accentColor, { activeBuiltInApp = it }, { showSettings = true })
                    } else {
                        val homePage = if (zeroScreenEnabled) pagerIdx - 1 else pagerIdx
                        val pageOffset = ((pagerState.currentPage - pagerIdx) + pagerState.currentPageOffsetFraction)
                        val pageItems = homeItems.filter { it.pageIndex == homePage && it.packageName !in hiddenApps }
                        val gridRows = 5

                        Column(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                when (pageTransition) {
                                    "Yakınlaştırma" -> { val s = 1f - (pageOffset.absoluteValue * 0.18f).coerceIn(0f, 0.25f); scaleX = s; scaleY = s; alpha = 1f - (pageOffset.absoluteValue * 0.4f).coerceIn(0f, 0.5f) }
                                    "Küp" -> { rotationY = pageOffset * -40f; cameraDistance = 12f * density }
                                    "Kart" -> { rotationZ = pageOffset * -6f; translationY = pageOffset.absoluteValue * 35f }
                                }
                            },
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (homePage == 0 && showClockWidget) {
                                LohoClockWidget(clockStyle, currentHour, currentMin, currentDateShort, weatherData.currentTemp, fontScale, { activeBuiltInApp = "clock" }, { activeBuiltInApp = "calendar" }, { activeBuiltInApp = "weather" })
                            }

                            if (homePage == 0 && showSearchWidget) {
                                Surface(color = Color.White.copy(0.16f), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().clickable { showUniversalSearch = true }) {
                                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Search, null, tint = accentColor, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text("Uygulama, ayar veya 45*12 ara...", color = Color.White.copy(0.75f), fontSize = 14.sp)
                                    }
                                }
                            }

                            if (homePage == 0 && widgetIds.isNotEmpty()) {
                                widgetIds.take(2).forEach { wId ->
                                    LohoRealWidgetCard(appWidgetId = wId, widgetManager = widgetManager) {
                                        widgetManager.deleteWidgetId(wId)
                                        val updated = widgetIds.filterNot { it == wId }
                                        widgetIds = updated
                                        storage.savedWidgetIds = updated.map { it.toString() }.toSet()
                                    }
                                }
                            }

                            // SERBEST HÜCRELİ IZGARA (Herhangi bir boş kareye sürükle-bırak)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                val cellW = maxWidth / gridColumns
                                val cellH = maxHeight / gridRows
                                val cellWPx = with(LocalDensity.current) { cellW.toPx() }
                                val cellHPx = with(LocalDensity.current) { cellH.toPx() }

                                // Sabit 4 Sistem İkonu (Sayfa 0, Hücre 0..3)
                                if (homePage == 0) {
                                    val builtIns = listOf(
                                        Triple("Ayarlar", Icons.Rounded.Settings, listOf(Color(0xFF636366), Color(0xFF3A3A3C))) to { showSettings = true },
                                        Triple("Dosyalar", Icons.Rounded.FolderOpen, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00))) to { activeBuiltInApp = "files" },
                                        Triple("Oyun Modu", Icons.Rounded.SportsEsports, listOf(accentColor, Color(0xFF0040DD))) to { activeBuiltInApp = "game" },
                                        Triple("Düzenle", Icons.Rounded.Widgets, listOf(Color(0xFF5856D6), Color(0xFF3634A3))) to { showPinchMenu = true }
                                    )
                                    builtIns.forEachIndexed { cIdx, (meta, action) ->
                                        Box(
                                            modifier = Modifier.offset(x = cellW * cIdx, y = 0.dp).size(cellW, cellH),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LohoCustomIcon(if (hideLabels) null else meta.first, meta.second, meta.third, iconSizeDp.dp, activeIconShape, action)
                                        }
                                    }
                                }

                                // Kullanıcı Uygulamaları & Klasörler (Serbest Hücrelerde)
                                pageItems.forEach { item ->
                                    val safeCell = item.cellIndex.coerceIn(if (homePage == 0) 4 else 0, (gridColumns * gridRows) - 1)
                                    val col = safeCell % gridColumns
                                    val row = safeCell / gridColumns

                                    key(item.id) {
                                        var isDragging by remember { mutableStateOf(false) }
                                        var dragX by remember { mutableStateOf(0f) }
                                        var dragY by remember { mutableStateOf(0f) }

                                        Box(
                                            modifier = Modifier
                                                .zIndex(if (isDragging) 10f else 1f)
                                                .offset(x = cellW * col, y = cellH * row)
                                                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                                                .size(cellW, cellH)
                                                .pointerInput(item.id, safeCell, gridColumns, lockDesktop, showPinchMenu) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            if (!showPinchMenu) {
                                                                isDragging = false
                                                                selectedItemForMenu = item
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            if (!lockDesktop && !showPinchMenu && (abs(dragAmount.x) > 3f || abs(dragAmount.y) > 3f)) {
                                                                isDragging = true
                                                                selectedItemForMenu = null
                                                                dragX += dragAmount.x
                                                                dragY += dragAmount.y
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            if (isDragging && !lockDesktop) {
                                                                val colShift = (dragX / cellWPx).roundToInt()
                                                                val rowShift = (dragY / cellHPx).roundToInt()
                                                                val targetCol = (col + colShift).coerceIn(0, gridColumns - 1)
                                                                val targetRow = (row + rowShift).coerceIn(0, gridRows - 1)
                                                                val targetCell = (targetRow * gridColumns) + targetCol
                                                                val minAllowed = if (homePage == 0) 4 else 0

                                                                if (targetCell >= minAllowed && targetCell != safeCell) {
                                                                    val occupant = homeItems.firstOrNull { it.pageIndex == homePage && it.cellIndex == targetCell }
                                                                    val updated = homeItems.map { h ->
                                                                        when (h.id) {
                                                                            item.id -> h.copy(cellIndex = targetCell)
                                                                            occupant?.id -> h.copy(cellIndex = safeCell)
                                                                            else -> h
                                                                        }
                                                                    }
                                                                    updateAndSaveHomeItems(updated)
                                                                }
                                                            }
                                                            isDragging = false; dragX = 0f; dragY = 0f
                                                        },
                                                        onDragCancel = { isDragging = false; dragX = 0f; dragY = 0f }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.isFolder) {
                                                LohoSpringBox(onClick = { if (!showPinchMenu) openFolderId = item.id }) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(2.dp)) {
                                                        LohoFolderMiniPreview(item.folderApps, { pkg -> appMap[pkg]?.icon }, iconSizeDp.dp, iconCornerRadius.dp)
                                                        if (!hideLabels) { Spacer(Modifier.height(4.dp)); Text(item.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                                    }
                                                }
                                            } else {
                                                val app = appMap[item.packageName]
                                                if (app != null) {
                                                    val badge = badgeCounts[app.packageName] ?: 0
                                                    LohoSpringBox(onClick = { if (!showPinchMenu) openAppWithLockCheck(app.packageName) }) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(2.dp)) {
                                                            Box {
                                                                Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(iconSizeDp.dp).clip(activeIconShape))
                                                                if (badge > 0 && badgeStyle != "Kapalı") {
                                                                    Box(modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(if (badgeStyle == "Nokta") 11.dp else 20.dp).clip(CircleShape).background(Color(badgeColorHex)), contentAlignment = Alignment.Center) {
                                                                        if (badgeStyle == "Sayı") Text(if (badge > 99) "99" else "$badge", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                                    }
                                                                }
                                                                if (app.packageName in lockedApps) {
                                                                    Box(modifier = Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(Color.Black.copy(0.75f)), contentAlignment = Alignment.Center) {
                                                                        Icon(Icons.Rounded.Lock, null, tint = Color(0xFFFFD60A), modifier = Modifier.size(11.dp))
                                                                    }
                                                                }
                                                            }
                                                            if (!hideLabels) { Spacer(Modifier.height(4.dp)); Text(getAppLabel(app.packageName), color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LohoAnimatedPageIndicator(pageCount = totalPagerPages, currentPage = pagerState.currentPage)

                // Alt Bar: Normal Modda Dock, Kıstırma Modunda XOS Düzenleme Barı
                if (showPinchMenu) {
                    Column(
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Sayfa Ekle / Sil + Saat & Arama Toggle Hapı
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.Black.copy(0.55f)).border(0.8.dp, Color.White.copy(0.22f), RoundedCornerShape(22.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { pageCount++; Toast.makeText(context, "Yeni sayfa eklendi ($pageCount)", Toast.LENGTH_SHORT).show() }) {
                                Icon(Icons.Rounded.Add, null, tint = Color(0xFF30D158), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp)); Text("Sayfa Ekle", color = Color.White, fontSize = 12.sp)
                            }
                            TextButton(onClick = { if (pageCount > 1) { pageCount--; Toast.makeText(context, "Sayfa silindi ($pageCount)", Toast.LENGTH_SHORT).show() } }) {
                                Icon(Icons.Rounded.Remove, null, tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp)); Text("Sayfa Sil", color = Color.White, fontSize = 12.sp)
                            }
                            TextButton(onClick = { showPinchMenu = false }) {
                                Text("Bitti", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        // XOS Alt Kıstırma Butonları: Duvar Kağıdı / Widgetlar / Simge Stili / Ayarlar
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PinchActionBtn(Icons.Rounded.Wallpaper, "Duvar Kağıdı") { showPinchMenu = false; galleryPicker.launch("image/*") }
                            PinchActionBtn(Icons.Rounded.Widgets, "Widgetlar") { showPinchMenu = false; showWidgetPicker = true }
                            PinchActionBtn(Icons.Rounded.GridView, "Simge Stili") { showIconStyleQuickDialog = true }
                            PinchActionBtn(Icons.Rounded.Settings, "Ayarlar") { showPinchMenu = false; showSettings = true }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                            .clip(RoundedCornerShape(30.dp)).background(Color.White.copy(0.18f))
                            .border(1.dp, Color.White.copy(0.28f), RoundedCornerShape(30.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockSlots.forEachIndexed { idx, slot ->
                            Box(
                                modifier = Modifier.clip(activeIconShape).combinedClickable(
                                    onClick = {
                                        when (slot) {
                                            "builtin:dial" -> openIntentSafe(context, Intent(Intent.ACTION_DIAL))
                                            "builtin:msg" -> openIntentSafe(context, Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) })
                                            "builtin:drawer" -> showDrawer = true
                                            "builtin:calc" -> activeBuiltInApp = "calc"
                                            else -> openAppWithLockCheck(slot)
                                        }
                                    },
                                    onLongClick = { if (!lockDesktop) dockEditIndex = idx else Toast.makeText(context, "Masaüstü kilitli", Toast.LENGTH_SHORT).show() }
                                )
                            ) {
                                when (slot) {
                                    "builtin:dial" -> DockIconBox(Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF1F9E42)), activeIconShape)
                                    "builtin:msg" -> DockIconBox(Icons.Rounded.ChatBubble, listOf(accentColor, Color(0xFF0051A8)), activeIconShape)
                                    "builtin:drawer" -> DockIconBox(Icons.Rounded.Apps, listOf(Color(0xFF5856D6), accentColor), activeIconShape)
                                    "builtin:calc" -> DockIconBox(Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)), activeIconShape)
                                    else -> {
                                        val dockApp = appMap[slot]
                                        if (dockApp != null) Image(bitmap = dockApp.icon, contentDescription = dockApp.label, modifier = Modifier.size(52.dp).clip(activeIconShape))
                                        else DockIconBox(Icons.Rounded.Apps, listOf(Color(0xFF5856D6), accentColor), activeIconShape)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        LohoEdgeLightingOverlay(edgeLightingEnabled, isCharging || liveNotifications.isNotEmpty(), edgeLightingColorHex)

        if (activeBuiltInApp == null && !showSettings && !showPinchMenu) {
            LohoSmartPanelOverlay(
                enabled = smartPanelEnabled, side = smartPanelSide, accentColor = accentColor,
                quickApps = installedApps.filter { it.packageName !in hiddenApps }.take(4).map { Triple(it.packageName, getAppLabel(it.packageName), it.icon) },
                onAppClick = { pkg -> openAppWithLockCheck(pkg) },
                onBuiltInClick = { activeBuiltInApp = it },
                onToggleFlash = { tileStates = tileStates + ("flash" to toggleFlashlight(context, tileStates["flash"] != true)) },
                onOpenSettings = { showSettings = true }
            )
        }

        // Kıstırma Menüsü -> Hızlı Simge Stili Diyaloğu
        if (showIconStyleQuickDialog) {
            AlertDialog(
                onDismissRequest = { showIconStyleQuickDialog = false }, containerColor = Color(0xFF1C1C1E),
                title = { Text("Simge Stili & Görünüm", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("İkon Şekli: $iconShapeName", color = Color.White, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Varsayılan", "Daire", "Damla", "Kare").forEach { sh ->
                                FilterChip(selected = iconShapeName == sh, onClick = { iconShapeName = sh; storage.iconShape = sh }, label = { Text(sh, fontSize = 10.sp) })
                            }
                        }
                        Text("İkon Boyutu: ${iconSizeDp.toInt()} dp", color = Color.White, fontSize = 13.sp)
                        Slider(value = iconSizeDp, onValueChange = { iconSizeDp = it; storage.iconSizeDp = it }, valueRange = 44f..66f)
                        WidgetToggleRow("Saat & Hava Durumu Widget'ı", showClockWidget) { showClockWidget = it }
                        WidgetToggleRow("Arama Çubuğu Widget'ı", showSearchWidget) { showSearchWidget = it }
                    }
                },
                confirmButton = { TextButton(onClick = { showIconStyleQuickDialog = false }) { Text("Tamam") } }
            )
        }

        // 3. Uzun Basma Menüsü (+ Dinamik Android Kısayolları)
        selectedItemForMenu?.let { item ->
            val pkg = item.packageName
            val isLocked = pkg != null && pkg in lockedApps
            val dynamicShortcuts = remember(pkg) { if (pkg != null) LohoIconPackManager.getAppShortcuts(context, pkg) else emptyList() }

            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.35f)).clickable { selectedItemForMenu = null }, contentAlignment = Alignment.Center) {
                Column(modifier = Modifier.fillMaxWidth(0.86f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF232326).copy(0.96f)).border(0.8.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp)).clickable(enabled = false) {}) {
                    if (dynamicShortcuts.isNotEmpty()) {
                        dynamicShortcuts.forEach { sc ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { LohoIconPackManager.startAppShortcut(context, sc); selectedItemForMenu = null }.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Shortcut, null, tint = accentColor, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(sc.shortLabel?.toString() ?: sc.id, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(0.12f))
                    }
                    if (pkg != null) {
                        Row(modifier = Modifier.fillMaxWidth().clickable { renameTargetPkg = pkg; selectedItemForMenu = null }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Edit, null, tint = Color(0xFF64D2FF)); Spacer(Modifier.width(14.dp)); Text("Yeniden Adlandır", color = Color.White, fontSize = 14.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { lockedApps = if (isLocked) lockedApps - pkg else lockedApps + pkg; storage.lockedApps = lockedApps; selectedItemForMenu = null }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null, tint = Color.White); Spacer(Modifier.width(14.dp))
                            Text(if (isLocked) "Parmak İzi Kilidini Kaldır" else "Parmak İzi ile Kilitle", color = Color.White, fontSize = 14.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { hiddenApps = hiddenApps + pkg; storage.hiddenApps = hiddenApps; selectedItemForMenu = null }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = Color.White); Spacer(Modifier.width(14.dp)); Text("Gizli Kasaya Taşı", color = Color.White, fontSize = 14.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable {
                            val existingFolder = homeItems.firstOrNull { it.isFolder }
                            val updated = if (existingFolder != null) homeItems.filterNot { it.id == item.id }.map { if (it.id == existingFolder.id) it.copy(folderApps = (it.folderApps + pkg).distinct()) else it }
                            else homeItems.filterNot { it.id == item.id } + HomeItem("folder_${System.currentTimeMillis()}", "Klasör", isFolder = true, folderApps = listOf(pkg), pageIndex = item.pageIndex, cellIndex = item.cellIndex)
                            updateAndSaveHomeItems(updated); selectedItemForMenu = null
                        }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CreateNewFolder, null, tint = Color(0xFF30D158)); Spacer(Modifier.width(14.dp)); Text("Klasöre Ekle", color = Color.White, fontSize = 14.sp)
                        }
                        HorizontalDivider(color = Color.White.copy(0.12f))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PopupActionItem(Icons.Rounded.Share, "Paylaş") { if (pkg != null) shareText(context, "https://play.google.com/store/apps/details?id=$pkg"); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.Close, "Kaldır") { updateAndSaveHomeItems(homeItems.filterNot { it.id == item.id }); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.DeleteOutline, "Sil") { if (pkg != null) uninstallApp(context, pkg); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.Info, "Bilgiler") { if (pkg != null) openAppDetails(context, pkg); selectedItemForMenu = null }
                    }
                }
            }
        }

        when (activeBuiltInApp) {
            "clock" -> LohoClockAppV2(context, currentHour, currentMin) { activeBuiltInApp = null }
            "calendar" -> LohoCalendarAppV2(context, currentDateShort) { activeBuiltInApp = null }
            "weather" -> LohoWeatherAppV2(weatherData, { city -> scope.launch { weatherData = WeatherService.fetchWeather(city) } }) { activeBuiltInApp = null }
            "calc" -> LohoCalculatorApp { activeBuiltInApp = null }
            "files" -> LohoFileManagerAppV2 { activeBuiltInApp = null }
            "aod" -> LohoAodScreen(currentHour, currentMin, currentDateShort, batteryPct, liveNotifications.size) { activeBuiltInApp = null }
            "game" -> LohoGameModePanel(context, batteryPct) { activeBuiltInApp = null }
        }

        AnimatedVisibility(visible = showUniversalSearch, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoUniversalSearchOverlay(
                apps = installedApps.filter { it.packageName !in hiddenApps }.map { it.packageName to getAppLabel(it.packageName) },
                iconLookup = { pkg -> appMap[pkg]?.icon }, onAppClick = { pkg -> openAppWithLockCheck(pkg) },
                onOpenSettings = { showSettings = true }, onOpenBuiltIn = { activeBuiltInApp = it }, onClose = { showUniversalSearch = false }
            )
        }

        AnimatedVisibility(visible = showDrawer, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoAppDrawer(
                apps = installedApps.filter { it.packageName !in hiddenApps }, iconShape = activeIconShape,
                horizontalMode = drawerHorizontal, labelLookup = { pkg -> getAppLabel(pkg) },
                onClose = { showDrawer = false }, onAppClick = { pkg -> openAppWithLockCheck(pkg); showDrawer = false },
                onAddToHome = { app ->
                    val targetHomePage = (pagerState.currentPage - if (zeroScreenEnabled) 1 else 0).coerceAtLeast(0)
                    if (homeItems.none { it.packageName == app.packageName }) {
                        val freeCell = nextFreeCell(targetHomePage, homeItems, gridColumns)
                        updateAndSaveHomeItems(homeItems + HomeItem(app.packageName, app.label, app.packageName, pageIndex = targetHomePage, cellIndex = freeCell))
                    }
                    showDrawer = false
                },
                onUninstall = { pkg -> uninstallApp(context, pkg) }
            )
        }

        AnimatedVisibility(visible = showControlCenter, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoControlCenter(
                context, allQuickTiles, visibleTileIds, tileStates, brightnessLevel, volumeLevel,
                onToggleVisible = { id -> visibleTileIds = if (id in visibleTileIds) visibleTileIds - id else visibleTileIds + id },
                onTileClick = { id ->
                    when (id) {
                        "flash" -> tileStates = tileStates + (id to toggleFlashlight(context, tileStates[id] != true))
                        "calc" -> { showControlCenter = false; activeBuiltInApp = "calc" }
                        "aod" -> { showControlCenter = false; activeBuiltInApp = "aod" }
                        "game" -> { showControlCenter = false; activeBuiltInApp = "game" }
                        "wifi" -> openIntentSafe(context, Intent(Settings.ACTION_WIFI_SETTINGS))
                        else -> tileStates = tileStates + (id to (tileStates[id] != true))
                    }
                },
                onBrightnessChange = { level -> brightnessLevel = level; applyRealBrightness(context, level) },
                onVolumeChange = { level ->
                    volumeLevel = level
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (level * am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).toInt(), 0)
                },
                onClose = { showControlCenter = false }
            )
        }

        AnimatedVisibility(visible = showNotifications, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoNotificationCenterPanel(currentHour, currentMin, currentDateShort, liveNotifications, { pkg -> appMap[pkg]?.icon }, { openIntentSafe(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, { pkg -> openAppWithLockCheck(pkg); showNotifications = false }) { showNotifications = false }
        }

        if (showSettings) {
            LohoSettingsV2Screen(
                context = context, storage = storage, batteryPct = batteryPct, themeColors = themeColors,
                themeMode = themeMode, onThemeMode = { themeMode = it; storage.themeMode = it },
                accentColorHex = accentColorHex, onAccentColor = { accentColorHex = it; storage.accentColorHex = it },
                clockStyle = clockStyle, onClockStyle = { clockStyle = it; storage.clockStyle = it },
                iconShapeName = iconShapeName, onIconShapeChange = { iconShapeName = it; storage.iconShape = it },
                iconPackPkg = iconPackPkg, onIconPackChange = { iconPackPkg = it; storage.iconPackPkg = it },
                iconCornerRadius = iconCornerRadius, onCornerChange = { iconCornerRadius = it; storage.iconCornerRadius = it },
                iconSizeDp = iconSizeDp, onIconSizeChange = { iconSizeDp = it; storage.iconSizeDp = it },
                hideLabels = hideLabels, onHideLabelsChange = { hideLabels = it; storage.hideLabels = it },
                gridColumns = gridColumns, onGridColumnsChange = { gridColumns = it; storage.gridColumns = it },
                pageTransition = pageTransition, onPageTransitionChange = { pageTransition = it; storage.pageTransition = it },
                wallpaperPreset = wallpaperPreset, onWallpaperPreset = { wallpaperPreset = it; storage.wallpaperPreset = it },
                overlayAlpha = overlayAlpha, onOverlayAlpha = { overlayAlpha = it; storage.overlayAlpha = it },
                badgeStyle = badgeStyle, onBadgeStyle = { badgeStyle = it; storage.badgeStyle = it },
                badgeColorHex = badgeColorHex, onBadgeColor = { badgeColorHex = it; storage.badgeColorHex = it },
                showNetSpeed = showNetSpeed, onShowNetSpeed = { showNetSpeed = it; storage.showNetSpeed = it },
                onPickGalleryWallpaper = { galleryPicker.launch("image/*") },
                showFpsOverlay = showFpsOverlay, onFpsToggle = { showFpsOverlay = it; storage.showFpsOverlay = it },
                lockedCount = lockedApps.size, hiddenCount = hiddenApps.size,
                onOpenHiddenVault = { authenticateBiometric(activity, onSuccess = { showHiddenVault = true }) },
                onResetHidden = { hiddenApps = emptySet(); storage.hiddenApps = emptySet() },
                onExportBackupFile = { exportFileLauncher.launch("loho_backup.loho") },
                onImportBackupFile = { importFileLauncher.launch(arrayOf("*/*")) },
                onSettingsChanged = { syncAdvancedSettings() },
                onClose = { showSettings = false }
            )
        }

        // Gerçek Android Widget Seçici Diyaloğu
        if (showWidgetPicker) {
            val providers = remember { widgetManager.getInstalledWidgets() }
            AlertDialog(
                onDismissRequest = { showWidgetPicker = false }, containerColor = Color(0xFF1C1C1E),
                title = { Text("Android Widget Seç (${providers.size})", color = Color.White) },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(providers) { info ->
                            val lbl = remember(info) { try { info.loadLabel(context.packageManager) } catch (_: Exception) { "Widget" } }
                            Surface(
                                color = Color.White.copy(0.08f), shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    try {
                                        val newId = widgetManager.allocateWidgetId()
                                        val allowed = widgetManager.appWidgetManager.bindAppWidgetIdIfAllowed(newId, info.provider)
                                        if (allowed) {
                                            val updated = (widgetIds + newId).distinct()
                                            widgetIds = updated
                                            storage.savedWidgetIds = updated.map { it.toString() }.toSet()
                                            Toast.makeText(context, "$lbl eklendi!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            pendingWidgetId = newId
                                            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                                                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                                            }
                                            widgetBindLauncher.launch(bindIntent)
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Bu widget eklenemedi", Toast.LENGTH_SHORT).show()
                                    }
                                    showWidgetPicker = false
                                }
                            ) {
                                Text(lbl, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showWidgetPicker = false }) { Text("Kapat") } }
            )
        }

        renameTargetPkg?.let { pkg ->
            var newName by remember(pkg) { mutableStateOf(getAppLabel(pkg)) }
            AlertDialog(
                onDismissRequest = { renameTargetPkg = null }, containerColor = Color(0xFF1C1C1E), title = { Text("Yeniden Adlandır", color = Color.White) },
                text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true, label = { Text("Yeni İsim") }) },
                confirmButton = {
                    TextButton(onClick = {
                        val updated = if (newName.isBlank()) customLabels - pkg else customLabels + (pkg to newName.trim())
                        customLabels = updated; storage.saveCustomLabels(updated); renameTargetPkg = null
                    }) { Text("Kaydet") }
                },
                dismissButton = { TextButton(onClick = { renameTargetPkg = null }) { Text("İptal") } }
            )
        }

        dockEditIndex?.let { slotIdx ->
            AlertDialog(
                onDismissRequest = { dockEditIndex = null }, containerColor = Color(0xFF1C1C1E), title = { Text("Alt Dock Slotu ${slotIdx + 1}", color = Color.White) },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            TextButton(onClick = {
                                val defaults = listOf("builtin:dial", "builtin:msg", "builtin:drawer", "builtin:calc")
                                val updated = dockSlots.toMutableList().apply { this[slotIdx] = defaults[slotIdx] }
                                dockSlots = updated; storage.saveDockSlots(updated); dockEditIndex = null
                            }) { Text("Varsayılana Sıfırla", color = accentColor) }
                        }
                        items(installedApps, key = { it.packageName }) { app ->
                            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                val updated = dockSlots.toMutableList().apply { this[slotIdx] = app.packageName }
                                dockSlots = updated; storage.saveDockSlots(updated); dockEditIndex = null
                            }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(10.dp)); Text(app.label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dockEditIndex = null }) { Text("Kapat") } }
            )
        }

        if (showHiddenVault) {
            val hiddenList = installedApps.filter { it.packageName in hiddenApps }
            AlertDialog(
                onDismissRequest = { showHiddenVault = false }, containerColor = Color(0xFF1C1C1E), title = { Text("Gizli Kasa (${hiddenList.size})", color = Color.White) },
                text = {
                    if (hiddenList.isEmpty()) Text("Gizli uygulama yok.", color = Color.Gray)
                    else LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(hiddenList, key = { it.packageName }) { app ->
                            Row(Modifier.fillMaxWidth().clickable { launchApp(context, app.packageName); showHiddenVault = false }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(10.dp)); Text(app.label, color = Color.White, modifier = Modifier.weight(1f))
                                TextButton(onClick = { hiddenApps = hiddenApps - app.packageName; storage.hiddenApps = hiddenApps }) { Text("Göster", fontSize = 12.sp) }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showHiddenVault = false }) { Text("Kapat") } }
            )
        }

        val activeFolder = homeItems.firstOrNull { it.id == openFolderId }
        if (activeFolder != null) {
            LohoFolderDialog(
                activeFolder.title, activeFolder.folderApps, { pkg -> getAppLabel(pkg) }, { pkg -> appMap[pkg]?.icon }, iconCornerRadius.dp,
                onRename = { newTitle -> updateAndSaveHomeItems(homeItems.map { if (it.id == activeFolder.id) it.copy(title = newTitle) else it }) },
                onRemoveApp = { pkg ->
                    val remaining = activeFolder.folderApps.filterNot { it == pkg }
                    val restoredApp = appMap[pkg]
                    var updated = if (remaining.isEmpty()) homeItems.filterNot { it.id == activeFolder.id }
                    else homeItems.map { if (it.id == activeFolder.id) it.copy(folderApps = remaining) else it }
                    if (restoredApp != null) {
                        val freeCell = nextFreeCell(activeFolder.pageIndex, updated, gridColumns)
                        updated = updated + HomeItem(restoredApp.packageName, restoredApp.label, restoredApp.packageName, pageIndex = activeFolder.pageIndex, cellIndex = freeCell)
                    }
                    updateAndSaveHomeItems(updated); if (remaining.isEmpty()) openFolderId = null
                },
                onAppClick = { pkg -> openAppWithLockCheck(pkg); openFolderId = null }, onDismiss = { openFolderId = null }
            )
        }
    }
}

@Composable
private fun PinchActionBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable { onClick() }.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier.size(50.dp).clip(CircleShape).background(Color.White.copy(0.20f)).border(0.8.dp, Color.White.copy(0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DockIconBox(icon: ImageVector, colors: List<Color>, shape: Shape) {
    Box(modifier = Modifier.size(52.dp).clip(shape).background(Brush.linearGradient(colors)).border(0.5.dp, Color.White.copy(0.35f), shape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

private fun applyRealBrightness(context: Context, level: Float) {
    if (Settings.System.canWrite(context)) {
        val value = (level * 255).toInt().coerceIn(10, 255)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
    } else openIntentSafe(context, Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")))
}

private fun authenticateBiometric(activity: FragmentActivity, onSuccess: () -> Unit) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { super.onAuthenticationSucceeded(result); onSuccess() }
    })
    val info = BiometricPrompt.PromptInfo.Builder().setTitle("Loho Güvenlik Kilidi").setSubtitle("Devam etmek için kimliğinizi doğrulayın")
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL).build()
    prompt.authenticate(info)
}

@Composable
fun LohoControlCenter(
    context: Context, allTiles: List<QuickTileData>, visibleTileIds: Set<String>, tileStates: Map<String, Boolean>,
    brightness: Float, volume: Float, onToggleVisible: (String) -> Unit, onTileClick: (String) -> Unit,
    onBrightnessChange: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onClose: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    val displayTiles = if (editMode) allTiles else allTiles.filter { it.id in visibleTileIds }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.75f)).clickable { onClose() }.padding(top = 52.dp, start = 14.dp, end = 14.dp)) {
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF1C1C1E).copy(0.94f)).border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(30.dp)).clickable(enabled = false) {}.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (editMode) "Paneli Düzenle" else "Hızlı Erişim Paneli", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = { editMode = !editMode }) { Icon(if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit, null, tint = Color(0xFF0A84FF)) }
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                }
            }
            LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 240.dp)) {
                items(displayTiles, key = { it.id }) { tile ->
                    val isVisible = tile.id in visibleTileIds; val isActive = tileStates[tile.id] == true
                    val bgColor = if (editMode) (if (isVisible) Color(0xFF30D158).copy(0.35f) else Color.White.copy(0.08f)) else (if (isActive) tile.activeColor else Color.White.copy(0.12f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(bgColor).clickable { if (editMode) onToggleVisible(tile.id) else onTileClick(tile.id) }.padding(vertical = 12.dp, horizontal = 4.dp)) {
                        Icon(tile.icon, null, tint = if (!editMode && isActive && tile.activeColor == Color(0xFFFFD60A)) Color.Black else Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(tile.title, color = if (!editMode && isActive && tile.activeColor == Color(0xFFFFD60A)) Color.Black else Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (!editMode) {
                LohoMediaControlBar(context)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    LohoVerticalCapsuleSlider(brightness, Icons.Rounded.Brightness6, "Parlaklık", Color.White, onBrightnessChange)
                    LohoVerticalCapsuleSlider(volume, Icons.Rounded.VolumeUp, "Ses", Color(0xFF64D2FF), onVolumeChange)
                }
            }
        }
    }
}

@Composable
fun LohoCustomIcon(label: String?, icon: ImageVector, colors: List<Color>, sizeDp: androidx.compose.ui.unit.Dp, shape: Shape, onClick: () -> Unit) {
    LohoSpringBox(onClick = onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp)) {
            Box(modifier = Modifier.size(sizeDp).clip(shape).background(Brush.linearGradient(colors)).border(0.5.dp, Color.White.copy(0.35f), shape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(sizeDp * 0.5f))
            }
            if (label != null) { Spacer(Modifier.height(4.dp)); Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LohoAppDrawer(
    apps: List<AppInfo>, iconShape: Shape, horizontalMode: Boolean, labelLookup: (String) -> String, onClose: () -> Unit,
    onAppClick: (String) -> Unit, onAddToHome: (AppInfo) -> Unit, onUninstall: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tümü") }
    var selectedLetter by remember { mutableStateOf<String?>(null) }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }

    val filteredApps = remember(apps, searchQuery, selectedCategory, selectedLetter) {
        apps.filter { app ->
            val lbl = labelLookup(app.packageName)
            val matchQuery = searchQuery.isBlank() || lbl.contains(searchQuery, ignoreCase = true)
            val matchLetter = selectedLetter == null || lbl.startsWith(selectedLetter!!, ignoreCase = true)
            val pkg = app.packageName.lowercase()
            val matchCat = when (selectedCategory) {
                "Sosyal" -> pkg.contains("whatsapp") || pkg.contains("instagram") || pkg.contains("twitter") || pkg.contains("facebook") || pkg.contains("tiktok") || pkg.contains("telegram")
                "Oyun" -> pkg.contains("game") || pkg.contains("riot") || pkg.contains("pubg") || pkg.contains("supercell")
                "Araçlar" -> pkg.contains("chrome") || pkg.contains("maps") || pkg.contains("calc") || pkg.contains("clock") || pkg.contains("files") || pkg.contains("settings")
                else -> true
            }
            matchQuery && matchLetter && matchCat
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xE8101014)).statusBarsPadding().navigationBarsPadding().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it; selectedLetter = null }, placeholder = { Text("Uygulama ara...", color = Color.Gray) }, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) }, singleLine = true, shape = RoundedCornerShape(24.dp), modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.clip(CircleShape).background(Color.White.copy(0.14f))) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Tümü", "Sosyal", "Oyun", "Araçlar").forEach { cat -> FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat; selectedLetter = null }, label = { Text(cat, fontSize = 11.sp) }) }
        }
        Spacer(Modifier.height(10.dp))

        if (horizontalMode) {
            val pages = remember(filteredApps) { filteredApps.chunked(16).ifEmpty { listOf(emptyList()) } }
            val drawerPager = rememberPagerState(pageCount = { pages.size })
            HorizontalPager(state = drawerPager, modifier = Modifier.weight(1f)) { pIdx ->
                LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
                    items(pages[pIdx], key = { it.packageName }) { app ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = { onAppClick(app.packageName) }, onLongClick = { menuApp = app }).padding(4.dp)) {
                            Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(52.dp).clip(iconShape))
                            Spacer(Modifier.height(5.dp)); Text(labelLookup(app.packageName), color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            LohoAnimatedPageIndicator(pageCount = pages.size, currentPage = drawerPager.currentPage)
        } else {
            Row(modifier = Modifier.weight(1f)) {
                LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.weight(1f)) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = { onAppClick(app.packageName) }, onLongClick = { menuApp = app }).padding(4.dp)) {
                            Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(52.dp).clip(iconShape))
                            Spacer(Modifier.height(5.dp)); Text(labelLookup(app.packageName), color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                    }
                }
                LazyColumn(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(22.dp).padding(start = 4.dp)) {
                    item { Text("★", color = if (selectedLetter == null) Color(0xFF0A84FF) else Color.Gray, fontSize = 11.sp, modifier = Modifier.clickable { selectedLetter = null }.padding(vertical = 2.dp)) }
                    items(('A'..'Z').map { it.toString() }) { ch -> Text(ch, color = if (selectedLetter == ch) Color(0xFF0A84FF) else Color.Gray, fontSize = 10.sp, modifier = Modifier.clickable { selectedLetter = ch }.padding(vertical = 1.dp)) }
                }
            }
        }
    }

    menuApp?.let { app ->
        AlertDialog(
            onDismissRequest = { menuApp = null }, containerColor = Color(0xFF1C1C1E), title = { Text(labelLookup(app.packageName), color = Color.White) },
            text = { Column { TextButton(onClick = { onAddToHome(app); menuApp = null }) { Text("Ana Ekrana Ekle", color = Color(0xFF30D158)) }; TextButton(onClick = { onUninstall(app.packageName); menuApp = null }) { Text("Uygulamayı Sil", color = Color(0xFFFF453A)) } } },
            confirmButton = { TextButton(onClick = { menuApp = null }) { Text("Kapat") } }
        )
    }
}

@Composable
fun WidgetToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 14.sp); Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun PopupActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 6.dp)) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp)); Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White.copy(0.92f), fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
    }
}

@Composable
fun LohoCalculatorApp(onClose: () -> Unit) {
    var display by remember { mutableStateOf("0") }; var firstNum by remember { mutableStateOf<Double?>(null) }; var op by remember { mutableStateOf<String?>(null) }
    val keys = listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("0", ".", "="))
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Hesap Makinesi", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold); IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) } }
        Text(display, color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            keys.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "=")
                        Button(
                            onClick = {
                                when (key) {
                                    "C" -> { display = "0"; firstNum = null; op = null }
                                    "⌫" -> display = if (display.length > 1) display.dropLast(1) else "0"
                                    "÷", "×", "-", "+" -> { firstNum = display.toDoubleOrNull(); op = key; display = "0" }
                                    "=" -> {
                                        val b = display.toDoubleOrNull() ?: 0.0; val a = firstNum ?: 0.0
                                        val res = when (op) { "+" -> a + b; "-" -> a - b; "×" -> a * b; "÷" -> if (b != 0.0) a / b else 0.0; else -> b }
                                        display = if (res % 1.0 == 0.0) res.toLong().toString() else res.toString(); firstNum = null; op = null
                                    }
                                    else -> display = if (display == "0" && key != ".") key else display + key
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isOp) Color(0xFFFF9F0A) else Color(0xFF2C2C2E)),
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(if (key == "0") 2f else 1f).height(64.dp)
                        ) { Text(key, color = Color.White, fontSize = 22.sp) }
                    }
                }
            }
        }
    }
}

private fun loadInstalledApps(context: Context, iconPackPkg: String): List<AppInfo> {
    val pm = context.packageManager
    val packMap = if (iconPackPkg.isNotBlank()) LohoIconPackManager.loadIconPackMap(context, iconPackPkg) else emptyMap()
    val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .filter { it.activityInfo.packageName != context.packageName }
        .map { ri ->
            val pkg = ri.activityInfo.packageName
            val packDrawableName = packMap[pkg]
            val customIcon = if (packDrawableName != null) LohoIconPackManager.loadPackIcon(context, iconPackPkg, packDrawableName) else null
            AppInfo(ri.loadLabel(pm).toString(), pkg, customIcon ?: drawableToImageBitmap(ri.loadIcon(pm)))
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale("tr")) }
}

private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap.asImageBitmap()
    val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
    val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp.asImageBitmap()
}

private fun getBatteryPercentage(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
}

private fun isDeviceCharging(context: Context): Boolean {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    return status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
}

private fun toggleFlashlight(context: Context, enable: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull() ?: return false
        cm.setTorchMode(id, enable); enable
    } catch (_: Exception) { false }
}

private fun launchApp(context: Context, pkg: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(pkg)
    if (intent != null) { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) }
}

private fun uninstallApp(context: Context, pkg: String) {
    try { context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
}

private fun openAppDetails(context: Context, pkg: String) {
    try { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
}

private fun shareText(context: Context, text: String) {
    try { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, "Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
}

private fun openIntentSafe(context: Context, intent: Intent) {
    try { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) } catch (_: Exception) {}
}

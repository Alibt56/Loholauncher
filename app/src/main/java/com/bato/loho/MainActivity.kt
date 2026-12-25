package com.bato.loho

import android.app.WallpaperManager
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.bato.loho.data.LohoStorage
import com.bato.loho.data.SavedHomeItem
import com.bato.loho.data.WeatherData
import com.bato.loho.data.WeatherService
import com.bato.loho.service.NotificationRepository
import com.bato.loho.ui.LohoAnimatedPageIndicator
import com.bato.loho.ui.LohoAodScreen
import com.bato.loho.ui.LohoCalendarAppV2
import com.bato.loho.ui.LohoClockAppV2
import com.bato.loho.ui.LohoClockWidget
import com.bato.loho.ui.LohoDeviceSummaryCard
import com.bato.loho.ui.LohoFileManagerAppV2
import com.bato.loho.ui.LohoFolderDialog
import com.bato.loho.ui.LohoFolderMiniPreview
import com.bato.loho.ui.LohoGameModePanel
import com.bato.loho.ui.LohoMediaControlBar
import com.bato.loho.ui.LohoNotificationCenterPanel
import com.bato.loho.ui.LohoSpringBox
import com.bato.loho.ui.LohoUniversalSearchOverlay
import com.bato.loho.ui.LohoVerticalCapsuleSlider
import com.bato.loho.ui.LohoWeatherAppV2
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
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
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
    override fun onBackPressed() {
        // Ana ekranda geri tuşu uygulamayı kapatmasın
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LohoLauncherRoot(activity: FragmentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = remember { LohoStorage(context) }
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(LocalDensity.current) { configuration.screenWidthDp.dp.toPx() }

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
            } catch (_: Exception) {
                Toast.makeText(context, "Duvar kağıdı uygulanamadı", Toast.LENGTH_SHORT).show()
            }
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
    var showPageEditor by remember { mutableStateOf(false) }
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

    val themeColors = remember(themeMode) { getLohoThemeColors(themeMode) }
    val activeIconShape = remember(iconShapeName, iconCornerRadius) { getLohoIconShape(iconShapeName, iconCornerRadius) }

    fun getAppLabel(pkg: String): String = customLabels[pkg] ?: appMap[pkg]?.label ?: pkg

    fun updateAndSaveHomeItems(newItems: List<HomeItem>) {
        homeItems = newItems
        storage.saveHomeItems(newItems.map {
            SavedHomeItem(it.id, it.title, it.packageName, it.isFolder, it.folderApps, it.pageIndex)
        })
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
    var dynamicPillExpanded by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount.coerceAtLeast(1) })

    fun openAppWithLockCheck(pkg: String) {
        if (pkg in lockedApps) authenticateBiometric(activity, onSuccess = { launchApp(context, pkg) })
        else launchApp(context, pkg)
    }

    // Otomatik Uygulama Listesi Yenileme (BroadcastReceiver)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                scope.launch {
                    installedApps = withContext(Dispatchers.IO) { loadInstalledApps(context) }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
        }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { loadInstalledApps(context) }
        installedApps = loaded
        val saved = storage.loadHomeItems()
        if (saved.isNotEmpty()) {
            homeItems = saved.map { HomeItem(it.id, it.title, it.packageName, it.isFolder, it.folderApps, it.pageIndex) }
        } else if (loaded.isNotEmpty()) {
            updateAndSaveHomeItems(loaded.take(8).map { HomeItem(it.packageName, it.label, it.packageName, pageIndex = 0) })
        }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpaperBrush)
            .pointerInput(screenWidthPx) {
                var startX = 0f
                detectVerticalDragGestures(
                    onDragStart = { offset -> startX = offset.x },
                    onVerticalDrag = { _, dragAmount ->
                        if (activeBuiltInApp == null && !showSettings && selectedItemForMenu == null && !showUniversalSearch) {
                            if (dragAmount > 30 && !showDrawer) {
                                if (startX < screenWidthPx * 0.35f) { showControlCenter = false; showNotifications = true }
                                else if (startX > screenWidthPx * 0.65f) { showNotifications = false; showControlCenter = true }
                                else { showControlCenter = false; showNotifications = false; showUniversalSearch = true }
                            } else if (dragAmount < -30) {
                                showControlCenter = false; showNotifications = false; showDrawer = true
                            }
                        }
                    }
                )
            }
    ) {
        // Ana Ekran Katmanı (Paneller açılınca gerçek buzlu cam bulanıklığı uygular)
        Box(modifier = Modifier.fillMaxSize().blur(if (blurHome) 16.dp else 0.dp)) {
            // 1. Üst Durum Çubuğu + Dinamik Kapsül (Şarj & Bildirim)
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showControlCenter = false; showNotifications = true }.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$currentHour:$currentMin", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (showFpsOverlay) { Spacer(Modifier.width(6.dp)); Text("120", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }

                val latestNotif = liveNotifications.firstOrNull()
                Surface(
                    color = Color.Black.copy(0.88f), shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.animateContentSize().border(0.6.dp, if (isCharging) Color(0xFF30D158) else Color.White.copy(0.22f), RoundedCornerShape(22.dp)).clickable { dynamicPillExpanded = !dynamicPillExpanded }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (dynamicPillExpanded) 16.dp else 10.dp, vertical = if (dynamicPillExpanded) 7.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isCharging -> Icons.Rounded.BatteryChargingFull
                                latestNotif != null -> Icons.Rounded.NotificationsActive
                                else -> Icons.Rounded.Bolt
                            },
                            contentDescription = null,
                            tint = when {
                                isCharging -> Color(0xFF30D158)
                                latestNotif != null -> Color(0xFF0A84FF)
                                else -> Color(0xFF30D158)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isCharging -> "Şarj Oluyor • %$batteryPct"
                                dynamicPillExpanded && latestNotif != null -> "${latestNotif.title}: ${latestNotif.text}"
                                latestNotif != null -> "${liveNotifications.size} Bildirim"
                                else -> "${weatherData.currentTemp}° • %$batteryPct"
                            },
                            color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = if (dynamicPillExpanded) 180.dp else 125.dp)
                        )
                    }
                }

                Row(modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showNotifications = false; showControlCenter = true }.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (tileStates["wifi"] == true) Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("%$batteryPct", color = if (isCharging) Color(0xFF30D158) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }

            // 2. Ana Ekran Sayfaları
            Column(modifier = Modifier.fillMaxSize().padding(top = 56.dp, bottom = 18.dp, start = 14.dp, end = 14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    val pageItems = homeItems.filter { it.pageIndex == page && it.packageName !in hiddenApps }

                    Column(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            when (pageTransition) {
                                "Yakınlaştırma" -> { val s = 1f - (pageOffset.absoluteValue * 0.18f).coerceIn(0f, 0.25f); scaleX = s; scaleY = s; alpha = 1f - (pageOffset.absoluteValue * 0.4f).coerceIn(0f, 0.5f) }
                                "Küp" -> { rotationY = pageOffset * -40f; cameraDistance = 12f * density }
                                "Kart" -> { rotationZ = pageOffset * -6f; translationY = pageOffset.absoluteValue * 35f }
                            }
                        },
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (page == 0 && showClockWidget) {
                            LohoClockWidget(
                                style = clockStyle, hour = currentHour, min = currentMin,
                                dateShort = currentDateShort, tempC = weatherData.currentTemp, fontScale = fontScale,
                                onClockClick = { activeBuiltInApp = "clock" },
                                onCalendarClick = { activeBuiltInApp = "calendar" },
                                onWeatherClick = { activeBuiltInApp = "weather" }
                            )
                        }

                        if (page == 0 && showSearchWidget) {
                            Surface(color = Color.White.copy(0.16f), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().clickable { showUniversalSearch = true }) {
                                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Search, null, tint = Color.White.copy(0.8f), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text("Uygulama, ayar veya 45*12 ara...", color = Color.White.copy(0.75f), fontSize = 14.sp)
                                }
                            }
                        }

                        LazyVerticalGrid(columns = GridCells.Fixed(gridColumns), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            if (page == 0) {
                                item { LohoCustomIcon(if (hideLabels) null else "Ayarlar", Icons.Rounded.Settings, listOf(Color(0xFF636366), Color(0xFF3A3A3C)), iconSizeDp.dp, activeIconShape) { showSettings = true } }
                                item { LohoCustomIcon(if (hideLabels) null else "Dosyalar", Icons.Rounded.FolderOpen, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00)), iconSizeDp.dp, activeIconShape) { activeBuiltInApp = "files" } }
                                item { LohoCustomIcon(if (hideLabels) null else "Oyun Modu", Icons.Rounded.SportsEsports, listOf(Color(0xFF0A84FF), Color(0xFF0040DD)), iconSizeDp.dp, activeIconShape) { activeBuiltInApp = "game" } }
                                item { LohoCustomIcon(if (hideLabels) null else "Widget+", Icons.Rounded.Widgets, listOf(Color(0xFF5856D6), Color(0xFF3634A3)), iconSizeDp.dp, activeIconShape) { showPageEditor = true } }
                            }

                            items(pageItems, key = { it.id }) { item ->
                                var dragMoved by remember { mutableStateOf(false) }
                                var tempX by remember { mutableStateOf(0f) }
                                var tempY by remember { mutableStateOf(0f) }

                                Box(
                                    modifier = Modifier.offset { IntOffset(tempX.roundToInt(), tempY.roundToInt()) }
                                        .pointerInput(item.id, pageItems.size, gridColumns) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { dragMoved = false; selectedItemForMenu = item },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (abs(dragAmount.x) > 3f || abs(dragAmount.y) > 3f) {
                                                        dragMoved = true; selectedItemForMenu = null; tempX += dragAmount.x; tempY += dragAmount.y
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (dragMoved) {
                                                        val cellW = (screenWidthPx - 60f) / gridColumns
                                                        val cellH = cellW * 1.15f
                                                        val colShift = (tempX / cellW).roundToInt()
                                                        val rowShift = (tempY / cellH).roundToInt()
                                                        val indexShift = (rowShift * gridColumns) + colShift

                                                        val currentIndex = pageItems.indexOfFirst { it.id == item.id }
                                                        if (currentIndex != -1 && indexShift != 0) {
                                                            val targetIndex = (currentIndex + indexShift).coerceIn(0, pageItems.lastIndex)
                                                            val reorderedPage = pageItems.toMutableList()
                                                            val moved = reorderedPage.removeAt(currentIndex).copy(offsetX = 0f, offsetY = 0f)
                                                            reorderedPage.add(targetIndex, moved)

                                                            val otherItems = homeItems.filterNot { it.pageIndex == page && it.packageName !in hiddenApps }
                                                            updateAndSaveHomeItems(otherItems + reorderedPage)
                                                        }
                                                    }
                                                    tempX = 0f; tempY = 0f
                                                },
                                                onDragCancel = { tempX = 0f; tempY = 0f }
                                            )
                                        }
                                ) {
                                    if (item.isFolder) {
                                        LohoSpringBox(onClick = { openFolderId = item.id }, modifier = Modifier.fillMaxWidth()) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                                                LohoFolderMiniPreview(folderApps = item.folderApps, iconLookup = { pkg -> appMap[pkg]?.icon }, sizeDp = iconSizeDp.dp, cornerRadius = iconCornerRadius.dp)
                                                if (!hideLabels) { Spacer(Modifier.height(5.dp)); Text(item.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                            }
                                        }
                                    } else {
                                        val app = appMap[item.packageName]
                                        if (app != null) {
                                            val badge = badgeCounts[app.packageName] ?: 0
                                            LohoSpringBox(onClick = { openAppWithLockCheck(app.packageName) }, modifier = Modifier.fillMaxWidth()) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                                                    Box {
                                                        Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(iconSizeDp.dp).clip(activeIconShape))
                                                        if (badge > 0) {
                                                            Box(modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(20.dp).clip(CircleShape).background(Color(0xFFFF3B30)), contentAlignment = Alignment.Center) {
                                                                Text(if (badge > 99) "99" else "$badge", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                        if (app.packageName in lockedApps) {
                                                            Box(modifier = Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(Color.Black.copy(0.75f)), contentAlignment = Alignment.Center) {
                                                                Icon(Icons.Rounded.Lock, null, tint = Color(0xFFFFD60A), modifier = Modifier.size(11.dp))
                                                            }
                                                        }
                                                    }
                                                    if (!hideLabels) { Spacer(Modifier.height(5.dp)); Text(getAppLabel(app.packageName), color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LohoAnimatedPageIndicator(pageCount = pageCount, currentPage = pagerState.currentPage)

                // Özelleştirilebilir Cam Efektli Alt Dock (Uzun basarak değiştir)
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
                                onLongClick = { dockEditIndex = idx }
                            )
                        ) {
                            when (slot) {
                                "builtin:dial" -> DockIconBox(Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF1F9E42)), activeIconShape)
                                "builtin:msg" -> DockIconBox(Icons.Rounded.ChatBubble, listOf(Color(0xFF0A84FF), Color(0xFF0051A8)), activeIconShape)
                                "builtin:drawer" -> DockIconBox(Icons.Rounded.Apps, listOf(Color(0xFF5856D6), Color(0xFF0A84FF)), activeIconShape)
                                "builtin:calc" -> DockIconBox(Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)), activeIconShape)
                                else -> {
                                    val dockApp = appMap[slot]
                                    if (dockApp != null) Image(bitmap = dockApp.icon, contentDescription = dockApp.label, modifier = Modifier.size(52.dp).clip(activeIconShape))
                                    else DockIconBox(Icons.Rounded.Apps, listOf(Color(0xFF5856D6), Color(0xFF0A84FF)), activeIconShape)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Uzun Basma Menüsü (Yeniden Adlandırma Eklendi)
        selectedItemForMenu?.let { item ->
            val pkg = item.packageName
            val isLocked = pkg != null && pkg in lockedApps
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.35f)).clickable { selectedItemForMenu = null }, contentAlignment = Alignment.Center) {
                Column(modifier = Modifier.fillMaxWidth(0.86f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF232326).copy(0.96f)).border(0.8.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp)).clickable(enabled = false) {}) {
                    if (pkg != null) {
                        Row(modifier = Modifier.fillMaxWidth().clickable { renameTargetPkg = pkg; selectedItemForMenu = null }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Edit, null, tint = Color(0xFF64D2FF)); Spacer(Modifier.width(14.dp)); Text("Uygulamayı Yeniden Adlandır", color = Color.White, fontSize = 15.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { lockedApps = if (isLocked) lockedApps - pkg else lockedApps + pkg; storage.lockedApps = lockedApps; selectedItemForMenu = null }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null, tint = Color.White); Spacer(Modifier.width(14.dp))
                            Text(if (isLocked) "Parmak İzi Kilidini Kaldır" else "Parmak İzi ile Kilitle", color = Color.White, fontSize = 15.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { hiddenApps = hiddenApps + pkg; storage.hiddenApps = hiddenApps; selectedItemForMenu = null }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = Color.White); Spacer(Modifier.width(14.dp)); Text("Gizli Kasaya Taşı (Gizle)", color = Color.White, fontSize = 15.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable {
                            val existingFolder = homeItems.firstOrNull { it.isFolder }
                            val updated = if (existingFolder != null) homeItems.filterNot { it.id == item.id }.map { if (it.id == existingFolder.id) it.copy(folderApps = (it.folderApps + pkg).distinct()) else it }
                            else homeItems.filterNot { it.id == item.id } + HomeItem("folder_${System.currentTimeMillis()}", "Klasör", isFolder = true, folderApps = listOf(pkg), pageIndex = item.pageIndex)
                            updateAndSaveHomeItems(updated)
                            selectedItemForMenu = null
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CreateNewFolder, null, tint = Color(0xFF30D158)); Spacer(Modifier.width(14.dp)); Text("Klasöre Ekle", color = Color.White, fontSize = 15.sp)
                        }
                        HorizontalDivider(color = Color.White.copy(0.12f))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PopupActionItem(Icons.Rounded.Share, "Paylaş") { if (pkg != null) shareText(context, "https://play.google.com/store/apps/details?id=$pkg"); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.Close, "Kaldır") { updateAndSaveHomeItems(homeItems.filterNot { it.id == item.id }); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.DeleteOutline, "Sil") { if (pkg != null) uninstallApp(context, pkg); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.Info, "Bilgiler") { if (pkg != null) openAppDetails(context, pkg); selectedItemForMenu = null }
                    }
                }
            }
        }

        // 4. Gelişmiş Dahili Sistem Uygulamaları
        when (activeBuiltInApp) {
            "clock" -> LohoClockAppV2(context, currentHour, currentMin) { activeBuiltInApp = null }
            "calendar" -> LohoCalendarAppV2(context, currentDateShort) { activeBuiltInApp = null }
            "weather" -> LohoWeatherAppV2(
                weather = weatherData,
                onCitySelected = { city -> scope.launch { weatherData = WeatherService.fetchWeather(city) } },
                onClose = { activeBuiltInApp = null }
            )
            "calc" -> LohoCalculatorApp { activeBuiltInApp = null }
            "files" -> LohoFileManagerAppV2 { activeBuiltInApp = null }
            "aod" -> LohoAodScreen(currentHour, currentMin, currentDateShort, batteryPct, liveNotifications.size) { activeBuiltInApp = null }
            "game" -> LohoGameModePanel(context, batteryPct) { activeBuiltInApp = null }
        }

        // 5. Evrensel Arama
        AnimatedVisibility(visible = showUniversalSearch, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoUniversalSearchOverlay(
                apps = installedApps.filter { it.packageName !in hiddenApps }.map { it.packageName to getAppLabel(it.packageName) },
                iconLookup = { pkg -> appMap[pkg]?.icon },
                onAppClick = { pkg -> openAppWithLockCheck(pkg) },
                onOpenSettings = { showSettings = true },
                onOpenBuiltIn = { target -> activeBuiltInApp = target },
                onClose = { showUniversalSearch = false }
            )
        }

        // 6. Uygulama Çekmecesi
        AnimatedVisibility(visible = showDrawer, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoAppDrawer(
                apps = installedApps.filter { it.packageName !in hiddenApps }, iconShape = activeIconShape,
                labelLookup = { pkg -> getAppLabel(pkg) },
                onClose = { showDrawer = false },
                onAppClick = { pkg -> openAppWithLockCheck(pkg); showDrawer = false },
                onAddToHome = { app ->
                    if (homeItems.none { it.packageName == app.packageName }) updateAndSaveHomeItems(homeItems + HomeItem(app.packageName, app.label, app.packageName, pageIndex = pagerState.currentPage))
                    showDrawer = false
                },
                onUninstall = { pkg -> uninstallApp(context, pkg) }
            )
        }

        // 7. Hızlı Erişim Paneli
        AnimatedVisibility(visible = showControlCenter, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoControlCenter(
                context = context, allTiles = allQuickTiles, visibleTileIds = visibleTileIds, tileStates = tileStates,
                brightness = brightnessLevel, volume = volumeLevel,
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

        // 8. Bildirim Merkezi
        AnimatedVisibility(visible = showNotifications, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoNotificationCenterPanel(
                hour = currentHour, min = currentMin, dateShort = currentDateShort, notifications = liveNotifications,
                iconLookup = { pkg -> appMap[pkg]?.icon },
                onOpenPermission = { openIntentSafe(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                onNotificationClick = { pkg -> openAppWithLockCheck(pkg); showNotifications = false },
                onClose = { showNotifications = false }
            )
        }

        // 9. Loho Ayarlar
        if (showSettings) {
            LohoSettingsScreen(
                batteryPct = batteryPct, themeColors = themeColors,
                themeMode = themeMode, onThemeMode = { themeMode = it; storage.themeMode = it },
                clockStyle = clockStyle, onClockStyle = { clockStyle = it; storage.clockStyle = it },
                iconShapeName = iconShapeName, onIconShapeChange = { iconShapeName = it; storage.iconShape = it },
                iconCornerRadius = iconCornerRadius, onCornerChange = { iconCornerRadius = it; storage.iconCornerRadius = it },
                iconSizeDp = iconSizeDp, onIconSizeChange = { iconSizeDp = it; storage.iconSizeDp = it },
                hideLabels = hideLabels, onHideLabelsChange = { hideLabels = it; storage.hideLabels = it },
                gridColumns = gridColumns, onGridColumnsChange = { gridColumns = it; storage.gridColumns = it },
                pageTransition = pageTransition, onPageTransitionChange = { pageTransition = it; storage.pageTransition = it },
                wallpaperPreset = wallpaperPreset, onWallpaperPreset = { wallpaperPreset = it; storage.wallpaperPreset = it },
                overlayAlpha = overlayAlpha, onOverlayAlpha = { overlayAlpha = it; storage.overlayAlpha = it },
                onPickGalleryWallpaper = { galleryPicker.launch("image/*") },
                showFpsOverlay = showFpsOverlay, onFpsToggle = { showFpsOverlay = it; storage.showFpsOverlay = it },
                lockedCount = lockedApps.size, hiddenCount = hiddenApps.size,
                onOpenHiddenVault = { authenticateBiometric(activity, onSuccess = { showHiddenVault = true }) },
                onResetHidden = { hiddenApps = emptySet(); storage.hiddenApps = emptySet() },
                onExportBackup = { shareText(context, storage.exportBackupJson()) },
                onImportBackup = { json ->
                    if (storage.importBackupJson(json)) {
                        iconCornerRadius = storage.iconCornerRadius; iconSizeDp = storage.iconSizeDp
                        iconShapeName = storage.iconShape; gridColumns = storage.gridColumns
                        wallpaperPreset = storage.wallpaperPreset; overlayAlpha = storage.overlayAlpha
                        pageTransition = storage.pageTransition; clockStyle = storage.clockStyle
                        themeMode = storage.themeMode; dockSlots = storage.loadDockSlots()
                        customLabels = storage.loadCustomLabels()
                        Toast.makeText(context, "Yedek geri yüklendi!", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(context, "Geçersiz yedek verisi", Toast.LENGTH_SHORT).show()
                },
                onOpenNotifPermission = { openIntentSafe(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                onSetDefaultHome = { openIntentSafe(context, Intent(Settings.ACTION_HOME_SETTINGS)) },
                onClose = { showSettings = false }
            )
        }

        // 10. Uygulama Yeniden Adlandırma Diyaloğu
        renameTargetPkg?.let { pkg ->
            var newName by remember(pkg) { mutableStateOf(getAppLabel(pkg)) }
            AlertDialog(
                onDismissRequest = { renameTargetPkg = null }, containerColor = Color(0xFF1C1C1E),
                title = { Text("Uygulamayı Yeniden Adlandır", color = Color.White) },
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

        // 11. Özelleştirilebilir Dock Seçici Diyaloğu
        dockEditIndex?.let { slotIdx ->
            AlertDialog(
                onDismissRequest = { dockEditIndex = null }, containerColor = Color(0xFF1C1C1E),
                title = { Text("Alt Dock Slotu ${slotIdx + 1} Seç", color = Color.White) },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            TextButton(onClick = {
                                val defaults = listOf("builtin:dial", "builtin:msg", "builtin:drawer", "builtin:calc")
                                val updated = dockSlots.toMutableList().apply { this[slotIdx] = defaults[slotIdx] }
                                dockSlots = updated; storage.saveDockSlots(updated); dockEditIndex = null
                            }) { Text("Varsayılana Sıfırla", color = Color(0xFF0A84FF)) }
                        }
                        items(installedApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                    val updated = dockSlots.toMutableList().apply { this[slotIdx] = app.packageName }
                                    dockSlots = updated; storage.saveDockSlots(updated); dockEditIndex = null
                                }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dockEditIndex = null }) { Text("Kapat") } }
            )
        }

        // 12. Biyometrik Gizli Kasa Diyaloğu
        if (showHiddenVault) {
            val hiddenList = installedApps.filter { it.packageName in hiddenApps }
            AlertDialog(
                onDismissRequest = { showHiddenVault = false }, containerColor = Color(0xFF1C1C1E),
                title = { Text("Gizli Kasa (${hiddenList.size})", color = Color.White) },
                text = {
                    if (hiddenList.isEmpty()) Text("Gizli uygulama yok.", color = Color.Gray)
                    else LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(hiddenList, key = { it.packageName }) { app ->
                            Row(Modifier.fillMaxWidth().clickable { launchApp(context, app.packageName); showHiddenVault = false }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, color = Color.White, modifier = Modifier.weight(1f))
                                TextButton(onClick = { hiddenApps = hiddenApps - app.packageName; storage.hiddenApps = hiddenApps }) { Text("Göster", fontSize = 12.sp) }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showHiddenVault = false }) { Text("Kapat") } }
            )
        }

        // 13. Widget & Sayfa Düzenleyici
        if (showPageEditor) {
            AlertDialog(
                onDismissRequest = { showPageEditor = false }, containerColor = Color(0xFF1C1C1E), title = { Text("Widget & Sayfa Yöneticisi", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Toplam Sayfa: $pageCount", color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { pageCount++ }, modifier = Modifier.weight(1f)) { Text("Sayfa Ekle") }
                            OutlinedButton(onClick = { if (pageCount > 1) pageCount-- }, modifier = Modifier.weight(1f)) { Text("Sil") }
                        }
                        WidgetToggleRow("Saat & Hava Durumu", showClockWidget) { showClockWidget = it }
                        WidgetToggleRow("Arama Çubuğu", showSearchWidget) { showSearchWidget = it }
                    }
                },
                confirmButton = { TextButton(onClick = { showPageEditor = false }) { Text("Tamam") } }
            )
        }

        // 14. Canlı Klasör Diyaloğu
        val activeFolder = homeItems.firstOrNull { it.id == openFolderId }
        if (activeFolder != null) {
            LohoFolderDialog(
                folderTitle = activeFolder.title, folderApps = activeFolder.folderApps,
                labelLookup = { pkg -> getAppLabel(pkg) }, iconLookup = { pkg -> appMap[pkg]?.icon },
                cornerRadius = iconCornerRadius.dp,
                onRename = { newTitle -> updateAndSaveHomeItems(homeItems.map { if (it.id == activeFolder.id) it.copy(title = newTitle) else it }) },
                onRemoveApp = { pkg ->
                    val remaining = activeFolder.folderApps.filterNot { it == pkg }
                    val restoredApp = appMap[pkg]
                    var updated = if (remaining.isEmpty()) homeItems.filterNot { it.id == activeFolder.id }
                    else homeItems.map { if (it.id == activeFolder.id) it.copy(folderApps = remaining) else it }
                    if (restoredApp != null) updated = updated + HomeItem(restoredApp.packageName, restoredApp.label, restoredApp.packageName, pageIndex = activeFolder.pageIndex)
                    updateAndSaveHomeItems(updated)
                    if (remaining.isEmpty()) openFolderId = null
                },
                onAppClick = { pkg -> openAppWithLockCheck(pkg); openFolderId = null },
                onDismiss = { openFolderId = null }
            )
        }
    }
}

@Composable
private fun DockIconBox(icon: ImageVector, colors: List<Color>, shape: Shape) {
    Box(
        modifier = Modifier.size(52.dp).clip(shape).background(Brush.linearGradient(colors)).border(0.5.dp, Color.White.copy(0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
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
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Loho Güvenlik Kilidi").setSubtitle("Devam etmek için kimliğinizi doğrulayın")
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL).build()
    prompt.authenticate(info)
}

@Composable
fun LohoSettingsScreen(
    batteryPct: Int,
    themeColors: com.bato.loho.ui.LohoThemeColors,
    themeMode: String, onThemeMode: (String) -> Unit,
    clockStyle: Int, onClockStyle: (Int) -> Unit,
    iconShapeName: String, onIconShapeChange: (String) -> Unit,
    iconCornerRadius: Float, onCornerChange: (Float) -> Unit,
    iconSizeDp: Float, onIconSizeChange: (Float) -> Unit,
    hideLabels: Boolean, onHideLabelsChange: (Boolean) -> Unit,
    gridColumns: Int, onGridColumnsChange: (Int) -> Unit,
    pageTransition: String, onPageTransitionChange: (String) -> Unit,
    wallpaperPreset: Int, onWallpaperPreset: (Int) -> Unit,
    overlayAlpha: Float, onOverlayAlpha: (Float) -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    showFpsOverlay: Boolean, onFpsToggle: (Boolean) -> Unit,
    lockedCount: Int, hiddenCount: Int,
    onOpenHiddenVault: () -> Unit, onResetHidden: () -> Unit,
    onExportBackup: () -> Unit, onImportBackup: (String) -> Unit,
    onOpenNotifPermission: () -> Unit,
    onSetDefaultHome: () -> Unit, onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activePage by remember { mutableStateOf<String?>(null) }
    var backupInput by remember { mutableStateOf("") }

    val categories = listOf(
        Triple("display", "Ekran, Saat Stili & İkon Şekli", Pair(Icons.Rounded.DisplaySettings, Color(0xFF30D158))),
        Triple("wallpaper", "Duvar Kağıdı & Galeri", Pair(Icons.Rounded.Wallpaper, Color(0xFFFF375F))),
        Triple("notif", "Bildirim Servisi & Rozetler", Pair(Icons.Rounded.NotificationsActive, Color(0xFF0A84FF))),
        Triple("privacy", "Gizli Kasa & Parmak İzi Kilidi", Pair(Icons.Rounded.Fingerprint, Color(0xFFBF5AF2))),
        Triple("backup", "Yedekleme & Geri Yükleme", Pair(Icons.Rounded.Backup, Color(0xFFFF9F0A))),
        Triple("dev", "Geliştirici Seçenekleri", Pair(Icons.Rounded.DeveloperMode, Color(0xFFFF453A))),
        Triple("about", "Loho OS 6.5 Final", Pair(Icons.Rounded.Info, Color(0xFF8E8E93)))
    )

    Column(modifier = Modifier.fillMaxSize().background(themeColors.panelBg).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activePage != null) IconButton(onClick = { activePage = null }) { Icon(Icons.Rounded.ArrowBack, null, tint = themeColors.primaryText) }
                Text(if (activePage == null) "Loho Ayarlar" else categories.first { it.first == activePage }.second, color = themeColors.primaryText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = themeColors.primaryText) }
        }

        if (activePage == null) {
            OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("Ayarlarda ara...") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
            val filtered = if (query.isBlank()) categories else categories.filter { it.second.contains(query, ignoreCase = true) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (query.isBlank()) item { LohoDeviceSummaryCard(batteryPct = batteryPct, themeColors = themeColors) }
                items(filtered) { (id, title, iconPair) ->
                    Surface(color = themeColors.cardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { activePage = id }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconPair.second), contentAlignment = Alignment.Center) { Icon(iconPair.first, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                            Spacer(Modifier.width(14.dp))
                            Text(title, color = themeColors.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, null, tint = themeColors.secondaryText)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Surface(color = themeColors.cardBg, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                LazyColumn(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        when (activePage) {
                            "display" -> {
                                Text("Tema Modu: $themeMode", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Koyu", "AMOLED", "Açık").forEach { m -> FilterChip(selected = themeMode == m, onClick = { onThemeMode(m) }, label = { Text(m) }) } }
                                Text("Saat Widget Stili", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (0..4).forEach { s -> FilterChip(selected = clockStyle == s, onClick = { onClockStyle(s) }, label = { Text("S${s + 1}") }) } }
                                Text("İkon Şekli: $iconShapeName", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Varsayılan", "Daire", "Damla", "Kare").forEach { sh -> FilterChip(selected = iconShapeName == sh, onClick = { onIconShapeChange(sh) }, label = { Text(sh, fontSize = 11.sp) }) } }
                                Text("İkon Boyutu: ${iconSizeDp.toInt()} dp", color = themeColors.primaryText)
                                Slider(value = iconSizeDp, onValueChange = onIconSizeChange, valueRange = 44f..66f)
                                Text("Köşe Yuvarlaklığı: ${iconCornerRadius.toInt()} dp", color = themeColors.primaryText)
                                Slider(value = iconCornerRadius, onValueChange = onCornerChange, valueRange = 6f..30f)
                                WidgetToggleRow("İkon İsimlerini Gizle", hideLabels, onHideLabelsChange)
                                Text("Izgara Sütun Sayısı: $gridColumns", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(4, 5).forEach { c -> FilterChip(selected = gridColumns == c, onClick = { onGridColumnsChange(c) }, label = { Text("${c}'lü") }) } }
                                Text("3D Geçiş: $pageTransition", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("Varsayılan", "Yakınlaştırma", "Küp", "Kart").forEach { t -> FilterChip(selected = pageTransition == t, onClick = { onPageTransitionChange(t) }, label = { Text(t, fontSize = 11.sp) }) } }
                            }
                            "wallpaper" -> {
                                Button(onClick = onPickGalleryWallpaper, modifier = Modifier.fillMaxWidth()) { Text("Galeriden Fotoğraf Seç") }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (0..4).forEach { idx -> FilterChip(selected = wallpaperPreset == idx, onClick = { onWallpaperPreset(idx) }, label = { Text("T${idx + 1}") }) } }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (5..9).forEach { idx -> FilterChip(selected = wallpaperPreset == idx, onClick = { onWallpaperPreset(idx) }, label = { Text("T${idx + 1}") }) } }
                                Text("Karartma: ${(overlayAlpha * 100).toInt()}%", color = themeColors.primaryText)
                                Slider(value = overlayAlpha, onValueChange = onOverlayAlpha, valueRange = 0f..0.8f)
                            }
                            "notif" -> {
                                Text("Gerçek bildirimlerin ve kırmızı rozetlerin görünmesi için izin verin.", color = themeColors.secondaryText, fontSize = 13.sp)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = onOpenNotifPermission, modifier = Modifier.fillMaxWidth()) { Text("Bildirim İzni Ver") }
                            }
                            "privacy" -> {
                                Text("Parmak İzi ile Kilitli: $lockedCount • Gizli Kasa: $hiddenCount", color = themeColors.primaryText)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = onOpenHiddenVault, modifier = Modifier.fillMaxWidth()) { Text("Parmak İzi ile Gizli Kasayı Aç") }
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(onClick = onResetHidden, modifier = Modifier.fillMaxWidth()) { Text("Tüm Gizli Uygulamaları Göster") }
                            }
                            "backup" -> {
                                Button(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) { Text("Yedeği Dışa Aktar (.loho JSON)") }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(value = backupInput, onValueChange = { backupInput = it }, label = { Text("JSON Yedeği Yapıştır") }, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Button(onClick = { onImportBackup(backupInput) }, modifier = Modifier.fillMaxWidth()) { Text("Yedeği Geri Yükle") }
                            }
                            "dev" -> WidgetToggleRow("Canlı FPS Sayacı", showFpsOverlay, onFpsToggle)
                            "about" -> {
                                Text("Loho OS 6.5 Final • Bato Apps", color = themeColors.primaryText, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = onSetDefaultHome, modifier = Modifier.fillMaxWidth()) { Text("Varsayılan Ana Ekran Olarak Seç") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LohoControlCenter(
    context: Context, allTiles: List<QuickTileData>, visibleTileIds: Set<String>, tileStates: Map<String, Boolean>,
    brightness: Float, volume: Float,
    onToggleVisible: (String) -> Unit, onTileClick: (String) -> Unit,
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
                    val isVisible = tile.id in visibleTileIds
                    val isActive = tileStates[tile.id] == true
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
                    LohoVerticalCapsuleSlider(value = brightness, icon = Icons.Rounded.Brightness6, label = "Parlaklık", activeColor = Color.White, onValueChange = onBrightnessChange)
                    LohoVerticalCapsuleSlider(value = volume, icon = Icons.Rounded.VolumeUp, label = "Ses", activeColor = Color(0xFF64D2FF), onValueChange = onVolumeChange)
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
            if (label != null) { Spacer(Modifier.height(5.dp)); Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LohoAppDrawer(
    apps: List<AppInfo>, iconShape: Shape, labelLookup: (String) -> String, onClose: () -> Unit,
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
            listOf("Tümü", "Sosyal", "Oyun", "Araçlar").forEach { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat; selectedLetter = null }, label = { Text(cat, fontSize = 11.sp) })
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.weight(1f)) {
            LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.weight(1f)) {
                items(filteredApps, key = { it.packageName }) { app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = { onAppClick(app.packageName) }, onLongClick = { menuApp = app }).padding(4.dp)) {
                        Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(52.dp).clip(iconShape))
                        Spacer(Modifier.height(5.dp))
                        Text(labelLookup(app.packageName), color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
            LazyColumn(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(22.dp).padding(start = 4.dp)) {
                item { Text("★", color = if (selectedLetter == null) Color(0xFF0A84FF) else Color.Gray, fontSize = 11.sp, modifier = Modifier.clickable { selectedLetter = null }.padding(vertical = 2.dp)) }
                items(('A'..'Z').map { it.toString() }) { ch ->
                    Text(ch, color = if (selectedLetter == ch) Color(0xFF0A84FF) else Color.Gray, fontSize = 10.sp, modifier = Modifier.clickable { selectedLetter = ch }.padding(vertical = 1.dp))
                }
            }
        }
    }

    menuApp?.let { app ->
        AlertDialog(
            onDismissRequest = { menuApp = null }, containerColor = Color(0xFF1C1C1E), title = { Text(labelLookup(app.packageName), color = Color.White) },
            text = {
                Column {
                    TextButton(onClick = { onAddToHome(app); menuApp = null }) { Text("Ana Ekrana Ekle", color = Color(0xFF30D158)) }
                    TextButton(onClick = { onUninstall(app.packageName); menuApp = null }) { Text("Uygulamayı Sil", color = Color(0xFFFF453A)) }
                }
            },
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
    var display by remember { mutableStateOf("0") }
    var firstNum by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    val keys = listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("0", ".", "="))
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Hesap Makinesi", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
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
                                        display = if (res % 1.0 == 0.0) res.toLong().toString() else res.toString()
                                        firstNum = null; op = null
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

private fun loadInstalledApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .filter { it.activityInfo.packageName != context.packageName }
        .map { ri -> AppInfo(ri.loadLabel(pm).toString(), ri.activityInfo.packageName, drawableToImageBitmap(ri.loadIcon(pm))) }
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
        cm.setTorchMode(id, enable)
        enable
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
    try {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
        }, "Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

private fun openIntentSafe(context: Context, intent: Intent) {
    try { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) } catch (_: Exception) {}
}

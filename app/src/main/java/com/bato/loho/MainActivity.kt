package com.bato.loho

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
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

data class AlarmItem(val id: Int, val time: String, val label: String, val enabled: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                LohoLauncherRoot()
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
fun LohoLauncherRoot() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(LocalDensity.current) { configuration.screenWidthDp.dp.toPx() }

    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    val appMap by remember { derivedStateOf { installedApps.associateBy { it.packageName } } }

    // Paneller & Özel Sistem Uygulamaları
    var showDrawer by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPageEditor by remember { mutableStateOf(false) }
    var activeBuiltInApp by remember { mutableStateOf<String?>(null) } // "clock", "calendar", "weather", "calc", "files"

    // Çoklu Sayfa, Kilitli & Gizli Uygulamalar
    var pageCount by remember { mutableStateOf(3) }
    var homeItems by remember { mutableStateOf<List<HomeItem>>(emptyList()) }
    var lockedApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hiddenApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedItemForMenu by remember { mutableStateOf<HomeItem?>(null) }
    var openFolder by remember { mutableStateOf<HomeItem?>(null) }

    // Widget & Görünüm Ayarları
    var showClockWidget by remember { mutableStateOf(true) }
    var showSearchWidget by remember { mutableStateOf(true) }
    var showBatteryWidget by remember { mutableStateOf(true) }
    var showNotesWidget by remember { mutableStateOf(false) }
    var quickNote by remember { mutableStateOf("Loho OS 4.0 hazır") }
    var iconCornerRadius by remember { mutableStateOf(16f) }
    var wallpaperPreset by remember { mutableStateOf(0) }
    var overlayAlpha by remember { mutableStateOf(0.20f) }
    var fontScale by remember { mutableStateOf(1.0f) }

    // Geliştirici Seçenekleri
    var showFpsOverlay by remember { mutableStateOf(false) }
    var animationScale by remember { mutableStateOf("1.0x") }
    var gpuRendering by remember { mutableStateOf(true) }
    var usbDebugging by remember { mutableStateOf(false) }

    // Hızlı Erişim Tüm Hizmetler
    val allQuickTiles = remember {
        listOf(
            QuickTileData("wifi", "Wi-Fi", Icons.Rounded.Wifi, Color(0xFF0A84FF)),
            QuickTileData("bt", "Bluetooth", Icons.Rounded.Bluetooth, Color(0xFF0A84FF)),
            QuickTileData("data", "Mobil Veri", Icons.Rounded.NetworkCell, Color(0xFF30D158)),
            QuickTileData("airplane", "Uçak Modu", Icons.Rounded.AirplanemodeActive, Color(0xFFFF9F0A)),
            QuickTileData("flash", "Fener", Icons.Rounded.FlashlightOn, Color(0xFFFFD60A)),
            QuickTileData("dnd", "Rahatsız Etme", Icons.Rounded.Bedtime, Color(0xFF5E5CE6)),
            QuickTileData("rotate", "Döndürme", Icons.Rounded.ScreenRotation, Color(0xFF0A84FF)),
            QuickTileData("location", "Konum", Icons.Rounded.LocationOn, Color(0xFF30D158)),
            QuickTileData("dark", "Karanlık Mod", Icons.Rounded.DarkMode, Color(0xFF5E5CE6)),
            QuickTileData("hotspot", "Hotspot", Icons.Rounded.WifiTethering, Color(0xFF30D158)),
            QuickTileData("record", "Ekran Kaydı", Icons.Rounded.Videocam, Color(0xFFFF453A)),
            QuickTileData("eye", "Göz Koruma", Icons.Rounded.RemoveRedEye, Color(0xFFFF9F0A)),
            QuickTileData("saver", "Güç Tasarrufu", Icons.Rounded.BatterySaver, Color(0xFF34C759)),
            QuickTileData("nfc", "NFC", Icons.Rounded.Nfc, Color(0xFF0A84FF)),
            QuickTileData("calc", "Hesap Mak.", Icons.Rounded.Calculate, Color(0xFF636366))
        )
    }
    var visibleTileIds by remember { mutableStateOf(allQuickTiles.take(12).map { it.id }.toSet()) }
    var tileStates by remember {
        mutableStateOf(mapOf("wifi" to true, "data" to true, "rotate" to true, "location" to true, "dark" to true))
    }
    var brightnessLevel by remember { mutableStateOf(0.75f) }
    var volumeLevel by remember { mutableStateOf(0.65f) }

    // Saat & Tarih
    var currentHour by remember { mutableStateOf("20") }
    var currentMin by remember { mutableStateOf("13") }
    var currentDateShort by remember { mutableStateOf("24 Ara, Per") }
    var batteryPct by remember { mutableStateOf(100) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount.coerceAtLeast(1) })

    // Arka plan iş parçacığında uygulama yükleme (takılmaları önler)
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { loadInstalledApps(context) }
        installedApps = loaded
        if (homeItems.isEmpty() && loaded.isNotEmpty()) {
            homeItems = loaded.take(8).map {
                HomeItem(id = it.packageName, title = it.label, packageName = it.packageName, pageIndex = 0)
            }
        }
        while (true) {
            val now = Date()
            currentHour = SimpleDateFormat("HH", Locale("tr")).format(now)
            currentMin = SimpleDateFormat("mm", Locale("tr")).format(now)
            currentDateShort = SimpleDateFormat("d MMM, EEE", Locale("tr")).format(now)
            batteryPct = getBatteryPercentage(context)
            delay(10000)
        }
    }

    // 10 Farklı Duvar Kağıdı Teması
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpaperBrush)
            .pointerInput(screenWidthPx) {
                var startX = 0f
                detectVerticalDragGestures(
                    onDragStart = { offset -> startX = offset.x },
                    onVerticalDrag = { _, dragAmount ->
                        if (activeBuiltInApp == null && !showSettings && selectedItemForMenu == null) {
                            if (dragAmount > 30 && !showDrawer) {
                                if (startX < screenWidthPx * 0.35f) {
                                    showControlCenter = false; showNotifications = true
                                } else if (startX > screenWidthPx * 0.65f) {
                                    showNotifications = false; showControlCenter = true
                                } else {
                                    showControlCenter = false; showNotifications = false; showDrawer = true
                                }
                            } else if (dragAmount < -30) {
                                showControlCenter = false; showNotifications = false; showDrawer = true
                            }
                        }
                    }
                )
            }
    ) {
        // 1. Üst Durum Çubuğu
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showControlCenter = false; showNotifications = true }.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$currentHour:$currentMin", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (showFpsOverlay) {
                    Spacer(Modifier.width(8.dp))
                    Text("120 FPS", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showNotifications = false; showControlCenter = true }.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (tileStates["wifi"] == true) Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(15.dp))
                if (tileStates["bt"] == true) Icon(Icons.Rounded.Bluetooth, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Text("%$batteryPct", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // 2. Ana Ekran Sayfaları
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 56.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
                val pageItems = homeItems.filter { it.pageIndex == page && it.packageName !in hiddenApps }
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (page == 0 && showClockWidget) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            // Saate basınca Loho Saat & Alarm açılır
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { activeBuiltInApp = "clock" }.padding(horizontal = 6.dp)
                            ) {
                                Text(currentHour, color = Color.White, fontSize = (64 * fontScale).sp, fontWeight = FontWeight.Light)
                                Text(currentMin, color = Color.White.copy(0.95f), fontSize = (28 * fontScale).sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                            }
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(top = 8.dp)) {
                                // Tarihe basınca Loho Takvim açılır
                                Text(
                                    currentDateShort, color = Color.White, fontSize = 18.sp,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeBuiltInApp = "calendar" }.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                // Dereceye basınca Loho Hava Durumu açılır
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeBuiltInApp = "weather" }.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("11°", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    if (page == 0 && showSearchWidget) {
                        Surface(
                            color = Color.White.copy(0.16f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth().clickable { showDrawer = true }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Search, null, tint = Color.White.copy(0.8f), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Uygulama veya ayar ara...", color = Color.White.copy(0.75f), fontSize = 14.sp)
                            }
                        }
                    }

                    if (page == 0 && showBatteryWidget) {
                        Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color(0xFF30D158), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pil %$batteryPct • Optimum Performans", color = Color.White, fontSize = 12.sp)
                                }
                                Text("Loho OS 4.0", color = Color(0xFF64D2FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (page == 0 && showNotesWidget) {
                        Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { showPageEditor = true }) {
                            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EditNote, null, tint = Color(0xFFFFD60A))
                                Spacer(Modifier.width(8.dp))
                                Text(quickNote, color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }

                    // İkon Izgarası
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (page == 0) {
                            item {
                                LohoCustomIcon("Ayarlar", Icons.Rounded.Settings, listOf(Color(0xFF636366), Color(0xFF3A3A3C)), iconCornerRadius.dp) {
                                    showSettings = true
                                }
                            }
                            item {
                                LohoCustomIcon("Dosyalar", Icons.Rounded.FolderOpen, listOf(Color(0xFFFF9F0A), Color(0xFFFF6B00)), iconCornerRadius.dp) {
                                    activeBuiltInApp = "files"
                                }
                            }
                            item {
                                LohoCustomIcon("Saat", Icons.Rounded.AccessAlarms, listOf(Color(0xFF0A84FF), Color(0xFF0040DD)), iconCornerRadius.dp) {
                                    activeBuiltInApp = "clock"
                                }
                            }
                            item {
                                LohoCustomIcon("Widget+", Icons.Rounded.Widgets, listOf(Color(0xFF5856D6), Color(0xFF3634A3)), iconCornerRadius.dp) {
                                    showPageEditor = true
                                }
                            }
                        }

                        items(pageItems, key = { it.id }) { item ->
                            var dragMoved by remember { mutableStateOf(false) }
                            var tempX by remember(item.offsetX) { mutableStateOf(item.offsetX) }
                            var tempY by remember(item.offsetY) { mutableStateOf(item.offsetY) }

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(tempX.roundToInt(), tempY.roundToInt()) }
                                    .pointerInput(item.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { dragMoved = false; selectedItemForMenu = item },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (abs(dragAmount.x) > 3f || abs(dragAmount.y) > 3f) {
                                                    dragMoved = true; selectedItemForMenu = null
                                                    tempX += dragAmount.x; tempY += dragAmount.y
                                                }
                                            },
                                            onDragEnd = {
                                                if (dragMoved) {
                                                    homeItems = homeItems.map { if (it.id == item.id) it.copy(offsetX = tempX, offsetY = tempY) else it }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val app = appMap[item.packageName]
                                if (app != null) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { launchApp(context, app.packageName) }.padding(4.dp)
                                    ) {
                                        Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(54.dp).clip(RoundedCornerShape(iconCornerRadius.dp)))
                                        Spacer(Modifier.height(5.dp))
                                        Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sayfa Noktaları
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
                repeat(pageCount) { index ->
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp)
                            .size(if (pagerState.currentPage == index) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == index) Color.White else Color.White.copy(0.4f))
                    )
                }
            }

            // Alt Dock
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                    .clip(RoundedCornerShape(30.dp)).background(Color.White.copy(0.18f))
                    .border(1.dp, Color.White.copy(0.25f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LohoCustomIcon(null, Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF1F9E42)), iconCornerRadius.dp) { openIntentSafe(context, Intent(Intent.ACTION_DIAL)) }
                LohoCustomIcon(null, Icons.Rounded.ChatBubble, listOf(Color(0xFF0A84FF), Color(0xFF0051A8)), iconCornerRadius.dp) {
                    openIntentSafe(context, Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) })
                }
                LohoCustomIcon(null, Icons.Rounded.Apps, listOf(Color(0xFF5856D6), Color(0xFF0A84FF)), iconCornerRadius.dp) { showDrawer = true }
                LohoCustomIcon(null, Icons.Rounded.Calculate, listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)), iconCornerRadius.dp) { activeBuiltInApp = "calc" }
            }
        }

        // 3. XOS Tarzı Uzun Basma Menüsü
        selectedItemForMenu?.let { item ->
            val pkg = item.packageName
            val isLocked = pkg != null && pkg in lockedApps
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.35f)).clickable { selectedItemForMenu = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(0.86f).clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF232326).copy(0.96f)).border(0.8.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp))
                        .clickable(enabled = false) {}
                ) {
                    if (pkg != null) {
                        Row(modifier = Modifier.fillMaxWidth().clickable {
                            lockedApps = if (isLocked) lockedApps - pkg else lockedApps + pkg
                            selectedItemForMenu = null
                        }.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null, tint = Color.White)
                            Spacer(Modifier.width(14.dp))
                            Text(if (isLocked) "Uygulama Kilidini Aç" else "Bu Uygulamayı Kilitle", color = Color.White, fontSize = 15.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable {
                            hiddenApps = hiddenApps + pkg
                            selectedItemForMenu = null
                        }.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = Color.White)
                            Spacer(Modifier.width(14.dp))
                            Text("Bu Uygulamayı Gizle", color = Color.White, fontSize = 15.sp)
                        }
                        HorizontalDivider(color = Color.White.copy(0.12f))
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PopupActionItem(Icons.Rounded.Share, "Paylaş") { if (pkg != null) shareText(context, "https://play.google.com/store/apps/details?id=$pkg"); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.Close, "Kaldır") { homeItems = homeItems.filterNot { it.id == item.id }; selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.DeleteOutline, "Sil") { if (pkg != null) uninstallApp(context, pkg); selectedItemForMenu = null }
                        PopupActionItem(Icons.Rounded.Info, "Uygulama bilgileri") { if (pkg != null) openAppDetails(context, pkg); selectedItemForMenu = null }
                    }
                }
            }
        }

        // 4. Dahili Loho Sistem Uygulamaları (Saat, Takvim, Hava Durumu, Hesap Makinesi, Dosya Yöneticisi)
        when (activeBuiltInApp) {
            "clock" -> LohoClockApp(currentHour, currentMin) { activeBuiltInApp = null }
            "calendar" -> LohoCalendarApp(currentDateShort) { activeBuiltInApp = null }
            "weather" -> LohoWeatherApp { activeBuiltInApp = null }
            "calc" -> LohoCalculatorApp { activeBuiltInApp = null }
            "files" -> LohoFileManagerApp(context) { activeBuiltInApp = null }
        }

        // 5. Uygulama Çekmecesi
        AnimatedVisibility(visible = showDrawer, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoAppDrawer(
                apps = installedApps.filter { it.packageName !in hiddenApps },
                cornerRadius = iconCornerRadius,
                onClose = { showDrawer = false },
                onAppClick = { pkg -> launchApp(context, pkg); showDrawer = false },
                onAddToHome = { app ->
                    if (homeItems.none { it.packageName == app.packageName }) {
                        homeItems = homeItems + HomeItem(app.packageName, app.label, app.packageName, pageIndex = pagerState.currentPage)
                    }
                    showDrawer = false
                },
                onUninstall = { pkg -> uninstallApp(context, pkg) }
            )
        }

        // 6. Hızlı Erişim Paneli (Tüm Hizmetler + Düzenleme)
        AnimatedVisibility(visible = showControlCenter, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            LohoControlCenter(
                allTiles = allQuickTiles, visibleTileIds = visibleTileIds, tileStates = tileStates,
                brightness = brightnessLevel, volume = volumeLevel,
                onToggleVisible = { id -> visibleTileIds = if (id in visibleTileIds) visibleTileIds - id else visibleTileIds + id },
                onTileClick = { id ->
                    if (id == "flash") {
                        val res = toggleFlashlight(context, tileStates[id] != true)
                        tileStates = tileStates + (id to res)
                    } else if (id == "calc") {
                        showControlCenter = false; activeBuiltInApp = "calc"
                    } else {
                        tileStates = tileStates + (id to (tileStates[id] != true))
                    }
                },
                onBrightnessChange = { brightnessLevel = it },
                onVolumeChange = { level ->
                    volumeLevel = level
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (level * am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).toInt(), 0)
                },
                onClose = { showControlCenter = false }
            )
        }

        // 7. Bildirim Merkezi
        AnimatedVisibility(visible = showNotifications, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.88f)).clickable { showNotifications = false }.padding(top = 60.dp, start = 20.dp, end = 20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("$currentHour:$currentMin", color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light)
                    Text(currentDateShort, color = Color.White.copy(0.75f), fontSize = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Loho Bildirim Merkezi", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Pil %$batteryPct • Kilitli: ${lockedApps.size} • Gizli: ${hiddenApps.size}", color = Color.White.copy(0.75f), fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 8. Ayrıntılı XOS Tarzı Loho Ayarlar
        if (showSettings) {
            LohoSettingsScreen(
                iconCornerRadius = iconCornerRadius, onCornerChange = { iconCornerRadius = it },
                fontScale = fontScale, onFontScaleChange = { fontScale = it },
                wallpaperPreset = wallpaperPreset, onWallpaperPreset = { wallpaperPreset = it },
                overlayAlpha = overlayAlpha, onOverlayAlpha = { overlayAlpha = it },
                volumeLevel = volumeLevel, onVolumeChange = { volumeLevel = it },
                isWifiOn = tileStates["wifi"] == true, onWifiToggle = { tileStates = tileStates + ("wifi" to (tileStates["wifi"] != true)) },
                isBtOn = tileStates["bt"] == true, onBtToggle = { tileStates = tileStates + ("bt" to (tileStates["bt"] != true)) },
                showFpsOverlay = showFpsOverlay, onFpsToggle = { showFpsOverlay = it },
                animationScale = animationScale, onAnimationScale = { animationScale = it },
                gpuRendering = gpuRendering, onGpuToggle = { gpuRendering = it },
                usbDebugging = usbDebugging, onUsbToggle = { usbDebugging = it },
                lockedCount = lockedApps.size, hiddenCount = hiddenApps.size, onResetHidden = { hiddenApps = emptySet() },
                showClockWidget = showClockWidget, onClockToggle = { showClockWidget = it },
                showSearchWidget = showSearchWidget, onSearchToggle = { showSearchWidget = it },
                showBatteryWidget = showBatteryWidget, onBatteryToggle = { showBatteryWidget = it },
                showNotesWidget = showNotesWidget, onNotesToggle = { showNotesWidget = it },
                batteryPct = batteryPct, onSetDefaultHome = { openIntentSafe(context, Intent(Settings.ACTION_HOME_SETTINGS)) },
                onClose = { showSettings = false }
            )
        }

        // 9. Widget & Sayfa Düzenleyici
        if (showPageEditor) {
            AlertDialog(
                onDismissRequest = { showPageEditor = false },
                containerColor = Color(0xFF1C1C1E),
                title = { Text("Widget & Sayfa Yöneticisi", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Toplam Sayfa: $pageCount", color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { pageCount++ }, modifier = Modifier.weight(1f)) { Text("Sayfa Ekle") }
                            OutlinedButton(onClick = { if (pageCount > 1) pageCount-- }, modifier = Modifier.weight(1f)) { Text("Sil") }
                        }
                        HorizontalDivider(color = Color.White.copy(0.12f))
                        WidgetToggleRow("Saat & Hava Durumu", showClockWidget) { showClockWidget = it }
                        WidgetToggleRow("Arama Çubuğu", showSearchWidget) { showSearchWidget = it }
                        WidgetToggleRow("Pil & Sistem Durumu", showBatteryWidget) { showBatteryWidget = it }
                        WidgetToggleRow("Hızlı Not", showNotesWidget) { showNotesWidget = it }
                        if (showNotesWidget) {
                            OutlinedTextField(value = quickNote, onValueChange = { quickNote = it }, label = { Text("Not") }, singleLine = true)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showPageEditor = false }) { Text("Tamam") } }
            )
        }
    }
}

@Composable
fun WidgetToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// --- DAHİLİ UYGULAMA 1: SAAT & ALARM ---
@Composable
fun LohoClockApp(hour: String, min: String, onClose: () -> Unit) {
    var alarms by remember {
        mutableStateOf(
            listOf(
                AlarmItem(1, "07:00", "Sabah Alarmı", true),
                AlarmItem(2, "08:30", "Hatırlatıcı", false)
            )
        )
    }
    var newTime by remember { mutableStateOf("09:00") }
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loho Saat & Alarm", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(16.dp))
        Text("$hour:$min", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = newTime, onValueChange = { newTime = it }, label = { Text("Saat (09:00)") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { alarms = alarms + AlarmItem(alarms.size + 1, newTime, "Yeni Alarm", true) }) { Text("Ekle") }
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(alarms, key = { it.id }) { alarm ->
                Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(alarm.time, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                            Text(alarm.label, color = Color.Gray, fontSize = 13.sp)
                        }
                        Switch(checked = alarm.enabled, onCheckedChange = { c ->
                            alarms = alarms.map { if (it.id == alarm.id) it.copy(enabled = c) else it }
                        })
                    }
                }
            }
        }
    }
}

// --- DAHİLİ UYGULAMA 2: TAKVİM ---
@Composable
fun LohoCalendarApp(todayText: String, onClose: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loho Takvim", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Text("Aralık 2026 • $todayText", color = Color(0xFF0A84FF), fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(7), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")) { d ->
                Text(d, color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            items((1..31).toList()) { day ->
                val isToday = day == 24
                Box(
                    modifier = Modifier.aspectRatio(1f).clip(CircleShape).background(if (isToday) Color(0xFF0A84FF) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) { Text("$day", color = Color.White, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal) }
            }
        }
    }
}

// --- DAHİLİ UYGULAMA 3: HAVA DURUMU ---
@Composable
fun LohoWeatherApp(onClose: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF141E30), Color(0xFF243B55)))).statusBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("İstanbul, Kartal", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(24.dp))
        Text("11°", color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Thin, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Parçalı Bulutlu • Nem %68 • Rüzgar 14 km/s", color = Color.White.copy(0.85f), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(28.dp))
        listOf("Cuma" to "12° / 7°", "Cumartesi" to "10° / 6°", "Pazar" to "9° / 5°", "Pazartesi" to "13° / 7°").forEach { (day, temp) ->
            Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(day, color = Color.White, fontSize = 15.sp)
                    Text(temp, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// --- DAHİLİ UYGULAMA 4: HESAP MAKİNESİ ---
@Composable
fun LohoCalculatorApp(onClose: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var firstNum by remember { mutableStateOf<Double?>(null) }
    var op by remember { mutableStateOf<String?>(null) }
    val keys = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )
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
                                        val b = display.toDoubleOrNull() ?: 0.0
                                        val a = firstNum ?: 0.0
                                        val res = when (op) {
                                            "+" -> a + b; "-" -> a - b; "×" -> a * b
                                            "÷" -> if (b != 0.0) a / b else 0.0
                                            else -> b
                                        }
                                        display = if (res % 1.0 == 0.0) res.toLong().toString() else res.toString()
                                        firstNum = null; op = null
                                    }
                                    else -> display = if (display == "0" && key != ".") key else display + key
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isOp) Color(0xFFFF9F0A) else Color(0xFF2C2C2E)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(if (key == "0") 2f else 1f).height(64.dp)
                        ) { Text(key, color = Color.White, fontSize = 22.sp) }
                    }
                }
            }
        }
    }
}

// --- DAHİLİ UYGULAMA 5: DOSYA YÖNETİCİSİ ---
@Composable
fun LohoFileManagerApp(context: Context, onClose: () -> Unit) {
    val stat = remember { StatFs(Environment.getDataDirectory().path) }
    val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val categories = listOf(
        Triple("Görseller", Icons.Rounded.Image, Color(0xFF30D158)),
        Triple("Videolar", Icons.Rounded.VideoLibrary, Color(0xFFFF375F)),
        Triple("Müzik", Icons.Rounded.MusicNote, Color(0xFF5E5CE6)),
        Triple("Belgeler", Icons.Rounded.Description, Color(0xFF0A84FF)),
        Triple("APK Dosyaları", Icons.Rounded.Android, Color(0xFF34C759)),
        Triple("İndirilenler", Icons.Rounded.Download, Color(0xFFFF9F0A))
    )
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loho Dosyalar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(12.dp))
        Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Dahili Depolama", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("${totalGb - freeGb} GB kullanıldı / $totalGb GB toplam ($freeGb GB boş)", color = Color.Gray, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (totalGb > 0) ((totalGb - freeGb).toFloat() / totalGb.toFloat()) else 0.5f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(categories) { (name, icon, color) ->
                Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(18.dp), modifier = Modifier.clickable {
                    openIntentSafe(context, Intent(Intent.ACTION_VIEW).apply { type = "*/*" })
                }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = color, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun PopupActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 6.dp)) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White.copy(0.92f), fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 13.sp)
    }
}

@Composable
fun LohoSettingsScreen(
    iconCornerRadius: Float, onCornerChange: (Float) -> Unit,
    fontScale: Float, onFontScaleChange: (Float) -> Unit,
    wallpaperPreset: Int, onWallpaperPreset: (Int) -> Unit,
    overlayAlpha: Float, onOverlayAlpha: (Float) -> Unit,
    volumeLevel: Float, onVolumeChange: (Float) -> Unit,
    isWifiOn: Boolean, onWifiToggle: () -> Unit,
    isBtOn: Boolean, onBtToggle: () -> Unit,
    showFpsOverlay: Boolean, onFpsToggle: (Boolean) -> Unit,
    animationScale: String, onAnimationScale: (String) -> Unit,
    gpuRendering: Boolean, onGpuToggle: (Boolean) -> Unit,
    usbDebugging: Boolean, onUsbToggle: (Boolean) -> Unit,
    lockedCount: Int, hiddenCount: Int, onResetHidden: () -> Unit,
    showClockWidget: Boolean, onClockToggle: (Boolean) -> Unit,
    showSearchWidget: Boolean, onSearchToggle: (Boolean) -> Unit,
    showBatteryWidget: Boolean, onBatteryToggle: (Boolean) -> Unit,
    showNotesWidget: Boolean, onNotesToggle: (Boolean) -> Unit,
    batteryPct: Int, onSetDefaultHome: () -> Unit, onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activePage by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        Triple("wifi", "Wi-Fi ve Ağ Ayarları", Pair(Icons.Rounded.Wifi, Color(0xFF0A84FF))),
        Triple("bt", "Bluetooth ve Bağlı Cihazlar", Pair(Icons.Rounded.Bluetooth, Color(0xFF5E5CE6))),
        Triple("display", "Ekran ve İkonlar", Pair(Icons.Rounded.DisplaySettings, Color(0xFF30D158))),
        Triple("sound", "Ses ve Titreşim", Pair(Icons.Rounded.VolumeUp, Color(0xFFFF9F0A))),
        Triple("wallpaper", "Duvar Kağıdı (10 Tema)", Pair(Icons.Rounded.Wallpaper, Color(0xFFFF375F))),
        Triple("privacy", "Gizlilik ve Uygulama Kilidi", Pair(Icons.Rounded.Lock, Color(0xFFBF5AF2))),
        Triple("widgets", "Ana Ekran ve Widget'lar", Pair(Icons.Rounded.Widgets, Color(0xFF64D2FF))),
        Triple("battery", "Pil ve Sağlık", Pair(Icons.Rounded.BatteryChargingFull, Color(0xFF34C759))),
        Triple("dev", "Geliştirici Seçenekleri", Pair(Icons.Rounded.DeveloperMode, Color(0xFFFF453A))),
        Triple("about", "Loho OS 4.0 Hakkında", Pair(Icons.Rounded.Info, Color(0xFF8E8E93)))
    )

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activePage != null) IconButton(onClick = { activePage = null }) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
                Text(if (activePage == null) "Loho Ayarlar" else categories.first { it.first == activePage }.second, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }

        if (activePage == null) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Ayarlarda ara (wifi, geliştirici, ses...)") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            )
            val filtered = if (query.isBlank()) categories else categories.filter { it.second.contains(query, ignoreCase = true) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered) { (id, title, iconPair) ->
                    Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { activePage = id }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconPair.second), contentAlignment = Alignment.Center) {
                                Icon(iconPair.first, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (activePage) {
                        "wifi" -> {
                            WidgetToggleRow("Wi-Fi", isWifiOn) { onWifiToggle() }
                            Text("Bağlı Ağ: Ev_WiFi_5G (Hız: 866 Mbps)", color = Color(0xFF30D158), fontSize = 13.sp)
                            Text("Diğer Ağlar: Misafir_Net • Fiber_2.4G", color = Color.Gray, fontSize = 12.sp)
                        }
                        "bt" -> {
                            WidgetToggleRow("Bluetooth", isBtOn) { onBtToggle() }
                            Text("Cihaz Adı: Infinix GT 30 Pro (Loho OS)", color = Color.Gray, fontSize = 13.sp)
                        }
                        "display" -> {
                            Text("İkon Köşe Yuvarlaklığı: ${iconCornerRadius.toInt()} dp", color = Color.White)
                            Slider(value = iconCornerRadius, onValueChange = onCornerChange, valueRange = 6f..30f)
                            Text("Saat Boyutu: ${(fontScale * 100).toInt()}%", color = Color.White)
                            Slider(value = fontScale, onValueChange = onFontScaleChange, valueRange = 0.7f..1.3f)
                        }
                        "sound" -> {
                            Text("Medya Ses Seviyesi: ${(volumeLevel * 100).toInt()}%", color = Color.White)
                            Slider(value = volumeLevel, onValueChange = onVolumeChange)
                        }
                        "wallpaper" -> {
                            LazyVerticalGrid(columns = GridCells.Fixed(5), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(100.dp)) {
                                items((0..9).toList()) { idx ->
                                    FilterChip(selected = wallpaperPreset == idx, onClick = { onWallpaperPreset(idx) }, label = { Text("T${idx + 1}", fontSize = 11.sp) })
                                }
                            }
                            Text("Karartma: ${(overlayAlpha * 100).toInt()}%", color = Color.White)
                            Slider(value = overlayAlpha, onValueChange = onOverlayAlpha, valueRange = 0f..0.8f)
                        }
                        "privacy" -> {
                            Text("Kilitli Uygulamalar: $lockedCount • Gizli: $hiddenCount", color = Color.White)
                            Button(onClick = onResetHidden, modifier = Modifier.fillMaxWidth()) { Text("Tüm Gizli Uygulamaları Göster") }
                        }
                        "widgets" -> {
                            WidgetToggleRow("Saat & Hava Durumu", showClockWidget, onClockToggle)
                            WidgetToggleRow("Arama Çubuğu", showSearchWidget, onSearchToggle)
                            WidgetToggleRow("Pil & Sistem Durumu", showBatteryWidget, onBatteryToggle)
                            WidgetToggleRow("Hızlı Not", showNotesWidget, onNotesToggle)
                        }
                        "battery" -> {
                            Text("Anlık Pil Seviyesi: %$batteryPct", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Pil Sağlığı: İyi • Sıcaklık: Normal", color = Color(0xFF30D158), fontSize = 13.sp)
                        }
                        "dev" -> {
                            WidgetToggleRow("Canlı FPS Sayacını Göster", showFpsOverlay, onFpsToggle)
                            WidgetToggleRow("GPU Hızlandırma", gpuRendering, onGpuToggle)
                            WidgetToggleRow("USB Hata Ayıklama (Simülasyon)", usbDebugging, onUsbToggle)
                            Text("Animasyon Ölçeği: $animationScale", color = Color.White, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("0x", "0.5x", "1.0x", "1.5x").forEach { s ->
                                    FilterChip(selected = animationScale == s, onClick = { onAnimationScale(s) }, label = { Text(s) })
                                }
                            }
                        }
                        "about" -> {
                            Text("Loho OS 4.0 Ultimate • Bato Apps", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("Sürüm: 4.0.0 • Motor: Kotlin Compose", color = Color.Gray, fontSize = 13.sp)
                            Button(onClick = onSetDefaultHome, modifier = Modifier.fillMaxWidth()) { Text("Varsayılan Ana Ekran Olarak Seç") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LohoControlCenter(
    allTiles: List<QuickTileData>, visibleTileIds: Set<String>, tileStates: Map<String, Boolean>,
    brightness: Float, volume: Float,
    onToggleVisible: (String) -> Unit, onTileClick: (String) -> Unit,
    onBrightnessChange: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onClose: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    val displayTiles = if (editMode) allTiles else allTiles.filter { it.id in visibleTileIds }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.86f)).clickable { onClose() }.padding(top = 52.dp, start = 14.dp, end = 14.dp)) {
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF1C1C1E)).border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(30.dp)).clickable(enabled = false) {}.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (editMode) "Paneli Düzenle" else "Hızlı Erişim Paneli", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = { editMode = !editMode }) { Icon(if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit, null, tint = Color(0xFF0A84FF)) }
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                }
            }
            LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 310.dp)) {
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
                Text("Parlaklık", color = Color.White, fontSize = 12.sp)
                Slider(value = brightness, onValueChange = onBrightnessChange)
                Text("Medya Sesi", color = Color.White, fontSize = 12.sp)
                Slider(value = volume, onValueChange = onVolumeChange)
            }
        }
    }
}

@Composable
fun LohoCustomIcon(label: String?, icon: ImageVector, colors: List<Color>, cornerRadius: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clickable { onClick() }) {
        Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(cornerRadius)).background(Brush.linearGradient(colors)).border(0.5.dp, Color.White.copy(0.35f), RoundedCornerShape(cornerRadius)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(27.dp))
        }
        if (label != null) {
            Spacer(Modifier.height(5.dp))
            Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LohoAppDrawer(
    apps: List<AppInfo>, cornerRadius: Float, onClose: () -> Unit,
    onAppClick: (String) -> Unit, onAddToHome: (AppInfo) -> Unit, onUninstall: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }
    Column(modifier = Modifier.fillMaxSize().background(Color(0xF5101014)).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = { Text("Uygulama ara...", color = Color.Gray) }, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) }, singleLine = true, shape = RoundedCornerShape(24.dp), modifier = Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.clip(CircleShape).background(Color.White.copy(0.14f))) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
            items(filteredApps, key = { it.packageName }) { app ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = { onAppClick(app.packageName) }, onLongClick = { menuApp = app }).padding(4.dp)) {
                    Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(54.dp).clip(RoundedCornerShape(cornerRadius.dp)))
                    Spacer(Modifier.height(6.dp))
                    Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
    menuApp?.let { app ->
        AlertDialog(
            onDismissRequest = { menuApp = null }, containerColor = Color(0xFF1C1C1E), title = { Text(app.label, color = Color.White) },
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
        }, "Uygulamayı Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

private fun openIntentSafe(context: Context, intent: Intent) {
    try { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) } catch (_: Exception) {}
}

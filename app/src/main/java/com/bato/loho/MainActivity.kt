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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

data class AppInfo(
    val label: String,
    val packageName: String,
    val icon: ImageBitmap
)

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

data class QuickTileData(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val activeColor: Color
)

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
    val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }

    // Paneller
    var showDrawer by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPageEditor by remember { mutableStateOf(false) }

    // Çoklu Ana Ekran, Kilitli & Gizli Uygulamalar
    var pageCount by remember { mutableStateOf(3) }
    var homeItems by remember { mutableStateOf<List<HomeItem>>(emptyList()) }
    var lockedApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hiddenApps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedItemForMenu by remember { mutableStateOf<HomeItem?>(null) }
    var openFolder by remember { mutableStateOf<HomeItem?>(null) }

    // Widget & Görünüm Ayarları
    var showClockWidget by remember { mutableStateOf(true) }
    var showBatteryWidget by remember { mutableStateOf(true) }
    var showNotesWidget by remember { mutableStateOf(true) }
    var quickNote by remember { mutableStateOf("Loho OS 3.0 hazır") }
    var iconCornerRadius by remember { mutableStateOf(16f) }
    var wallpaperPreset by remember { mutableStateOf(0) }
    var overlayAlpha by remember { mutableStateOf(0.20f) }
    var fontScale by remember { mutableStateOf(1.0f) }

    // Hızlı Erişim Tüm Hizmetler & Düzenleme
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
    var visibleTileIds by remember {
        mutableStateOf(allQuickTiles.take(12).map { it.id }.toSet())
    }
    var tileStates by remember {
        mutableStateOf(
            mapOf(
                "wifi" to true, "data" to true, "rotate" to true,
                "location" to true, "dark" to true
            )
        )
    }
    var brightnessLevel by remember { mutableStateOf(0.75f) }
    var volumeLevel by remember { mutableStateOf(0.65f) }

    // Saat & Tarih
    var currentHour by remember { mutableStateOf("20") }
    var currentMin by remember { mutableStateOf("13") }
    var currentDateShort by remember { mutableStateOf("24 Ara, Per") }
    var batteryPct by remember { mutableStateOf(100) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount.coerceAtLeast(1) })

    LaunchedEffect(Unit) {
        val loaded = loadInstalledApps(context)
        installedApps = loaded
        if (homeItems.isEmpty() && loaded.isNotEmpty()) {
            val initial = mutableListOf<HomeItem>()
            loaded.take(8).forEach { app ->
                initial.add(HomeItem(id = app.packageName, title = app.label, packageName = app.packageName, pageIndex = 0))
            }
            if (loaded.size > 8) {
                initial.add(
                    HomeItem(
                        id = "folder_sosyal",
                        title = "Klasör 1",
                        isFolder = true,
                        folderApps = loaded.drop(8).take(4).map { it.packageName },
                        pageIndex = 1
                    )
                )
            }
            homeItems = initial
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

    val wallpaperBrush = when (wallpaperPreset) {
        1 -> Brush.verticalGradient(listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)))
        2 -> Brush.verticalGradient(listOf(Color(0xFF1F1C2C), Color(0xFF928DAB)))
        3 -> Brush.verticalGradient(listOf(Color(0xFF232526), Color(0xFF414345)))
        4 -> Brush.verticalGradient(listOf(Color(0xFF000428), Color(0xFF004E92)))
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
                        if (dragAmount > 30 && !showDrawer && selectedItemForMenu == null) {
                            if (startX < screenWidthPx * 0.35f) {
                                showControlCenter = false
                                showNotifications = true
                            } else if (startX > screenWidthPx * 0.65f) {
                                showNotifications = false
                                showControlCenter = true
                            } else {
                                showControlCenter = false
                                showNotifications = false
                                showDrawer = true
                            }
                        } else if (dragAmount < -30 && selectedItemForMenu == null) {
                            showControlCenter = false
                            showNotifications = false
                            showDrawer = true
                        }
                    }
                )
            }
    ) {
        // 1. Üst Durum Çubuğu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        showControlCenter = false
                        showNotifications = true
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$currentHour:$currentMin", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.Notifications, null, tint = Color.White.copy(0.85f), modifier = Modifier.size(14.dp))
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        showNotifications = false
                        showControlCenter = true
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (tileStates["wifi"] == true) Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(15.dp))
                if (tileStates["bt"] == true) Icon(Icons.Rounded.Bluetooth, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Text("%$batteryPct", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // 2. Çoklu Ana Ekran Sayfaları
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 56.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) { page ->
                val pageItems = homeItems.filter { it.pageIndex == page && it.packageName !in hiddenApps }
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (page == 0 && showClockWidget) {
                        // Ekran görüntüsündeki gibi modern Saat + Tarih + Hava Durumu Widget'ı
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = currentHour,
                                    color = Color.White,
                                    fontSize = (64 * fontScale).sp,
                                    fontWeight = FontWeight.Light
                                )
                                Text(
                                    text = currentMin,
                                    color = Color.White.copy(0.95f),
                                    fontSize = (28 * fontScale).sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(top = 10.dp)) {
                                Text(currentDateShort, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Normal)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("11°", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }

                    // Sayfa İkon Izgarası (Sürükle-Bırak + Uzun Basma Menü)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (page == 0) {
                            item {
                                LohoCustomIcon("Loho Ayarlar", Icons.Rounded.Settings, listOf(Color(0xFF636366), Color(0xFF3A3A3C)), iconCornerRadius.dp) {
                                    showSettings = true
                                }
                            }
                            item {
                                LohoCustomIcon("Sayfalar", Icons.Rounded.DashboardCustomize, listOf(Color(0xFF5856D6), Color(0xFF3634A3)), iconCornerRadius.dp) {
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
                                            onDragStart = {
                                                dragMoved = false
                                                selectedItemForMenu = item
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                if (abs(dragAmount.x) > 3f || abs(dragAmount.y) > 3f) {
                                                    dragMoved = true
                                                    selectedItemForMenu = null
                                                    tempX += dragAmount.x
                                                    tempY += dragAmount.y
                                                }
                                            },
                                            onDragEnd = {
                                                if (dragMoved) {
                                                    homeItems = homeItems.map {
                                                        if (it.id == item.id) it.copy(offsetX = tempX, offsetY = tempY) else it
                                                    }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                if (item.isFolder) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { openFolder = item }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(iconCornerRadius.dp))
                                                .background(Color.White.copy(0.22f))
                                                .border(1.dp, Color.White.copy(0.3f), RoundedCornerShape(iconCornerRadius.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Folder, null, tint = Color.White, modifier = Modifier.size(30.dp))
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(item.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    val app = appMap[item.packageName]
                                    if (app != null) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { launchApp(context, app.packageName) }
                                                .padding(4.dp)
                                        ) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(iconCornerRadius.dp))
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sayfa Noktaları
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { index ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (pagerState.currentPage == index) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == index) Color.White else Color.White.copy(0.4f))
                    )
                }
            }

            // Alt Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White.copy(0.18f))
                    .border(1.dp, Color.White.copy(0.25f), RoundedCornerShape(30.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LohoCustomIcon(null, Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF1F9E42)), iconCornerRadius.dp) {
                    openIntentSafe(context, Intent(Intent.ACTION_DIAL))
                }
                LohoCustomIcon(null, Icons.Rounded.ChatBubble, listOf(Color(0xFF0A84FF), Color(0xFF0051A8)), iconCornerRadius.dp) {
                    openIntentSafe(context, Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) })
                }
                LohoCustomIcon(null, Icons.Rounded.Apps, listOf(Color(0xFF5856D6), Color(0xFF0A84FF)), iconCornerRadius.dp) {
                    showDrawer = true
                }
                LohoCustomIcon(null, Icons.Rounded.PhotoCamera, listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)), iconCornerRadius.dp) {
                    openIntentSafe(context, Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                }
            }
        }

        // 3. XOS Tarzı Uzun Basma Menüsü (Ekran görüntüsündeki tasarım)
        selectedItemForMenu?.let { item ->
            val pkg = item.packageName
            val isLocked = pkg != null && pkg in lockedApps
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.35f))
                    .clickable { selectedItemForMenu = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF232326).copy(alpha = 0.96f))
                        .border(0.8.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp))
                        .clickable(enabled = false) {}
                ) {
                    // Üst Seçenekler: Kilitle / Gizle
                    if (pkg != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    lockedApps = if (isLocked) lockedApps - pkg else lockedApps + pkg
                                    selectedItemForMenu = null
                                }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(if (isLocked) "Uygulama Kilidini Aç" else "Bu Uygulamayı Kilitle", color = Color.White, fontSize = 15.sp)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hiddenApps = hiddenApps + pkg
                                    selectedItemForMenu = null
                                }
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            Text("Bu Uygulamayı Gizle", color = Color.White, fontSize = 15.sp)
                        }
                        HorizontalDivider(color = Color.White.copy(0.12f))
                    }

                    // Alt 4'lü Aksiyon Satırı: Paylaş / Kaldır / Sil / Uygulama Bilgileri
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PopupActionItem(Icons.Rounded.Share, "Paylaş") {
                            if (pkg != null) shareText(context, "https://play.google.com/store/apps/details?id=$pkg")
                            selectedItemForMenu = null
                        }
                        PopupActionItem(Icons.Rounded.Close, "Kaldır") {
                            homeItems = homeItems.filterNot { it.id == item.id }
                            selectedItemForMenu = null
                        }
                        PopupActionItem(Icons.Rounded.DeleteOutline, "Sil") {
                            if (pkg != null) uninstallApp(context, pkg)
                            selectedItemForMenu = null
                        }
                        PopupActionItem(Icons.Rounded.Info, "Uygulama bilgileri") {
                            if (pkg != null) openAppDetails(context, pkg)
                            selectedItemForMenu = null
                        }
                    }
                }
            }
        }

        // 4. Uygulama Çekmecesi
        AnimatedVisibility(
            visible = showDrawer,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            LohoAppDrawer(
                apps = installedApps.filter { it.packageName !in hiddenApps },
                cornerRadius = iconCornerRadius,
                onClose = { showDrawer = false },
                onAppClick = { pkg ->
                    launchApp(context, pkg)
                    showDrawer = false
                },
                onAddToHome = { app ->
                    if (homeItems.none { it.packageName == app.packageName }) {
                        homeItems = homeItems + HomeItem(app.packageName, app.label, app.packageName, pageIndex = pagerState.currentPage)
                    }
                    showDrawer = false
                },
                onUninstall = { pkg -> uninstallApp(context, pkg) }
            )
        }

        // 5. Düzenlenebilir Hızlı Erişim Paneli (Tüm Hizmetler)
        AnimatedVisibility(
            visible = showControlCenter,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            LohoControlCenter(
                allTiles = allQuickTiles,
                visibleTileIds = visibleTileIds,
                tileStates = tileStates,
                brightness = brightnessLevel,
                volume = volumeLevel,
                onToggleVisible = { id ->
                    visibleTileIds = if (id in visibleTileIds) visibleTileIds - id else visibleTileIds + id
                },
                onTileClick = { id ->
                    val current = tileStates[id] == true
                    val next = !current
                    if (id == "flash") {
                        val result = toggleFlashlight(context, next)
                        tileStates = tileStates + (id to result)
                    } else if (id == "calc") {
                        openIntentSafe(context, Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_CALCULATOR) })
                    } else {
                        tileStates = tileStates + (id to next)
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

        // 6. Bildirim Merkezi
        AnimatedVisibility(
            visible = showNotifications,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.88f))
                    .clickable { showNotifications = false }
                    .padding(top = 60.dp, start = 20.dp, end = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("$currentHour:$currentMin", color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light)
                    Text(currentDateShort, color = Color.White.copy(0.75f), fontSize = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Loho Bildirim Merkezi", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Pil %$batteryPct • Kilitli uygulama: ${lockedApps.size} • Gizli: ${hiddenApps.size}", color = Color.White.copy(0.75f), fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 7. İkonlu, Kategorilere Ayrılmış Loho Ayarlar
        if (showSettings) {
            LohoSettingsScreen(
                iconCornerRadius = iconCornerRadius,
                onCornerChange = { iconCornerRadius = it },
                fontScale = fontScale,
                onFontScaleChange = { fontScale = it },
                wallpaperPreset = wallpaperPreset,
                onWallpaperPreset = { wallpaperPreset = it },
                overlayAlpha = overlayAlpha,
                onOverlayAlpha = { overlayAlpha = it },
                volumeLevel = volumeLevel,
                onVolumeChange = { volumeLevel = it },
                isWifiOn = tileStates["wifi"] == true,
                onWifiToggle = { tileStates = tileStates + ("wifi" to (tileStates["wifi"] != true)) },
                isBtOn = tileStates["bt"] == true,
                onBtToggle = { tileStates = tileStates + ("bt" to (tileStates["bt"] != true)) },
                lockedCount = lockedApps.size,
                hiddenCount = hiddenApps.size,
                onResetHidden = { hiddenApps = emptySet() },
                showClockWidget = showClockWidget,
                onClockToggle = { showClockWidget = it },
                showBatteryWidget = showBatteryWidget,
                onBatteryToggle = { showBatteryWidget = it },
                showNotesWidget = showNotesWidget,
                onNotesToggle = { showNotesWidget = it },
                batteryPct = batteryPct,
                onSetDefaultHome = { openIntentSafe(context, Intent(Settings.ACTION_HOME_SETTINGS)) },
                onClose = { showSettings = false }
            )
        }

        // 8. Sayfa Düzenleyici
        if (showPageEditor) {
            AlertDialog(
                onDismissRequest = { showPageEditor = false },
                containerColor = Color(0xFF1C1C1E),
                title = { Text("Ana Sayfa Düzenleyici", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Toplam Sayfa: $pageCount", color = Color.White, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { pageCount++ }, modifier = Modifier.weight(1f)) { Text("Sayfa Ekle") }
                            OutlinedButton(
                                onClick = {
                                    if (pageCount > 1) {
                                        val last = pageCount - 1
                                        homeItems = homeItems.map { if (it.pageIndex == last) it.copy(pageIndex = 0) else it }
                                        pageCount--
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Son Sayfayı Sil") }
                        }
                        Button(
                            onClick = {
                                homeItems = homeItems.map { it.copy(offsetX = 0f, offsetY = 0f) }
                                showPageEditor = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("İkon Konumlarını Hizala / Sıfırla") }
                    }
                },
                confirmButton = { TextButton(onClick = { showPageEditor = false }) { Text("Tamam") } }
            )
        }

        // 9. Açılan Klasör
        openFolder?.let { folder ->
            AlertDialog(
                onDismissRequest = { openFolder = null },
                containerColor = Color(0xFF1C1C1E),
                title = { Text(folder.title, color = Color.White) },
                text = {
                    LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(folder.folderApps) { pkg ->
                            val app = appMap[pkg]
                            if (app != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                                    launchApp(context, pkg)
                                    openFolder = null
                                }) {
                                    Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(iconCornerRadius.dp)))
                                    Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { openFolder = null }) { Text("Kapat") } }
            )
        }
    }
}

@Composable
fun PopupActionItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp)
    ) {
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
    lockedCount: Int, hiddenCount: Int, onResetHidden: () -> Unit,
    showClockWidget: Boolean, onClockToggle: (Boolean) -> Unit,
    showBatteryWidget: Boolean, onBatteryToggle: (Boolean) -> Unit,
    showNotesWidget: Boolean, onNotesToggle: (Boolean) -> Unit,
    batteryPct: Int, onSetDefaultHome: () -> Unit, onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activePage by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        Triple("wifi", "Wi-Fi ve Ağ", Pair(Icons.Rounded.Wifi, Color(0xFF0A84FF))),
        Triple("bt", "Bluetooth ve Cihazlar", Pair(Icons.Rounded.Bluetooth, Color(0xFF5E5CE6))),
        Triple("display", "Ekran ve İkonlar", Pair(Icons.Rounded.DisplaySettings, Color(0xFF30D158))),
        Triple("sound", "Ses ve Titreşim", Pair(Icons.Rounded.VolumeUp, Color(0xFFFF9F0A))),
        Triple("wallpaper", "Duvar Kağıdı ve Tema", Pair(Icons.Rounded.Wallpaper, Color(0xFFFF375F))),
        Triple("privacy", "Gizlilik ve Uygulama Kilidi", Pair(Icons.Rounded.Lock, Color(0xFFBF5AF2))),
        Triple("widgets", "Ana Ekran ve Widget'lar", Pair(Icons.Rounded.Widgets, Color(0xFF64D2FF))),
        Triple("battery", "Pil ve Performans", Pair(Icons.Rounded.BatteryChargingFull, Color(0xFF34C759))),
        Triple("about", "Loho OS Hakkında", Pair(Icons.Rounded.Info, Color(0xFF8E8E93)))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activePage != null) {
                    IconButton(onClick = { activePage = null }) { Icon(Icons.Rounded.ArrowBack, null, tint = Color.White) }
                }
                Text(
                    if (activePage == null) "Loho Ayarlar" else categories.first { it.first == activePage }.second,
                    color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }

        if (activePage == null) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Ayarlarda ara (ekran, ses, wifi...)") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            val filtered = if (query.isBlank()) categories else categories.filter { it.second.contains(query, ignoreCase = true) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered) { (id, title, iconPair) ->
                    Surface(
                        color = Color(0xFF1C1C1E),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().clickable { activePage = id }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconPair.second),
                                contentAlignment = Alignment.Center
                            ) { Icon(iconPair.first, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                            Spacer(Modifier.width(14.dp))
                            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, null, tint = Color.Gray)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
            Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    when (activePage) {
                        "wifi" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Wi-Fi Durumu", color = Color.White, fontSize = 16.sp)
                            Switch(checked = isWifiOn, onCheckedChange = { onWifiToggle() })
                        }
                        "bt" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Bluetooth Durumu", color = Color.White, fontSize = 16.sp)
                            Switch(checked = isBtOn, onCheckedChange = { onBtToggle() })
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Sistem", "Okyanus", "Mor", "Koyu", "Gece").forEachIndexed { idx, name ->
                                    FilterChip(selected = wallpaperPreset == idx, onClick = { onWallpaperPreset(idx) }, label = { Text(name, fontSize = 11.sp) })
                                }
                            }
                            Text("Karartma Oranı: ${(overlayAlpha * 100).toInt()}%", color = Color.White)
                            Slider(value = overlayAlpha, onValueChange = onOverlayAlpha, valueRange = 0f..0.8f)
                        }
                        "privacy" -> {
                            Text("Kilitli Uygulamalar: $lockedCount", color = Color.White)
                            Text("Gizli Uygulamalar: $hiddenCount", color = Color.White)
                            Button(onClick = onResetHidden, modifier = Modifier.fillMaxWidth()) { Text("Tüm Gizli Uygulamaları Göster") }
                        }
                        "widgets" -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Saat & Hava Durumu", color = Color.White)
                                Switch(checked = showClockWidget, onCheckedChange = onClockToggle)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pil Bilgisi", color = Color.White)
                                Switch(checked = showBatteryWidget, onCheckedChange = onBatteryToggle)
                            }
                        }
                        "battery" -> Text("Anlık Pil Seviyesi: %$batteryPct", color = Color.White, fontSize = 18.sp)
                        "about" -> {
                            Text("Loho OS 3.0 • Bato Apps", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
    allTiles: List<QuickTileData>,
    visibleTileIds: Set<String>,
    tileStates: Map<String, Boolean>,
    brightness: Float, volume: Float,
    onToggleVisible: (String) -> Unit,
    onTileClick: (String) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    val displayTiles = if (editMode) allTiles else allTiles.filter { it.id in visibleTileIds }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.86f))
            .clickable { onClose() }
            .padding(top = 52.dp, start = 14.dp, end = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xFF1C1C1E))
                .border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(30.dp))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (editMode) "Paneli Düzenle" else "Hızlı Erişim Paneli", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = { editMode = !editMode }) {
                        Icon(if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit, null, tint = Color(0xFF0A84FF))
                    }
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                }
            }

            LazyVerticalGrid(columns = GridCells.Fixed(3), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 310.dp)) {
                items(displayTiles, key = { it.id }) { tile ->
                    val isVisible = tile.id in visibleTileIds
                    val isActive = tileStates[tile.id] == true
                    val bgColor = if (editMode) {
                        if (isVisible) Color(0xFF30D158).copy(0.35f) else Color.White.copy(0.08f)
                    } else {
                        if (isActive) tile.activeColor else Color.White.copy(0.12f)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .clickable { if (editMode) onToggleVisible(tile.id) else onTileClick(tile.id) }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                    ) {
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
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Brush.linearGradient(colors))
                .border(0.5.dp, Color.White.copy(0.35f), RoundedCornerShape(cornerRadius)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp)) }
        if (label != null) {
            Spacer(Modifier.height(6.dp))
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
            OutlinedTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                placeholder = { Text("Uygulama ara...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) },
                singleLine = true, shape = RoundedCornerShape(24.dp), modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose, modifier = Modifier.clip(CircleShape).background(Color.White.copy(0.14f))) {
                Icon(Icons.Rounded.Close, null, tint = Color.White)
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
            items(filteredApps, key = { it.packageName }) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).combinedClickable(
                        onClick = { onAppClick(app.packageName) }, onLongClick = { menuApp = app }
                    ).padding(4.dp)
                ) {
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
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}

private fun uninstallApp(context: Context, pkg: String) {
    try {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {}
}

private fun openAppDetails(context: Context, pkg: String) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {}
}

private fun shareText(context: Context, text: String) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Uygulamayı Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

private fun openIntentSafe(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {}
}

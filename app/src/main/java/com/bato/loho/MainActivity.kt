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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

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
    val pageIndex: Int = 0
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

    // Çoklu Ana Ekran & Gruplar
    var pageCount by remember { mutableStateOf(2) }
    var homeItems by remember { mutableStateOf<List<HomeItem>>(emptyList()) }
    var selectedItemForMenu by remember { mutableStateOf<HomeItem?>(null) }
    var openFolder by remember { mutableStateOf<HomeItem?>(null) }

    // Widget ve Görünüm Ayarları
    var showClockWidget by remember { mutableStateOf(true) }
    var showBatteryWidget by remember { mutableStateOf(true) }
    var showNotesWidget by remember { mutableStateOf(true) }
    var quickNote by remember { mutableStateOf("Loho OS hazır") }
    var iconCornerRadius by remember { mutableStateOf(16f) }
    var wallpaperPreset by remember { mutableStateOf(0) }
    var overlayAlpha by remember { mutableStateOf(0.25f) }

    // Hızlı Erişim Durumları
    var isFlashlightOn by remember { mutableStateOf(false) }
    var isWifiOn by remember { mutableStateOf(true) }
    var isBtOn by remember { mutableStateOf(false) }
    var isMobileDataOn by remember { mutableStateOf(true) }
    var isAirplaneOn by remember { mutableStateOf(false) }
    var isDndOn by remember { mutableStateOf(false) }
    var isAutoRotate by remember { mutableStateOf(true) }
    var isLocationOn by remember { mutableStateOf(true) }
    var isDarkMode by remember { mutableStateOf(true) }
    var brightnessLevel by remember { mutableStateOf(0.75f) }
    var volumeLevel by remember { mutableStateOf(0.65f) }

    // Saat & Pil
    var currentTime by remember { mutableStateOf("12:00") }
    var currentDate by remember { mutableStateOf("Perşembe, 24 Aralık") }
    var batteryPct by remember { mutableStateOf(100) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount.coerceAtLeast(1) })

    LaunchedEffect(Unit) {
        val loaded = loadInstalledApps(context)
        installedApps = loaded
        if (homeItems.isEmpty() && loaded.isNotEmpty()) {
            val initial = mutableListOf<HomeItem>()
            loaded.take(8).forEachIndexed { idx, app ->
                initial.add(
                    HomeItem(
                        id = app.packageName,
                        title = app.label,
                        packageName = app.packageName,
                        pageIndex = 0
                    )
                )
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
            currentTime = SimpleDateFormat("HH:mm", Locale("tr")).format(now)
            currentDate = SimpleDateFormat("EEEE, d MMMM", Locale("tr")).format(now)
                .replaceFirstChar { it.uppercase() }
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
                        if (dragAmount > 30 && !showDrawer) {
                            if (startX < screenWidthPx * 0.35f) {
                                showControlCenter = false
                                showNotifications = true
                            } else if (startX > screenWidthPx * 0.65f) {
                                showNotifications = false
                                showControlCenter = true
                            } else {
                                // Ekranın ortasından aşağı çekince uygulamalar açılsın
                                showControlCenter = false
                                showNotifications = false
                                showDrawer = true
                            }
                        } else if (dragAmount < -30) {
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
                Text(currentTime, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
                if (isWifiOn) Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(15.dp))
                if (isBtOn) Icon(Icons.Rounded.Bluetooth, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Text("%$batteryPct", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // 2. Çoklu Ana Ekran (HorizontalPager)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 56.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val pageItems = homeItems.filter { it.pageIndex == page }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (page == 0) {
                        if (showClockWidget) {
                            LohoClockWidget(currentTime, currentDate, batteryPct, showBatteryWidget)
                        }
                        if (showNotesWidget) {
                            Surface(
                                color = Color.White.copy(0.14f),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPageEditor = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.EditNote, null, tint = Color(0xFFFFD60A))
                                    Spacer(Modifier.width(10.dp))
                                    Text(quickNote, color = Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    // Sayfa İkon Izgarası
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (page == 0) {
                            item {
                                LohoCustomIcon(
                                    label = "Loho Ayarlar",
                                    icon = Icons.Rounded.Settings,
                                    colors = listOf(Color(0xFF636366), Color(0xFF3A3A3C)),
                                    cornerRadius = iconCornerRadius.dp
                                ) { showSettings = true }
                            }
                            item {
                                LohoCustomIcon(
                                    label = "Sayfalar",
                                    icon = Icons.Rounded.DashboardCustomize,
                                    colors = listOf(Color(0xFF5856D6), Color(0xFF3634A3)),
                                    cornerRadius = iconCornerRadius.dp
                                ) { showPageEditor = true }
                            }
                        }

                        items(pageItems, key = { it.id }) { item ->
                            if (item.isFolder) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = { openFolder = item },
                                            onLongClick = { selectedItemForMenu = item }
                                        )
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(iconCornerRadius.dp))
                                            .background(Color.White.copy(0.22f))
                                            .border(1.dp, Color.White.copy(0.3f), RoundedCornerShape(iconCornerRadius.dp))
                                            .padding(6.dp),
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
                                            .clip(RoundedCornerShape(14.dp))
                                            .combinedClickable(
                                                onClick = { launchApp(context, app.packageName) },
                                                onLongClick = { selectedItemForMenu = item }
                                            )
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

            // Sayfa Noktaları + Arama/Uygulamalar Hapı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LohoCustomIcon(null, Icons.Rounded.Call, listOf(Color(0xFF34C759), Color(0xFF1F9E42)), iconCornerRadius.dp) {
                    openIntentSafe(context, Intent(Intent.ACTION_DIAL))
                }
                LohoCustomIcon(null, Icons.Rounded.ChatBubble, listOf(Color(0xFF30D158), Color(0xFF008F39)), iconCornerRadius.dp) {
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

        // 3. Uygulama Çekmecesi (Aramalı)
        AnimatedVisibility(
            visible = showDrawer,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            LohoAppDrawer(
                apps = installedApps,
                cornerRadius = iconCornerRadius,
                onClose = { showDrawer = false },
                onAppClick = { pkg ->
                    launchApp(context, pkg)
                    showDrawer = false
                },
                onAddToHome = { app ->
                    if (homeItems.none { it.packageName == app.packageName }) {
                        homeItems = homeItems + HomeItem(
                            id = app.packageName,
                            title = app.label,
                            packageName = app.packageName,
                            pageIndex = pagerState.currentPage
                        )
                    }
                    showDrawer = false
                },
                onUninstall = { pkg -> uninstallApp(context, pkg) }
            )
        }

        // 4. Hızlı Erişim / Kontrol Merkezi (Sağ Üstten)
        AnimatedVisibility(
            visible = showControlCenter,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            LohoControlCenter(
                isWifiOn, isBtOn, isMobileDataOn, isAirplaneOn, isFlashlightOn,
                isDndOn, isAutoRotate, isLocationOn, isDarkMode, brightnessLevel, volumeLevel,
                onWifiToggle = { isWifiOn = !isWifiOn },
                onBtToggle = { isBtOn = !isBtOn },
                onMobileDataToggle = { isMobileDataOn = !isMobileDataOn },
                onAirplaneToggle = { isAirplaneOn = !isAirplaneOn },
                onFlashlightToggle = { isFlashlightOn = toggleFlashlight(context, !isFlashlightOn) },
                onDndToggle = { isDndOn = !isDndOn },
                onAutoRotateToggle = { isAutoRotate = !isAutoRotate },
                onLocationToggle = { isLocationOn = !isLocationOn },
                onDarkModeToggle = { isDarkMode = !isDarkMode },
                onBrightnessChange = { brightnessLevel = it },
                onVolumeChange = { level ->
                    volumeLevel = level
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (level * am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).toInt(), 0)
                },
                onClose = { showControlCenter = false }
            )
        }

        // 5. Bildirim Merkezi (Sol Üstten)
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
                    Text(currentTime, color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light)
                    Text(currentDate, color = Color.White.copy(0.75f), fontSize = 18.sp)
                    Spacer(Modifier.height(12.dp))
                    Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Loho Bildirim Merkezi", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Pil %$batteryPct • Wi-Fi ${if (isWifiOn) "Açık" else "Kapalı"} • Bluetooth ${if (isBtOn) "Açık" else "Kapalı"}", color = Color.White.copy(0.75f), fontSize = 13.sp)
                        }
                    }
                    Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Hızlı Not", color = Color(0xFFFFD60A), fontWeight = FontWeight.SemiBold)
                            Text(quickNote, color = Color.White.copy(0.85f), fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // 6. Kendi Tam Kapsamlı Loho Ayarlarımız (Aramalı)
        if (showSettings) {
            LohoSettingsScreen(
                iconCornerRadius = iconCornerRadius,
                onCornerChange = { iconCornerRadius = it },
                wallpaperPreset = wallpaperPreset,
                onWallpaperPreset = { wallpaperPreset = it },
                overlayAlpha = overlayAlpha,
                onOverlayAlpha = { overlayAlpha = it },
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

        // 7. Sayfa Düzenleme & Widget Modalı
        if (showPageEditor) {
            AlertDialog(
                onDismissRequest = { showPageEditor = false },
                containerColor = Color(0xFF1C1C1E),
                title = { Text("Ana Sayfa Düzenleyici", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Toplam Sayfa: $pageCount", color = Color.White, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { pageCount++ }, modifier = Modifier.weight(1f)) {
                                Text("Sayfa Ekle")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (pageCount > 1) {
                                        val lastPage = pageCount - 1
                                        homeItems = homeItems.map { if (it.pageIndex == lastPage) it.copy(pageIndex = 0) else it }
                                        pageCount--
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Son Sayfayı Sil")
                            }
                        }
                        OutlinedTextField(
                            value = quickNote,
                            onValueChange = { quickNote = it },
                            label = { Text("Widget Hızlı Not") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPageEditor = false }) { Text("Tamam", color = Color(0xFF0A84FF)) }
                }
            )
        }

        // 8. Uzun Basınca Açılan Uygulama / Grup Menüsü
        selectedItemForMenu?.let { item ->
            AlertDialog(
                onDismissRequest = { selectedItemForMenu = null },
                containerColor = Color(0xFF1C1C1E),
                title = { Text(item.title, color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val nextPage = (item.pageIndex + 1) % pageCount
                            homeItems = homeItems.map { if (it.id == item.id) it.copy(pageIndex = nextPage) else it }
                            selectedItemForMenu = null
                        }) { Text("Sonraki Sayfaya Taşı (Sayfa ${((item.pageIndex + 1) % pageCount) + 1})", color = Color.White) }

                        if (!item.isFolder && item.packageName != null) {
                            TextButton(onClick = {
                                val existingFolder = homeItems.firstOrNull { it.isFolder }
                                homeItems = if (existingFolder != null) {
                                    homeItems.filterNot { it.id == item.id }.map {
                                        if (it.id == existingFolder.id) it.copy(folderApps = (it.folderApps + item.packageName).distinct())
                                        else it
                                    }
                                } else {
                                    homeItems.filterNot { it.id == item.id } + HomeItem(
                                        id = "folder_${System.currentTimeMillis()}",
                                        title = "Yeni Grup",
                                        isFolder = true,
                                        folderApps = listOf(item.packageName),
                                        pageIndex = item.pageIndex
                                    )
                                }
                                selectedItemForMenu = null
                            }) { Text("Gruba / Klasöre Ekle", color = Color(0xFF30D158)) }

                            TextButton(onClick = {
                                uninstallApp(context, item.packageName)
                                selectedItemForMenu = null
                            }) { Text("Telefon'dan Sil (Kaldır)", color = Color(0xFFFF453A)) }
                        }

                        TextButton(onClick = {
                            homeItems = homeItems.filterNot { it.id == item.id }
                            selectedItemForMenu = null
                        }) { Text("Ana Ekrandan Kaldır", color = Color(0xFFFF9F0A)) }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedItemForMenu = null }) { Text("Kapat") }
                }
            )
        }

        // 9. Açılan Klasör / Grup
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
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        launchApp(context, pkg)
                                        openFolder = null
                                    }
                                ) {
                                    Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(iconCornerRadius.dp)))
                                    Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { openFolder = null }) { Text("Kapat") }
                }
            )
        }
    }
}

@Composable
fun LohoClockWidget(time: String, date: String, batteryPct: Int, showBattery: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color.White.copy(0.22f), Color.White.copy(0.08f))))
            .border(1.dp, Color.White.copy(0.24f), RoundedCornerShape(26.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(time, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Text(date, color = Color.White.copy(0.85f), fontSize = 14.sp)
            }
            if (showBattery) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("LOHO OS", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Pil %$batteryPct", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun LohoSettingsScreen(
    iconCornerRadius: Float,
    onCornerChange: (Float) -> Unit,
    wallpaperPreset: Int,
    onWallpaperPreset: (Int) -> Unit,
    overlayAlpha: Float,
    onOverlayAlpha: (Float) -> Unit,
    showClockWidget: Boolean,
    onClockToggle: (Boolean) -> Unit,
    showBatteryWidget: Boolean,
    onBatteryToggle: (Boolean) -> Unit,
    showNotesWidget: Boolean,
    onNotesToggle: (Boolean) -> Unit,
    batteryPct: Int,
    onSetDefaultHome: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val allSections = listOf(
        "Duvar Kağıdı ve Tema" to "Arka plan rengi, şeffaflık ve görsel temalar",
        "Ekran ve İkonlar" to "İkon köşe yuvarlaklığı ve görünüm",
        "Widget Ayarları" to "Saat, pil ve hızlı not widget görünürlüğü",
        "Pil ve Sistem Durumu" to "Şu anki pil seviyesi %$batteryPct",
        "Varsayılan Başlatıcı" to "Loho Launcher'ı ana ekran yap",
        "Loho OS Hakkında" to "Sürüm 2.0 • Bato Apps"
    )
    val filtered = if (query.isBlank()) allSections else allSections.filter {
        it.first.contains(query, ignoreCase = true) || it.second.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101014))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Loho Ayarlar", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Ayarlarda ara (duvar kağıdı, ikon, pil...)") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered) { (title, desc) ->
                Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(desc, color = Color.Gray, fontSize = 13.sp)
                        when (title) {
                            "Duvar Kağıdı ve Tema" -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Sistem", "Okyanus", "Mor", "Koyu", "Gece").forEachIndexed { idx, name ->
                                        FilterChip(
                                            selected = wallpaperPreset == idx,
                                            onClick = { onWallpaperPreset(idx) },
                                            label = { Text(name, fontSize = 11.sp) }
                                        )
                                    }
                                }
                                Text("Karartma: ${(overlayAlpha * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                                Slider(value = overlayAlpha, onValueChange = onOverlayAlpha, valueRange = 0f..0.8f)
                            }
                            "Ekran ve İkonlar" -> {
                                Text("İkon Yuvarlaklığı: ${iconCornerRadius.toInt()} dp", color = Color.White, fontSize = 12.sp)
                                Slider(value = iconCornerRadius, onValueChange = onCornerChange, valueRange = 6f..30f)
                            }
                            "Widget Ayarları" -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Saat Widget", color = Color.White)
                                    Switch(checked = showClockWidget, onCheckedChange = onClockToggle)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Pil Bilgisi", color = Color.White)
                                    Switch(checked = showBatteryWidget, onCheckedChange = onBatteryToggle)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Hızlı Not", color = Color.White)
                                    Switch(checked = showNotesWidget, onCheckedChange = onNotesToggle)
                                }
                            }
                            "Varsayılan Başlatıcı" -> {
                                Button(onClick = onSetDefaultHome, modifier = Modifier.fillMaxWidth()) {
                                    Text("Varsayılan Ana Ekran Olarak Seç")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LohoCustomIcon(
    label: String?,
    icon: ImageVector,
    colors: List<Color>,
    cornerRadius: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clickable { onClick() }) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Brush.linearGradient(colors))
                .border(0.5.dp, Color.White.copy(0.35f), RoundedCornerShape(cornerRadius)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        if (label != null) {
            Spacer(Modifier.height(6.dp))
            Text(label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LohoAppDrawer(
    apps: List<AppInfo>,
    cornerRadius: Float,
    onClose: () -> Unit,
    onAppClick: (String) -> Unit,
    onAddToHome: (AppInfo) -> Unit,
    onUninstall: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5101014))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Uygulama ara...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Gray) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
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
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = { onAppClick(app.packageName) },
                            onLongClick = { menuApp = app }
                        )
                        .padding(4.dp)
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
            onDismissRequest = { menuApp = null },
            containerColor = Color(0xFF1C1C1E),
            title = { Text(app.label, color = Color.White) },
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
fun LohoControlCenter(
    isWifiOn: Boolean, isBtOn: Boolean, isMobileDataOn: Boolean, isAirplaneOn: Boolean,
    isFlashlightOn: Boolean, isDndOn: Boolean, isAutoRotate: Boolean, isLocationOn: Boolean,
    isDarkMode: Boolean, brightness: Float, volume: Float,
    onWifiToggle: () -> Unit, onBtToggle: () -> Unit, onMobileDataToggle: () -> Unit,
    onAirplaneToggle: () -> Unit, onFlashlightToggle: () -> Unit, onDndToggle: () -> Unit,
    onAutoRotateToggle: () -> Unit, onLocationToggle: () -> Unit, onDarkModeToggle: () -> Unit,
    onBrightnessChange: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.86f))
            .clickable { onClose() }
            .padding(top = 56.dp, start = 16.dp, end = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xFF1C1C1E))
                .border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(30.dp))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Hızlı Erişim Paneli", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ControlTile("Wi-Fi", Icons.Rounded.Wifi, isWifiOn, Color(0xFF0A84FF), onWifiToggle)
                ControlTile("Bluetooth", Icons.Rounded.Bluetooth, isBtOn, Color(0xFF0A84FF), onBtToggle)
                ControlTile("Mobil Veri", Icons.Rounded.NetworkCell, isMobileDataOn, Color(0xFF30D158), onMobileDataToggle)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ControlTile("Uçak Modu", Icons.Rounded.AirplanemodeActive, isAirplaneOn, Color(0xFFFF9F0A), onAirplaneToggle)
                ControlTile("Fener", Icons.Rounded.FlashlightOn, isFlashlightOn, Color(0xFFFFD60A), onFlashlightToggle)
                ControlTile("Rahatsız Etme", Icons.Rounded.Bedtime, isDndOn, Color(0xFF5E5CE6), onDndToggle)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ControlTile("Döndürme", Icons.Rounded.ScreenRotation, isAutoRotate, Color(0xFF0A84FF), onAutoRotateToggle)
                ControlTile("Konum", Icons.Rounded.LocationOn, isLocationOn, Color(0xFF30D158), onLocationToggle)
                ControlTile("Karanlık Mod", Icons.Rounded.DarkMode, isDarkMode, Color(0xFF5E5CE6), onDarkModeToggle)
            }
            Column {
                Text("Parlaklık", color = Color.White, fontSize = 12.sp)
                Slider(value = brightness, onValueChange = onBrightnessChange)
            }
            Column {
                Text("Medya Sesi", color = Color.White, fontSize = 12.sp)
                Slider(value = volume, onValueChange = onVolumeChange)
            }
        }
    }
}

@Composable
fun ControlTile(title: String, icon: ImageVector, active: Boolean, activeColor: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) activeColor else Color.White.copy(0.12f))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp)
    ) {
        Icon(icon, null, tint = if (active && activeColor == Color(0xFFFFD60A)) Color.Black else Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(title, color = if (active && activeColor == Color(0xFFFFD60A)) Color.Black else Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun loadInstalledApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .filter { it.activityInfo.packageName != context.packageName }
        .map { ri ->
            AppInfo(
                label = ri.loadLabel(pm).toString(),
                packageName = ri.activityInfo.packageName,
                icon = drawableToImageBitmap(ri.loadIcon(pm))
            )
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

private fun toggleFlashlight(context: Context, enable: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull() ?: return false
        cm.setTorchMode(id, enable)
        enable
    } catch (_: Exception) {
        false
    }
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

private fun openIntentSafe(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {}
}

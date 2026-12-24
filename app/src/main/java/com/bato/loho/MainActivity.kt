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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun LohoLauncherRoot() {
    val context = LocalContext.current

    var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var showDrawer by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    // Loho Ayarlar Durumları
    var iconCornerRadius by remember { mutableStateOf(16f) }
    var overlayAlpha by remember { mutableStateOf(0.25f) }

    // Kontrol Merkezi Durumları
    var isFlashlightOn by remember { mutableStateOf(false) }
    var isWifiOn by remember { mutableStateOf(true) }
    var isBtOn by remember { mutableStateOf(false) }
    var isAirplaneOn by remember { mutableStateOf(false) }
    var isDndOn by remember { mutableStateOf(false) }
    var brightnessLevel by remember { mutableStateOf(0.75f) }
    var volumeLevel by remember { mutableStateOf(0.6f) }

    // Saat ve Pil
    var currentTime by remember { mutableStateOf("12:00") }
    var currentDate by remember { mutableStateOf("Perşembe, 24 Aralık") }
    var batteryPct by remember { mutableStateOf(100) }

    LaunchedEffect(Unit) {
        installedApps = loadInstalledApps(context)
        while (true) {
            val now = Date()
            currentTime = SimpleDateFormat("HH:mm", Locale("tr")).format(now)
            currentDate = SimpleDateFormat("EEEE, d MMMM", Locale("tr")).format(now)
                .replaceFirstChar { it.uppercase() }
            batteryPct = getBatteryPercentage(context)
            delay(10000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = overlayAlpha))
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -35) {
                        showControlCenter = false
                        showNotifications = false
                        showDrawer = true
                    } else if (dragAmount > 35 && !showDrawer) {
                        showControlCenter = true
                    }
                }
            }
    ) {
        // 1. Üst Durum Çubuğu (Sol: Bildirimler, Sağ: Kontrol Merkezi)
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
                        showNotifications = !showNotifications
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentTime,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = "Bildirimler",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        showNotifications = false
                        showControlCenter = !showControlCenter
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.SignalCellularAlt,
                    contentDescription = "Şebeke",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "%$batteryPct",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 2. Ana Ekran İçeriği
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 64.dp, bottom = 24.dp, start = 20.dp, end = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Üst Kısım: Loho Saat & Sistem Widget + Hızlı Loho İkonları
            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                // Cam Saat Widget'ı
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.25f),
                            RoundedCornerShape(28.dp)
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = currentTime,
                                color = Color.White,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1).sp
                            )
                            Text(
                                text = currentDate,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                color = Color(0xFF34C759).copy(alpha = 0.25f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "LOHO OS",
                                    color = Color(0xFF7BFF9B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Pil %$batteryPct",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Ana Ekran Özel Loho İkonları (4'lü Satır)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LohoCustomIcon(
                        label = "Ayarlar",
                        icon = Icons.Rounded.Settings,
                        colors = listOf(Color(0xFF636366), Color(0xFF3A3A3C)),
                        cornerRadius = iconCornerRadius.dp
                    ) { showSettings = true }

                    LohoCustomIcon(
                        label = "Uygulamalar",
                        icon = Icons.Rounded.Apps,
                        colors = listOf(Color(0xFF5856D6), Color(0xFF3634A3)),
                        cornerRadius = iconCornerRadius.dp
                    ) { showDrawer = true }

                    LohoCustomIcon(
                        label = "Kontrol",
                        icon = Icons.Rounded.Tune,
                        colors = listOf(Color(0xFF007AFF), Color(0xFF0051A8)),
                        cornerRadius = iconCornerRadius.dp
                    ) { showControlCenter = true }

                    LohoCustomIcon(
                        label = "Fener",
                        icon = if (isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        colors = if (isFlashlightOn)
                            listOf(Color(0xFFFFD60A), Color(0xFFFF9F0A))
                        else
                            listOf(Color(0xFF48484A), Color(0xFF2C2C2E)),
                        cornerRadius = iconCornerRadius.dp
                    ) {
                        isFlashlightOn = toggleFlashlight(context, !isFlashlightOn)
                    }
                }
            }

            // Alt Kısım: Çekmece İpucu + Sabit iOS/XOS Dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { showDrawer = true }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Tüm Uygulamalar",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Alt Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(30.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.25f),
                            RoundedCornerShape(30.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LohoCustomIcon(
                        label = null,
                        icon = Icons.Rounded.Call,
                        colors = listOf(Color(0xFF34C759), Color(0xFF1F9E42)),
                        cornerRadius = iconCornerRadius.dp
                    ) { openIntentSafe(context, Intent(Intent.ACTION_DIAL)) }

                    LohoCustomIcon(
                        label = null,
                        icon = Icons.Rounded.ChatBubble,
                        colors = listOf(Color(0xFF30D158), Color(0xFF008F39)),
                        cornerRadius = iconCornerRadius.dp
                    ) {
                        val smsIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_APP_MESSAGING)
                        }
                        openIntentSafe(context, smsIntent)
                    }

                    LohoCustomIcon(
                        label = null,
                        icon = Icons.Rounded.Public,
                        colors = listOf(Color(0xFF0A84FF), Color(0xFF0040DD)),
                        cornerRadius = iconCornerRadius.dp
                    ) {
                        val browserIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_APP_BROWSER)
                        }
                        openIntentSafe(context, browserIntent)
                    }

                    LohoCustomIcon(
                        label = null,
                        icon = Icons.Rounded.PhotoCamera,
                        colors = listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)),
                        cornerRadius = iconCornerRadius.dp
                    ) { openIntentSafe(context, Intent(MediaStore.ACTION_IMAGE_CAPTURE)) }
                }
            }
        }

        // 3. Uygulama Çekmecesi (App Drawer)
        AnimatedVisibility(
            visible = showDrawer,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            LohoAppDrawer(
                apps = installedApps,
                cornerRadius = iconCornerRadius,
                onClose = { showDrawer = false },
                onAppClick = { pkg ->
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                    if (launchIntent != null) {
                        context.startActivity(launchIntent)
                        showDrawer = false
                    }
                }
            )
        }

        // 4. Üstten Çekmeli Kontrol Merkezi (Sağ)
        AnimatedVisibility(
            visible = showControlCenter,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            LohoControlCenter(
                isWifiOn = isWifiOn,
                isBtOn = isBtOn,
                isFlashlightOn = isFlashlightOn,
                isAirplaneOn = isAirplaneOn,
                isDndOn = isDndOn,
                brightness = brightnessLevel,
                volume = volumeLevel,
                onWifiToggle = {
                    isWifiOn = !isWifiOn
                    openIntentSafe(context, Intent(Settings.ACTION_WIFI_SETTINGS))
                },
                onBtToggle = {
                    isBtOn = !isBtOn
                    openIntentSafe(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
                onFlashlightToggle = {
                    isFlashlightOn = toggleFlashlight(context, !isFlashlightOn)
                },
                onAirplaneToggle = { isAirplaneOn = !isAirplaneOn },
                onDndToggle = { isDndOn = !isDndOn },
                onBrightnessChange = { brightnessLevel = it },
                onVolumeChange = { level ->
                    volumeLevel = level
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (level * maxVol).toInt(), 0)
                },
                onClose = { showControlCenter = false }
            )
        }

        // 5. Üstten Çekmeli Bildirim Merkezi (Sol)
        AnimatedVisibility(
            visible = showNotifications,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .clickable { showNotifications = false }
                    .padding(top = 64.dp, start = 20.dp, end = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = currentTime,
                        color = Color.White,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = currentDate,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = "Loho Launcher",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Kapatmak için ekrana dokunun. Sistem durumu normal (Pil %$batteryPct).",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // 6. Loho Ayarlar Penceresi
        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                containerColor = Color(0xFF1C1C1E),
                title = { Text("Loho Launcher Ayarları", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column {
                            Text(
                                "İkon Köşe Yuvarlaklığı: ${iconCornerRadius.toInt()} dp",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 14.sp
                            )
                            Slider(
                                value = iconCornerRadius,
                                onValueChange = { iconCornerRadius = it },
                                valueRange = 8f..32f
                            )
                        }
                        Column {
                            Text(
                                "Arka Plan Karartma: ${(overlayAlpha * 100).toInt()}%",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 14.sp
                            )
                            Slider(
                                value = overlayAlpha,
                                onValueChange = { overlayAlpha = it },
                                valueRange = 0f..0.8f
                            )
                        }
                        Button(
                            onClick = {
                                openIntentSafe(context, Intent(Settings.ACTION_HOME_SETTINGS))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Varsayılan Ana Ekran Olarak Seç")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettings = false }) {
                        Text("Kapat", color = Color(0xFF0A84FF))
                    }
                }
            )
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Brush.linearGradient(colors))
                .border(
                    0.5.dp,
                    Color.White.copy(alpha = 0.35f),
                    RoundedCornerShape(cornerRadius)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        if (label != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun LohoAppDrawer(
    apps: List<AppInfo>,
    cornerRadius: Float,
    onClose: () -> Unit,
    onAppClick: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0101014))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Uygulama ara...", color = Color.Gray) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.Gray)
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF0A84FF),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
            }
        }

        Spacer(Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredApps, key = { it.packageName }) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onAppClick(app.packageName) }
                        .padding(4.dp)
                ) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(cornerRadius.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun LohoControlCenter(
    isWifiOn: Boolean,
    isBtOn: Boolean,
    isFlashlightOn: Boolean,
    isAirplaneOn: Boolean,
    isDndOn: Boolean,
    brightness: Float,
    volume: Float,
    onWifiToggle: () -> Unit,
    onBtToggle: () -> Unit,
    onFlashlightToggle: () -> Unit,
    onAirplaneToggle: () -> Unit,
    onDndToggle: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable { onClose() }
            .padding(top = 60.dp, start = 20.dp, end = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xFF1C1C1E).copy(alpha = 0.95f))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(30.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Kontrol Merkezi",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ControlTile("Wi-Fi", Icons.Rounded.Wifi, isWifiOn, Color(0xFF0A84FF), onWifiToggle)
                ControlTile("Bluetooth", Icons.Rounded.Bluetooth, isBtOn, Color(0xFF0A84FF), onBtToggle)
                ControlTile("Uçak", Icons.Rounded.AirplanemodeActive, isAirplaneOn, Color(0xFFFF9F0A), onAirplaneToggle)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ControlTile("Fener", Icons.Rounded.FlashlightOn, isFlashlightOn, Color(0xFFFFD60A), onFlashlightToggle)
                ControlTile("Rahatsız Etme", Icons.Rounded.Bedtime, isDndOn, Color(0xFF5E5CE6), onDndToggle)
                Spacer(Modifier.width(86.dp))
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbSunny, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Parlaklık", color = Color.White, fontSize = 13.sp)
                }
                Slider(value = brightness, onValueChange = onBrightnessChange)
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VolumeUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Medya Sesi", color = Color.White, fontSize = 13.sp)
                }
                Slider(value = volume, onValueChange = onVolumeChange)
            }
        }
    }
}

@Composable
fun ControlTile(
    title: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) activeColor else Color.White.copy(alpha = 0.12f))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (active && activeColor == Color(0xFFFFD60A)) Color.Black else Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            color = if (active && activeColor == Color(0xFFFFD60A)) Color.Black else Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun loadInstalledApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
    return resolveInfos
        .filter { it.activityInfo.packageName != context.packageName }
        .map { ri ->
            val label = ri.loadLabel(pm).toString()
            val pkg = ri.activityInfo.packageName
            val icon = drawableToImageBitmap(ri.loadIcon(pm))
            AppInfo(label = label, packageName = pkg, icon = icon)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale("tr")) }
}

private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap.asImageBitmap()
    }
    val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
    val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}

private fun getBatteryPercentage(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
}

private fun toggleFlashlight(context: Context, enable: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cm.cameraIdList.firstOrNull() ?: return false
        cm.setTorchMode(cameraId, enable)
        enable
    } catch (_: Exception) {
        false
    }
}

private fun openIntentSafe(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        // Cihazda ilgili uygulama yoksa çökmesini engelle
    }
}

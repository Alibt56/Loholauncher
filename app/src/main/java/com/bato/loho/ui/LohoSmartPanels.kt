package com.bato.loho.ui

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bato.loho.service.LiveNotification
import com.bato.loho.service.NotificationRepository

// --- 1. CANLI MEDYA KONTROL ÇUBUĞU (Spotify / YouTube / Müzik) ---
@Composable
fun LohoMediaControlBar(context: Context) {
    fun sendMediaKey(keyCode: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    Surface(
        color = Color.White.copy(0.12f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().border(0.6.dp, Color.White.copy(0.18f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF0A84FF).copy(0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFF64D2FF), modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Medya Kontrolü", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Aktif oynatıcıyı yönet", color = Color.White.copy(0.65f), fontSize = 11.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                    Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White)
                }
                IconButton(onClick = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF30D158))
                }
                IconButton(onClick = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                    Icon(Icons.Rounded.SkipNext, null, tint = Color.White)
                }
            }
        }
    }
}

// --- 2. İKONLU & ZAMAN DAMGALI BİLDİRİM MERKEZİ ---
@Composable
fun LohoNotificationCenterPanel(
    hour: String,
    min: String,
    dateShort: String,
    notifications: List<LiveNotification>,
    iconLookup: (String) -> ImageBitmap?,
    onOpenPermission: () -> Unit,
    onNotificationClick: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.92f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("$hour:$min", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Light)
                Text(dateShort, color = Color.White.copy(0.7f), fontSize = 15.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = { NotificationRepository.clearAllNotifications() }) {
                        Text("Tümünü Temizle", color = Color(0xFFFF453A), fontSize = 12.sp)
                    }
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (notifications.isEmpty()) {
            Surface(color = Color.White.copy(0.10f), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bildirim yok veya izin verilmedi", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Button(onClick = onOpenPermission) { Text("Bildirim İznini Aç") }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notifications, key = { it.key }) { notif ->
                    val appIcon = iconLookup(notif.packageName)
                    Surface(
                        color = Color.White.copy(0.12f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onNotificationClick(notif.packageName) }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (appIcon != null) {
                                Image(bitmap = appIcon, contentDescription = null, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)))
                            } else {
                                Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A84FF)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Notifications, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(notif.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(formatRelativeTime(notif.postTime), color = Color.White.copy(0.55f), fontSize = 11.sp)
                                }
                                if (notif.text.isNotBlank()) {
                                    Text(notif.text, color = Color.White.copy(0.8f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { NotificationRepository.dismissNotification(notif.key) }) {
                                Icon(Icons.Rounded.Close, null, tint = Color.White.copy(0.6f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(postTime: Long): String {
    val diffMin = ((System.currentTimeMillis() - postTime) / 60000L).coerceAtLeast(0)
    return when {
        diffMin < 1 -> "Az önce"
        diffMin < 60 -> "$diffMin dk önce"
        else -> "${diffMin / 60} sa önce"
    }
}

// --- 3. EVRENSEL ARAMA (Uygulama + Ayar + Anlık Hesaplama) ---
@Composable
fun LohoUniversalSearchOverlay(
    apps: List<Pair<String, String>>, // packageName to label
    iconLookup: (String) -> ImageBitmap?,
    onAppClick: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBuiltIn: (String) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val calcResult = remember(query) { evaluateQuickMath(query) }
    val matchedApps = remember(query, apps) {
        if (query.isBlank()) apps.take(8)
        else apps.filter { it.second.contains(query, ignoreCase = true) }.take(12)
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
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Uygulama, ayar veya işlem (45*12)...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xFF0A84FF)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose, modifier = Modifier.clip(CircleShape).background(Color.White.copy(0.14f))) {
                Icon(Icons.Rounded.Close, null, tint = Color.White)
            }
        }

        Spacer(Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (calcResult != null) {
                item {
                    Surface(color = Color(0xFF0A84FF).copy(0.25f), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Hızlı Hesaplama", color = Color(0xFF64D2FF), fontSize = 13.sp)
                            Text("= $calcResult", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (query.isNotBlank() && ("ayar".contains(query, true) || "tema".contains(query, true) || "saat".contains(query, true))) {
                item {
                    Surface(color = Color.White.copy(0.10f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { onOpenSettings(); onClose() }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Settings, null, tint = Color(0xFF30D158))
                            Spacer(Modifier.width(12.dp))
                            Text("Loho Ayarlar'ı Aç", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }

            if (query.isNotBlank() && ("hava".contains(query, true) || "dosya".contains(query, true) || "oyun".contains(query, true))) {
                item {
                    val target = when {
                        "hava".contains(query, true) -> "weather" to "Loho Hava Durumu"
                        "dosya".contains(query, true) -> "files" to "Loho Dosyalar"
                        else -> "game" to "Loho Oyun Modu"
                    }
                    Surface(color = Color.White.copy(0.10f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { onOpenBuiltIn(target.first); onClose() }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Apps, null, tint = Color(0xFFFF9F0A))
                            Spacer(Modifier.width(12.dp))
                            Text(target.second, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }

            items(matchedApps, key = { it.first }) { (pkg, label) ->
                val icon = iconLookup(pkg)
                Surface(
                    color = Color.White.copy(0.08f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onAppClick(pkg); onClose() }
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null) Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(12.dp))
                        Text(label, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

private fun evaluateQuickMath(expr: String): String? {
    val clean = expr.replace(" ", "")
    val match = Regex("^(-?\\d+(?:\\.\\d+)?)([+\\-*/])(-?\\d+(?:\\.\\d+)?)$").find(clean) ?: return null
    val a = match.groupValues[1].toDoubleOrNull() ?: return null
    val op = match.groupValues[2]
    val b = match.groupValues[3].toDoubleOrNull() ?: return null
    val res = when (op) {
        "+" -> a + b
        "-" -> a - b
        "*" -> a * b
        "/" -> if (b != 0.0) a / b else return null
        else -> return null
    }
    return if (res % 1.0 == 0.0) res.toLong().toString() else String.format("%.2f", res)
}

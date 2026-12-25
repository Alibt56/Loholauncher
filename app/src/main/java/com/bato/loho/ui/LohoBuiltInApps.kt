package com.bato.loho.ui

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bato.loho.data.CityCoord
import com.bato.loho.data.WeatherData
import com.bato.loho.data.WeatherService
import com.bato.loho.service.LohoAlarmScheduler
import kotlinx.coroutines.delay
import java.io.File

// --- 1. AYARLAR ÜSTÜ CİHAZ ÖZETİ KARTI (XOS TARZI) ---
@Composable
fun LohoDeviceSummaryCard(
    batteryPct: Int,
    themeColors: LohoThemeColors
) {
    val stat = remember { StatFs(Environment.getDataDirectory().path) }
    val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val usedGb = (totalGb - freeGb).coerceAtLeast(0)

    Surface(
        color = themeColors.cardBg,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.8.dp, themeColors.border, RoundedCornerShape(22.dp))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("${Build.MANUFACTURER.uppercase()} ${Build.MODEL}", color = themeColors.primaryText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Loho OS 6.0 • Android ${Build.VERSION.RELEASE}", color = themeColors.secondaryText, fontSize = 12.sp)
                    }
                }
                Surface(color = Color(0xFF30D158).copy(0.2f), shape = RoundedCornerShape(12.dp)) {
                    Text("%$batteryPct", color = Color(0xFF30D158), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Text("Depolama: $usedGb GB / $totalGb GB kullanıldı", color = themeColors.secondaryText, fontSize = 11.sp)
            LinearProgressIndicator(
                progress = { if (totalGb > 0) usedGb.toFloat() / totalGb.toFloat() else 0.5f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

// --- 2. GELİŞMİŞ SAAT (ALARM + KRONOMETRE + ZAMANLAYICI) ---
@Composable
fun LohoClockAppV2(context: Context, hour: String, min: String, onClose: () -> Unit) {
    var activeTab by remember { mutableStateOf(0) } // 0: Alarm, 1: Kronometre, 2: Zamanlayıcı
    var alarms by remember { mutableStateOf(listOf(Triple(1, "07:00", true))) }
    var newTime by remember { mutableStateOf("09:00") }

    // Kronometre
    var swRunning by remember { mutableStateOf(false) }
    var swSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(1000)
            swSeconds++
        }
    }

    // Zamanlayıcı
    var timerSec by remember { mutableStateOf(60) }
    var timerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000)
            timerSec--
        }
        if (timerSec == 0 && timerRunning) {
            timerRunning = false
            Toast.makeText(context, "⏱️ Zamanlayıcı bitti!", Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().navigationBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loho Saat", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            listOf("Alarm", "Kronometre", "Zamanlayıcı").forEachIndexed { idx, title ->
                FilterChip(selected = activeTab == idx, onClick = { activeTab = idx }, label = { Text(title) })
            }
        }
        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            0 -> {
                Text("$hour:$min", color = Color.White, fontSize = 58.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newTime, onValueChange = { newTime = it }, label = { Text("Saat (09:00)") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        if (LohoAlarmScheduler.scheduleAlarm(context, newTime, "Loho Alarm")) {
                            alarms = alarms + Triple(alarms.size + 1, newTime, true)
                            Toast.makeText(context, "Alarm $newTime için kuruldu!", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Kur") }
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(alarms, key = { it.first }) { alarm ->
                        Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(alarm.second, color = Color.White, fontSize = 26.sp)
                                Switch(checked = alarm.third, onCheckedChange = { c -> alarms = alarms.map { if (it.first == alarm.first) it.copy(third = c) else it } })
                            }
                        }
                    }
                }
            }
            1 -> {
                val m = swSeconds / 60
                val s = swSeconds % 60
                Spacer(Modifier.height(30.dp))
                Text(String.format("%02d:%02d", m, s), color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.Thin, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Button(onClick = { swRunning = !swRunning }) { Text(if (swRunning) "Durdur" else "Başlat") }
                    OutlinedButton(onClick = { swRunning = false; swSeconds = 0 }) { Text("Sıfırla") }
                }
            }
            2 -> {
                val m = timerSec / 60
                val s = timerSec % 60
                Spacer(Modifier.height(30.dp))
                Text(String.format("%02d:%02d", m, s), color = Color(0xFF64D2FF), fontSize = 68.sp, fontWeight = FontWeight.Thin, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, horizontalArrangement2 = Arrangement.spacedBy(8.dp)) {
                    listOf(60 to "1 dk", 300 to "5 dk", 600 to "10 dk").forEach { (sec, lbl) ->
                        FilterChip(selected = timerSec == sec, onClick = { timerRunning = false; timerSec = sec }, label = { Text(lbl) })
                        Spacer(Modifier.width(6.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = { if (timerSec > 0) timerRunning = !timerRunning }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(if (timerRunning) "Duraklat" else "Geri Sayımı Başlat")
                }
            }
        }
    }
}

// --- 3. ŞEHİR SEÇİMLİ HAVA DURUMU ---
@Composable
fun LohoWeatherAppV2(
    weather: WeatherData,
    onCitySelected: (CityCoord) -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF141E30), Color(0xFF243B55)))).statusBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${weather.cityName} (Canlı)", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(WeatherService.cities) { city ->
                FilterChip(selected = weather.cityName == city.name, onClick = { onCitySelected(city) }, label = { Text(city.name, fontSize = 12.sp) })
            }
        }
        Text("${weather.currentTemp}°", color = Color.White, fontSize = 82.sp, fontWeight = FontWeight.Thin, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
        Text("${weather.conditionText} • Rüzgar ${weather.windSpeed} km/s", color = Color.White.copy(0.85f), modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(20.dp))
        weather.dailyForecast.forEach { (date, tempRange) ->
            Surface(color = Color.White.copy(0.12f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(date, color = Color.White, fontSize = 15.sp)
                    Text(tempRange, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// --- 4. KALICI ETKİNLİKLİ TAKVİM ---
@Composable
fun LohoCalendarAppV2(context: Context, todayText: String, onClose: () -> Unit) {
    val prefs = remember { context.getSharedPreferences("loho_calendar_events", Context.MODE_PRIVATE) }
    var selectedDay by remember { mutableStateOf(26) }
    var eventText by remember(selectedDay) { mutableStateOf(prefs.getString("day_$selectedDay", "") ?: "") }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loho Takvim", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Text("Aralık 2026 • $todayText", color = Color(0xFF0A84FF), fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(7), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(230.dp)) {
            items(listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")) { d -> Text(d, color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center) }
            items((1..31).toList()) { day ->
                val isSel = day == selectedDay
                val hasEvent = !prefs.getString("day_$day", "").isNullOrBlank()
                Box(
                    modifier = Modifier.aspectRatio(1f).clip(CircleShape)
                        .background(if (isSel) Color(0xFF0A84FF) else if (hasEvent) Color(0xFF30D158).copy(0.28f) else Color.Transparent)
                        .clickable { selectedDay = day },
                    contentAlignment = Alignment.Center
                ) {
                    Text("$day", color = Color.White, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("$selectedDay Aralık Etkinliği / Notu", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = eventText, onValueChange = { eventText = it }, placeholder = { Text("Etkinlik veya hatırlatma yaz...") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            prefs.edit().putString("day_$selectedDay", eventText.trim()).apply()
            Toast.makeText(context, "$selectedDay Aralık kaydedildi!", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("Etkinliği Kaydet") }
    }
}

// --- 5. GERÇEK DOSYA GEZGİNİ ---
@Composable
fun LohoFileManagerAppV2(onClose: () -> Unit) {
    val stat = remember { StatFs(Environment.getDataDirectory().path) }
    val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    var selectedDir by remember { mutableStateOf("İndirilenler") }

    val files = remember(selectedDir) {
        val dir = when (selectedDir) {
            "Görseller" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            "Belgeler" -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            else -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        }
        try {
            dir?.listFiles()?.sortedByDescending { it.lastModified() }?.take(30) ?: emptyList<File>()
        } catch (_: Exception) { emptyList() }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E0E12)).statusBarsPadding().navigationBarsPadding().padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Loho Dosyalar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
        }
        Spacer(Modifier.height(10.dp))
        Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("Dahili Depolama: ${totalGb - freeGb} GB / $totalGb GB", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(progress = { if (totalGb > 0) ((totalGb - freeGb).toFloat() / totalGb.toFloat()) else 0.5f }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("İndirilenler", "Görseller", "Belgeler").forEach { d ->
                FilterChip(selected = selectedDir == d, onClick = { selectedDir = d }, label = { Text(d, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(10.dp))
        if (files.isEmpty()) {
            Text("Bu klasörde listelenebilir dosya yok.", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(files, key = { it.absolutePath }) { file ->
                    Surface(color = Color(0xFF1C1C1E), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile, null, tint = Color(0xFFFF9F0A))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(file.name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${file.length() / 1024} KB", color = Color.Gray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.bato.loho.ui

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bato.loho.data.WeatherData

// --- 1. KENAR AYDINLATMASI (EDGE LIGHTING) ---
@Composable
fun LohoEdgeLightingOverlay(
    enabled: Boolean,
    active: Boolean,
    colorHex: Long
) {
    if (!enabled || !active) return
    val baseColor = Color(colorHex)
    val infiniteTransition = rememberInfiniteTransition(label = "edge_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = 10.dp.toPx()
        val cornerPx = 36.dp.toPx()
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    baseColor.copy(alpha = pulseAlpha),
                    Color(0xFF64D2FF).copy(alpha = pulseAlpha * 0.8f),
                    baseColor.copy(alpha = pulseAlpha)
                )
            ),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = strokePx)
        )
    }
}

// --- 2. AKILLI PANEL (XOS SMART PANEL) ---
@Composable
fun LohoSmartPanelOverlay(
    enabled: Boolean,
    side: String, // "Sağ" veya "Sol"
    accentColor: Color,
    quickApps: List<Triple<String, String, ImageBitmap>>, // pkg, label, icon
    onAppClick: (String) -> Unit,
    onBuiltInClick: (String) -> Unit,
    onToggleFlash: () -> Unit,
    onOpenSettings: () -> Unit
) {
    if (!enabled) return
    var isOpen by remember { mutableStateOf(false) }
    val isRight = side != "Sol"

    Box(modifier = Modifier.fillMaxSize()) {
        // Kenar Tutamacı
        if (!isOpen) {
            Box(
                modifier = Modifier
                    .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(vertical = 80.dp)
                    .width(14.dp)
                    .height(92.dp)
                    .clip(
                        if (isRight) RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                        else RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                    )
                    .background(accentColor.copy(0.75f))
                    .border(
                        0.6.dp, Color.White.copy(0.4f),
                        if (isRight) RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                        else RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                    )
                    .clickable { isOpen = true }
            )
        }

        // Açılan Yan Panel
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally { if (isRight) it else -it } + fadeIn(),
            exit = slideOutHorizontally { if (isRight) it else -it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.25f))
                    .clickable { isOpen = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(horizontal = 10.dp)
                        .width(82.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF1A1A1E).copy(0.94f))
                        .border(1.dp, Color.White.copy(0.18f), RoundedCornerShape(28.dp))
                        .clickable(enabled = false) {}
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmartPanelToolBtn(Icons.Rounded.FlashlightOn, "Fener", Color(0xFFFFD60A)) { onToggleFlash() }
                    SmartPanelToolBtn(Icons.Rounded.Calculate, "Hesap", Color(0xFFFF9F0A)) { isOpen = false; onBuiltInClick("calc") }
                    SmartPanelToolBtn(Icons.Rounded.SportsEsports, "Oyun", accentColor) { isOpen = false; onBuiltInClick("game") }
                    SmartPanelToolBtn(Icons.Rounded.Settings, "Ayarlar", Color(0xFF8E8E93)) { isOpen = false; onOpenSettings() }

                    HorizontalDivider(color = Color.White.copy(0.15f), modifier = Modifier.padding(horizontal = 6.dp))

                    quickApps.take(4).forEach { (pkg, label, icon) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isOpen = false; onAppClick(pkg) }
                                .padding(2.dp)
                        ) {
                            Image(bitmap = icon, contentDescription = label, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)))
                            Text(label, color = Color.White.copy(0.85f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartPanelToolBtn(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(2.dp)
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(color.copy(0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color.White.copy(0.85f), fontSize = 9.sp, maxLines = 1)
    }
}

// --- 3. SIFIR EKRAN (ZERO SCREEN / SOL ÖZET SAYFASI) ---
@Composable
fun LohoZeroScreen(
    context: Context,
    weather: WeatherData,
    batteryPct: Int,
    accentColor: Color,
    onOpenBuiltIn: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val prefs = remember { context.getSharedPreferences("loho_zero_notes", Context.MODE_PRIVATE) }
    var noteText by remember { mutableStateOf(prefs.getString("quick_note", "") ?: "") }

    val stat = remember { StatFs(Environment.getDataDirectory().path) }
    val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
    val usedGb = (totalGb - freeGb).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Loho Özet Merkezi", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Hava Durumu Kartı
        item {
            Surface(
                color = Color.White.copy(0.14f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(0.6.dp, Color.White.copy(0.2f), RoundedCornerShape(22.dp)).clickable { onOpenBuiltIn("weather") }
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(weather.cityName, color = Color.White.copy(0.8f), fontSize = 13.sp)
                        Text("${weather.currentTemp}°", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
                        Text("${weather.conditionText} • Rüzgar ${weather.windSpeed} km/s", color = Color.White.copy(0.75f), fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.Cloud, null, tint = accentColor, modifier = Modifier.size(48.dp))
                }
            }
        }

        // Sistem Durumu Kartı
        item {
            Surface(
                color = Color.White.copy(0.14f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(0.6.dp, Color.White.copy(0.2f), RoundedCornerShape(22.dp)).clickable { onOpenBuiltIn("files") }
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cihaz Durumu", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("Pil %$batteryPct", color = Color(0xFF30D158), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Text("Depolama: $usedGb GB / $totalGb GB", color = Color.White.copy(0.8f), fontSize = 12.sp)
                    LinearProgressIndicator(
                        progress = { if (totalGb > 0) usedGb.toFloat() / totalGb.toFloat() else 0.5f },
                        color = accentColor,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Kalıcı Hızlı Not Kartı
        item {
            Surface(
                color = Color.White.copy(0.14f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(0.6.dp, Color.White.copy(0.2f), RoundedCornerShape(22.dp))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hızlı Notlarım", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        TextButton(onClick = {
                            prefs.edit().putString("quick_note", noteText).apply()
                            Toast.makeText(context, "Not kaydedildi!", Toast.LENGTH_SHORT).show()
                        }) { Text("Kaydet", color = accentColor, fontSize = 12.sp) }
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text("Alışveriş listesi, hatırlatma veya not yaz...", color = Color.White.copy(0.5f), fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
            }
        }

        // Hızlı Kısayollar
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZeroQuickChip(Icons.Rounded.SportsEsports, "Oyun Modu", accentColor, Modifier.weight(1f)) { onOpenBuiltIn("game") }
                ZeroQuickChip(Icons.Rounded.CalendarMonth, "Takvim", Color(0xFFFF9F0A), Modifier.weight(1f)) { onOpenBuiltIn("calendar") }
                ZeroQuickChip(Icons.Rounded.Settings, "Ayarlar", Color(0xFFBF5AF2), Modifier.weight(1f)) { onOpenSettings() }
            }
        }
    }
}

@Composable
private fun ZeroQuickChip(icon: ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        color = color.copy(0.22f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(0.6.dp, color.copy(0.45f), RoundedCornerShape(18.dp)).clickable { onClick() }
    ) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

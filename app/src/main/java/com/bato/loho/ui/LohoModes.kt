package com.bato.loho.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun LohoAodScreen(
    hour: String,
    min: String,
    dateShort: String,
    batteryPct: Int,
    notifCount: Int,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onExit() }
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "$hour:$min",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 76.sp,
                fontWeight = FontWeight.Thin
            )
            Text(
                text = dateShort,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BatteryStd, null, tint = Color(0xFF30D158), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("%$batteryPct", color = Color.White.copy(0.75f), fontSize = 14.sp)
                }
                if (notifCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, null, tint = Color(0xFF0A84FF), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("$notifCount", color = Color.White.copy(0.75f), fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(48.dp))
            Text(
                text = "Uyandırmak için dokunun",
                color = Color.White.copy(alpha = 0.3f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun LohoGameModePanel(
    context: Context,
    batteryPct: Int,
    onClose: () -> Unit
) {
    var tempC by remember { mutableStateOf(0.0f) }
    var boostEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            tempC = rawTemp / 10f
            delay(3000)
        }
    }

    val tempColor = when {
        tempC >= 42f -> Color(0xFFFF453A)
        tempC >= 37f -> Color(0xFFFF9F0A)
        else -> Color(0xFF30D158)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(0.75f))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF141418))
                .border(1.dp, Color(0xFF0A84FF).copy(0.5f), RoundedCornerShape(26.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = Color(0xFF0A84FF))
                    Spacer(Modifier.width(8.dp))
                    Text("Loho Oyun Modu", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(color = Color.White.copy(0.08f), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Sıcaklık", color = Color.Gray, fontSize = 11.sp)
                        Text("${tempC}°C", color = tempColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(color = Color.White.copy(0.08f), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Pil", color = Color.Gray, fontSize = 11.sp)
                        Text("%$batteryPct", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(color = Color.White.copy(0.08f), shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hedef", color = Color.Gray, fontSize = 11.sp)
                        Text("120 FPS", color = Color(0xFF30D158), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Performans Önceliği & Rahatsız Etme", color = Color.White, fontSize = 14.sp)
                Switch(checked = boostEnabled, onCheckedChange = { boostEnabled = it })
            }
        }
    }
}

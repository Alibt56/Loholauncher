package com.bato.loho.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LohoOnboardingScreen(
    context: Context,
    initialTheme: String,
    initialGrid: Int,
    onSelectTheme: (String) -> Unit,
    onSelectGrid: (Int) -> Unit,
    onComplete: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var selectedTheme by remember { mutableStateOf(initialTheme) }
    var selectedGrid by remember { mutableStateOf(initialGrid) }

    fun openSetting(action: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F1D), Color(0xFF141E30), Color(0xFF0E0E12))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Üst Adım Göstergesi
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                (0..2).forEach { i ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (step == i) 28.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (step == i) Color(0xFF0A84FF) else Color.White.copy(0.25f))
                    )
                }
            }

            // Orta İçerik
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (step) {
                    0 -> {
                        Box(
                            modifier = Modifier.size(88.dp).clip(RoundedCornerShape(26.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.RocketLaunch, null, tint = Color.White, modifier = Modifier.size(44.dp))
                        }
                        Text("Loho OS 8.0'a Hoş Geldin", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(
                            "Hızlı, akıcı ve tamamen özelleştirilebilir ana ekran deneyimi. Başlamak için Loho'yu varsayılan ana ekranın olarak seçebilirsin.",
                            color = Color.White.copy(0.75f), fontSize = 14.sp, textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { openSetting(Settings.ACTION_HOME_SETTINGS) },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Varsayılan Başlatıcı Yap")
                        }
                    }

                    1 -> {
                        Box(
                            modifier = Modifier.size(80.dp).clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF30D158).copy(0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = Color(0xFF30D158), modifier = Modifier.size(40.dp))
                        }
                        Text("Akıllı İzinler", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Canlı bildirim rozetleri ve çift dokunuşla ekran kilidi için bu izinleri şimdi veya daha sonra ayarlardan açabilirsin.",
                            color = Color.White.copy(0.75f), fontSize = 13.sp, textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { openSetting(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Bildirim Erişimi Ver")
                        }
                        OutlinedButton(
                            onClick = { openSetting(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.ScreenLockPortrait, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Çift Tıkla Ekran Kilidi İzni")
                        }
                    }

                    2 -> {
                        Text("Tarzını Seç", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("Tema Modu", color = Color.White.copy(0.8f), fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("Koyu", "AMOLED", "Açık").forEach { m ->
                                Surface(
                                    color = if (selectedTheme == m) Color(0xFF0A84FF) else Color.White.copy(0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.clickable { selectedTheme = m; onSelectTheme(m) }
                                ) {
                                    Text(m, color = Color.White, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Ana Ekran Izgarası", color = Color.White.copy(0.8f), fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(4, 5).forEach { cols ->
                                Surface(
                                    color = if (selectedGrid == cols) Color(0xFF30D158) else Color.White.copy(0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.clickable { selectedGrid = cols; onSelectGrid(cols) }
                                ) {
                                    Text("${cols} Sütun", color = Color.White, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp), fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            // Alt Butonlar
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onComplete) {
                    Text("Atla", color = Color.White.copy(0.6f))
                }
                Button(
                    onClick = { if (step < 2) step++ else onComplete() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (step < 2) "İleri" else "Loho'yu Başlat")
                }
            }
        }
    }
}

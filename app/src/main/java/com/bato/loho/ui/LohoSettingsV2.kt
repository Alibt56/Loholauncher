package com.bato.loho.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bato.loho.data.LohoStorage

@Composable
fun LohoSettingsV2Screen(
    context: Context,
    storage: LohoStorage,
    batteryPct: Int,
    themeColors: LohoThemeColors,
    themeMode: String, onThemeMode: (String) -> Unit,
    accentColorHex: Long, onAccentColor: (Long) -> Unit,
    clockStyle: Int, onClockStyle: (Int) -> Unit,
    iconShapeName: String, onIconShapeChange: (String) -> Unit,
    iconCornerRadius: Float, onCornerChange: (Float) -> Unit,
    iconSizeDp: Float, onIconSizeChange: (Float) -> Unit,
    hideLabels: Boolean, onHideLabelsChange: (Boolean) -> Unit,
    gridColumns: Int, onGridColumnsChange: (Int) -> Unit,
    pageTransition: String, onPageTransitionChange: (String) -> Unit,
    wallpaperPreset: Int, onWallpaperPreset: (Int) -> Unit,
    overlayAlpha: Float, onOverlayAlpha: (Float) -> Unit,
    badgeStyle: String, onBadgeStyle: (String) -> Unit,
    badgeColorHex: Long, onBadgeColor: (Long) -> Unit,
    showNetSpeed: Boolean, onShowNetSpeed: (Boolean) -> Unit,
    onPickGalleryWallpaper: () -> Unit,
    showFpsOverlay: Boolean, onFpsToggle: (Boolean) -> Unit,
    lockedCount: Int, hiddenCount: Int,
    onOpenHiddenVault: () -> Unit, onResetHidden: () -> Unit,
    onExportBackup: () -> Unit, onImportBackup: (String) -> Unit,
    onSettingsChanged: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activePage by remember { mutableStateOf<String?>(null) }
    var backupInput by remember { mutableStateOf("") }

    // Modül B & C durumları (storage ile canlı senkron)
    var smartPanelEnabled by remember { mutableStateOf(storage.smartPanelEnabled) }
    var smartPanelSide by remember { mutableStateOf(storage.smartPanelSide) }
    var edgeLightingEnabled by remember { mutableStateOf(storage.edgeLightingEnabled) }
    var edgeColorHex by remember { mutableStateOf(storage.edgeLightingColorHex) }
    var zeroScreenEnabled by remember { mutableStateOf(storage.zeroScreenEnabled) }
    var lockDesktop by remember { mutableStateOf(storage.lockDesktop) }
    var doubleTapAction by remember { mutableStateOf(storage.doubleTapAction) }
    var swipeUpAction by remember { mutableStateOf(storage.swipeUpAction) }
    var swipeDownAction by remember { mutableStateOf(storage.swipeDownAction) }

    val accentColor = Color(accentColorHex)
    val paletteColors = listOf(0xFF0A84FFL, 0xFF30D158L, 0xFFBF5AF2L, 0xFFFF375FL, 0xFFFF9F0AL, 0xFF64D2FFL)

    val categories = listOf(
        Triple("personalize", "Kişiselleştirme & Tema Motoru", Pair(Icons.Rounded.Palette, accentColor)),
        Triple("special", "Özel İşlevler (XOS Special)", Pair(Icons.Rounded.AutoAwesome, Color(0xFFBF5AF2))),
        Triple("gestures", "Hareketler & Masaüstü Düzeni", Pair(Icons.Rounded.TouchApp, Color(0xFF30D158))),
        Triple("notif", "Bildirimler, Rozetler & Durum Çubuğu", Pair(Icons.Rounded.NotificationsActive, Color(0xFF0A84FF))),
        Triple("wallpaper", "Duvar Kağıdı & Galeri", Pair(Icons.Rounded.Wallpaper, Color(0xFFFF375F))),
        Triple("system", "Sistem Köprüleri (Wi-Fi, Pil, Ses)", Pair(Icons.Rounded.SettingsSuggest, Color(0xFF5E5CE6))),
        Triple("privacy", "Gizli Kasa & Parmak İzi Kilidi", Pair(Icons.Rounded.Fingerprint, Color(0xFFFF9F0A))),
        Triple("backup", "Yedekleme & Geri Yükleme", Pair(Icons.Rounded.Backup, Color(0xFF64D2FF))),
        Triple("about", "Loho OS 7.0 & Geliştirici", Pair(Icons.Rounded.Info, Color(0xFF8E8E93)))
    )

    fun openSystemSetting(action: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeColors.panelBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activePage != null) {
                    IconButton(onClick = { activePage = null }) { Icon(Icons.Rounded.ArrowBack, null, tint = themeColors.primaryText) }
                }
                Text(
                    text = if (activePage == null) "Loho Ayarlar" else categories.first { it.first == activePage }.second,
                    color = themeColors.primaryText, fontSize = 19.sp, fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = themeColors.primaryText) }
        }

        if (activePage == null) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Ayarlarda ara...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = accentColor) },
                singleLine = true, shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            )
            val filtered = if (query.isBlank()) categories else categories.filter { it.second.contains(query, ignoreCase = true) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (query.isBlank()) {
                    item { LohoDeviceSummaryCard(batteryPct = batteryPct, themeColors = themeColors) }
                }
                items(filtered) { (id, title, iconPair) ->
                    Surface(
                        color = themeColors.cardBg, shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().border(0.6.dp, themeColors.border, RoundedCornerShape(18.dp)).clickable { activePage = id }
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconPair.second), contentAlignment = Alignment.Center) {
                                Icon(iconPair.first, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(title, color = themeColors.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.ChevronRight, null, tint = themeColors.secondaryText)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Surface(color = themeColors.cardBg, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        when (activePage) {
                            "personalize" -> {
                                // Canlı Önizleme Kutusu
                                val previewShape = getLohoIconShape(iconShapeName, iconCornerRadius)
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF141E30), accentColor.copy(0.45f))))
                                        .border(1.dp, accentColor.copy(0.5f), RoundedCornerShape(20.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(Icons.Rounded.Phone to "Arama", Icons.Rounded.Chat to "Mesaj", Icons.Rounded.CameraAlt to "Kamera", Icons.Rounded.MusicNote to "Müzik").forEachIndexed { i, (ic, lbl) ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Box {
                                                    Box(modifier = Modifier.size((iconSizeDp * 0.85f).dp).clip(previewShape).background(accentColor), contentAlignment = Alignment.Center) {
                                                        Icon(ic, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                    }
                                                    if (i == 1 && badgeStyle != "Kapalı") {
                                                        Box(
                                                            modifier = Modifier.align(Alignment.TopEnd).size(if (badgeStyle == "Nokta") 10.dp else 18.dp).clip(CircleShape).background(Color(badgeColorHex)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (badgeStyle == "Sayı") Text("3", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                                if (!hideLabels) {
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(lbl, color = Color.White, fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                Text("Dinamik Vurgu Rengi", color = themeColors.primaryText, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    paletteColors.forEach { hex ->
                                        Box(
                                            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(hex))
                                                .border(if (accentColorHex == hex) 3.dp else 0.dp, Color.White, CircleShape)
                                                .clickable { onAccentColor(hex) }
                                        )
                                    }
                                }

                                Text("Tema Modu: $themeMode", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Koyu", "AMOLED", "Açık").forEach { m -> FilterChip(selected = themeMode == m, onClick = { onThemeMode(m) }, label = { Text(m) }) }
                                }

                                Text("Saat Widget Stili", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (0..4).forEach { s -> FilterChip(selected = clockStyle == s, onClick = { onClockStyle(s) }, label = { Text("S${s + 1}") }) }
                                }

                                Text("İkon Şekli: $iconShapeName", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Varsayılan", "Daire", "Damla", "Kare").forEach { sh -> FilterChip(selected = iconShapeName == sh, onClick = { onIconShapeChange(sh) }, label = { Text(sh, fontSize = 11.sp) }) }
                                }

                                Text("İkon Boyutu: ${iconSizeDp.toInt()} dp", color = themeColors.primaryText)
                                Slider(value = iconSizeDp, onValueChange = onIconSizeChange, valueRange = 44f..66f)
                                Text("Köşe Yuvarlaklığı: ${iconCornerRadius.toInt()} dp", color = themeColors.primaryText)
                                Slider(value = iconCornerRadius, onValueChange = onCornerChange, valueRange = 6f..30f)
                                SettingsSwitchRow("İkon İsimlerini Gizle", hideLabels, themeColors.primaryText, onHideLabelsChange)
                                Text("Izgara Sütun Sayısı: $gridColumns", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4, 5).forEach { c -> FilterChip(selected = gridColumns == c, onClick = { onGridColumnsChange(c) }, label = { Text("${c}'lü") }) }
                                }
                                Text("3D Geçiş: $pageTransition", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Varsayılan", "Yakınlaştırma", "Küp", "Kart").forEach { t -> FilterChip(selected = pageTransition == t, onClick = { onPageTransitionChange(t) }, label = { Text(t, fontSize = 11.sp) }) }
                                }
                            }

                            "special" -> {
                                SettingsSwitchRow("Akıllı Panel (Kenar Çubuğu)", smartPanelEnabled, themeColors.primaryText) {
                                    smartPanelEnabled = it; storage.smartPanelEnabled = it; onSettingsChanged()
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Sağ", "Sol").forEach { side ->
                                        FilterChip(selected = smartPanelSide == side, onClick = { smartPanelSide = side; storage.smartPanelSide = side; onSettingsChanged() }, label = { Text("$side Kenar") })
                                    }
                                }
                                HorizontalDivider(color = themeColors.border)
                                SettingsSwitchRow("Kenar Aydınlatması (Edge Lighting)", edgeLightingEnabled, themeColors.primaryText) {
                                    edgeLightingEnabled = it; storage.edgeLightingEnabled = it; onSettingsChanged()
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    paletteColors.forEach { hex ->
                                        Box(
                                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(hex))
                                                .border(if (edgeColorHex == hex) 3.dp else 0.dp, Color.White, CircleShape)
                                                .clickable { edgeColorHex = hex; storage.edgeLightingColorHex = hex; onSettingsChanged() }
                                        )
                                    }
                                }
                                HorizontalDivider(color = themeColors.border)
                                SettingsSwitchRow("Sıfır Ekran (Sol Özet Sayfası)", zeroScreenEnabled, themeColors.primaryText) {
                                    zeroScreenEnabled = it; storage.zeroScreenEnabled = it; onSettingsChanged()
                                }
                            }

                            "gestures" -> {
                                SettingsSwitchRow("Masaüstü Düzenini Kilitle", lockDesktop, themeColors.primaryText) {
                                    lockDesktop = it; storage.lockDesktop = it; onSettingsChanged()
                                }
                                HorizontalDivider(color = themeColors.border)
                                Text("Boş Alana Çift Dokunma: $doubleTapAction", color = themeColors.primaryText, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Yok", "Arama", "AOD", "Fener").forEach { act ->
                                        FilterChip(selected = doubleTapAction == act, onClick = { doubleTapAction = act; storage.doubleTapAction = act; onSettingsChanged() }, label = { Text(act, fontSize = 11.sp) })
                                    }
                                }
                                Text("Yukarı Kaydırma: $swipeUpAction", color = themeColors.primaryText, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Çekmece", "Arama", "Hızlı Panel").forEach { act ->
                                        FilterChip(selected = swipeUpAction == act, onClick = { swipeUpAction = act; storage.swipeUpAction = act; onSettingsChanged() }, label = { Text(act, fontSize = 11.sp) })
                                    }
                                }
                                Text("Orta Aşağı Kaydırma: $swipeDownAction", color = themeColors.primaryText, fontSize = 14.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Arama", "Bildirimler", "Hızlı Panel").forEach { act ->
                                        FilterChip(selected = swipeDownAction == act, onClick = { swipeDownAction = act; storage.swipeDownAction = act; onSettingsChanged() }, label = { Text(act, fontSize = 11.sp) })
                                    }
                                }
                            }

                            "notif" -> {
                                Text("İkon Rozet Stili: $badgeStyle", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Sayı", "Nokta", "Kapalı").forEach { st ->
                                        FilterChip(selected = badgeStyle == st, onClick = { onBadgeStyle(st) }, label = { Text(st) })
                                    }
                                }
                                Text("Rozet Rengi", color = themeColors.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(0xFFFF3B30L, 0xFF0A84FFL, 0xFF30D158L, 0xFFFF9F0AL, 0xFFBF5AF2L).forEach { hex ->
                                        Box(
                                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(hex))
                                                .border(if (badgeColorHex == hex) 3.dp else 0.dp, Color.White, CircleShape)
                                                .clickable { onBadgeColor(hex) }
                                        )
                                    }
                                }
                                SettingsSwitchRow("Durum Çubuğunda Ağ Hızı", showNetSpeed, themeColors.primaryText, onShowNetSpeed)
                                Spacer(Modifier.height(6.dp))
                                Button(onClick = { openSystemSetting(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Android Bildirim İznini Aç")
                                }
                            }

                            "wallpaper" -> {
                                Button(onClick = onPickGalleryWallpaper, modifier = Modifier.fillMaxWidth()) { Text("Galeriden Fotoğraf Seç") }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (0..4).forEach { idx -> FilterChip(selected = wallpaperPreset == idx, onClick = { onWallpaperPreset(idx) }, label = { Text("T${idx + 1}") }) } }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { (5..9).forEach { idx -> FilterChip(selected = wallpaperPreset == idx, onClick = { onWallpaperPreset(idx) }, label = { Text("T${idx + 1}") }) } }
                                Text("Karartma: ${(overlayAlpha * 100).toInt()}%", color = themeColors.primaryText)
                                Slider(value = overlayAlpha, onValueChange = onOverlayAlpha, valueRange = 0f..0.8f)
                            }

                            "system" -> {
                                val bridges = listOf(
                                    Triple("Wi-Fi ve Ağlar", Icons.Rounded.Wifi, Settings.ACTION_WIFI_SETTINGS),
                                    Triple("Bluetooth Cihazları", Icons.Rounded.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS),
                                    Triple("Pil ve Güç Tasarrufu", Icons.Rounded.BatteryStd, Settings.ACTION_BATTERY_SAVER_SETTINGS),
                                    Triple("Ses ve Titreşim", Icons.Rounded.VolumeUp, Settings.ACTION_SOUND_SETTINGS),
                                    Triple("Depolama Alanı", Icons.Rounded.Storage, Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
                                    Triple("Uygulama Yönetimi", Icons.Rounded.Apps, Settings.ACTION_APPLICATION_SETTINGS),
                                    Triple("Varsayılan Ana Ekran", Icons.Rounded.Home, Settings.ACTION_HOME_SETTINGS)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    bridges.forEach { (lbl, ic, act) ->
                                        Surface(
                                            color = themeColors.panelBg.copy(0.6f), shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().clickable { openSystemSetting(act) }
                                        ) {
                                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(ic, null, tint = accentColor, modifier = Modifier.size(22.dp))
                                                Spacer(Modifier.width(12.dp))
                                                Text(lbl, color = themeColors.primaryText, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                                Icon(Icons.Rounded.OpenInNew, null, tint = themeColors.secondaryText, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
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

                            "about" -> {
                                Text("Loho OS 7.0 • Bato Apps", color = themeColors.primaryText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Spacer(Modifier.height(6.dp))
                                SettingsSwitchRow("Canlı FPS Sayacı (120 Hz)", showFpsOverlay, themeColors.primaryText, onFpsToggle)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = { openSystemSetting(Settings.ACTION_HOME_SETTINGS) }, modifier = Modifier.fillMaxWidth()) {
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
private fun SettingsSwitchRow(title: String, checked: Boolean, textColor: Color, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = textColor, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

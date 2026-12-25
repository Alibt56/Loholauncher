package com.bato.loho.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// --- 1. TEMA RENK YARDIMCILARI (Koyu / AMOLED / Açık) ---
data class LohoThemeColors(
    val panelBg: Color,
    val cardBg: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color
)

fun getLohoThemeColors(mode: String): LohoThemeColors {
    return when (mode) {
        "AMOLED" -> LohoThemeColors(
            panelBg = Color(0xFF000000),
            cardBg = Color(0xFF0D0D0F),
            primaryText = Color.White,
            secondaryText = Color(0xFF8E8E93),
            border = Color.White.copy(0.12f)
        )
        "Açık" -> LohoThemeColors(
            panelBg = Color(0xFFF2F2F7),
            cardBg = Color(0xFFFFFFFF),
            primaryText = Color(0xFF1C1C1E),
            secondaryText = Color(0xFF636366),
            border = Color.Black.copy(0.08f)
        )
        else -> LohoThemeColors(
            panelBg = Color(0xFF0E0E12),
            cardBg = Color(0xFF1C1C1E),
            primaryText = Color.White,
            secondaryText = Color(0xFFAEAEB2),
            border = Color.White.copy(0.15f)
        )
    }
}

// --- 2. YAY FİZİKLİ (SPRING) İKON KAPSAYICI ---
@Composable
fun LohoSpringBox(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spring_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        content()
    }
}

// --- 3. ANİMASYONLU SAYFA GÖSTERGESİ (UZAYAN HAP / WORM) ---
@Composable
fun LohoAnimatedPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = currentPage == index
            val width by animateDpAsState(
                targetValue = if (isSelected) 22.dp else 7.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "dot_width"
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(7.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.White.copy(0.38f))
            )
        }
    }
}

// --- 4. DİKEY KAPSÜL PARLAKLIK & SES ÇUBUĞU (iOS / XOS TARZI) ---
@Composable
fun LohoVerticalCapsuleSlider(
    value: Float,
    icon: ImageVector,
    label: String,
    activeColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(0.05f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(148.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(0.14f))
                .border(0.8.dp, Color.White.copy(0.22f), RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val newVal = 1f - (change.position.y / size.height.toFloat())
                        onValueChange(newVal.coerceIn(0.05f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val newVal = 1f - (offset.y / size.height.toFloat())
                        onValueChange(newVal.coerceIn(0.05f, 1f))
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(clamped)
                    .background(activeColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (clamped > 0.25f) Color.Black else Color.White,
                modifier = Modifier.padding(bottom = 14.dp).size(24.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("$label %${(clamped * 100).toInt()}", color = Color.White.copy(0.85f), fontSize = 11.sp)
    }
}

// --- 5. 5 FARKLI SAAT WIDGET STİLİ ---
@Composable
fun LohoClockWidget(
    style: Int,
    hour: String,
    min: String,
    dateShort: String,
    tempC: Int,
    fontScale: Float,
    onClockClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onWeatherClick: () -> Unit
) {
    when (style) {
        // Stil 1: Kalın Çift Satır (iOS / Pixel Tarzı)
        1 -> Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onClockClick() }.padding(horizontal = 12.dp)
            ) {
                Text(hour, color = Color.White, fontSize = (54 * fontScale).sp, fontWeight = FontWeight.ExtraBold, lineHeight = (52 * fontScale).sp)
                Text(min, color = Color(0xFF64D2FF), fontSize = (54 * fontScale).sp, fontWeight = FontWeight.ExtraBold, lineHeight = (52 * fontScale).sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(dateShort, color = Color.White.copy(0.9f), fontSize = 14.sp, modifier = Modifier.clickable { onCalendarClick() })
                Text("• ${tempC}°", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onWeatherClick() })
            }
        }

        // Stil 2: Renk Geçişli Modern Saat
        2 -> Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text(
                text = "$hour:$min",
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(Color(0xFF64D2FF), Color(0xFFBF5AF2), Color(0xFFFF375F))),
                    fontSize = (60 * fontScale).sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onClockClick() }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(dateShort, color = Color.White.copy(0.9f), fontSize = 15.sp, modifier = Modifier.clickable { onCalendarClick() })
                Text("${tempC}°", color = Color(0xFFFFD60A), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onWeatherClick() })
            }
        }

        // Stil 3: Minimalist Sol Hizalı
        3 -> Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.clickable { onClockClick() }) {
                Text("$hour:$min", color = Color.White, fontSize = (46 * fontScale).sp, fontWeight = FontWeight.Thin)
                Text(dateShort, color = Color.White.copy(0.75f), fontSize = 14.sp, modifier = Modifier.clickable { onCalendarClick() })
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(0.14f)).clickable { onWeatherClick() }.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("${tempC}°", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Stil 4: Analog Saat + Tarih
        4 -> Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val hInt = hour.toIntOrNull() ?: 12
            val mInt = min.toIntOrNull() ?: 0
            Canvas(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(0.14f))
                    .border(1.5.dp, Color.White.copy(0.4f), CircleShape)
                    .clickable { onClockClick() }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension / 2f - 10f
                val hourAngle = ((hInt % 12) * 30f + mInt * 0.5f - 90f) * (PI / 180f)
                val minAngle = (mInt * 6f - 90f) * (PI / 180f)

                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(cx + (r * 0.55f) * cos(hourAngle).toFloat(), cy + (r * 0.55f) * sin(hourAngle).toFloat()),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF64D2FF),
                    start = Offset(cx, cy),
                    end = Offset(cx + (r * 0.82f) * cos(minAngle).toFloat(), cy + (r * 0.82f) * sin(minAngle).toFloat()),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color.White, radius = 5f, center = Offset(cx, cy))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(dateShort, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { onCalendarClick() })
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onWeatherClick() }) {
                    Text("${tempC}°", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }

        // Stil 0: Varsayılan XOS İnce Saat
        else -> Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onClockClick() }.padding(horizontal = 6.dp)
            ) {
                Text(hour, color = Color.White, fontSize = (62 * fontScale).sp, fontWeight = FontWeight.Light)
                Text(min, color = Color.White.copy(0.95f), fontSize = (26 * fontScale).sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(top = 8.dp)) {
                Text(dateShort, color = Color.White, fontSize = 18.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onCalendarClick() }.padding(horizontal = 6.dp, vertical = 2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onWeatherClick() }.padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("${tempC}°", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

// --- 6. ÖZEL İKON ŞEKİLLERİ (Varsayılan / Daire / Damla / Kare) ---
fun getLohoIconShape(shapeName: String, cornerRadiusDp: Float): Shape {
    return when (shapeName) {
        "Daire" -> CircleShape
        "Damla" -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 6.dp)
        "Kare" -> RoundedCornerShape(6.dp)
        else -> RoundedCornerShape(cornerRadiusDp.dp)
    }
}

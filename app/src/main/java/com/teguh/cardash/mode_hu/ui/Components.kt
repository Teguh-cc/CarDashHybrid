package com.teguh.cardash.mode_hu.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teguh.cardash.core.model.NavPacket
import com.teguh.cardash.core.model.WaNotifPacket
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun TurnByTurnCard(nav: NavPacket, modifier: Modifier = Modifier) {
    val icon = when (nav.maneuver) {
        "turn_right" -> Icons.Rounded.TurnRight
        "turn_left" -> Icons.Rounded.TurnLeft
        "u_turn" -> Icons.Rounded.UTurnLeft
        else -> Icons.Rounded.ArrowUpward
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xE615803D))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = nav.distance.ifBlank { "—" },
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = nav.street.ifBlank { "Lanjutkan perjalanan" },
            color = Color(0xFFF0FDF4),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
fun FloatingClockCard(darkMode: Boolean, modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    val timeText = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val dateText = remember(now) {
        SimpleDateFormat("EEEE, d MMM", Locale("id", "ID")).format(now)
    }

    val bg = if (darkMode) Color(0x9912161C) else Color(0xBFFFFFFF)
    val fg = if (darkMode) Color.White else Color(0xFF0F172A)
    val subFg = if (darkMode) Color(0xCCCBD5E1) else Color(0xCC334155)
    val border = if (darkMode) Color(0x33FFFFFF) else Color(0x22000000)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (darkMode) Color(0x590B1018) else Color(0x73FFFFFF))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = timeText,
            color = fg,
            fontSize = 48.sp,
            lineHeight = 48.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1).sp
        )
        Text(
            text = dateText,
            color = if (darkMode) Color(0xDDE2E8F0) else Color(0xDD1E293B),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SpeedometerGauge(
    speedKmh: Int,
    eta: String,
    speedLimitWarn: Int,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val arcColor = when {
        speedKmh >= speedLimitWarn -> Color(0xFFEF4444)
        speedKmh >= (speedLimitWarn - 20).coerceAtLeast(40) -> Color(0xFFF59E0B)
        else -> Color(0xFF34D399)
    }
    val progress = (speedKmh / 140f).coerceIn(0f, 1f)
    val bg = if (darkMode) Color(0xCC11161D) else Color(0xD9FFFFFF)
    val fg = if (darkMode) Color.White else Color(0xFF0F172A)
    val subFg = if (darkMode) Color(0xFF94A3B8) else Color(0xFF475569)

    Box(
        modifier = modifier
            .size(134.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(124.dp)) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = if (darkMode) Color(0x33FFFFFF) else Color(0x22000000),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke,
                size = Size(size.width, size.height)
            )
            drawArc(
                color = arcColor,
                startAngle = 135f,
                sweepAngle = 270f * progress,
                useCenter = false,
                style = stroke,
                size = Size(size.width, size.height)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = speedKmh.toString(),
                color = fg,
                fontSize = 42.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "km/h",
                color = subFg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (eta.isNotBlank()) {
                Text(
                    text = "ETA $eta",
                    color = subFg,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun WaNotifBanner(
    notif: WaNotifPacket,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (darkMode) Color(0xE61A2029) else Color(0xF2FFFFFF)
    val fg = if (darkMode) Color.White else Color(0xFF0F172A)
    val subFg = if (darkMode) Color(0xFFCBD5E1) else Color(0xFF334155)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, Color(0x4422C55E), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFF22C55E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Chat,
                contentDescription = "WhatsApp",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notif.sender,
                color = fg,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = notif.message,
                color = subFg,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SquigglyProgressBar(
    progress: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val clamped = progress.coerceIn(0f, 1f)
        val centerY = size.height / 2f
        val thumbX = size.width * clamped
        val amplitude = if (isPlaying) 4.dp.toPx() else 0f
        val wavelength = 24.dp.toPx()

        drawLine(
            color = Color(0x55FFFFFF),
            start = Offset(thumbX, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        val path = Path()
        val step = 3f
        var x = 0f
        while (x <= thumbX) {
            val y = centerY + sin((x / wavelength) * (2f * PI.toFloat()) - phase) * amplitude
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += step
        }
        drawPath(
            path = path,
            color = Color(0xFF38BDF8),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
        )

        drawCircle(
            color = Color.White,
            radius = 5.5.dp.toPx(),
            center = Offset(thumbX, centerY)
        )
    }
}

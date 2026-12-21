package com.teguh.cardash.mode_hu.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teguh.cardash.core.util.NetworkUtil
import com.teguh.cardash.mode_hu.lyrics.LrcLibClient
import com.teguh.cardash.mode_hu.server.DashWsServer
import kotlinx.coroutines.delay

@Composable
fun HuDashboardScreen(
    darkMode: Boolean,
    useRasterMap: Boolean,
    northUp: Boolean,
    speedLimitWarn: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleRasterMap: (Boolean) -> Unit,
    onToggleNorthUp: (Boolean) -> Unit,
    onSwitchMode: () -> Unit
) {
    val server = remember { DashWsServer(port = 8765) }
    val lrcClient = remember { LrcLibClient() }
    var showSettings by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        server.start()
        onDispose { server.stop() }
    }

    val gps by server.gps.collectAsState()
    val nav by server.nav.collectAsState()
    val media by server.media.collectAsState()
    val waNotif by server.waNotif.collectAsState()
    val lyricOffsetMs by server.lyricOffsetMs.collectAsState()
    val connected by server.clientConnected.collectAsState()

    LaunchedEffect(waNotif?.timestamp) {
        if (waNotif != null) {
            delay(7500L)
            server.clearWaNotif()
        }
    }

    val rootBg = if (darkMode) Color(0xFF0A0E14) else Color(0xFFE2E8F0)
    val barBg = if (darkMode) Color(0xFF0F141D) else Color(0xFFF8FAFC)
    val barFg = if (darkMode) Color.White else Color(0xFF0F172A)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBg)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
            ) {
                MapPanel(
                    gps = gps,
                    darkMode = darkMode,
                    useRasterMap = useRasterMap,
                    northUp = northUp,
                    onToggleNorthUp = onToggleNorthUp,
                    modifier = Modifier.fillMaxSize()
                )

                if (nav.active) {
                    TurnByTurnCard(
                        nav = nav,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 36.dp, start = 12.dp, end = 12.dp)
                    )
                }

                FloatingClockCard(
                    darkMode = darkMode,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 36.dp, start = 12.dp, end = 12.dp)
                )

                SpeedometerGauge(
                    speedKmh = gps.speedKmh,
                    eta = nav.eta,
                    speedLimitWarn = speedLimitWarn,
                    darkMode = darkMode,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = waNotif != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    waNotif?.let { notif ->
                        WaNotifBanner(
                            notif = notif,
                            darkMode = darkMode
                        )
                    }
                }

                MusicPanel(
                    media = media,
                    lrcClient = lrcClient,
                    lyricOffsetMs = lyricOffsetMs,
                    onCommand = { action -> server.sendMediaCommand(action) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(barBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    Icons.Rounded.Wifi,
                    contentDescription = "WiFi",
                    tint = if (connected) Color(0xFF4ADE80) else Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    Icons.Rounded.Bluetooth,
                    contentDescription = "Bluetooth",
                    tint = barFg,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    Icons.Rounded.Navigation,
                    contentDescription = "GPS",
                    tint = if (connected) Color(0xFF4ADE80) else Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Home, contentDescription = "Home", tint = barFg)
                Icon(Icons.Rounded.Map, contentDescription = "Maps", tint = Color(0xFF38BDF8))
                Icon(Icons.Rounded.MusicNote, contentDescription = "Music", tint = Color(0xFFFB7185))
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = barFg)
                }
            }

            Text(
                text = if (connected) "HP OK" else "Standby",
                color = if (connected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (showSettings) {
        val localIp = remember { NetworkUtil.getLocalIpAddress() }
        val wsUrl = "ws://$localIp:8765/ws"
        val qrBitmap = remember(wsUrl) { NetworkUtil.generateQrBitmap(wsUrl, 280) }

        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Pengaturan Head Unit") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Masukkan IP ini di Mode HP:", fontSize = 13.sp)
                    Text(localIp, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    qrBitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "QR IP",
                            modifier = Modifier.size(150.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tema Gelap (Dark Mode)", fontSize = 13.sp)
                        Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Peta Ringan (Raster Tile)", fontSize = 13.sp)
                            Text("Anti-blank di YT9216BJ", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                        Switch(checked = useRasterMap, onCheckedChange = onToggleRasterMap)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Peta North-Up", fontSize = 13.sp)
                            Text("Utara selalu di atas", fontSize = 11.sp, color = Color(0xFF94A3B8))
                        }
                        Switch(checked = northUp, onCheckedChange = onToggleNorthUp)
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = {
                        showSettings = false
                        onSwitchMode()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ganti Mode Aplikasi")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("Tutup") }
            }
        )
    }
}

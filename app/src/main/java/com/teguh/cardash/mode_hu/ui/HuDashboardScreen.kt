package com.teguh.cardash.mode_hu.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.teguh.cardash.core.util.NetworkUtil
import com.teguh.cardash.mode_hu.lyrics.LrcLibClient
import com.teguh.cardash.mode_hu.server.DashWsServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class InstalledApp(
    val label: String,
    val packageName: String,
    val icon: Bitmap
)

@Composable
fun HuDashboardScreen(
    darkMode: Boolean,
    mapStyle: String,
    cartoApiKey: String,
    northUp: Boolean,
    speedLimitWarn: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onChangeMapStyle: (String) -> Unit,
    onSaveCartoApiKey: (String) -> Unit,
    onToggleNorthUp: (Boolean) -> Unit,
    onSwitchMode: () -> Unit
) {
    val context = LocalContext.current
    val server = remember { DashWsServer(port = 8765) }
    val lrcClient = remember { LrcLibClient() }
    var showSettings by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        server.start()
        onDispose { server.stop() }
    }

    val gps by server.gps.collectAsState()
    val nav by server.nav.collectAsState()
    val dest by server.dest.collectAsState()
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(rootBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        dest = dest,
                        darkMode = darkMode,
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

            // Bottom launcher bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(barBg)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showAppDrawer = false }) {
                        Icon(Icons.Rounded.Home, contentDescription = "Home", tint = barFg)
                    }
                    IconButton(onClick = {
                        launchAnyPackage(
                            context,
                            listOf("com.google.android.apps.maps", "com.waze"),
                            "Aplikasi Maps tidak ditemukan"
                        )
                    }) {
                        Icon(Icons.Rounded.Map, contentDescription = "Maps", tint = Color(0xFF38BDF8))
                    }
                    IconButton(onClick = {
                        launchAnyPackage(
                            context,
                            listOf("com.spotify.music", "com.google.android.apps.youtube.music"),
                            "Aplikasi Musik tidak ditemukan"
                        )
                    }) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = "Music", tint = Color(0xFFFB7185))
                    }
                    IconButton(onClick = { showAppDrawer = !showAppDrawer }) {
                        Icon(Icons.Rounded.Apps, contentDescription = "Daftar Aplikasi", tint = Color(0xFFFBBF24))
                    }
                    IconButton(onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                            Toast.makeText(context, "Tidak bisa membuka Pengaturan", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = "Car Settings", tint = Color(0xFF34D399))
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan CarDash", tint = barFg)
                    }
                }

                Text(
                    text = if (connected) "HP OK" else "Standby",
                    color = if (connected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(72.dp)
                )
            }
        }

        // App Drawer Overlay
        AnimatedVisibility(
            visible = showAppDrawer,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            AppDrawerOverlay(
                darkMode = darkMode,
                onDismiss = { showAppDrawer = false },
                onLaunchApp = { pkg ->
                    showAppDrawer = false
                    val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            )
        }
    }

    if (showSettings) {
        val localIp = remember { NetworkUtil.getLocalIpAddress() }
        val wsUrl = "ws://$localIp:8765/ws"
        val qrBitmap = remember(wsUrl) { NetworkUtil.generateQrBitmap(wsUrl, 280) }
        var keyDraft by remember(cartoApiKey) { mutableStateOf(cartoApiKey) }

        AlertDialog(
            onDismissRequest = {
                onSaveCartoApiKey(keyDraft)
                showSettings = false
            },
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
                            modifier = Modifier.size(130.dp)
                        )
                    }

                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = { Text("CARTO API Key") },
                        placeholder = { Text("Tempel API key CARTO") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Gaya Peta CARTO (osmdroid)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "voyager" to "Voyager",
                            "dark" to "Dark",
                            "light" to "Light"
                        ).forEach { (id, label) ->
                            val selected = mapStyle == id
                            if (selected) {
                                Button(
                                    onClick = { onChangeMapStyle(id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(label, fontSize = 12.sp, maxLines = 1)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onChangeMapStyle(id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text(label, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tema Gelap (UI)", fontSize = 13.sp)
                        Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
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
                        onSaveCartoApiKey(keyDraft)
                        showSettings = false
                        onSwitchMode()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Ganti Mode Aplikasi")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveCartoApiKey(keyDraft)
                    showSettings = false
                }) { Text("Simpan & Tutup") }
            }
        )
    }
}

@Composable
private fun AppDrawerOverlay(
    darkMode: Boolean,
    onDismiss: () -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { info ->
                    val pkg = info.activityInfo.packageName
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm).toString()
                    val bmp = try {
                        info.loadIcon(pm).toBitmap(96, 96)
                    } catch (_: Exception) {
                        return@mapNotNull null
                    }
                    InstalledApp(label = label, packageName = pkg, icon = bmp)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }
    }

    val bg = if (darkMode) Color(0xF20B0F17) else Color(0xF2F8FAFC)
    val fg = if (darkMode) Color.White else Color(0xFF0F172A)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Aplikasi Head Unit",
                color = fg,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = fg)
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(apps, key = { it.packageName }) { app ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onLaunchApp(app.packageName) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        bitmap = app.icon.asImageBitmap(),
                        contentDescription = app.label,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        color = fg,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun launchAnyPackage(context: Context, packages: List<String>, fallbackMsg: String) {
    val pm = context.packageManager
    for (pkg in packages) {
        val intent = pm.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
    }
    Toast.makeText(context, fallbackMsg, Toast.LENGTH_SHORT).show()
}

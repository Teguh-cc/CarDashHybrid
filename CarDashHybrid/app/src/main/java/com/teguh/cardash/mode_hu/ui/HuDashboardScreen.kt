package com.teguh.cardash.mode_hu.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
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
    themeMode: String,
    mapStyle: String,
    autoZoom: Boolean,
    showSpeedometer: Boolean,
    speedLimitWarn: Int,
    onChangeThemeMode: (String) -> Unit,
    onChangeMapStyle: (String) -> Unit,
    onToggleAutoZoom: (Boolean) -> Unit,
    onToggleShowSpeedometer: (Boolean) -> Unit,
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
    val mapFrame by server.mapFrame.collectAsState()
    val media by server.media.collectAsState()
    val waNotifs by server.waNotifs.collectAsState()
    val lyricOffsetMs by server.lyricOffsetMs.collectAsState()
    val connected by server.clientConnected.collectAsState()

    // Sync map style & auto-zoom to phone whenever connected or changed
    LaunchedEffect(connected, mapStyle, autoZoom) {
        if (connected) {
            server.sendHuConfig(mapStyle = mapStyle, autoZoom = autoZoom)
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
                        mapFrame = mapFrame,
                        darkMode = darkMode,
                        onPan = { dx, dy -> server.sendMapPan(dxPx = dx, dyPx = dy) },
                        onResetPan = { server.sendMapPan(reset = true) },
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

                    if (showSpeedometer) {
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
                }

                Column(
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    waNotifs.forEach { notif ->
                        AnimatedVisibility(
                            visible = true,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            WaNotifBanner(
                                notif = notif,
                                darkMode = darkMode,
                                modifier = Modifier.clickable { server.dismissWaNotif(notif.timestamp) }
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

            // Bottom launcher bar (Maps & Music shortcuts removed to prevent accidental taps)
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
                        tint = if (connected) Color(0xFF4ADE80) else Color(0xFF94A3B8),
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showAppDrawer = false }) {
                        Icon(Icons.Rounded.Home, contentDescription = "Home", tint = barFg)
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "v1.6.2",
                        color = if (darkMode) Color(0xFF64748B) else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Text(
                        text = if (connected) "HP OK" else "Standby",
                        color = if (connected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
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
        GoldenStyleSettingsDialog(
            darkMode = darkMode,
            themeMode = themeMode,
            mapStyle = mapStyle,
            autoZoom = autoZoom,
            showSpeedometer = showSpeedometer,
            onChangeThemeMode = onChangeThemeMode,
            onChangeMapStyle = onChangeMapStyle,
            onToggleAutoZoom = onToggleAutoZoom,
            onToggleShowSpeedometer = onToggleShowSpeedometer,
            onSwitchMode = {
                showSettings = false
                onSwitchMode()
            },
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun GoldenStyleSettingsDialog(
    darkMode: Boolean,
    themeMode: String,
    mapStyle: String,
    autoZoom: Boolean,
    showSpeedometer: Boolean,
    onChangeThemeMode: (String) -> Unit,
    onChangeMapStyle: (String) -> Unit,
    onToggleAutoZoom: (Boolean) -> Unit,
    onToggleShowSpeedometer: (Boolean) -> Unit,
    onSwitchMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val localIp = remember { NetworkUtil.getLocalIpAddress() }
    val wsUrl = "ws://$localIp:8765/ws"
    val qrBitmap = remember(wsUrl) { NetworkUtil.generateQrBitmap(wsUrl, 220) }

    val locGranted = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }
    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.6.1"
        } catch (_: Exception) {
            "1.6.1"
        }
    }

    val panelBg = if (darkMode) Color(0xFF0E131B) else Color(0xFFF1F5F9)
    val cardBg = if (darkMode) Color(0xFF17202E) else Color.White
    val titleFg = if (darkMode) Color.White else Color(0xFF0F172A)
    val descFg = if (darkMode) Color(0xFF94A3B8) else Color(0xFF475569)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(panelBg)
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pengaturan",
                    color = titleFg,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = titleFg)
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Connection card (IP + QR)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Koneksi Mode HP", color = titleFg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Masukkan IP lokal berikut di Mode HP:", color = descFg, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(localIp, color = Color(0xFF38BDF8), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    qrBitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "QR IP",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(4.dp)
                        )
                    }
                }

                // Tema (Terang / Gelap / Otomatis)
                SettingsChoiceRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Tema",
                    desc = "Terang, gelap, atau otomatis (gelap pukul 18.00–06.00).",
                    options = listOf("light" to "Terang", "dark" to "Gelap", "auto" to "Otomatis"),
                    selectedId = themeMode,
                    onSelect = onChangeThemeMode
                )

                // Gaya Peta OSM
                SettingsChoiceRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Gaya Peta OSM",
                    desc = "Dark Matter tajam untuk malam, Voyager mirip Google Maps siang.",
                    options = listOf("dark_matter" to "Dark", "voyager" to "Voyager", "osm" to "OSM"),
                    selectedId = mapStyle,
                    onSelect = onChangeMapStyle
                )

                // Auto-Zoom Peta
                SettingsChoiceRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Zoom Peta",
                    desc = "Otomatis menyesuaikan kecepatan & sisa jarak tujuan.",
                    options = listOf("auto" to "Otomatis", "manual" to "Manual"),
                    selectedId = if (autoZoom) "auto" else "manual",
                    onSelect = { onToggleAutoZoom(it == "auto") }
                )

                // Speedometer
                SettingsChoiceRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Speedometer",
                    desc = "Sembunyikan bila sudah cukup melihat speedometer bawaan mobil.",
                    options = listOf("show" to "Tampilkan", "hide" to "Sembunyikan"),
                    selectedId = if (showSpeedometer) "show" else "hide",
                    onSelect = { onToggleShowSpeedometer(it == "show") }
                )

                // Jadikan tampilan utama
                SettingsActionRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Jadikan tampilan utama",
                    desc = "Buka pengaturan Aplikasi Home agar CarDash tampil saat headunit menyala.",
                    btnLabel = "Buka",
                    isOk = false,
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                )

                // Lokasi GPS
                SettingsActionRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Lokasi (GPS)",
                    desc = "Diperlukan bila menggunakan sensor GPS headunit.",
                    btnLabel = if (locGranted) "Diizinkan" else "Buka",
                    isOk = locGranted,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                )

                // Pengaturan Android
                SettingsActionRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Pengaturan Android",
                    desc = "Buka pengaturan sistem headunit.",
                    btnLabel = "Buka",
                    isOk = false,
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                )

                // Ganti Mode Aplikasi
                SettingsActionRow(
                    cardBg = cardBg,
                    titleFg = titleFg,
                    descFg = descFg,
                    title = "Mode Aplikasi",
                    desc = "Pindah antara Mode Head Unit dan Mode HP.",
                    btnLabel = "Ganti Mode",
                    isOk = false,
                    onClick = onSwitchMode
                )

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "CarDashHybrid v$versionName",
                    color = descFg,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsChoiceRow(
    cardBg: Color,
    titleFg: Color,
    descFg: Color,
    title: String,
    desc: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = titleFg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = descFg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (id, label) ->
                val selected = id == selectedId
                if (selected) {
                    Button(
                        onClick = { onSelect(id) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(label, fontSize = 12.sp, maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onSelect(id) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(label, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    cardBg: Color,
    titleFg: Color,
    descFg: Color,
    title: String,
    desc: String,
    btnLabel: String,
    isOk: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = titleFg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = descFg, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isOk) {
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(btnLabel, fontSize = 12.sp, color = Color(0xFF4ADE80), maxLines = 1)
            }
        } else {
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(btnLabel, fontSize = 12.sp, maxLines = 1)
            }
        }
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

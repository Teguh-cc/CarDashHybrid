package com.teguh.cardash.mode_phone

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PhoneSetupScreen(
    initialIp: String,
    onSaveIp: (String) -> Unit,
    onSwitchMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ip by remember(initialIp) { mutableStateOf(initialIp) }
    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<PlaceSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isRouting by remember { mutableStateOf(false) }
    var homePlace by remember { mutableStateOf(SavedPlacesManager.getHome(context)) }
    var workPlace by remember { mutableStateOf(SavedPlacesManager.getWork(context)) }

    val connected by BridgeBus.connected.collectAsState()
    val statusText by BridgeBus.statusText.collectAsState()
    val lyricOffsetMs by BridgeBus.lyricOffsetMs.collectAsState()
    val activeRoute by BridgeBus.activeRoute.collectAsState()
    val destName by BridgeBus.destName.collectAsState()
    val mapZoom by BridgeBus.mapZoom.collectAsState()
    val mapStyle by BridgeBus.mapStyle.collectAsState()
    val autoZoom by BridgeBus.autoZoom.collectAsState()
    val cartoApiKey by BridgeBus.cartoApiKey.collectAsState()
    var apiKeyDraft by remember(cartoApiKey) { mutableStateOf(cartoApiKey) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    fun startRouteTo(name: String, destLat: Double, destLon: Double) {
        isRouting = true
        suggestions = emptyList()
        scope.launch {
            val route = withContext(Dispatchers.IO) {
                OsmRouter.fetchCarRoute(
                    startLat = BridgeBus.lastLat.value,
                    startLon = BridgeBus.lastLon.value,
                    endLat = destLat,
                    endLon = destLon
                )
            }
            isRouting = false
            if (route != null) {
                BridgeBus.setActiveRoute(name, route)
                Toast.makeText(
                    context,
                    "Rute ke $name (${route.summaryText()}) siap!",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(context, "Gagal menghitung rute ke $name", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1117))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "CarDash Hybrid — Mode HP",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Status: $statusText",
            color = if (connected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
            fontSize = 14.sp
        )

        OutlinedTextField(
            value = ip,
            onValueChange = { ip = it },
            label = { Text("IP Lokal Head Unit (tanpa :8765)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val cleanIp = ip.trim().removePrefix("ws://").removePrefix("http://").substringBefore(":").substringBefore("/")
                    ip = cleanIp
                    onSaveIp(cleanIp)
                    val intent = Intent(context, PhoneBridgeService::class.java).apply {
                        putExtra(PhoneBridgeService.EXTRA_HU_IP, cleanIp)
                    }
                    ContextCompat.startForegroundService(context, intent)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Hubungkan")
            }

            OutlinedButton(
                onClick = {
                    val intent = Intent(context, PhoneBridgeService::class.java).apply {
                        action = PhoneBridgeService.ACTION_STOP
                    }
                    context.startService(intent)
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Putuskan")
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Peta & Rute Mobil (Gratis, Tanpa WebView)",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        // Active route banner
        if (activeRoute != null && destName.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F293A))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(destName, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "${activeRoute!!.summaryText()} (${activeRoute!!.engineUsed})",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = { BridgeBus.clearRoute() },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Batal", fontSize = 12.sp)
                }
            }
        }

        // 1-tap Rumah / Kantor shortcuts
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val p = homePlace
                    if (p != null) {
                        startRouteTo(p.name, p.lat, p.lon)
                    } else {
                        val save = SavedPlace("Rumah", "Lokasi tersimpan", BridgeBus.lastLat.value, BridgeBus.lastLon.value)
                        SavedPlacesManager.setHome(context, save)
                        homePlace = save
                        Toast.makeText(context, "Lokasi saat ini disimpan sebagai Rumah", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (homePlace != null) "Rumah" else "Set Rumah", fontSize = 12.sp, maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    val p = workPlace
                    if (p != null) {
                        startRouteTo(p.name, p.lat, p.lon)
                    } else {
                        val save = SavedPlace("Kantor", "Lokasi tersimpan", BridgeBus.lastLat.value, BridgeBus.lastLon.value)
                        SavedPlacesManager.setWork(context, save)
                        workPlace = save
                        Toast.makeText(context, "Lokasi saat ini disimpan sebagai Kantor", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (workPlace != null) "Kantor" else "Set Kantor", fontSize = 12.sp, maxLines = 1)
            }
        }

        // Search input + button
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Cari alamat / tujuan...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val q = searchQuery.trim()
                    if (q.length >= 2) {
                        isSearching = true
                        scope.launch {
                            val list = withContext(Dispatchers.IO) {
                                OsmRouter.searchSuggestions(
                                    query = q,
                                    biasLat = BridgeBus.lastLat.value,
                                    biasLon = BridgeBus.lastLon.value
                                )
                            }
                            isSearching = false
                            suggestions = list
                            if (list.isEmpty()) {
                                Toast.makeText(context, "Lokasi tidak ditemukan", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                if (isSearching || isRouting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.height(18.dp)
                    )
                } else {
                    Text("Cari")
                }
            }
        }

        // Autocomplete results
        if (suggestions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF161B22)),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                suggestions.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                searchQuery = item.name
                                startRouteTo(item.name, item.lat, item.lon)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                item.name,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            item.distanceMeters?.let { d ->
                                val distTxt = if (d >= 1000) String.format("%.1f km", d / 1000.0) else "${d.toInt()} m"
                                Text(distTxt, color = Color(0xFF38BDF8), fontSize = 12.sp)
                            }
                        }
                        if (item.subtitle.isNotBlank()) {
                            Text(item.subtitle, color = Color(0xFF94A3B8), fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = {
                apiKeyDraft = it
                BridgeBus.setCartoApiKey(it)
            },
            label = { Text("CARTO API Key (opsional)") },
            placeholder = { Text("Kosongkan untuk fallback OSM otomatis") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))

        // Map zoom & style controls
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { BridgeBus.setMapZoom(mapZoom - 1, disableAuto = true) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Zoom -", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { BridgeBus.setMapZoom(mapZoom + 1, disableAuto = true) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Zoom + ($mapZoom)", fontSize = 12.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = { BridgeBus.setAutoZoom(!autoZoom) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (autoZoom) "Auto" else "Manual", fontSize = 12.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "dark_matter" to "Dark",
                "voyager" to "Voyager",
                "osm" to "OSM"
            ).forEach { (id, label) ->
                val selected = mapStyle == id
                if (selected) {
                    Button(
                        onClick = { BridgeBus.setMapStyle(id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text(label, fontSize = 12.sp, maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = { BridgeBus.setMapStyle(id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text(label, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(
            onClick = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("1. Berikan Izin Lokasi GPS")
        }

        OutlinedButton(
            onClick = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("2. Aktifkan Akses Notifikasi (WA, Maps & Musik)")
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Sync Waktu Lirik: ${String.format("%+.1f dtk", lyricOffsetMs / 1000f)}",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                -1000L to "-1s",
                -500L to "-0.5s",
                0L to "Reset",
                500L to "+0.5s",
                1000L to "+1s"
            ).forEach { (delta, label) ->
                OutlinedButton(
                    onClick = {
                        val next = if (delta == 0L) 0L else lyricOffsetMs + delta
                        BridgeBus.setLyricOffset(next)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(label, fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onSwitchMode,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ganti Mode Aplikasi")
        }
    }
}

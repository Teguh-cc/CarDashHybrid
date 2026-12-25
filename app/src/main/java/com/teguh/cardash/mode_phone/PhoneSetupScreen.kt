package com.teguh.cardash.mode_phone

import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.teguh.cardash.core.model.DestPacket

@Composable
fun PhoneSetupScreen(
    initialIp: String,
    onSaveIp: (String) -> Unit,
    onSwitchMode: () -> Unit
) {
    val context = LocalContext.current
    var ip by remember(initialIp) { mutableStateOf(initialIp) }
    var destQuery by remember { mutableStateOf("") }
    val connected by BridgeBus.connected.collectAsState()
    val statusText by BridgeBus.statusText.collectAsState()
    val lyricOffsetMs by BridgeBus.lyricOffsetMs.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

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
            text = "Kirim Tujuan ke Head Unit",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        OutlinedTextField(
            value = destQuery,
            onValueChange = { destQuery = it },
            label = { Text("Cari lokasi / tujuan (atau Share dari Maps)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val clean = destQuery.trim()
                if (clean.isNotEmpty()) {
                    val isUrl = clean.startsWith("http://") || clean.startsWith("https://")
                    BridgeBus.emitDest(
                        DestPacket(
                            query = if (isUrl) "" else clean,
                            url = if (isUrl) clean else ""
                        )
                    )
                    Toast.makeText(context, "Tujuan dikirim ke Head Unit", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("Kirim ke Google Maps Head Unit")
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

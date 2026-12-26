package com.teguh.cardash

import android.content.Intent
import android.os.Bundle
import java.util.Calendar
import com.teguh.cardash.core.model.DestPacket
import com.teguh.cardash.mode_phone.BridgeBus
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.teguh.cardash.core.prefs.AppMode
import com.teguh.cardash.core.prefs.AppPrefs
import com.teguh.cardash.mode_hu.ui.HuDashboardScreen
import com.teguh.cardash.mode_phone.PhoneSetupScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()
        handleShareIntent(intent)

        setContent {
            val prefs = remember { AppPrefs(applicationContext) }
            val scope = rememberCoroutineScope()
            val mode by prefs.appMode.collectAsState(initial = AppMode.UNSET)
            val themeMode by prefs.themeMode.collectAsState(initial = "dark")
            val mapStyle by prefs.mapStyle.collectAsState(initial = "dark_matter")
            val autoZoom by prefs.autoZoom.collectAsState(initial = true)
            val showSpeedometer by prefs.showSpeedometer.collectAsState(initial = true)
            val huIp by prefs.huIp.collectAsState(initial = "172.23.36.10")
            val speedLimit by prefs.speedLimitWarn.collectAsState(initial = 80)

            val hour = remember(themeMode) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            val darkMode = when (themeMode) {
                "light" -> false
                "auto" -> hour >= 18 || hour < 6
                else -> true
            }

            MaterialTheme(colorScheme = if (darkMode) darkColorScheme() else lightColorScheme()) {
                when (mode) {
                    AppMode.UNSET -> ModeSelectorScreen(
                        onSelect = { selected -> scope.launch { prefs.setAppMode(selected) } }
                    )
                    AppMode.HEAD_UNIT -> HuDashboardScreen(
                        darkMode = darkMode,
                        themeMode = themeMode,
                        mapStyle = mapStyle,
                        autoZoom = autoZoom,
                        showSpeedometer = showSpeedometer,
                        speedLimitWarn = speedLimit,
                        onChangeThemeMode = { scope.launch { prefs.setThemeMode(it) } },
                        onChangeMapStyle = { scope.launch { prefs.setMapStyle(it) } },
                        onToggleAutoZoom = { scope.launch { prefs.setAutoZoom(it) } },
                        onToggleShowSpeedometer = { scope.launch { prefs.setShowSpeedometer(it) } },
                        onSwitchMode = { scope.launch { prefs.setAppMode(AppMode.UNSET) } }
                    )
                    AppMode.PHONE -> PhoneSetupScreen(
                        initialIp = huIp,
                        onSaveIp = { scope.launch { prefs.setHuIp(it) } },
                        onSwitchMode = { scope.launch { prefs.setAppMode(AppMode.UNSET) } }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (sharedText.isNotBlank()) {
                val isUrl = sharedText.contains("http://") || sharedText.contains("https://")
                BridgeBus.emitDest(
                    DestPacket(
                        query = if (isUrl) "" else sharedText,
                        url = if (isUrl) sharedText else ""
                    )
                )
            }
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun ModeSelectorScreen(onSelect: (AppMode) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1117))
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CarDash Hybrid",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Pilih peran perangkat ini",
            color = Color(0xFF94A3B8),
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { onSelect(AppMode.HEAD_UNIT) },
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))
            ) {
                Text(
                    text = "Mode Head Unit\n(YT9216BJ)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Button(
                onClick = { onSelect(AppMode.PHONE) },
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
            ) {
                Text(
                    text = "Mode HP\n(Samsung Bridge)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

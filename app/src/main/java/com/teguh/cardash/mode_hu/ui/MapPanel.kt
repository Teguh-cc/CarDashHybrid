package com.teguh.cardash.mode_hu.ui

import android.webkit.WebResourceRequest
import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.teguh.cardash.core.model.DestPacket
import com.teguh.cardash.core.model.GpsPacket

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapPanel(
    gps: GpsPacket,
    dest: DestPacket?,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialUrl = "https://www.google.com/maps/@${gps.lat},${gps.lon},15z"

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.setGeolocationEnabled(true)
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            webViewClient = object : WebViewClient() {
    override fun shouldOverrideUrlLoading(
        view: WebView?,
        request: WebResourceRequest?
    ): Boolean {
        val url = request?.url?.toString().orEmpty()
        return handleRedirect(view, url)
    }

    @Deprecated("Deprecated in Java")
    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
        return handleRedirect(view, url.orEmpty())
    }

    private fun handleRedirect(view: WebView?, url: String): Boolean {
        if (url.startsWith("intent://")) {
            val fallback = url
                .substringAfter("S.browser_fallback_url=", "")
                .substringBefore(";")
                .takeIf { it.isNotBlank() }
                ?.let { Uri.decode(it) }
            if (!fallback.isNullOrBlank()) {
                view?.loadUrl(fallback)
            }
            return true // Cegah error ERR_UNKNOWN_URL_SCHEME
        }
        return false
    }
}
            webChromeClient = object : WebChromeClient() {
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    callback?.invoke(origin, true, false)
                }
            }
            loadUrl(initialUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.destroy()
        }
    }

    // Load destination sent from Phone Mode (search text or shared Maps link)
    LaunchedEffect(dest?.timestamp) {
        val packet = dest ?: return@LaunchedEffect
        val targetUrl = when {
            packet.url.isNotBlank() -> extractUrl(packet.url)
            packet.query.isNotBlank() -> {
                "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(packet.query)}"
            }
            else -> null
        }
        if (!targetUrl.isNullOrBlank()) {
            webView.loadUrl(targetUrl)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )

        val btnBg = if (darkMode) Color(0xCC11161D) else Color(0xE6FFFFFF)
        val btnFg = if (darkMode) Color.White else Color(0xFF0F172A)
        val borderCol = if (darkMode) Color(0x33FFFFFF) else Color(0x22000000)

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(btnBg)
                    .border(1.dp, borderCol, RoundedCornerShape(20.dp))
                    .clickable {
                        webView.loadUrl("https://www.google.com/maps/@${gps.lat},${gps.lon},16z")
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Posisi Saya",
                    tint = btnFg,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(btnBg)
                    .border(1.dp, borderCol, RoundedCornerShape(20.dp))
                    .clickable { webView.reload() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Muat Ulang Peta",
                    tint = btnFg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun extractUrl(raw: String): String {
    val regex = Regex("https?://\\S+")
    return regex.find(raw)?.value ?: raw.trim()
}

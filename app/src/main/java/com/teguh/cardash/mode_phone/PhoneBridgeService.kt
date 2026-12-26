package com.teguh.cardash.mode_phone

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.teguh.cardash.core.model.GpsPacket
import com.teguh.cardash.core.model.HuConfigPacket
import com.teguh.cardash.core.model.LyricOffsetPacket
import com.teguh.cardash.core.model.MapFramePacket
import com.teguh.cardash.core.model.MapPanPacket
import com.teguh.cardash.core.model.MediaCmdPacket
import com.teguh.cardash.core.model.PacketHeader
import com.teguh.cardash.core.util.SpeedFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class PhoneBridgeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val speedFilter = SpeedFilter()
    private val isRenderingMap = AtomicBoolean(false)
    private val client = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var targetIp: String = "172.23.36.10"
    private var locationManager: LocationManager? = null
    private var mediaObserver: MediaObserver? = null
    private var lastGpsFixMs: Long = 0L
    private var offRouteSinceMs: Long = 0L
    private var lastRerouteMs: Long = 0L

    private val locationListener = LocationListener { loc: Location ->
        val now = System.currentTimeMillis()
        if (loc.provider == LocationManager.NETWORK_PROVIDER &&
            (now - lastGpsFixMs) < 5000L && loc.accuracy > 35f
        ) {
            return@LocationListener
        }
        if (loc.provider == LocationManager.GPS_PROVIDER) {
            lastGpsFixMs = now
        }

        val speedKmh = speedFilter.filter(loc.speed)
        val packet = GpsPacket(
            lat = loc.latitude,
            lon = loc.longitude,
            bearing = loc.bearing,
            speedKmh = speedKmh,
            accM = loc.accuracy
        )
        BridgeBus.updateLocation(loc.latitude, loc.longitude, loc.bearing, speedKmh)
        sendJson(json.encodeToString(packet))
        checkAutoReroute(loc.latitude, loc.longitude)
    }

    override fun onCreate() {
        super.onCreate()
        NavMapRenderer.init(this)
        createNotificationChannel()
        startForeground(1001, buildNotification("Menunggu koneksi ke Head Unit..."))

        mediaObserver = MediaObserver(this) { mediaPacket ->
            sendJson(json.encodeToString(mediaPacket))
        }.also { it.start() }

        scope.launch {
            BridgeBus.waEvents.collect { sendJson(json.encodeToString(it)) }
        }
        scope.launch {
            BridgeBus.navEvents.collect { sendJson(json.encodeToString(it)) }
        }
        scope.launch {
            BridgeBus.destEvents.collect { dest ->
                sendJson(json.encodeToString(dest))
                // Resolve shared Google Maps link directly into an OSM car route
                val raw = dest.url.ifBlank { dest.query }.trim()
                if (raw.contains("http://") || raw.contains("https://")) {
                    val coords = OsmRouter.resolveSharedMapsLink(raw)
                    if (coords != null) {
                        val route = OsmRouter.fetchCarRoute(
                            startLat = BridgeBus.lastLat.value,
                            startLon = BridgeBus.lastLon.value,
                            endLat = coords.first,
                            endLon = coords.second
                        )
                        if (route != null) {
                            val label = dest.query.ifBlank { "Tujuan Google Maps" }.take(32)
                            BridgeBus.setActiveRoute(label, route)
                        }
                    }
                }
            }
        }
        scope.launch {
            BridgeBus.lyricOffsetMs.collect { offset ->
                sendJson(json.encodeToString(LyricOffsetPacket(offsetMs = offset)))
            }
        }
        scope.launch {
            BridgeBus.mapRenderTrigger.collect {
                renderAndSendMapFrame()
            }
        }
        scope.launch {
            while (true) {
                delay(2000L)
                if (BridgeBus.connected.value) {
                    renderAndSendMapFrame()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val rawIp = intent?.getStringExtra(EXTRA_HU_IP)?.trim().orEmpty()
        if (rawIp.isNotBlank()) {
            targetIp = rawIp.removePrefix("ws://").removePrefix("http://").substringBefore(":").substringBefore("/")
        }
        startGpsUpdates()
        connectWebSocket()
        return START_STICKY
    }


    private fun checkAutoReroute(lat: Double, lon: Double) {
        val route = BridgeBus.activeRoute.value ?: run {
            offRouteSinceMs = 0L
            return
        }
        val pts = route.points
        if (pts.size < 2) return
        val minDist = pts.minOfOrNull { OsmRouter.haversineMeters(lat, lon, it.lat, it.lon) } ?: return
        val now = System.currentTimeMillis()
        if (minDist > 75.0) {
            if (offRouteSinceMs == 0L) {
                offRouteSinceMs = now
            } else if ((now - offRouteSinceMs) >= 6000L && (now - lastRerouteMs) >= 12000L) {
                lastRerouteMs = now
                offRouteSinceMs = 0L
                val dest = pts.last()
                val name = BridgeBus.destName.value
                scope.launch {
                    val newRoute = OsmRouter.fetchCarRoute(lat, lon, dest.lat, dest.lon)
                    if (newRoute != null) {
                        BridgeBus.setActiveRoute(name, newRoute)
                    }
                }
            }
        } else {
            offRouteSinceMs = 0L
        }
    }

    private fun renderAndSendMapFrame() {
        if (!BridgeBus.connected.value) return
        if (!isRenderingMap.compareAndSet(false, true)) return
        try {
            val route = BridgeBus.activeRoute.value
            val zoom = BridgeBus.computeEffectiveZoom()
            val b64 = NavMapRenderer.renderMapBase64(
                lat = BridgeBus.lastLat.value,
                lon = BridgeBus.lastLon.value,
                headingDeg = BridgeBus.lastBearing.value,
                route = route?.points,
                zoom = zoom,
                mapStyle = BridgeBus.mapStyle.value,
                cartoApiKey = BridgeBus.cartoApiKey.value,
                panDxPx = BridgeBus.panDxPx.value,
                panDyPx = BridgeBus.panDyPx.value
            )
            if (!b64.isNullOrBlank()) {
                val frame = MapFramePacket(
                    pngB64 = b64,
                    zoom = zoom,
                    activeRoute = route != null,
                    destName = BridgeBus.destName.value,
                    routeInfo = route?.summaryText().orEmpty()
                )
                sendJson(json.encodeToString(frame))
            }
        } finally {
            isRenderingMap.set(false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsUpdates() {
        try {
            if (locationManager == null) {
                locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
                if (locationManager?.allProviders?.contains(LocationManager.GPS_PROVIDER) == true) {
                    locationManager?.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        900L,
                        0f,
                        locationListener
                    )
                }
                if (locationManager?.allProviders?.contains(LocationManager.NETWORK_PROVIDER) == true) {
                    locationManager?.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        2500L,
                        5f,
                        locationListener
                    )
                }
                val lastGps = locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                val lastNet = locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                val best = lastGps ?: lastNet
                if (best != null) {
                    BridgeBus.updateLocation(best.latitude, best.longitude, best.bearing)
                }
            }
        } catch (_: SecurityException) {
            BridgeBus.setConnectionState(false, "Izin lokasi belum diberikan")
        }
    }

    private fun connectWebSocket() {
        webSocket?.cancel()
        val url = "ws://$targetIp:8765/ws"
        BridgeBus.setConnectionState(false, "Menghubungkan ke $url...")
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                BridgeBus.setConnectionState(true, "Terhubung ke $targetIp:8765")
                updateNotification("Terhubung ke Head Unit ($targetIp)")
                sendJson(json.encodeToString(LyricOffsetPacket(offsetMs = BridgeBus.lyricOffsetMs.value)))
                mediaObserver?.emitCurrent()
                scope.launch { renderAndSendMapFrame() }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    when (json.decodeFromString<PacketHeader>(text).type) {
                        "media_cmd" -> {
                            val cmd = json.decodeFromString<MediaCmdPacket>(text)
                            mediaObserver?.executeCommand(cmd.action)
                        }
                        "hu_config" -> {
                            val cfg = json.decodeFromString<HuConfigPacket>(text)
                            BridgeBus.setMapStyle(cfg.mapStyle)
                            BridgeBus.setAutoZoom(cfg.autoZoom)
                        }
                        "map_pan" -> {
                            val pan = json.decodeFromString<MapPanPacket>(text)
                            if (pan.reset) {
                                BridgeBus.resetPanOffset()
                            } else {
                                BridgeBus.addPanOffset(pan.dxPx, pan.dyPx)
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                BridgeBus.setConnectionState(false, "Putus (${t.message ?: "error"}), mencoba ulang...")
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                BridgeBus.setConnectionState(false, "Koneksi ditutup")
                scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        scope.launch {
            delay(3000)
            connectWebSocket()
        }
    }

    private fun sendJson(payload: String) {
        webSocket?.send(payload)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "CarDash Phone Bridge",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CarDash Hybrid (Mode HP)")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.notify(1001, buildNotification(text))
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
        mediaObserver?.stop()
        webSocket?.close(1000, "Service stopped")
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "cardash_bridge"
        const val EXTRA_HU_IP = "extra_hu_ip"
        const val ACTION_STOP = "action_stop"
    }
}

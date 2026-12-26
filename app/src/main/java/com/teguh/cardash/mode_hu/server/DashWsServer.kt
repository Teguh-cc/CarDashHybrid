package com.teguh.cardash.mode_hu.server

import com.teguh.cardash.core.model.DestPacket
import com.teguh.cardash.core.model.GpsPacket
import com.teguh.cardash.core.model.HuConfigPacket
import com.teguh.cardash.core.model.LyricOffsetPacket
import com.teguh.cardash.core.model.MapFramePacket
import com.teguh.cardash.core.model.MapPanPacket
import com.teguh.cardash.core.model.MediaCmdPacket
import com.teguh.cardash.core.model.MediaPacket
import com.teguh.cardash.core.model.NavPacket
import com.teguh.cardash.core.model.PacketHeader
import com.teguh.cardash.core.model.WaNotifPacket
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.CopyOnWriteArraySet

class DashWsServer(private val port: Int = 8765) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessions = CopyOnWriteArraySet<WebSocketSession>()
    private var engine: ApplicationEngine? = null
    private var disconnectJob: Job? = null

    private val _gps = MutableStateFlow(GpsPacket(lat = -6.4025, lon = 106.7942, bearing = 0f, speedKmh = 0))
    val gps = _gps.asStateFlow()

    private val _nav = MutableStateFlow(NavPacket(active = false))
    val nav = _nav.asStateFlow()

    private val _dest = MutableStateFlow<DestPacket?>(null)
    val dest = _dest.asStateFlow()

    private val _mapFrame = MutableStateFlow<MapFramePacket?>(null)
    val mapFrame = _mapFrame.asStateFlow()

    private val _media = MutableStateFlow(MediaPacket())
    val media = _media.asStateFlow()

    private val _waNotifs = MutableStateFlow<List<WaNotifPacket>>(emptyList())
    val waNotifs = _waNotifs.asStateFlow()

    private val _lyricOffsetMs = MutableStateFlow(0L)
    val lyricOffsetMs = _lyricOffsetMs.asStateFlow()

    private val _clientConnected = MutableStateFlow(false)
    val clientConnected = _clientConnected.asStateFlow()

    fun start() {
        if (engine != null) return
        engine = embeddedServer(CIO, port = port) {
            install(WebSockets)
            routing {
                webSocket("/ws") {
                    sessions.add(this)
                    disconnectJob?.cancel()
                    _clientConnected.value = true
                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) {
                                handleMessage(frame.readText())
                            }
                        }
                    } finally {
                        sessions.remove(this)
                        if (sessions.isEmpty()) {
                            disconnectJob?.cancel()
                            disconnectJob = scope.launch {
                                delay(3500L)
                                if (sessions.isEmpty()) {
                                    _clientConnected.value = false
                                }
                            }
                        }
                    }
                }
            }
        }.start(wait = false)
    }

    fun stop() {
        disconnectJob?.cancel()
        engine?.stop(500, 1000)
        engine = null
        sessions.clear()
        _clientConnected.value = false
    }

    fun dismissWaNotif(timestamp: Long) {
        _waNotifs.value = _waNotifs.value.filterNot { it.timestamp == timestamp }
    }

    fun sendHuConfig(mapStyle: String, autoZoom: Boolean) {
        val payload = json.encodeToString(HuConfigPacket(mapStyle = mapStyle, autoZoom = autoZoom))
        broadcast(payload)
    }

    fun sendMapPan(dxPx: Float = 0f, dyPx: Float = 0f, reset: Boolean = false) {
        val payload = json.encodeToString(MapPanPacket(dxPx = dxPx, dyPx = dyPx, reset = reset))
        broadcast(payload)
    }

    fun sendMediaCommand(action: String) {
        val payload = json.encodeToString(MediaCmdPacket(action = action))
        broadcast(payload)
    }

    private fun broadcast(payload: String) {
        scope.launch {
            sessions.forEach { session ->
                try {
                    session.send(Frame.Text(payload))
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun handleMessage(raw: String) {
        try {
            when (json.decodeFromString<PacketHeader>(raw).type) {
                "gps" -> _gps.value = json.decodeFromString<GpsPacket>(raw)
                "nav" -> _nav.value = json.decodeFromString<NavPacket>(raw)
                "dest" -> _dest.value = json.decodeFromString<DestPacket>(raw)
                "map_frame" -> _mapFrame.value = json.decodeFromString<MapFramePacket>(raw)
                "media" -> _media.value = json.decodeFromString<MediaPacket>(raw)
                "wa_notif" -> {
                    val notif = json.decodeFromString<WaNotifPacket>(raw)
                    val current = _waNotifs.value
                        .filterNot { it.sender == notif.sender && it.message == notif.message }
                    _waNotifs.value = (listOf(notif) + current).take(3)
                    scope.launch {
                        delay(8500L)
                        dismissWaNotif(notif.timestamp)
                    }
                }
                "lyric_offset" -> _lyricOffsetMs.value = json.decodeFromString<LyricOffsetPacket>(raw).offsetMs
            }
        } catch (_: Exception) {
        }
    }
}

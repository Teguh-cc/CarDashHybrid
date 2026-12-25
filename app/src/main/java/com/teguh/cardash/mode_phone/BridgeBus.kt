package com.teguh.cardash.mode_phone

import com.teguh.cardash.core.model.DestPacket
import com.teguh.cardash.core.model.NavPacket
import com.teguh.cardash.core.model.WaNotifPacket
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

object BridgeBus {
    private val _waEvents = MutableSharedFlow<WaNotifPacket>(extraBufferCapacity = 8)
    val waEvents = _waEvents.asSharedFlow()

    private val _navEvents = MutableSharedFlow<NavPacket>(extraBufferCapacity = 4)
    val navEvents = _navEvents.asSharedFlow()

    private val _destEvents = MutableSharedFlow<DestPacket>(replay = 1, extraBufferCapacity = 4)
    val destEvents = _destEvents.asSharedFlow()

    private val _mapRenderTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val mapRenderTrigger = _mapRenderTrigger.asSharedFlow()

    private val _lyricOffsetMs = MutableStateFlow(0L)
    val lyricOffsetMs = _lyricOffsetMs.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected = _connected.asStateFlow()

    private val _statusText = MutableStateFlow("Belum terhubung")
    val statusText = _statusText.asStateFlow()

    private val _lastLat = MutableStateFlow(-6.4025)
    val lastLat = _lastLat.asStateFlow()

    private val _lastLon = MutableStateFlow(106.7942)
    val lastLon = _lastLon.asStateFlow()

    private val _lastBearing = MutableStateFlow(0f)
    val lastBearing = _lastBearing.asStateFlow()

    private val _activeRoute = MutableStateFlow<CarRouteResult?>(null)
    val activeRoute = _activeRoute.asStateFlow()

    private val _destName = MutableStateFlow("")
    val destName = _destName.asStateFlow()

    private val _mapZoom = MutableStateFlow(16)
    val mapZoom = _mapZoom.asStateFlow()

    private val _mapDarkMode = MutableStateFlow(true)
    val mapDarkMode = _mapDarkMode.asStateFlow()

    fun emitWa(packet: WaNotifPacket) {
        _waEvents.tryEmit(packet)
    }

    fun emitNav(packet: NavPacket) {
        _navEvents.tryEmit(packet)
    }

    fun emitDest(packet: DestPacket) {
        _destEvents.tryEmit(packet)
    }

    fun setLyricOffset(offsetMs: Long) {
        _lyricOffsetMs.value = offsetMs
    }

    fun setConnectionState(isConnected: Boolean, text: String) {
        _connected.value = isConnected
        _statusText.value = text
    }

    fun updateLocation(lat: Double, lon: Double, bearing: Float) {
        _lastLat.value = lat
        _lastLon.value = lon
        if (bearing != 0f) _lastBearing.value = bearing
    }

    fun setActiveRoute(name: String, route: CarRouteResult?) {
        _destName.value = name
        _activeRoute.value = route
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun clearRoute() {
        _destName.value = ""
        _activeRoute.value = null
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun setMapZoom(zoom: Int) {
        _mapZoom.value = zoom.coerceIn(13, 18)
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun toggleMapDarkMode() {
        _mapDarkMode.value = !_mapDarkMode.value
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun requestMapRender() {
        _mapRenderTrigger.tryEmit(Unit)
    }
}

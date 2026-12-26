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

    private val _lastSpeedKmh = MutableStateFlow(0)
    val lastSpeedKmh = _lastSpeedKmh.asStateFlow()

    private val _activeRoute = MutableStateFlow<CarRouteResult?>(null)
    val activeRoute = _activeRoute.asStateFlow()

    private val _destName = MutableStateFlow("")
    val destName = _destName.asStateFlow()

    private val _mapZoom = MutableStateFlow(16)
    val mapZoom = _mapZoom.asStateFlow()

    private val _autoZoom = MutableStateFlow(true)
    val autoZoom = _autoZoom.asStateFlow()

    private val _mapStyle = MutableStateFlow("dark_matter") // dark_matter | voyager | osm
    val mapStyle = _mapStyle.asStateFlow()

    private val _cartoApiKey = MutableStateFlow("")
    val cartoApiKey = _cartoApiKey.asStateFlow()

    private val _panDxPx = MutableStateFlow(0f)
    val panDxPx = _panDxPx.asStateFlow()

    private val _panDyPx = MutableStateFlow(0f)
    val panDyPx = _panDyPx.asStateFlow()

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

    fun updateLocation(lat: Double, lon: Double, bearing: Float, speedKmh: Int = _lastSpeedKmh.value) {
        _lastLat.value = lat
        _lastLon.value = lon
        _lastSpeedKmh.value = speedKmh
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

    fun setMapZoom(zoom: Int, disableAuto: Boolean = false) {
        if (disableAuto) _autoZoom.value = false
        _mapZoom.value = zoom.coerceIn(13, 18)
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun setAutoZoom(enabled: Boolean) {
        _autoZoom.value = enabled
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun setMapStyle(style: String) {
        _mapStyle.value = when (style) {
            "voyager", "osm" -> style
            else -> "dark_matter"
        }
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun setCartoApiKey(key: String) {
        _cartoApiKey.value = key.trim()
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun addPanOffset(dx: Float, dy: Float) {
        _panDxPx.value = (_panDxPx.value + dx).coerceIn(-600f, 600f)
        _panDyPx.value = (_panDyPx.value + dy).coerceIn(-600f, 600f)
        _mapRenderTrigger.tryEmit(Unit)
    }

    fun resetPanOffset() {
        if (_panDxPx.value != 0f || _panDyPx.value != 0f) {
            _panDxPx.value = 0f
            _panDyPx.value = 0f
            _mapRenderTrigger.tryEmit(Unit)
        }
    }

    fun computeEffectiveZoom(): Int {
        if (!_autoZoom.value) return _mapZoom.value
        val speed = _lastSpeedKmh.value
        val route = _activeRoute.value
        val remainingMeters = route?.points?.lastOrNull()?.let { end ->
            OsmRouter.haversineMeters(_lastLat.value, _lastLon.value, end.lat, end.lon)
        }
        val target = when {
            remainingMeters != null && remainingMeters < 500.0 -> 17
            speed > 70 -> 15
            speed >= 30 -> 16
            else -> 17
        }
        _mapZoom.value = target
        return target
    }
}

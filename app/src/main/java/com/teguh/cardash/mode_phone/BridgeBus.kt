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

    private val _lyricOffsetMs = MutableStateFlow(0L)
    val lyricOffsetMs = _lyricOffsetMs.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected = _connected.asStateFlow()

    private val _statusText = MutableStateFlow("Belum terhubung")
    val statusText = _statusText.asStateFlow()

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
}

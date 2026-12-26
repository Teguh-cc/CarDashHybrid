package com.teguh.cardash.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GpsPacket(
    val type: String = "gps",
    val lat: Double,
    val lon: Double,
    val bearing: Float = 0f,
    @SerialName("speed_kmh") val speedKmh: Int = 0,
    @SerialName("acc_m") val accM: Float = 0f
)

@Serializable
data class NavPacket(
    val type: String = "nav",
    val active: Boolean = false,
    val maneuver: String = "straight",
    val distance: String = "",
    val street: String = "",
    val eta: String = ""
)

@Serializable
data class MediaPacket(
    val type: String = "media",
    val title: String = "",
    val artist: String = "",
    @SerialName("duration_ms") val durationMs: Long = 0L,
    @SerialName("position_ms") val positionMs: Long = 0L,
    @SerialName("is_playing") val isPlaying: Boolean = false,
    @SerialName("album_art_b64") val albumArtB64: String? = null
)

@Serializable
data class WaNotifPacket(
    val type: String = "wa_notif",
    val sender: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class MediaCmdPacket(
    val type: String = "media_cmd",
    val action: String // prev | toggle_play | next
)

@Serializable
data class LyricOffsetPacket(
    val type: String = "lyric_offset",
    @SerialName("offset_ms") val offsetMs: Long = 0L
)

@Serializable
data class DestPacket(
    val type: String = "dest",
    val query: String = "",
    val url: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class MapFramePacket(
    val type: String = "map_frame",
    @SerialName("png_b64") val pngB64: String = "",
    val zoom: Int = 16,
    @SerialName("active_route") val activeRoute: Boolean = false,
    @SerialName("dest_name") val destName: String = "",
    @SerialName("route_info") val routeInfo: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class HuConfigPacket(
    val type: String = "hu_config",
    @SerialName("map_style") val mapStyle: String = "dark_matter",
    @SerialName("auto_zoom") val autoZoom: Boolean = true
)

@Serializable
data class MapPanPacket(
    val type: String = "map_pan",
    @SerialName("dx_px") val dxPx: Float = 0f,
    @SerialName("dy_px") val dyPx: Float = 0f,
    val reset: Boolean = false
)

@Serializable
data class PacketHeader(
    val type: String
)

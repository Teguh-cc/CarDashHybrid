package com.teguh.cardash.mode_hu.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.location.Location
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.teguh.cardash.core.model.GpsPacket
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.abs

@Composable
fun MapPanel(
    gps: GpsPacket,
    darkMode: Boolean,
    mapStyle: String, // "voyager" | "dark" | "light"
    cartoApiKey: String,
    northUp: Boolean,
    onToggleNorthUp: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanKey = cartoApiKey.trim()

    val mapView = remember {
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(gps.lat, gps.lon))
            setUseDataConnection(true)
            isTilesScaledToDpi = true
            setBackgroundColor(if (mapStyle == "dark") Color.parseColor("#0B0E14") else Color.parseColor("#E8EDF2"))
        }
    }

    val carMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = BitmapDrawable(context.resources, createNavigationArrowBitmap(92))
            isFlat = true
            infoWindow = null
            position = GeoPoint(gps.lat, gps.lon)
            rotation = gps.bearing
            mapView.overlays.add(this)
        }
    }

    var followUser by remember { mutableStateOf(true) }
    var isProgrammaticMove by remember { mutableStateOf(false) }

    var lastCamLat by remember { mutableStateOf(gps.lat) }
    var lastCamLon by remember { mutableStateOf(gps.lon) }
    var lastCamBearing by remember { mutableFloatStateOf(gps.bearing) }

    DisposableEffect(mapView) {
        mapView.onResume()
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                if (!isProgrammaticMove && (event?.x != 0 || event.y != 0)) {
                    followUser = false
                }
                return false
            }

            override fun onZoom(event: ZoomEvent?): Boolean = false
        }
        mapView.addMapListener(listener)
        onDispose {
            mapView.removeMapListener(listener)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Update CARTO tile source when style or API key changes
    LaunchedEffect(mapStyle, cleanKey) {
        val rasterName = when (mapStyle) {
            "dark" -> "dark_all"
            "light" -> "light_all"
            else -> "voyager"
        }
        val keySuffix = if (cleanKey.isNotEmpty()) "?key=$cleanKey" else ""
        val tileSource = object : OnlineTileSourceBase(
            "CARTO_${rasterName}_${cleanKey.hashCode()}",
            0, 19, 256, ".png",
            arrayOf("https://basemaps.cartocdn.com/rastertiles/$rasterName/")
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                return "$baseUrl$z/$x/$y.png$keySuffix"
            }
        }
        mapView.setBackgroundColor(if (mapStyle == "dark") Color.parseColor("#0B0E14") else Color.parseColor("#E8EDF2"))
        mapView.setTileSource(tileSource)
        mapView.invalidate()
    }

    // Re-center / orient when North-Up changes
    LaunchedEffect(northUp) {
        isProgrammaticMove = true
        mapView.mapOrientation = if (northUp) 0f else -gps.bearing
        if (followUser) {
            mapView.controller.animateTo(GeoPoint(gps.lat, gps.lon))
            lastCamBearing = gps.bearing
        }
        mapView.postDelayed({ isProgrammaticMove = false }, 500)
        mapView.invalidate()
    }

    // Update arrow position every GPS tick; move camera only if moved > 5m or bearing > 8 deg
    LaunchedEffect(gps.lat, gps.lon, gps.bearing, followUser, northUp) {
        val newPoint = GeoPoint(gps.lat, gps.lon)
        carMarker.position = newPoint
        carMarker.rotation = if (northUp) -gps.bearing else 0f

        if (followUser) {
            val dist = FloatArray(1)
            Location.distanceBetween(lastCamLat, lastCamLon, gps.lat, gps.lon, dist)
            val movedMeters = dist[0]
            val bearingDiff = angleDiff(lastCamBearing, gps.bearing)

            if (movedMeters > 5.0f || (!northUp && bearingDiff > 8.0f)) {
                lastCamLat = gps.lat
                lastCamLon = gps.lon
                lastCamBearing = gps.bearing
                isProgrammaticMove = true
                if (!northUp) {
                    mapView.mapOrientation = -gps.bearing
                }
                mapView.controller.animateTo(newPoint)
                mapView.postDelayed({ isProgrammaticMove = false }, 500)
            }
        }
        mapView.invalidate()
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        val btnBg = if (darkMode) androidx.compose.ui.graphics.Color(0xD911161D) else androidx.compose.ui.graphics.Color(0xEBFFFFFF)
        val btnFg = if (darkMode) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF0F172A)
        val borderCol = if (darkMode) androidx.compose.ui.graphics.Color(0x33FFFFFF) else androidx.compose.ui.graphics.Color(0x22000000)

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(btnBg)
                    .border(1.dp, borderCol, RoundedCornerShape(20.dp))
                    .clickable { onToggleNorthUp(!northUp) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (northUp) Icons.Rounded.Explore else Icons.Rounded.Navigation,
                    contentDescription = "Mode Arah Peta",
                    tint = if (northUp) androidx.compose.ui.graphics.Color(0xFF38BDF8) else androidx.compose.ui.graphics.Color(0xFF22C55E),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (northUp) "North-Up" else "Ikut Arah",
                    color = btnFg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(
                visible = !followUser,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(androidx.compose.ui.graphics.Color(0xFF2563EB))
                        .clickable {
                            followUser = true
                            lastCamLat = gps.lat
                            lastCamLon = gps.lon
                            lastCamBearing = gps.bearing
                            isProgrammaticMove = true
                            mapView.mapOrientation = if (northUp) 0f else -gps.bearing
                            mapView.controller.animateTo(GeoPoint(gps.lat, gps.lon))
                            mapView.postDelayed({ isProgrammaticMove = false }, 500)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Re-center",
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Re-center",
                        color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun angleDiff(a: Float, b: Float): Float {
    val diff = abs(a - b) % 360f
    return if (diff > 180f) 360f - diff else diff
}

private fun createNavigationArrowBitmap(size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(65, 56, 189, 248)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.44f, haloPaint)

    val path = Path().apply {
        moveTo(cx, size * 0.14f)
        lineTo(size * 0.78f, size * 0.80f)
        lineTo(cx, size * 0.64f)
        lineTo(size * 0.22f, size * 0.80f)
        close()
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = size * 0.06f
        strokeJoin = Paint.Join.ROUND
    }

    canvas.drawPath(path, fillPaint)
    canvas.drawPath(path, strokePaint)
    return bmp
}

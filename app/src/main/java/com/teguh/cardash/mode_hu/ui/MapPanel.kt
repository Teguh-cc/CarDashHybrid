package com.teguh.cardash.mode_hu.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import kotlin.math.abs

@Composable
fun MapPanel(
    gps: GpsPacket,
    darkMode: Boolean,
    useRasterMap: Boolean,
    mapStyle: String, // "voyager" | "dark" | "light"
    cartoApiKey: String,
    northUp: Boolean,
    onToggleNorthUp: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapView = remember { MapView(context) }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var followUser by remember { mutableStateOf(true) }

    // Koordinat & bearing terakhir saat kamera digerakkan (anti-flicker saat mobil diam)
    var lastCamLat by remember { mutableStateOf(gps.lat) }
    var lastCamLon by remember { mutableStateOf(gps.lon) }
    var lastCamBearing by remember { mutableFloatStateOf(gps.bearing) }

    val cleanKey = cartoApiKey.trim()
    val styleKey = "${mapStyle}_${useRasterMap}_${cleanKey}"

    DisposableEffect(mapView) {
        mapView.onStart()
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Load style hanya ketika tema, mode Raster/Vektor, atau API key berubah
    LaunchedEffect(mapRef, styleKey) {
        val map = mapRef ?: return@LaunchedEffect
        val keySuffix = if (cleanKey.isNotEmpty()) "?key=$cleanKey" else ""
        val builder = if (useRasterMap) {
            val rasterName = when (mapStyle) {
                "dark" -> "dark_all"
                "light" -> "light_all"
                else -> "voyager"
            }
            val bgHex = if (mapStyle == "dark") "#0b0e14" else "#e8edf2"
            Style.Builder().fromJson(buildCartoRasterStyleJson(rasterName, bgHex, keySuffix))
        } else {
            val vectorName = when (mapStyle) {
                "dark" -> "dark-matter-gl-style"
                "light" -> "positron-gl-style"
                else -> "voyager-gl-style"
            }
            val url = "https://basemaps.cartocdn.com/gl/$vectorName/style.json$keySuffix"
            Style.Builder().fromUri(url)
        }
        map.setStyle(builder) { style ->
            ensureCarArrowMarker(style, gps.lat, gps.lon, gps.bearing)
        }
    }

    // Re-center otomatis saat northUp diubah selama sedang mode followUser
    LaunchedEffect(northUp) {
        val map = mapRef ?: return@LaunchedEffect
        if (followUser) {
            val targetBearing = if (northUp) 0.0 else gps.bearing.toDouble()
            val targetTilt = if (northUp) 0.0 else 35.0
            val pos = CameraPosition.Builder()
                .target(LatLng(gps.lat, gps.lon))
                .zoom(16.0)
                .tilt(targetTilt)
                .bearing(targetBearing)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 400)
            lastCamBearing = gps.bearing
        }
    }

    // Update posisi panah mobil setiap GPS masuk, namun gerakkan kamera HANYA jika:
    // 1. Sedang mode followUser (tidak sedang digeser manual), AND
    // 2. Berpindah > 5 meter atau bearing berubah > 8 derajat (saat heading-up)
    LaunchedEffect(mapRef, gps.lat, gps.lon, gps.bearing, followUser, northUp) {
        val map = mapRef ?: return@LaunchedEffect
        map.getStyle { style ->
            val src = style.getSourceAs<GeoJsonSource>("car-source")
            if (src != null) {
                src.setGeoJson(buildCarFeature(gps.lat, gps.lon, gps.bearing))
            } else {
                ensureCarArrowMarker(style, gps.lat, gps.lon, gps.bearing)
            }
        }

        if (!followUser) return@LaunchedEffect

        val distResults = FloatArray(1)
        Location.distanceBetween(lastCamLat, lastCamLon, gps.lat, gps.lon, distResults)
        val movedMeters = distResults[0]
        val bearingDiff = angleDiff(lastCamBearing, gps.bearing)

        val shouldMoveCamera = movedMeters > 5.0f || (!northUp && bearingDiff > 8.0f)
        if (shouldMoveCamera) {
            lastCamLat = gps.lat
            lastCamLon = gps.lon
            lastCamBearing = gps.bearing
            val targetBearing = if (northUp) 0.0 else gps.bearing.toDouble()
            val targetTilt = if (northUp) 0.0 else 35.0
            val pos = CameraPosition.Builder()
                .target(LatLng(gps.lat, gps.lon))
                .zoom(map.cameraPosition.zoom.coerceAtLeast(15.5))
                .tilt(targetTilt)
                .bearing(targetBearing)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 500)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapRef = map
                        map.uiSettings.isCompassEnabled = false
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isLogoEnabled = false

                        // Deteksi geser/zoom manual oleh pengguna seperti di Google Maps
                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                followUser = false
                            }
                        }

                        val initial = CameraPosition.Builder()
                            .target(LatLng(gps.lat, gps.lon))
                            .zoom(16.0)
                            .tilt(if (northUp) 0.0 else 35.0)
                            .bearing(if (northUp) 0.0 else gps.bearing.toDouble())
                            .build()
                        map.moveCamera(CameraUpdateFactory.newCameraPosition(initial))
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Tombol kontrol peta (kanan bawah area peta)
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
            // Tombol toggle cepat North-Up / Heading-Up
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

            // Tombol Re-center (muncul HANYA jika peta digerakkan secara manual)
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
                            mapRef?.let { map ->
                                val pos = CameraPosition.Builder()
                                    .target(LatLng(gps.lat, gps.lon))
                                    .zoom(16.0)
                                    .tilt(if (northUp) 0.0 else 35.0)
                                    .bearing(if (northUp) 0.0 else gps.bearing.toDouble())
                                    .build()
                                map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 500)
                            }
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

private fun buildCartoRasterStyleJson(rasterName: String, bgHex: String, keySuffix: String): String {
    return """
        {
          "version": 8,
          "sources": {
            "carto-raster": {
              "type": "raster",
              "tiles": [
                "https://basemaps.cartocdn.com/rastertiles/$rasterName/{z}/{x}/{y}.png$keySuffix"
              ],
              "tileSize": 256,
              "maxzoom": 19
            }
          },
          "layers": [
            {
              "id": "bg",
              "type": "background",
              "paint": { "background-color": "$bgHex" }
            },
            {
              "id": "carto-raster-layer",
              "type": "raster",
              "source": "carto-raster",
              "minzoom": 0,
              "maxzoom": 20
            }
          ]
        }
    """.trimIndent()
}

private fun buildCarFeature(lat: Double, lon: Double, bearing: Float): Feature {
    val feature = Feature.fromGeometry(Point.fromLngLat(lon, lat))
    feature.addNumberProperty("bearing", bearing)
    return feature
}

private fun ensureCarArrowMarker(style: Style, lat: Double, lon: Double, bearing: Float) {
    if (style.getImage("car-arrow") == null) {
        style.addImage("car-arrow", createNavigationArrowBitmap(96))
    }
    if (style.getSource("car-source") == null) {
        style.addSource(GeoJsonSource("car-source", buildCarFeature(lat, lon, bearing)))
    }
    if (style.getLayer("car-arrow-layer") == null) {
        style.addLayer(
            SymbolLayer("car-arrow-layer", "car-source").withProperties(
                PropertyFactory.iconImage("car-arrow"),
                PropertyFactory.iconSize(0.75f),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconRotate(Expression.get("bearing"))
            )
        )
    }
}

private fun createNavigationArrowBitmap(size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f

    // Subtle translucent halo circle
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(65, 56, 189, 248)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.44f, haloPaint)

    // Navigation arrow pointing UP (0 deg = North)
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

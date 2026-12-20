package com.teguh.cardash.mode_hu.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun MapPanel(
    gps: GpsPacket,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapView = remember { MapView(context) }
    val styleUrl = if (darkMode) {
        "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json"
    } else {
        "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json"
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }

    DisposableEffect(mapView) {
        mapView.onStart()
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Load style hanya ketika tema berubah (bukan setiap update GPS)
    LaunchedEffect(mapRef, styleUrl) {
        mapRef?.setStyle(styleUrl) { style ->
            ensureCarArrowMarker(style, gps.lat, gps.lon, gps.bearing)
        }
    }

    // Update kamera dan posisi/arah panah mobil setiap GPS berubah
    LaunchedEffect(mapRef, gps.lat, gps.lon, gps.bearing) {
        val map = mapRef ?: return@LaunchedEffect
        val target = LatLng(gps.lat, gps.lon)
        map.getStyle { style ->
            val src = style.getSourceAs<GeoJsonSource>("car-source")
            if (src != null) {
                src.setGeoJson(buildCarFeature(gps.lat, gps.lon, gps.bearing))
            } else {
                ensureCarArrowMarker(style, gps.lat, gps.lon, gps.bearing)
            }
        }
        val pos = CameraPosition.Builder()
            .target(target)
            .zoom(16.0)
            .tilt(35.0)
            .bearing(gps.bearing.toDouble())
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 500)
    }

    AndroidView(
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapRef = map
                    map.uiSettings.isCompassEnabled = false
                    map.uiSettings.isAttributionEnabled = false
                    map.uiSettings.isLogoEnabled = false
                    val initial = CameraPosition.Builder()
                        .target(LatLng(gps.lat, gps.lon))
                        .zoom(15.5)
                        .tilt(35.0)
                        .build()
                    map.moveCamera(CameraUpdateFactory.newCameraPosition(initial))
                }
            }
        },
        modifier = modifier
    )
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

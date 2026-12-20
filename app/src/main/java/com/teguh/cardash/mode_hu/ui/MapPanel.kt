package com.teguh.cardash.mode_hu.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.teguh.cardash.core.model.GpsPacket
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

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

    var mapRef: MapLibreMap? = remember { null }

    DisposableEffect(mapView) {
        mapView.onStart()
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(gps.lat, gps.lon, gps.bearing, styleUrl) {
        mapRef?.let { map ->
            val target = LatLng(gps.lat, gps.lon)
            val pos = CameraPosition.Builder()
                .target(target)
                .zoom(16.0)
                .tilt(35.0)
                .bearing(gps.bearing.toDouble())
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 500)
        }
    }

    AndroidView(
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapRef = map
                    map.setStyle(styleUrl)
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
        update = {
            mapRef?.setStyle(styleUrl)
        },
        modifier = modifier
    )
}

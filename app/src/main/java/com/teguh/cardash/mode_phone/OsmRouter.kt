package com.teguh.cardash.mode_phone

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class MapPoint(val lat: Double, val lon: Double)

data class PlaceSuggestion(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val distanceMeters: Double? = null
)

data class CarRouteResult(
    val points: List<MapPoint>,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val engineUsed: String
) {
    fun summaryText(): String {
        val km = totalDistanceMeters / 1000.0
        val min = (totalDurationSeconds / 60.0).toInt().coerceAtLeast(1)
        val distStr = if (km >= 10.0) String.format("%.0f km", km) else String.format("%.1f km", km)
        return "$distStr • $min mnt"
    }
}

object OsmRouter {

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun searchSuggestions(
        query: String,
        biasLat: Double? = null,
        biasLon: Double? = null,
        limit: Int = 10
    ): List<PlaceSuggestion> {
        val clean = query.trim()
        if (clean.length < 2) return emptyList()

        val results = mutableListOf<PlaceSuggestion>()
        val encoded = URLEncoder.encode(clean, "UTF-8")

        // 1. Photon autocomplete (fast, Indonesia-biased by user location)
        var photonConn: HttpURLConnection? = null
        try {
            val bias = if (biasLat != null && biasLon != null) {
                "&lat=$biasLat&lon=$biasLon"
            } else ""
            val url = URL("https://photon.komoot.io/api/?q=$encoded&limit=$limit$bias")
            photonConn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "CarDashHybrid/1.6 (Android)")
                setRequestProperty("Accept", "application/json")
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (photonConn.responseCode in 200..299) {
                val text = photonConn.inputStream.bufferedReader().use { it.readText() }
                val features = JSONObject(text).optJSONArray("features")
                if (features != null) {
                    for (i in 0 until features.length()) {
                        val f = features.getJSONObject(i)
                        val coords = f.getJSONObject("geometry").getJSONArray("coordinates")
                        val lon = coords.getDouble(0)
                        val lat = coords.getDouble(1)
                        val props = f.optJSONObject("properties")
                        val name = props?.optString("name")?.ifBlank { null }
                            ?: props?.optString("street")?.ifBlank { null }
                            ?: clean
                        val subParts = listOfNotNull(
                            props?.optString("street")?.ifBlank { null }?.takeIf { it != name },
                            props?.optString("district")?.ifBlank { null },
                            props?.optString("city")?.ifBlank { null },
                            props?.optString("county")?.ifBlank { null },
                            props?.optString("state")?.ifBlank { null }
                        ).distinct()
                        val dist = if (biasLat != null && biasLon != null) {
                            haversineMeters(biasLat, biasLon, lat, lon)
                        } else null
                        results.add(
                            PlaceSuggestion(
                                name = name,
                                subtitle = subParts.joinToString(", ").ifBlank {
                                    String.format("%.4f, %.4f", lat, lon)
                                },
                                lat = lat,
                                lon = lon,
                                distanceMeters = dist
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            photonConn?.disconnect()
        }

        if (results.isNotEmpty()) return results.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }

        // 2. Fallback to Nominatim
        var nomConn: HttpURLConnection? = null
        try {
            val nomUrl = URL(
                "https://nominatim.openstreetmap.org/search?format=json&limit=$limit&countrycodes=id&q=$encoded"
            )
            nomConn = (nomUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "CarDashHybrid/1.6 (com.teguh.cardash)")
                setRequestProperty("Accept", "application/json")
                connectTimeout = 7000
                readTimeout = 7000
            }
            if (nomConn.responseCode in 200..299) {
                val arr = JSONArray(nomConn.inputStream.bufferedReader().use { it.readText() })
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val lat = item.getString("lat").toDouble()
                    val lon = item.getString("lon").toDouble()
                    val full = item.optString("display_name", clean)
                    val name = full.substringBefore(",").trim()
                    val sub = full.substringAfter(",", "").trim()
                    val dist = if (biasLat != null && biasLon != null) {
                        haversineMeters(biasLat, biasLon, lat, lon)
                    } else null
                    results.add(PlaceSuggestion(name, sub, lat, lon, dist))
                }
            }
        } catch (_: Exception) {
        } finally {
            nomConn?.disconnect()
        }

        return results.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
    }

    fun fetchCarRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): CarRouteResult? {
        tryFetchValhalla(startLat, startLon, endLat, endLon)?.let { return it }
        return tryFetchOsrm(startLat, startLon, endLat, endLon)
    }

    private fun tryFetchValhalla(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): CarRouteResult? {
        var conn: HttpURLConnection? = null
        return try {
            val reqBody = JSONObject().apply {
                put(
                    "locations",
                    JSONArray().apply {
                        put(JSONObject().put("lat", startLat).put("lon", startLon))
                        put(JSONObject().put("lat", endLat).put("lon", endLon))
                    }
                )
                put("costing", "auto")
                put(
                    "costing_options",
                    JSONObject().put(
                        "auto",
                        JSONObject().put("use_tolls", 0.85).put("use_highways", 1.0)
                    )
                )
                put(
                    "directions_options",
                    JSONObject().put("units", "kilometers").put("language", "id-ID")
                )
            }

            val url = URL("https://valhalla1.openstreetmap.de/route")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "CarDashHybrid/1.6 (Android)")
                connectTimeout = 9000
                readTimeout = 9000
            }
            conn.outputStream.use { it.write(reqBody.toString().toByteArray(Charsets.UTF_8)) }

            if (conn.responseCode !in 200..299) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val trip = JSONObject(text).optJSONObject("trip") ?: return null
            val summary = trip.optJSONObject("summary") ?: return null
            val legs = trip.optJSONArray("legs") ?: return null
            if (legs.length() == 0) return null
            val shape = legs.getJSONObject(0).optString("shape", "")
            val pts = decodePolyline6(shape)
            if (pts.size < 2) return null

            val totalKm = summary.optDouble("length", 0.0)
            val totalSec = summary.optDouble("time", 0.0)
            CarRouteResult(
                points = pts,
                totalDistanceMeters = totalKm * 1000.0,
                totalDurationSeconds = totalSec,
                engineUsed = "Valhalla"
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun tryFetchOsrm(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): CarRouteResult? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(
                "https://router.project-osrm.org/route/v1/driving/" +
                    "$startLon,$startLat;$endLon,$endLat?overview=full&geometries=geojson"
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "CarDashHybrid/1.6 (Android)")
                connectTimeout = 9000
                readTimeout = 9000
            }
            if (conn.responseCode !in 200..299) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val routes = JSONObject(text).optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null
            val r = routes.getJSONObject(0)
            val coords = r.getJSONObject("geometry").getJSONArray("coordinates")
            val pts = ArrayList<MapPoint>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                pts.add(MapPoint(lat = c.getDouble(1), lon = c.getDouble(0)))
            }
            if (pts.size < 2) return null

            CarRouteResult(
                points = pts,
                totalDistanceMeters = r.optDouble("distance", 0.0),
                totalDurationSeconds = r.optDouble("duration", 0.0),
                engineUsed = "OSRM"
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun decodePolyline6(encoded: String): List<MapPoint> {
        val poly = ArrayList<MapPoint>()
        var index = 0
        val len = encoded.length
        var lat = 0L
        var lon = 0L

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0L
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f).toLong() shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1L) != 0L) (result shr 1).inv() else (result shr 1)
            lat += dLat

            shift = 0
            result = 0L
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f).toLong() shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLon = if ((result and 1L) != 0L) (result shr 1).inv() else (result shr 1)
            lon += dLon

            poly.add(MapPoint(lat / 1e6, lon / 1e6))
        }
        return poly
    }

    /**
     * Resolves shortened Google Maps Share URLs (maps.app.goo.gl) by following HTTP redirects
     * and extracts coordinates from @lat,lon, !3dLAT!4dLON, or q=lat,lon.
     */
    fun resolveSharedMapsLink(rawUrl: String): Pair<Double, Double>? {
        val urlRegex = Regex("https?://\\S+")
        val startUrl = urlRegex.find(rawUrl)?.value ?: return null
        extractCoordsFromUrl(startUrl)?.let { return it }

        var current = startUrl
        repeat(5) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val code = conn.responseCode
                val loc = conn.getHeaderField("Location")
                if (code in 300..399 && !loc.isNullOrBlank()) {
                    extractCoordsFromUrl(loc)?.let { return it }
                    current = loc
                } else {
                    extractCoordsFromUrl(conn.url.toString())?.let { return it }
                    return null
                }
            } catch (_: Exception) {
                return null
            } finally {
                conn?.disconnect()
            }
        }
        return null
    }

    private fun extractCoordsFromUrl(url: String): Pair<Double, Double>? {
        Regex("!3d(-?\\d+\\.\\d+)!4d(-?\\d+\\.\\d+)").find(url)?.let { m ->
            return m.groupValues[1].toDouble() to m.groupValues[2].toDouble()
        }
        Regex("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)").find(url)?.let { m ->
            return m.groupValues[1].toDouble() to m.groupValues[2].toDouble()
        }
        Regex("[?&](?:q|ll|destination)=(-?\\d+\\.\\d+)(?:,|%2C)(-?\\d+\\.\\d+)").find(url)?.let { m ->
            return m.groupValues[1].toDouble() to m.groupValues[2].toDouble()
        }
        return null
    }
}

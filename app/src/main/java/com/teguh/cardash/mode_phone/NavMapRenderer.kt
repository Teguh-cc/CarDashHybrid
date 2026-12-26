package com.teguh.cardash.mode_phone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

object NavMapRenderer {

    private const val WIDTH = 480
    private const val HEIGHT = 420
    private const val TILE_SIZE = 256

    @Volatile private var cacheDir: File? = null
    private val tileCache = object : LruCache<String, Bitmap>(96) {}

    fun init(context: Context) {
        val dir = File(context.applicationContext.filesDir, "offline_tiles")
        if (!dir.exists()) dir.mkdirs()
        cacheDir = dir
    }

    private fun latLonToWorldPx(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
        val n = (1 shl zoom).toDouble()
        val x = (lon + 180.0) / 360.0 * n * TILE_SIZE
        val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n * TILE_SIZE
        return x to y
    }

    private fun tileUrl(mapStyle: String, z: Int, x: Int, y: Int, apiKey: String): String {
        val suffix = if (apiKey.isNotBlank()) "?api_key=${apiKey.trim()}" else ""
        return when (mapStyle) {
            "voyager" -> "https://a.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png$suffix"
            "dark_matter" -> "https://a.basemaps.cartocdn.com/dark_all/$z/$x/$y.png$suffix"
            else -> "https://tile.openstreetmap.org/$z/$x/$y.png"
        }
    }

    private fun tileDiskFile(cacheKey: String, z: Int, x: Int, y: Int): File? {
        val root = cacheDir ?: return null
        return File(root, "$cacheKey/$z/$x/$y.png")
    }

    private fun downloadBytes(urlStr: String): Pair<Int, ByteArray?> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "CarDashHybrid/1.6.2 (com.teguh.cardash)")
                connectTimeout = 2500
                readTimeout = 2500
            }
            val code = conn.responseCode
            if (code in 200..299) {
                code to conn.inputStream.use { it.readBytes() }
            } else {
                code to null
            }
        } catch (_: Exception) {
            -1 to null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchTileBitmap(
        mapStyle: String,
        z: Int,
        x: Int,
        y: Int,
        cartoApiKey: String
    ): Pair<Bitmap?, Boolean> {
        val maxTile = 1 shl z
        if (y < 0 || y >= maxTile) return null to false
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        val cacheKey = if (mapStyle != "osm" && cartoApiKey.isNotBlank()) "${mapStyle}_key" else mapStyle
        val key = "$cacheKey/$z/$wrappedX/$y"

        synchronized(tileCache) {
            tileCache.get(key)?.let { return it to false }
        }

        val file = tileDiskFile(cacheKey, z, wrappedX, y)
        if (file != null && file.exists() && file.length() > 100) {
            try {
                val bytes = file.readBytes()
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    synchronized(tileCache) { tileCache.put(key, bmp) }
                    return bmp to false
                }
            } catch (_: Exception) {
            }
        }

        // Try requested style first
        val (code, bytes) = downloadBytes(tileUrl(mapStyle, z, wrappedX, y, cartoApiKey))
        if (bytes != null && bytes.size > 100) {
            file?.let {
                try {
                    it.parentFile?.mkdirs()
                    it.writeBytes(bytes)
                } catch (_: Exception) {
                }
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) {
                synchronized(tileCache) { tileCache.put(key, bmp) }
                return bmp to false
            }
        }

        // Fallback to free OSM Standard if CartoDB requires an API key (401/403) or fails
        if (mapStyle != "osm" && (code == 401 || code == 403 || code <= 0)) {
            val osmKey = "osm/$z/$wrappedX/$y"
            synchronized(tileCache) {
                tileCache.get(osmKey)?.let { return it to true }
            }
            val osmFile = tileDiskFile("osm", z, wrappedX, y)
            if (osmFile != null && osmFile.exists() && osmFile.length() > 100) {
                try {
                    val ob = osmFile.readBytes()
                    val bmp = BitmapFactory.decodeByteArray(ob, 0, ob.size)
                    if (bmp != null) {
                        synchronized(tileCache) { tileCache.put(osmKey, bmp) }
                        return bmp to true
                    }
                } catch (_: Exception) {
                }
            }
            val (_, fallbackBytes) = downloadBytes("https://tile.openstreetmap.org/$z/$wrappedX/$y.png")
            if (fallbackBytes != null && fallbackBytes.size > 100) {
                osmFile?.let {
                    try {
                        it.parentFile?.mkdirs()
                        it.writeBytes(fallbackBytes)
                    } catch (_: Exception) {
                    }
                }
                val bmp = BitmapFactory.decodeByteArray(fallbackBytes, 0, fallbackBytes.size)
                if (bmp != null) {
                    synchronized(tileCache) { tileCache.put(osmKey, bmp) }
                    return bmp to true
                }
            }
        }

        return null to false
    }

    private fun darkInvertFilter(): ColorMatrixColorFilter {
        val invert = ColorMatrix(
            floatArrayOf(
                -0.88f, 0f, 0f, 0f, 235f,
                0f, -0.88f, 0f, 0f, 240f,
                0f, 0f, -0.82f, 0f, 245f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(invert)
    }

    fun renderMapBase64(
        lat: Double,
        lon: Double,
        headingDeg: Float,
        route: List<MapPoint>?,
        zoom: Int = 16,
        mapStyle: String = "dark_matter",
        cartoApiKey: String = "",
        panDxPx: Float = 0f,
        panDyPx: Float = 0f
    ): String? {
        return try {
            val safeStyle = when (mapStyle) {
                "voyager", "osm" -> mapStyle
                else -> "dark_matter"
            }
            val isDark = safeStyle == "dark_matter"
            val z = zoom.coerceIn(13, 18)
            val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(if (isDark) Color.parseColor("#0D1520") else Color.parseColor("#E8ECEF"))

            val cx = WIDTH / 2f
            val cy = HEIGHT * 0.56f
            val (rawUserX, rawUserY) = latLonToWorldPx(lat, lon, z)
            val viewWorldX = rawUserX - panDxPx
            val viewWorldY = rawUserY - panDyPx
            val centerTileX = floor(viewWorldX / TILE_SIZE).toInt()
            val centerTileY = floor(viewWorldY / TILE_SIZE).toInt()

            val effectiveHeading = if (abs(panDxPx) > 4f || abs(panDyPx) > 4f) 0f else headingDeg

            canvas.save()
            canvas.rotate(-effectiveHeading, cx, cy)

            val normalTilePaint = Paint(Paint.FILTER_BITMAP_FLAG)
            val darkFallbackPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = darkInvertFilter()
            }

            // 3x3 tile grid keeps rendering fast over weak mobile data
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val tx = centerTileX + dx
                    val ty = centerTileY + dy
                    val (tile, isOsmFallback) = fetchTileBitmap(safeStyle, z, tx, ty, cartoApiKey)
                    if (tile == null) continue
                    val drawX = (tx * TILE_SIZE - viewWorldX).toFloat() + cx
                    val drawY = (ty * TILE_SIZE - viewWorldY).toFloat() + cy
                    val paint = if (isDark && isOsmFallback) darkFallbackPaint else normalTilePaint
                    canvas.drawBitmap(tile, drawX, drawY, paint)
                }
            }

            if (!route.isNullOrEmpty() && route.size >= 2) {
                val path = Path()
                var started = false
                for (pt in route) {
                    val (wx, wy) = latLonToWorldPx(pt.lat, pt.lon, z)
                    val sx = (wx - viewWorldX).toFloat() + cx
                    val sy = (wy - viewWorldY).toFloat() + cy
                    if (abs(sx - cx) > 1050f || abs(sy - cy) > 1050f) {
                        if (started) {
                            path.lineTo(sx, sy)
                            started = false
                        }
                        continue
                    }
                    if (!started) {
                        path.moveTo(sx, sy)
                        started = true
                    } else {
                        path.lineTo(sx, sy)
                    }
                }

                val casingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    color = if (isDark) Color.parseColor("#003B5C") else Color.parseColor("#0B2545")
                    strokeWidth = 12f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    color = if (isDark) Color.parseColor("#00E5FF") else Color.parseColor("#1A73E8")
                    strokeWidth = 7f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(path, casingPaint)
                canvas.drawPath(path, routePaint)
            }

            // Draw car arrow at user's actual position (follows map when panned)
            val markerX = (rawUserX - viewWorldX).toFloat() + cx
            val markerY = (rawUserY - viewWorldY).toFloat() + cy

            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = if (isDark) Color.parseColor("#4D00E5FF") else Color.parseColor("#3D1A73E8")
            }
            val markerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = Color.parseColor("#00E676")
            }
            val markerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = Color.WHITE
                strokeWidth = 2f
                strokeJoin = Paint.Join.ROUND
            }

            canvas.save()
            canvas.translate(markerX, markerY)
            canvas.rotate(headingDeg)
            val arrow = Path().apply {
                moveTo(0f, -9f)
                lineTo(7f, 7f)
                lineTo(0f, 3.5f)
                lineTo(-7f, 7f)
                close()
            }
            canvas.drawCircle(0f, 0f, 12f, haloPaint)
            canvas.drawPath(arrow, markerFill)
            canvas.drawPath(arrow, markerStroke)
            canvas.restore()

            canvas.restore()

            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            bmp.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}

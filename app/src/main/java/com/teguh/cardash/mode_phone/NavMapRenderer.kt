package com.teguh.cardash.mode_phone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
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

    private fun tileUrl(style: String, z: Int, x: Int, y: Int): String = when (style) {
        "voyager" -> "https://a.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png"
        "osm" -> "https://tile.openstreetmap.org/$z/$x/$y.png"
        else -> "https://a.basemaps.cartocdn.com/dark_all/$z/$x/$y.png"
    }

    private fun tileDiskFile(style: String, z: Int, x: Int, y: Int): File? {
        val root = cacheDir ?: return null
        return File(root, "$style/$z/$x/$y.png")
    }

    private fun getOrFetchTileBytes(style: String, z: Int, x: Int, y: Int): ByteArray? {
        val maxTile = 1 shl z
        if (y < 0 || y >= maxTile) return null
        val wrappedX = ((x % maxTile) + maxTile) % maxTile

        val file = tileDiskFile(style, z, wrappedX, y)
        if (file != null && file.exists() && file.length() > 100) {
            try {
                return file.readBytes()
            } catch (_: Exception) {
            }
        }

        var conn: HttpURLConnection? = null
        return try {
            val url = URL(tileUrl(style, z, wrappedX, y))
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "CarDashHybrid/1.6.1 (com.teguh.cardash)")
                connectTimeout = 2500
                readTimeout = 2500
            }
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size > 100 && file != null) {
                    try {
                        file.parentFile?.mkdirs()
                        file.writeBytes(bytes)
                    } catch (_: Exception) {
                    }
                }
                bytes
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchTileBitmap(style: String, z: Int, x: Int, y: Int): Bitmap? {
        val maxTile = 1 shl z
        if (y < 0 || y >= maxTile) return null
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        val key = "$style/$z/$wrappedX/$y"

        synchronized(tileCache) {
            tileCache.get(key)?.let { return it }
        }

        val bytes = getOrFetchTileBytes(style, z, wrappedX, y) ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        synchronized(tileCache) { tileCache.put(key, bmp) }
        return bmp
    }

    fun renderMapBase64(
        lat: Double,
        lon: Double,
        headingDeg: Float,
        route: List<MapPoint>?,
        zoom: Int = 16,
        style: String = "dark_matter"
    ): String? {
        return try {
            val safeStyle = when (style) {
                "voyager", "osm" -> style
                else -> "dark_matter"
            }
            val isDark = safeStyle == "dark_matter"
            val z = zoom.coerceIn(13, 18)
            val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(if (isDark) Color.parseColor("#0D1520") else Color.parseColor("#E8ECEF"))

            val cx = WIDTH / 2f
            val cy = HEIGHT * 0.56f
            val (userWorldX, userWorldY) = latLonToWorldPx(lat, lon, z)
            val centerTileX = floor(userWorldX / TILE_SIZE).toInt()
            val centerTileY = floor(userWorldY / TILE_SIZE).toInt()

            canvas.save()
            canvas.rotate(-headingDeg, cx, cy)

            val tilePaint = Paint(Paint.FILTER_BITMAP_FLAG)

            // 3x3 tile grid keeps rendering ultra-fast over weak mobile data
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val tx = centerTileX + dx
                    val ty = centerTileY + dy
                    val tile = fetchTileBitmap(safeStyle, z, tx, ty) ?: continue
                    val drawX = (tx * TILE_SIZE - userWorldX).toFloat() + cx
                    val drawY = (ty * TILE_SIZE - userWorldY).toFloat() + cy
                    canvas.drawBitmap(tile, drawX, drawY, tilePaint)
                }
            }

            if (!route.isNullOrEmpty() && route.size >= 2) {
                val path = Path()
                var started = false
                for (pt in route) {
                    val (wx, wy) = latLonToWorldPx(pt.lat, pt.lon, z)
                    val sx = (wx - userWorldX).toFloat() + cx
                    val sy = (wy - userWorldY).toFloat() + cy
                    if (abs(sx - cx) > 950f || abs(sy - cy) > 950f) {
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

            canvas.restore()

            // Compact location arrow (~45% smaller so it fits road widths cleanly)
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

            val arrow = Path().apply {
                moveTo(cx, cy - 9f)
                lineTo(cx + 7f, cy + 7f)
                lineTo(cx, cy + 3.5f)
                lineTo(cx - 7f, cy + 7f)
                close()
            }
            canvas.drawCircle(cx, cy, 12f, haloPaint)
            canvas.drawPath(arrow, markerFill)
            canvas.drawPath(arrow, markerStroke)

            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            bmp.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}

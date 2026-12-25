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
    private val tileCache = object : LruCache<String, Bitmap>(72) {}

    fun init(context: Context) {
        val dir = File(context.applicationContext.filesDir, "offline_tiles")
        if (!dir.exists()) dir.mkdirs()
        cacheDir = dir
    }

    private fun createDarkMapColorFilter(): ColorMatrixColorFilter {
        val invert = ColorMatrix(
            floatArrayOf(
                -0.88f, 0f, 0f, 0f, 235f,
                0f, -0.88f, 0f, 0f, 240f,
                0f, 0f, -0.85f, 0f, 248f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val hueShift = ColorMatrix(
            floatArrayOf(
                0.78f, 0.14f, 0.08f, 0f, -12f,
                0.08f, 0.84f, 0.08f, 0f, -6f,
                0.08f, 0.14f, 0.90f, 0f, 6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        invert.postConcat(hueShift)
        return ColorMatrixColorFilter(invert)
    }

    private fun latLonToWorldPx(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
        val n = (1 shl zoom).toDouble()
        val x = (lon + 180.0) / 360.0 * n * TILE_SIZE
        val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n * TILE_SIZE
        return x to y
    }

    private fun tileDiskFile(z: Int, x: Int, y: Int): File? {
        val root = cacheDir ?: return null
        return File(root, "$z/$x/$y.png")
    }

    private fun getOrFetchTileBytes(z: Int, x: Int, y: Int): ByteArray? {
        val maxTile = 1 shl z
        if (y < 0 || y >= maxTile) return null
        val wrappedX = ((x % maxTile) + maxTile) % maxTile

        val file = tileDiskFile(z, wrappedX, y)
        if (file != null && file.exists() && file.length() > 100) {
            try {
                return file.readBytes()
            } catch (_: Exception) {
            }
        }

        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://tile.openstreetmap.org/$z/$wrappedX/$y.png")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "CarDashHybrid/1.6 (com.teguh.cardash)")
                connectTimeout = 5000
                readTimeout = 5000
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

    private fun fetchTileBitmap(z: Int, x: Int, y: Int): Bitmap? {
        val maxTile = 1 shl z
        if (y < 0 || y >= maxTile) return null
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        val key = "$z/$wrappedX/$y"

        synchronized(tileCache) {
            tileCache.get(key)?.let { return it }
        }

        val bytes = getOrFetchTileBytes(z, wrappedX, y) ?: return null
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
        darkMode: Boolean = true
    ): String? {
        return try {
            val z = zoom.coerceIn(13, 18)
            val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(if (darkMode) Color.parseColor("#0D1520") else Color.parseColor("#E8ECEF"))

            val cx = WIDTH / 2f
            val cy = HEIGHT * 0.56f
            val (userWorldX, userWorldY) = latLonToWorldPx(lat, lon, z)
            val centerTileX = floor(userWorldX / TILE_SIZE).toInt()
            val centerTileY = floor(userWorldY / TILE_SIZE).toInt()

            canvas.save()
            canvas.rotate(-headingDeg, cx, cy)

            val tilePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                if (darkMode) colorFilter = createDarkMapColorFilter()
            }

            // Cover 480x420 rotated area smoothly
            for (dx in -2..2) {
                for (dy in -2..2) {
                    val tx = centerTileX + dx
                    val ty = centerTileY + dy
                    val tile = fetchTileBitmap(z, tx, ty) ?: continue
                    val drawX = (tx * TILE_SIZE - userWorldX).toFloat() + cx
                    val drawY = (ty * TILE_SIZE - userWorldY).toFloat() + cy
                    if (drawX > -TILE_SIZE * 1.5f && drawX < WIDTH + TILE_SIZE * 1.5f &&
                        drawY > -TILE_SIZE * 1.5f && drawY < HEIGHT + TILE_SIZE * 1.5f
                    ) {
                        canvas.drawBitmap(tile, drawX, drawY, tilePaint)
                    }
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
                    style = Paint.Style.STROKE
                    color = if (darkMode) Color.parseColor("#003B5C") else Color.parseColor("#0B2545")
                    strokeWidth = 14f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = if (darkMode) Color.parseColor("#00E5FF") else Color.parseColor("#1A73E8")
                    strokeWidth = 8f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawPath(path, casingPaint)
                canvas.drawPath(path, routePaint)
            }

            canvas.restore()

            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (darkMode) Color.parseColor("#5500E5FF") else Color.parseColor("#441A73E8")
            }
            val markerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.parseColor("#00E676")
            }
            val markerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.WHITE
                strokeWidth = 3f
                strokeJoin = Paint.Join.ROUND
            }

            val arrow = Path().apply {
                moveTo(cx, cy - 16f)
                lineTo(cx + 12f, cy + 12f)
                lineTo(cx, cy + 6f)
                lineTo(cx - 12f, cy + 12f)
                close()
            }
            canvas.drawCircle(cx, cy, 20f, haloPaint)
            canvas.drawPath(arrow, markerFill)
            canvas.drawPath(arrow, markerStroke)

            val baos = ByteArrayOutputStream()
            // JPEG 78 is super fast & ~35-55KB over local Wi-Fi (keeps HU snappy!)
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, baos)
            bmp.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}

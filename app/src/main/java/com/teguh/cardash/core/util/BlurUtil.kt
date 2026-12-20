package com.teguh.cardash.core.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64

object BlurUtil {
    fun decodeBase64(b64: String?): Bitmap? {
        if (b64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Lightweight pseudo-blur for Android 8.1 (YT9216BJ / AC8227L).
     * Downscales once on track change and lets bilinear scaling soften it on draw.
     */
    fun softBlurBitmap(source: Bitmap, targetWidth: Int = 48): Bitmap {
        val ratio = source.height.toFloat() / source.width.coerceAtLeast(1)
        val targetHeight = (targetWidth * ratio).toInt().coerceAtLeast(24)
        return Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
    }
}

package com.teguh.cardash.core.util

import kotlin.math.roundToInt

class SpeedFilter(
    private val deadzoneKmh: Float = 2.0f,
    private val alpha: Float = 0.35f
) {
    private var smoothed: Float = 0f

    fun filter(speedMs: Float): Int {
        val rawKmh = (speedMs * 3.6f).coerceAtLeast(0f)
        if (rawKmh < deadzoneKmh) {
            smoothed = 0f
            return 0
        }
        smoothed = if (smoothed == 0f) {
            rawKmh
        } else {
            smoothed + alpha * (rawKmh - smoothed)
        }
        return smoothed.roundToInt()
    }
}

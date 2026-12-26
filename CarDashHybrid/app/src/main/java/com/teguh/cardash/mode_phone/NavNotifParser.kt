package com.teguh.cardash.mode_phone

import com.teguh.cardash.core.model.NavPacket

object NavNotifParser {
    private val distanceRegex = Regex("(\\d+(?:[.,]\\d+)?\\s?(?:m|km))", RegexOption.IGNORE_CASE)
    private val etaRegex = Regex("(\\d{1,2}:\\d{2})")

    fun parse(title: String, text: String, subText: String): NavPacket {
        val combined = "$title $text $subText".lowercase()
        val distance = distanceRegex.find(title)?.value
            ?: distanceRegex.find(text)?.value
            ?: ""
        val eta = etaRegex.find(subText)?.value
            ?: etaRegex.find(text)?.value
            ?: ""

        val maneuver = when {
            combined.contains("kanan") || combined.contains("right") -> "turn_right"
            combined.contains("kiri") || combined.contains("left") -> "turn_left"
            combined.contains("putar") || combined.contains("u-turn") -> "u_turn"
            else -> "straight"
        }

        val street = text.ifBlank { title }
            .replace(distanceRegex, "")
            .trim()
            .trimStart('-', '·', '•')
            .trim()

        return NavPacket(
            active = true,
            maneuver = maneuver,
            distance = distance,
            street = street.take(48),
            eta = eta
        )
    }
}

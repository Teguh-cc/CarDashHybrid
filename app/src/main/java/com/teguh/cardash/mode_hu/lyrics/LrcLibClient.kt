package com.teguh.cardash.mode_hu.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

@Serializable
private data class LrcLibResponse(
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)

class LrcLibClient {
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient()
    private val cache = mutableMapOf<String, List<LrcLine>>()

    suspend fun fetchSyncedLyrics(title: String, artist: String, durationSec: Int): List<LrcLine> =
        withContext(Dispatchers.IO) {
            if (title.isBlank()) return@withContext emptyList()
            val key = "$title|$artist".lowercase()
            cache[key]?.let { return@withContext it }

            val encTitle = URLEncoder.encode(title, "UTF-8")
            val encArtist = URLEncoder.encode(artist, "UTF-8")
            val getUrl = if (durationSec > 0) {
                "https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist&duration=$durationSec"
            } else {
                "https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist"
            }

            val parsed = executeGet(getUrl)
                ?: executeSearch(URLEncoder.encode("$title $artist", "UTF-8"))

            if (parsed.isNotEmpty()) {
                cache[key] = parsed
            }
            parsed
        }

    private fun executeGet(url: String): List<LrcLine>? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "CarDashHybrid/1.2 (https://github.com/teguh)")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val body = res.body?.string() ?: return null
                val data = json.decodeFromString<LrcLibResponse>(body)
                val synced = LrcParser.parse(data.syncedLyrics)
                if (synced.isNotEmpty()) synced else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun executeSearch(encodedQuery: String): List<LrcLine> {
        return try {
            val url = "https://lrclib.net/api/search?q=$encodedQuery"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "CarDashHybrid/1.2 (https://github.com/teguh)")
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return emptyList()
                val body = res.body?.string() ?: return emptyList()
                val items = json.decodeFromString<List<LrcLibResponse>>(body)
                items.firstNotNullOfOrNull {
                    val parsed = LrcParser.parse(it.syncedLyrics)
                    parsed.takeIf { list -> list.isNotEmpty() }
                } ?: emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

package com.teguh.cardash.mode_phone

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedPlace(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("sub", subtitle)
        put("lat", lat)
        put("lon", lon)
    }

    companion object {
        fun fromJson(o: JSONObject): SavedPlace = SavedPlace(
            name = o.optString("name", "Tempat"),
            subtitle = o.optString("sub", ""),
            lat = o.getDouble("lat"),
            lon = o.getDouble("lon")
        )
    }
}

object SavedPlacesManager {
    private const val PREF_NAME = "cardash_saved_places"
    private const val KEY_HOME = "place_home"
    private const val KEY_WORK = "place_work"
    private const val KEY_FAVS = "place_favorites"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getHome(ctx: Context): SavedPlace? {
        val raw = prefs(ctx).getString(KEY_HOME, null) ?: return null
        return try { SavedPlace.fromJson(JSONObject(raw)) } catch (_: Exception) { null }
    }

    fun setHome(ctx: Context, place: SavedPlace?) {
        prefs(ctx).edit().apply {
            if (place == null) remove(KEY_HOME) else putString(KEY_HOME, place.toJson().toString())
        }.apply()
    }

    fun getWork(ctx: Context): SavedPlace? {
        val raw = prefs(ctx).getString(KEY_WORK, null) ?: return null
        return try { SavedPlace.fromJson(JSONObject(raw)) } catch (_: Exception) { null }
    }

    fun setWork(ctx: Context, place: SavedPlace?) {
        prefs(ctx).edit().apply {
            if (place == null) remove(KEY_WORK) else putString(KEY_WORK, place.toJson().toString())
        }.apply()
    }

    fun getFavorites(ctx: Context): List<SavedPlace> {
        val raw = prefs(ctx).getString(KEY_FAVS, "[]") ?: "[]"
        val out = mutableListOf<SavedPlace>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                out.add(SavedPlace.fromJson(arr.getJSONObject(i)))
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun addFavorite(ctx: Context, place: SavedPlace) {
        val list = getFavorites(ctx)
            .filterNot { it.name.equals(place.name, ignoreCase = true) }
            .toMutableList()
        list.add(0, place)
        val arr = JSONArray()
        list.take(15).forEach { arr.put(it.toJson()) }
        prefs(ctx).edit().putString(KEY_FAVS, arr.toString()).apply()
    }
}

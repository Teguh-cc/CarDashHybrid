package com.teguh.cardash

import android.app.Application
import android.content.Context
import org.osmdroid.config.Configuration
import java.io.File

class CarDashApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        val config = Configuration.getInstance()
        config.load(this, prefs)
        config.userAgentValue = packageName
        val basePath = File(filesDir, "osmdroid").apply { mkdirs() }
        val cachePath = File(cacheDir, "osmdroid_tiles").apply { mkdirs() }
        config.osmdroidBasePath = basePath
        config.osmdroidTileCache = cachePath
    }
}

package com.teguh.cardash

import android.app.Application
import org.maplibre.android.MapLibre

class CarDashApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}

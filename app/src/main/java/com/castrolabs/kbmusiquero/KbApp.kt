package com.castrolabs.kbmusiquero

import android.app.Application
import com.castrolabs.kbmusiquero.data.SettingsRepository

/** Contenedor de dependencias manual (ver ARCHITECTURE.md: se evita Hilt para mantener el proyecto liviano). */
class KbApp : Application() {
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
    }
}

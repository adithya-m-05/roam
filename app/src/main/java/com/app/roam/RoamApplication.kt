package com.app.roam

import android.app.Application
import com.app.roam.data.db.RoamDatabase
import com.app.roam.data.repository.RoamRepository
import com.app.roam.data.settings.SettingsRepository
import com.app.roam.media.JourneyMediaStorage
import com.app.roam.media.LocationHelper
import org.osmdroid.config.Configuration
import java.io.File

class AppContainer(application: Application) {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val database: RoamDatabase by lazy { RoamDatabase.getInstance(application) }
    val mediaStorage: JourneyMediaStorage by lazy { JourneyMediaStorage(application) }
    val locationHelper: LocationHelper by lazy { LocationHelper(application) }
    val repository: RoamRepository by lazy { RoamRepository(database.roamDao(), mediaStorage) }
}

class RoamApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Configure osmdroid tile cache in app-specific storage with a proper user-agent
        val osmConfig = Configuration.getInstance()
        osmConfig.load(this, getSharedPreferences("osmdroid_prefs", MODE_PRIVATE))
        osmConfig.userAgentValue = "$packageName/1.0 (Android Exploration Journal)"
        val osmBase = File(cacheDir, "osmdroid").apply { mkdirs() }
        osmConfig.osmdroidBasePath = osmBase
        osmConfig.osmdroidTileCache = File(osmBase, "tiles").apply { mkdirs() }
    }
}

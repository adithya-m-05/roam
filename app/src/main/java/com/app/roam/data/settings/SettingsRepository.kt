package com.app.roam.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Synchronous, zero-flash SharedPreferences store exposed as a reactive StateFlow.
 */
class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<RoamSettings> = _settings.asStateFlow()

    private fun load(): RoamSettings = RoamSettings(
        themeMode = enumOrDefault(prefs.getString(KEY_THEME, null), ThemeMode.DARK),
        mediaImportMode = enumOrDefault(prefs.getString(KEY_IMPORT_MODE, null), MediaImportMode.COPY),
        imageQuality = enumOrDefault(prefs.getString(KEY_IMAGE_QUALITY, null), ImageQuality.ORIGINAL),
        showLinkedBadge = prefs.getBoolean(KEY_LINKED_BADGE, true),
        defaultMapLayer = enumOrDefault(prefs.getString(KEY_MAP_LAYER, null), MapLayer.DARK),
        autoTagGps = prefs.getBoolean(KEY_AUTO_TAG_GPS, true),
        coordinateFormat = enumOrDefault(prefs.getString(KEY_COORD_FORMAT, null), CoordinateFormat.DECIMAL),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        journeySortOrder = enumOrDefault(prefs.getString(KEY_SORT_ORDER, null), JourneySortOrder.NEWEST),
        gridDensity = enumOrDefault(prefs.getString(KEY_GRID_DENSITY, null), GridDensity.COZY),
        appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false)
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        return raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
    }

    private fun update(transform: (RoamSettings) -> RoamSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_THEME, next.themeMode.name)
            .putString(KEY_IMPORT_MODE, next.mediaImportMode.name)
            .putString(KEY_IMAGE_QUALITY, next.imageQuality.name)
            .putBoolean(KEY_LINKED_BADGE, next.showLinkedBadge)
            .putString(KEY_MAP_LAYER, next.defaultMapLayer.name)
            .putBoolean(KEY_AUTO_TAG_GPS, next.autoTagGps)
            .putString(KEY_COORD_FORMAT, next.coordinateFormat.name)
            .putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            .putString(KEY_SORT_ORDER, next.journeySortOrder.name)
            .putString(KEY_GRID_DENSITY, next.gridDensity.name)
            .putBoolean(KEY_APP_LOCK, next.appLockEnabled)
            .apply()
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setMediaImportMode(mode: MediaImportMode) = update { it.copy(mediaImportMode = mode) }
    fun setImageQuality(quality: ImageQuality) = update { it.copy(imageQuality = quality) }
    fun setShowLinkedBadge(show: Boolean) = update { it.copy(showLinkedBadge = show) }
    fun setDefaultMapLayer(layer: MapLayer) = update { it.copy(defaultMapLayer = layer) }
    fun setAutoTagGps(enabled: Boolean) = update { it.copy(autoTagGps = enabled) }
    fun setCoordinateFormat(format: CoordinateFormat) = update { it.copy(coordinateFormat = format) }
    fun setHapticsEnabled(enabled: Boolean) = update { it.copy(hapticsEnabled = enabled) }
    fun setJourneySortOrder(order: JourneySortOrder) = update { it.copy(journeySortOrder = order) }
    fun setGridDensity(density: GridDensity) = update { it.copy(gridDensity = density) }
    fun setAppLockEnabled(enabled: Boolean) = update { it.copy(appLockEnabled = enabled) }

    companion object {
        private const val PREFS_NAME = "roam_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_IMPORT_MODE = "media_import_mode"
        private const val KEY_IMAGE_QUALITY = "image_quality"
        private const val KEY_LINKED_BADGE = "show_linked_badge"
        private const val KEY_MAP_LAYER = "default_map_layer"
        private const val KEY_AUTO_TAG_GPS = "auto_tag_gps"
        private const val KEY_COORD_FORMAT = "coordinate_format"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_SORT_ORDER = "journey_sort_order"
        private const val KEY_GRID_DENSITY = "grid_density"
        private const val KEY_APP_LOCK = "app_lock_enabled"
    }
}

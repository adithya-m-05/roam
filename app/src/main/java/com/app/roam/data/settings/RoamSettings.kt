package com.app.roam.data.settings

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class MediaImportMode(val label: String, val subtitle: String) {
    COPY("Copy to Roam", "Safe offline folder, keeps media if deleted from Gallery"),
    REFERENCE("Reference original", "Saves phone storage by linking to Gallery URI")
}

enum class ImageQuality(val label: String, val maxDimension: Int?, val jpegQuality: Int) {
    ORIGINAL("Original", null, 100),
    HIGH("High (2560px)", 2560, 86),
    SPACE_SAVER("Compact (1920px)", 1920, 75)
}

enum class MapLayer(val label: String) {
    DARK("Dark Street"),
    LIGHT("Light Street"),
    SATELLITE("Satellite")
}

enum class CoordinateFormat(val label: String) {
    DECIMAL("Decimal"),
    DMS("DMS")
}

enum class JourneySortOrder(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    TRIP_DATE("Trip date"),
    TITLE_AZ("Title (A–Z)")
}

enum class GridDensity(val label: String, val columns: Int) {
    COZY("Cozy (2 cols)", 2),
    COMPACT("Compact (3 cols)", 3)
}

data class RoamSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val mediaImportMode: MediaImportMode = MediaImportMode.COPY,
    val imageQuality: ImageQuality = ImageQuality.ORIGINAL,
    val showLinkedBadge: Boolean = true,
    val defaultMapLayer: MapLayer = MapLayer.DARK,
    val autoTagGps: Boolean = true,
    val coordinateFormat: CoordinateFormat = CoordinateFormat.DECIMAL,
    val hapticsEnabled: Boolean = true,
    val journeySortOrder: JourneySortOrder = JourneySortOrder.NEWEST,
    val gridDensity: GridDensity = GridDensity.COZY,
    val appLockEnabled: Boolean = false
)

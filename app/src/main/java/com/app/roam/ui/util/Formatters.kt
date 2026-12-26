package com.app.roam.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.app.roam.data.model.JourneyCategory
import com.app.roam.data.settings.CoordinateFormat
import com.app.roam.ui.theme.AccentAmber
import com.app.roam.ui.theme.AccentCoral
import com.app.roam.ui.theme.AccentEmerald
import com.app.roam.ui.theme.AccentSky
import com.app.roam.ui.theme.AccentTeal
import com.app.roam.ui.theme.AccentViolet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun JourneyCategory.icon(): ImageVector = when (this) {
    JourneyCategory.DRIVE -> Icons.Rounded.DirectionsCar
    JourneyCategory.CAFE -> Icons.Rounded.LocalCafe
    JourneyCategory.VIEWPOINT -> Icons.Rounded.Landscape
    JourneyCategory.PHOTO_SPOT -> Icons.Rounded.CameraAlt
    JourneyCategory.TRIP -> Icons.Rounded.Luggage
    JourneyCategory.OTHER -> Icons.Rounded.Explore
}

fun JourneyCategory.accentColor(): Color = when (this) {
    JourneyCategory.DRIVE -> AccentSky
    JourneyCategory.CAFE -> AccentAmber
    JourneyCategory.VIEWPOINT -> AccentEmerald
    JourneyCategory.PHOTO_SPOT -> AccentCoral
    JourneyCategory.TRIP -> AccentTeal
    JourneyCategory.OTHER -> AccentViolet
}

fun wishlistIcon(): ImageVector = Icons.Rounded.Bookmark

fun formatShortDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatCompactDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM d", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatCoordinates(
    lat: Double,
    lon: Double,
    format: CoordinateFormat = CoordinateFormat.DECIMAL
): String {
    val latDir = if (lat >= 0) "N" else "S"
    val lonDir = if (lon >= 0) "E" else "W"
    return when (format) {
        CoordinateFormat.DECIMAL -> String.format(
            Locale.US,
            "%.4f° %s, %.4f° %s",
            abs(lat), latDir, abs(lon), lonDir
        )
        CoordinateFormat.DMS -> "${toDms(abs(lat), latDir)}, ${toDms(abs(lon), lonDir)}"
    }
}

private fun toDms(value: Double, dir: String): String {
    val deg = value.toInt()
    val minFull = (value - deg) * 60.0
    val min = minFull.toInt()
    val sec = ((minFull - min) * 60.0).toInt()
    return "$deg°$min'$sec\"$dir"
}

fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return if (mb < 0.1) "< 0.1 MB" else String.format(Locale.US, "%.1f MB", mb)
}

fun greetingForTimeOfDay(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Evening"
    }
}

fun formatEditorialDateHeader(): String {
    val sdf = SimpleDateFormat("EEEE · MMM d", Locale.getDefault())
    return sdf.format(Date()).uppercase(Locale.getDefault())
}

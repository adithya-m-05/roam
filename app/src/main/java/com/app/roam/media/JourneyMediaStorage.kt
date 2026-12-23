package com.app.roam.media

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.exifinterface.media.ExifInterface
import com.app.roam.data.model.MediaItem
import com.app.roam.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class ImportedMediaMetadata(
    val file: File,
    val type: MediaType,
    val capturedAt: Long,
    val latitude: Double?,
    val longitude: Double?
)

/**
 * Manages app-specific scoped media folders strictly isolated per journey:
 * {getExternalFilesDir(null)}/journeys/{journeyId}/
 */
class JourneyMediaStorage(private val context: Context) {

    private val rootDir: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "journeys").apply {
            if (!exists()) mkdirs()
        }

    fun getJourneyDir(journeyId: String): File {
        return File(rootDir, journeyId).apply {
            if (!exists()) mkdirs()
        }
    }

    fun createPhotoOutputFile(journeyId: String): File {
        val dir = getJourneyDir(journeyId)
        val fileName = "ROAM_IMG_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
        return File(dir, fileName)
    }

    suspend fun importMediaFromUri(
        journeyId: String,
        uri: Uri
    ): ImportedMediaMetadata? = withContext(Dispatchers.IO) {
        val resolver: ContentResolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: ""
        val isVideo = mimeType.startsWith("video/")
        val mediaType = if (isVideo) MediaType.VIDEO else MediaType.PHOTO

        val extension = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mimeType)
            ?.takeIf { it.isNotBlank() }
            ?: if (isVideo) "mp4" else "jpg"

        val prefix = if (isVideo) "ROAM_VID" else "ROAM_IMG"
        val destination = File(
            getJourneyDir(journeyId),
            "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
        )

        var copied = false
        try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destination).use { output ->
                    input.copyTo(output, bufferSize = 8 * 1024)
                }
                copied = true
            }
        } catch (_: Exception) {
            if (destination.exists()) destination.delete()
            return@withContext null
        }

        if (!copied || !destination.exists() || destination.length() == 0L) {
            if (destination.exists()) destination.delete()
            return@withContext null
        }

        val (timestamp, lat, lon) = if (isVideo) {
            extractVideoMetadata(destination)
        } else {
            extractExifMetadata(destination)
        }

        ImportedMediaMetadata(
            file = destination,
            type = mediaType,
            capturedAt = timestamp ?: System.currentTimeMillis(),
            latitude = lat,
            longitude = lon
        )
    }

    fun deleteMediaFile(filePath: String): Boolean {
        return runCatching {
            val file = File(filePath)
            if (file.exists()) file.delete() else true
        }.getOrDefault(false)
    }

    /**
     * Exports a journey photo or video to the device Gallery inside a visible "Roam" folder
     * (DCIM/Roam), using scoped MediaStore on Android 10+ with zero storage permissions needed.
     */
    suspend fun saveMediaToGallery(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val source = File(item.filePath)
        if (!source.exists()) return@withContext false

        val isVideo = item.type == MediaType.VIDEO
        val ext = source.extension.lowercase(Locale.US).ifBlank { if (isVideo) "mp4" else "jpg" }
        val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: if (isVideo) "video/mp4" else "image/jpeg"
        val displayName = "Roam_${item.capturedAt}_${item.id.take(6)}.$ext"

        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (isVideo) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/Roam")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(collection, values) ?: return@withContext false
                val copied = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(source).use { input ->
                            input.copyTo(out, bufferSize = 8 * 1024)
                        }
                    } != null
                }.getOrDefault(false)

                if (copied) {
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                    true
                } else {
                    context.contentResolver.delete(uri, null, null)
                    false
                }
            } else {
                @Suppress("DEPRECATION")
                val roamDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                    "Roam"
                ).apply { if (!exists()) mkdirs() }
                val dest = File(roamDir, displayName)
                FileInputStream(source).use { input ->
                    FileOutputStream(dest).use { out ->
                        input.copyTo(out, bufferSize = 8 * 1024)
                    }
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(dest.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun deleteJourneyFolder(journeyId: String): Boolean {
        return runCatching {
            val dir = File(rootDir, journeyId)
            if (dir.exists()) dir.deleteRecursively() else true
        }.getOrDefault(false)
    }

    fun getJourneyFolderSizeBytes(journeyId: String): Long {
        val dir = File(rootDir, journeyId)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun extractExifMetadata(file: File): Triple<Long?, Double?, Double?> {
        return try {
            val exif = ExifInterface(file.absolutePath)
            val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            val parsedDate = dateStr?.let { parseExifDate(it) }
            val latLong = exif.latLong
            Triple(
                parsedDate,
                latLong?.getOrNull(0),
                latLong?.getOrNull(1)
            )
        } catch (_: Exception) {
            Triple(null, null, null)
        }
    }

    private fun extractVideoMetadata(file: File): Triple<Long?, Double?, Double?> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val dateRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
            val locRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION)
            val timestamp = dateRaw?.let { parseVideoIsoDate(it) }
            val coords = locRaw?.let { parseIso6709Location(it) }
            Triple(timestamp, coords?.first, coords?.second)
        } catch (_: Exception) {
            Triple(null, null, null)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun parseExifDate(value: String): Long? {
        val formats = listOf("yyyy:MM:dd HH:mm:ss", "yyyy-MM-dd HH:mm:ss")
        for (pattern in formats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.parse(value)?.time
            }.getOrNull()?.let { return it }
        }
        return null
    }

    private fun parseVideoIsoDate(value: String): Long? {
        val formats = listOf("yyyyMMdd'T'HHmmss.SSS'Z'", "yyyyMMdd'T'HHmmss'Z'")
        for (pattern in formats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(value)?.time
            }.getOrNull()?.let { return it }
        }
        return null
    }

    private fun parseIso6709Location(value: String): Pair<Double, Double>? {
        val match = Regex("""([+-]\d+(?:\.\d+)?)([+-]\d+(?:\.\d+)?)""").find(value) ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lon = match.groupValues[2].toDoubleOrNull() ?: return null
        return lat to lon
    }
}

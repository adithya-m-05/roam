package com.app.roam.media

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.exifinterface.media.ExifInterface
import coil.Coil
import com.app.roam.data.model.JournalNote
import com.app.roam.data.model.Journey
import com.app.roam.data.model.MediaItem
import com.app.roam.data.model.MediaType
import com.app.roam.data.settings.ImageQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ImportedMediaMetadata(
    val pathOrUri: String,
    val type: MediaType,
    val capturedAt: Long,
    val latitude: Double?,
    val longitude: Double?,
    val isReferenced: Boolean
)

/**
 * Manages app-specific scoped media folders strictly isolated per journey:
 * {getExternalFilesDir(null)}/journeys/{journeyId}/
 * Also supports referencing original Gallery URIs (zero copy), promoting
 * referenced items to local copies, Gallery export (DCIM/Roam), cache cleanup,
 * and full ZIP backups.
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
        uri: Uri,
        referenceOnly: Boolean,
        imageQuality: ImageQuality
    ): ImportedMediaMetadata? = withContext(Dispatchers.IO) {
        if (referenceOnly) {
            referenceMediaFromUri(uri)
        } else {
            copyMediaFromUri(journeyId, uri, imageQuality)
        }
    }

    private fun referenceMediaFromUri(uri: Uri): ImportedMediaMetadata? {
        val resolver = context.contentResolver
        // Persist read permission so the URI remains accessible across app restarts
        runCatching {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val mimeType = resolver.getType(uri) ?: ""
        val isVideo = mimeType.startsWith("video/")
        val mediaType = if (isVideo) MediaType.VIDEO else MediaType.PHOTO

        val (timestamp, lat, lon) = if (isVideo) {
            extractVideoMetadataFromUri(uri)
        } else {
            extractExifMetadataFromUri(uri)
        }

        return ImportedMediaMetadata(
            pathOrUri = uri.toString(),
            type = mediaType,
            capturedAt = timestamp ?: System.currentTimeMillis(),
            latitude = lat,
            longitude = lon,
            isReferenced = true
        )
    }

    private fun copyMediaFromUri(
        journeyId: String,
        uri: Uri,
        imageQuality: ImageQuality
    ): ImportedMediaMetadata? {
        val resolver: ContentResolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: ""
        val isVideo = mimeType.startsWith("video/")
        val mediaType = if (isVideo) MediaType.VIDEO else MediaType.PHOTO

        val shouldCompressPhoto = !isVideo && imageQuality.maxDimension != null
        val extension = if (shouldCompressPhoto) {
            "jpg"
        } else {
            MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.takeIf { it.isNotBlank() }
                ?: if (isVideo) "mp4" else "jpg"
        }

        val prefix = if (isVideo) "ROAM_VID" else "ROAM_IMG"
        val destination = File(
            getJourneyDir(journeyId),
            "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
        )

        // Read metadata from original URI before any compression strips EXIF
        val (timestamp, lat, lon) = if (isVideo) {
            extractVideoMetadataFromUri(uri)
        } else {
            extractExifMetadataFromUri(uri)
        }

        val saved = if (shouldCompressPhoto) {
            saveCompressedImage(uri, destination, imageQuality)
        } else {
            copyRawUriToFile(uri, destination)
        }

        if (!saved || !destination.exists() || destination.length() == 0L) {
            if (destination.exists()) destination.delete()
            return null
        }

        return ImportedMediaMetadata(
            pathOrUri = destination.absolutePath,
            type = mediaType,
            capturedAt = timestamp ?: System.currentTimeMillis(),
            latitude = lat,
            longitude = lon,
            isReferenced = false
        )
    }

    /**
     * Converts a referenced Gallery URI media item into an isolated local copy inside
     * the journey's scoped folder.
     */
    suspend fun promoteReferencedToLocal(
        item: MediaItem,
        imageQuality: ImageQuality
    ): File? = withContext(Dispatchers.IO) {
        if (!item.isReferenced && !item.filePath.startsWith("content://")) {
            return@withContext File(item.filePath).takeIf { it.exists() }
        }
        val uri = Uri.parse(item.filePath)
        val mimeType = context.contentResolver.getType(uri) ?: ""
        val isVideo = item.type == MediaType.VIDEO || mimeType.startsWith("video/")
        val shouldCompressPhoto = !isVideo && imageQuality.maxDimension != null
        val extension = if (shouldCompressPhoto) {
            "jpg"
        } else {
            MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.takeIf { it.isNotBlank() }
                ?: if (isVideo) "mp4" else "jpg"
        }
        val prefix = if (isVideo) "ROAM_VID" else "ROAM_IMG"
        val destination = File(
            getJourneyDir(item.journeyId),
            "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
        )

        val ok = if (shouldCompressPhoto) {
            saveCompressedImage(uri, destination, imageQuality)
        } else {
            copyRawUriToFile(uri, destination)
        }

        if (ok && destination.exists() && destination.length() > 0L) {
            destination
        } else {
            if (destination.exists()) destination.delete()
            null
        }
    }

    private fun copyRawUriToFile(uri: Uri, destination: File): Boolean {
        return try {
            var copied = false
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destination).use { output ->
                    input.copyTo(output, bufferSize = 8 * 1024)
                }
                copied = true
            }
            copied
        } catch (_: Exception) {
            false
        }
    }

    private fun saveCompressedImage(uri: Uri, destination: File, quality: ImageQuality): Boolean {
        val maxDim = quality.maxDimension ?: return copyRawUriToFile(uri, destination)
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            // First pass: decode bounds only
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return copyRawUriToFile(uri, destination)

            var sampleSize = 1
            while (maxOf(srcW / sampleSize, srcH / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return copyRawUriToFile(uri, destination)

            val scale = (maxDim.toFloat() / maxOf(decoded.width, decoded.height)).coerceAtMost(1f)
            val matrix = Matrix().apply {
                if (scale < 1f) postScale(scale, scale)
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                }
            }

            val finalBitmap = if (!matrix.isIdentity) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    .also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            FileOutputStream(destination).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, out)
            }
            finalBitmap.recycle()
            true
        } catch (_: Exception) {
            copyRawUriToFile(uri, destination)
        }
    }

    fun deleteMediaFile(filePath: String): Boolean {
        if (filePath.startsWith("content://")) return true
        return runCatching {
            val file = File(filePath)
            if (file.exists()) file.delete() else true
        }.getOrDefault(false)
    }

    /**
     * Exports a journey photo or video (local file OR referenced URI) to the device Gallery
     * inside a visible "Roam" folder (DCIM/Roam), using scoped MediaStore on Android 10+.
     */
    suspend fun saveMediaToGallery(item: MediaItem): Boolean = withContext(Dispatchers.IO) {
        val isRef = item.isReferenced || item.filePath.startsWith("content://")
        val isVideo = item.type == MediaType.VIDEO

        val sourceStreamProvider = {
            if (isRef) {
                context.contentResolver.openInputStream(Uri.parse(item.filePath))
            } else {
                val f = File(item.filePath)
                if (f.exists()) FileInputStream(f) else null
            }
        }

        val mimeType = if (isRef) {
            context.contentResolver.getType(Uri.parse(item.filePath))
                ?: if (isVideo) "video/mp4" else "image/jpeg"
        } else {
            val ext = File(item.filePath).extension.lowercase(Locale.US)
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: if (isVideo) "video/mp4" else "image/jpeg"
        }
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            ?.takeIf { it.isNotBlank() }
            ?: if (isVideo) "mp4" else "jpg"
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
                        sourceStreamProvider()?.use { input ->
                            input.copyTo(out, bufferSize = 8 * 1024)
                        } ?: return@runCatching false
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
                val input = sourceStreamProvider() ?: return@withContext false
                input.use { src ->
                    FileOutputStream(dest).use { out ->
                        src.copyTo(out, bufferSize = 8 * 1024)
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

    /**
     * Exports all journeys, notes, media metadata (JSON), and locally stored photos/videos
     * into a user-selected ZIP archive via SAF.
     */
    suspend fun exportBackupZip(
        outputUri: Uri,
        journeys: List<Journey>,
        mediaItems: List<MediaItem>,
        notes: List<JournalNote>
    ): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val out = context.contentResolver.openOutputStream(outputUri) ?: return@withContext false
            ZipOutputStream(BufferedOutputStream(out)).use { zip ->
                val manifest = JSONObject().apply {
                    put("app", "Roam")
                    put("schemaVersion", 2)
                    put("exportedAt", System.currentTimeMillis())
                    put("journeys", JSONArray().apply {
                        journeys.forEach { j ->
                            put(JSONObject().apply {
                                put("id", j.id)
                                put("title", j.title)
                                put("description", j.description)
                                put("category", j.category.name)
                                put("startDate", j.startDate)
                                put("endDate", j.endDate)
                                put("latitude", j.latitude)
                                put("longitude", j.longitude)
                                put("locationName", j.locationName)
                                put("isWishlist", j.isWishlist)
                                put("createdAt", j.createdAt)
                            })
                        }
                    })
                    put("notes", JSONArray().apply {
                        notes.forEach { n ->
                            put(JSONObject().apply {
                                put("id", n.id)
                                put("journeyId", n.journeyId)
                                put("title", n.title)
                                put("content", n.content)
                                put("createdAt", n.createdAt)
                            })
                        }
                    })
                    put("media", JSONArray().apply {
                        mediaItems.forEach { m ->
                            put(JSONObject().apply {
                                put("id", m.id)
                                put("journeyId", m.journeyId)
                                put("type", m.type.name)
                                put("caption", m.caption)
                                put("latitude", m.latitude)
                                put("longitude", m.longitude)
                                put("capturedAt", m.capturedAt)
                                put("isReferenced", m.isReferenced)
                                put("fileName", if (m.isReferenced) m.filePath else File(m.filePath).name)
                            })
                        }
                    })
                }
                zip.putNextEntry(ZipEntry("roam_backup.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                mediaItems.forEach { item ->
                    if (!item.isReferenced && !item.filePath.startsWith("content://")) {
                        val file = File(item.filePath)
                        if (file.exists()) {
                            zip.putNextEntry(ZipEntry("journeys/${item.journeyId}/${file.name}"))
                            FileInputStream(file).use { input ->
                                input.copyTo(zip, bufferSize = 8 * 1024)
                            }
                            zip.closeEntry()
                        }
                    }
                }
            }
            true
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

    fun getTotalJourneysStorageBytes(): Long {
        if (!rootDir.exists()) return 0L
        return rootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getMapTileCacheBytes(): Long {
        val cache = File(context.cacheDir, "osmdroid")
        if (!cache.exists()) return 0L
        return cache.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun getImageCacheBytes(): Long {
        val cache = File(context.cacheDir, "image_cache")
        if (!cache.exists()) return 0L
        return cache.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearMapTileCache() {
        runCatching {
            val tiles = File(context.cacheDir, "osmdroid/tiles")
            if (tiles.exists()) tiles.deleteRecursively()
            tiles.mkdirs()
        }
    }

    fun clearImageCache() {
        runCatching {
            val loader = Coil.imageLoader(context)
            loader.memoryCache?.clear()
            val cacheDir = File(context.cacheDir, "image_cache")
            if (cacheDir.exists()) cacheDir.deleteRecursively()
        }
    }

    private fun extractExifMetadataFromUri(uri: Uri): Triple<Long?, Double?, Double?> {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                val parsedDate = dateStr?.let { parseExifDate(it) }
                val latLong = exif.latLong
                Triple(parsedDate, latLong?.getOrNull(0), latLong?.getOrNull(1))
            } ?: Triple(null, null, null)
        } catch (_: Exception) {
            Triple(null, null, null)
        }
    }

    private fun extractVideoMetadataFromUri(uri: Uri): Triple<Long?, Double?, Double?> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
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
                SimpleDateFormat(pattern, Locale.US).parse(value)?.time
            }.getOrNull()?.let { return it }
        }
        return null
    }

    private fun parseVideoIsoDate(value: String): Long? {
        val formats = listOf("yyyyMMdd'T'HHmmss.SSS'Z'", "yyyyMMdd'T'HHmmss'Z'")
        for (pattern in formats) {
            runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(value)?.time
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

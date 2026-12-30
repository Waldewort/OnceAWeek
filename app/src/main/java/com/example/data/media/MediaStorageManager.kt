package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.MediaKind
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ImportedMediaResult(
    val mediaType: String,
    val mediaFileName: String,
    val thumbFileName: String?,
    val sha256: String,
    val durationMs: Long
)

class MediaStorageManager(private val context: Context) {
    private val rootDir: File = File(context.filesDir, "media").apply { mkdirs() }
    private val photosDir: File = File(rootDir, "photos").apply { mkdirs() }
    private val videosDir: File = File(rootDir, "videos").apply { mkdirs() }
    private val thumbsDir: File = File(rootDir, "thumbs").apply { mkdirs() }
    private val avatarsDir: File = File(rootDir, "avatars").apply { mkdirs() }
    private val capturesDir: File = File(rootDir, "captures").apply { mkdirs() }

    private fun safeChild(base: File, fileName: String): File {
        val cleanName = fileName.substringAfterLast('/').substringAfterLast('\\')
        require(cleanName.isNotBlank() && !cleanName.contains("..")) { "Invalid media file name" }
        val resolved = File(base, cleanName).canonicalFile
        val baseCanonical = base.canonicalPath + File.separator
        require(resolved.path.startsWith(baseCanonical)) { "Path traversal blocked" }
        return resolved
    }

    fun getMediaFile(mediaType: String, fileName: String): File =
        if (mediaType == MediaKind.VIDEO) safeChild(videosDir, fileName)
        else safeChild(photosDir, fileName)

    fun getThumbFile(fileName: String): File = safeChild(thumbsDir, fileName)

    fun getAvatarFile(fileName: String): File = safeChild(avatarsDir, fileName)

    fun resolveAnyMediaFile(fileName: String): File? {
        val candidates = listOf(photosDir, videosDir, thumbsDir, avatarsDir)
        for (dir in candidates) {
            val f = runCatching { safeChild(dir, fileName) }.getOrNull() ?: continue
            if (f.exists() && f.isFile) return f
        }
        return null
    }

    fun createCameraCaptureUri(isVideo: Boolean): Pair<Uri, File> {
        val ext = if (isVideo) "mp4" else "jpg"
        val file = safeChild(capturesDir, "cap_${System.currentTimeMillis()}.$ext")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    suspend fun saveAvatarFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val fileName = "avatar_${System.currentTimeMillis()}.jpg"
        val target = safeChild(avatarsDir, fileName)
        val bitmap = decodeScaledBitmapFromUri(uri, 512) ?: error("Bild konnte nicht gelesen werden")
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        bitmap.recycle()
        fileName
    }

    suspend fun saveGroupCoverFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val fileName = "grpcover_${System.currentTimeMillis()}.jpg"
        val target = safeChild(avatarsDir, fileName)
        val bitmap = decodeScaledBitmapFromUri(uri, 720) ?: error("Bild konnte nicht gelesen werden")
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        bitmap.recycle()
        fileName
    }

    suspend fun importMediaFromUri(uri: Uri, hintIsVideo: Boolean? = null): ImportedMediaResult =
        withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isVideo = hintIsVideo ?: mime.startsWith("video/")
            val mediaType = if (isVideo) MediaKind.VIDEO else MediaKind.IMAGE
            val id = "m_${System.currentTimeMillis()}_${CryptoUtils.generateToken(4)}"

            if (isVideo) {
                val mediaFileName = "$id.mp4"
                val destFile = safeChild(videosDir, mediaFileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                } ?: error("Video konnte nicht geöffnet werden")

                val bytes = destFile.readBytes()
                val sha = CryptoUtils.sha256Hex(bytes)
                val (thumbName, durationMs) = extractVideoThumbnailAndDuration(destFile, "${id}_thumb.jpg")
                ImportedMediaResult(
                    mediaType = mediaType,
                    mediaFileName = mediaFileName,
                    thumbFileName = thumbName,
                    sha256 = sha,
                    durationMs = durationMs
                )
            } else {
                val mediaFileName = "$id.jpg"
                val destFile = safeChild(photosDir, mediaFileName)
                val decoded = decodeScaledBitmapFromUri(uri, 1600)
                    ?: error("Bild konnte nicht verarbeitet werden")
                val outStream = ByteArrayOutputStream()
                decoded.compress(Bitmap.CompressFormat.JPEG, 88, outStream)
                val compressedBytes = outStream.toByteArray()
                destFile.writeBytes(compressedBytes)

                val thumbFileName = "${id}_thumb.jpg"
                val thumbFile = safeChild(thumbsDir, thumbFileName)
                val thumbBitmap = scaleDown(decoded, 420)
                FileOutputStream(thumbFile).use { out ->
                    thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
                }
                if (thumbBitmap !== decoded) thumbBitmap.recycle()
                decoded.recycle()

                ImportedMediaResult(
                    mediaType = mediaType,
                    mediaFileName = mediaFileName,
                    thumbFileName = thumbFileName,
                    sha256 = CryptoUtils.sha256Hex(compressedBytes),
                    durationMs = 0L
                )
            }
        }

    suspend fun importMediaFromFile(file: File, isVideo: Boolean): ImportedMediaResult =
        withContext(Dispatchers.IO) {
            val uri = Uri.fromFile(file)
            val result = importMediaFromUri(uri, hintIsVideo = isVideo)
            runCatching { file.delete() }
            result
        }

    suspend fun saveSyncedBytes(
        mediaType: String,
        fileName: String,
        bytes: ByteArray,
        isThumbnail: Boolean = false
    ): File = withContext(Dispatchers.IO) {
        val target = when {
            isThumbnail -> safeChild(thumbsDir, fileName)
            mediaType == MediaKind.VIDEO -> safeChild(videosDir, fileName)
            else -> safeChild(photosDir, fileName)
        }
        target.writeBytes(bytes)
        target
    }

    suspend fun deletePostFiles(mediaType: String, mediaFileName: String, thumbFileName: String?) =
        withContext(Dispatchers.IO) {
            runCatching { getMediaFile(mediaType, mediaFileName).delete() }
            thumbFileName?.let { runCatching { getThumbFile(it).delete() } }
        }

    private fun extractVideoThumbnailAndDuration(videoFile: File, thumbFileName: String): Pair<String?, Long> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (frame != null) {
                val scaled = scaleDown(frame, 480)
                val thumbFile = safeChild(thumbsDir, thumbFileName)
                FileOutputStream(thumbFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                if (scaled !== frame) scaled.recycle()
                frame.recycle()
                thumbFileName to durationMs
            } else {
                null to durationMs
            }
        } catch (_: Exception) {
            null to 0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeScaledBitmapFromUri(uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val rotation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val rotated = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }
        return scaleDown(rotated, maxDim).also {
            if (it !== rotated) rotated.recycle()
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}

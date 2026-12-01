package com.example.data.media

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class CapturedImageInfo(
    val hasImageAttachment: Boolean,
    val privateImagePath: String?
)

/**
 * Handles private, app-internal storage of notification image attachments when Android and the
 * source messaging app explicitly expose an accessible Bitmap or image URI.
 * - Never writes to public MediaStore/Gallery
 * - Always protects private_media/ with .nomedia and canonical path validation
 * - Never claims recovery when a source app withholds image payloads
 */
class PrivateMediaStorage(private val context: Context) {

    private val mediaDir: File by lazy {
        File(context.filesDir, "private_media").apply {
            if (!exists()) mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) {
                runCatching { nomedia.createNewFile() }
            }
        }
    }

    @Suppress("DEPRECATION")
    suspend fun captureFromNotification(
        notification: Notification,
        contentHash: String
    ): CapturedImageInfo = withContext(Dispatchers.IO) {
        val extras = notification.extras ?: return@withContext CapturedImageInfo(false, null)

        var sourceBitmap: Bitmap? = null
        var indicatesImage = false

        // 1. Check BigPictureStyle EXTRA_PICTURE
        val extraPicture: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
        } else {
            extras.getParcelable(Notification.EXTRA_PICTURE)
        }
        if (extraPicture != null && !extraPicture.isRecycled) {
            sourceBitmap = extraPicture
            indicatesImage = true
        }

        // 2. Check MessagingStyle message bundles for image/* URIs
        if (sourceBitmap == null) {
            val messages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
            } else {
                extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.mapNotNull { it as? Bundle }?.toTypedArray()
            }
            if (!messages.isNullOrEmpty()) {
                for (msgBundle in messages.reversed()) {
                    val mimeType = msgBundle.getString("type").orEmpty()
                    if (mimeType.startsWith("image/", ignoreCase = true)) {
                        indicatesImage = true
                        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            msgBundle.getParcelable("uri", Uri::class.java)
                        } else {
                            msgBundle.getParcelable("uri")
                        }
                        if (uri != null) {
                            sourceBitmap = decodeSampledBitmapFromUri(uri, maxDimension = 1280)
                            if (sourceBitmap != null) break
                        }
                    }
                }
            }
        }

        // 3. Detect BigPictureStyle template hint if source app withheld image bytes
        if (!indicatesImage) {
            val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            if (template.contains("BigPictureStyle", ignoreCase = true)) {
                indicatesImage = true
            }
        }

        val bitmap = sourceBitmap
        if (bitmap == null) {
            return@withContext CapturedImageInfo(
                hasImageAttachment = indicatesImage,
                privateImagePath = null
            )
        }

        val savedPath = savePrivateWebp(bitmap, contentHash)
        // Only recycle if we decoded it ourselves from URI (not EXTRA_PICTURE owned by Notification)
        if (bitmap !== extraPicture && !bitmap.isRecycled) {
            bitmap.recycle()
        }

        CapturedImageInfo(
            hasImageAttachment = true,
            privateImagePath = savedPath
        )
    }

    private fun decodeSampledBitmapFromUri(uri: Uri, maxDimension: Int): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDimension * 2 ||
                (bounds.outHeight / sampleSize) > maxDimension * 2
            ) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun savePrivateWebp(bitmap: Bitmap, contentHash: String): String? {
        return runCatching {
            val safeName = contentHash.filter { it.isLetterOrDigit() }.take(32).ifBlank {
                System.currentTimeMillis().toString()
            }
            val outFile = File(mediaDir, "vault_$safeName.webp")
            val maxDim = 1280
            val w = bitmap.width
            val h = bitmap.height
            val scale = max(w, h).toFloat() / maxDim.toFloat()
            val scaledBitmap = if (scale > 1f) {
                val targetW = (w / scale).roundToInt().coerceAtLeast(1)
                val targetH = (h / scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            } else {
                bitmap
            }

            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }

            FileOutputStream(outFile).use { fos ->
                scaledBitmap.compress(format, 84, fos)
                fos.flush()
            }

            if (scaledBitmap !== bitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun loadPrivateBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        runCatching {
            val dirCanonical = mediaDir.canonicalFile
            val target = File(path).canonicalFile
            if (!target.path.startsWith(dirCanonical.path + File.separator)) {
                return@runCatching null
            }
            if (!target.exists() || !target.isFile) return@runCatching null
            BitmapFactory.decodeFile(target.absolutePath)
        }.getOrNull()
    }

    suspend fun deletePrivateFiles(paths: Iterable<String?>) = withContext(Dispatchers.IO) {
        val dirCanonical = runCatching { mediaDir.canonicalFile }.getOrNull() ?: return@withContext
        paths.forEach { path ->
            if (!path.isNullOrBlank()) {
                runCatching {
                    val target = File(path).canonicalFile
                    if (target.path.startsWith(dirCanonical.path + File.separator) && target.exists()) {
                        target.delete()
                    }
                }
            }
        }
    }
}

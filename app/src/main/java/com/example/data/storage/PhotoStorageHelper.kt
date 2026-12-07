package com.example.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object PhotoStorageHelper {

    private const val INVENTORY_PHOTOS_DIR = "inventory_photos"
    private const val CAMERA_TEMP_DIR = "camera_photos"
    private const val MAX_IMAGE_DIMENSION = 1600
    private const val JPEG_QUALITY = 88
    private const val STALE_TEMP_AGE_MS = 2L * 60L * 60L * 1000L // 2 hours

    fun getInventoryPhotosDir(context: Context): File =
        File(context.filesDir, INVENTORY_PHOTOS_DIR).apply { mkdirs() }

    fun getCameraTempDir(context: Context): File =
        File(context.cacheDir, CAMERA_TEMP_DIR).apply { mkdirs() }

    fun createCameraTempFile(context: Context): File {
        cleanupStaleTempFiles(context)
        val tempDir = getCameraTempDir(context)
        return File.createTempFile("photo_${System.currentTimeMillis()}_", ".jpg", tempDir)
    }

    fun deleteTempFileSafely(file: File?) {
        if (file == null) return
        try {
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    fun cleanupStaleTempFiles(context: Context) {
        try {
            val tempDir = File(context.cacheDir, CAMERA_TEMP_DIR)
            if (!tempDir.exists() || !tempDir.isDirectory) return
            val cutoff = System.currentTimeMillis() - STALE_TEMP_AGE_MS
            tempDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.length() == 0L || file.lastModified() < cutoff)) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun persistCameraPhoto(
        context: Context,
        tempFile: File?,
        tempUri: Uri?
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (tempFile != null && tempFile.exists() && tempFile.length() > 0L) {
                processAndSaveFromFile(context, tempFile)
            } else if (tempUri != null) {
                persistPickedPhoto(context, tempUri)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            deleteTempFileSafely(tempFile)
            cleanupStaleTempFiles(context)
        }
    }

    suspend fun persistPickedPhoto(
        context: Context,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        var tempCopy: File? = null
        try {
            val input = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
            tempCopy = File.createTempFile(
                "picker_${System.currentTimeMillis()}_",
                ".tmp",
                getCameraTempDir(context)
            )
            input.use { stream ->
                FileOutputStream(tempCopy).use { out ->
                    stream.copyTo(out)
                }
            }
            if (!tempCopy.exists() || tempCopy.length() == 0L) {
                return@withContext null
            }
            processAndSaveFromFile(context, tempCopy)
        } catch (_: Exception) {
            null
        } finally {
            deleteTempFileSafely(tempCopy)
        }
    }

    fun resolveInternalInventoryPhotoFile(context: Context, photoUri: String?): File? {
        val clean = photoUri?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("null", ignoreCase = true)
        } ?: return null

        val candidate = if (clean.startsWith("/")) {
            File(clean)
        } else {
            val parsed = runCatching { Uri.parse(clean) }.getOrNull() ?: return null
            if (!parsed.scheme.equals("file", ignoreCase = true)) return null
            val path = parsed.path ?: return null
            File(path)
        }

        return try {
            val photosRoot = getInventoryPhotosDir(context).canonicalPath + File.separator
            val candidatePath = candidate.canonicalPath
            if (candidatePath.startsWith(photosRoot)) candidate else null
        } catch (_: Exception) {
            null
        }
    }

    private fun processAndSaveFromFile(context: Context, sourceFile: File): String? {
        val destFile = File(getInventoryPhotosDir(context), "photo_${UUID.randomUUID()}.jpg")
        return try {
            val orientation = runCatching {
                ExifInterface(sourceFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOptions)

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                sourceFile.copyTo(destFile, overwrite = true)
                return Uri.fromFile(destFile).toString()
            }

            val maxDim = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (maxDim / (sampleSize * 2) >= MAX_IMAGE_DIMENSION) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decodedBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
            if (decodedBitmap == null) {
                sourceFile.copyTo(destFile, overwrite = true)
                return Uri.fromFile(destFile).toString()
            }

            val scaledBitmap = scaleDownIfNeeded(decodedBitmap, MAX_IMAGE_DIMENSION)
            if (scaledBitmap !== decodedBitmap) {
                decodedBitmap.recycle()
            }

            val orientedBitmap = applyExifOrientation(scaledBitmap, orientation)
            if (orientedBitmap !== scaledBitmap) {
                scaledBitmap.recycle()
            }

            try {
                FileOutputStream(destFile).use { out ->
                    val ok = orientedBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    if (!ok) {
                        throw IllegalStateException("Bitmap compression returned false")
                    }
                }
            } finally {
                orientedBitmap.recycle()
            }

            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            deleteTempFileSafely(destFile)
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension || longest <= 0) return bitmap

        val ratio = maxDimension.toFloat() / longest.toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }
}

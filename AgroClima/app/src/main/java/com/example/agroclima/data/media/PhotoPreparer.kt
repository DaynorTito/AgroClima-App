package com.example.agroclima.data.media

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.example.agroclima.data.work.PhotoFileStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

class PhotoPreparer(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val resolver: ContentResolver = context.applicationContext.contentResolver
    private val filesDirectory: File = context.applicationContext.filesDir

    suspend fun prepare(uri: Uri): File = withContext(ioDispatcher) {
        val mimeType = resolver.getType(uri)
        if (mimeType != null && mimeType !in SUPPORTED_MIME_TYPES) {
            throw PhotoPreparationException(PhotoPreparationError.UNSUPPORTED_TYPE)
        }

        val source = File.createTempFile("photo-source-", ".tmp", PhotoFileStore.createPendingDirectory(filesDirectory))
        var bitmap: Bitmap? = null
        var transformed: Bitmap? = null
        var scaled: Bitmap? = null
        var output: File? = null
        var completed = false
        try {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(source).use { destination -> input.copyTo(destination) }
            } ?: throw PhotoPreparationException(PhotoPreparationError.INVALID_IMAGE)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw PhotoPreparationException(PhotoPreparationError.INVALID_IMAGE)
            }

            val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
            val decoded = BitmapFactory.decodeFile(
                source.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: throw PhotoPreparationException(PhotoPreparationError.INVALID_IMAGE)
            bitmap = decoded
            val oriented = applyOrientation(decoded, source)
            transformed = oriented
            val resized = resizeToMaximum(oriented, MAX_SIDE_PIXELS)
            scaled = resized
            val preparedFile = File(
                PhotoFileStore.createPendingDirectory(filesDirectory),
                "photo-${UUID.randomUUID()}.jpg"
            )
            output = preparedFile
            encodeWithinLimit(resized, preparedFile)
            completed = true
            preparedFile
        } finally {
            if (!completed) output?.let(::deleteTemporaryFile)
            deleteTemporaryFile(source)
            if (scaled !== transformed) scaled?.recycle()
            if (transformed !== bitmap) transformed?.recycle()
            bitmap?.recycle()
        }
    }

    private fun calculateSampleSize(width: Int, height: Int): Int {
        var sampleSize = 1
        while (maxOf(width, height) / sampleSize > MAX_SIDE_PIXELS * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun applyOrientation(bitmap: Bitmap, file: File): Bitmap {
        val orientation = ExifInterface(file).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun resizeToMaximum(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longestSide = maxOf(bitmap.width, bitmap.height)
        if (longestSide <= maxSide) return bitmap
        val scale = maxSide.toFloat() / longestSide
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun encodeWithinLimit(bitmap: Bitmap, output: File) {
        var current = bitmap
        var ownsCurrent = false
        try {
            while (true) {
                for (quality in JPEG_QUALITIES) {
                    val bytes = ByteArrayOutputStream().use { buffer ->
                        if (!current.compress(Bitmap.CompressFormat.JPEG, quality, buffer)) {
                            throw IOException("The prepared photo could not be encoded as JPEG.")
                        }
                        buffer.toByteArray()
                    }
                    if (bytes.size <= MAX_FILE_BYTES) {
                        FileOutputStream(output).use { it.write(bytes) }
                        return
                    }
                }
                val nextWidth = (current.width * RESIZE_FACTOR).toInt()
                val nextHeight = (current.height * RESIZE_FACTOR).toInt()
                if (nextWidth < 1 || nextHeight < 1) {
                    throw PhotoPreparationException(PhotoPreparationError.TOO_LARGE)
                }
                val smaller = Bitmap.createScaledBitmap(current, nextWidth, nextHeight, true)
                if (ownsCurrent) current.recycle()
                current = smaller
                ownsCurrent = true
            }
        } finally {
            if (ownsCurrent) current.recycle()
        }
    }

    private fun deleteTemporaryFile(file: File) {
        if (file.exists() && !file.delete()) {
            Log.e(TAG, "A temporary photo file could not be removed.")
        }
    }

    private companion object {
        const val TAG = "AgroClimaPhotoPreparer"
        const val MAX_SIDE_PIXELS = 1600
        const val MAX_FILE_BYTES = 5 * 1024 * 1024
        const val RESIZE_FACTOR = 0.85
        val JPEG_QUALITIES = (85 downTo 60 step 5).toList()
        val SUPPORTED_MIME_TYPES = setOf("image/jpeg", "image/jpg", "image/png")
    }
}

enum class PhotoPreparationError {
    UNSUPPORTED_TYPE,
    INVALID_IMAGE,
    TOO_LARGE,
    LIMIT_REACHED
}

class PhotoPreparationException(
    val reason: PhotoPreparationError
) : IOException(reason.name)

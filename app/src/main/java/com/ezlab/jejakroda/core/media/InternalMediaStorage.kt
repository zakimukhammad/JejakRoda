package com.ezlab.jejakroda.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.domain.model.MediaAttachment
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import com.ezlab.jejakroda.domain.repository.MediaStorageRepository
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class InternalMediaStorage(
    private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val dateTimeProvider: DateTimeProvider,
    private val logger: AppLogger
) : MediaStorageRepository {

    private val mediaRootDir: File
        get() = File(context.filesDir, MEDIA_ROOT_FOLDER).apply { if (!exists()) mkdirs() }

    private val tempCameraDir: File
        get() = File(context.cacheDir, CAMERA_TEMP_FOLDER).apply { if (!exists()) mkdirs() }

    fun createTempCameraUri(): Uri {
        val tempFile = File(tempCameraDir, "capture_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    override suspend fun saveCompressedImage(
        sourceUriString: String,
        vehicleId: String,
        ownerType: MediaOwnerType,
        ownerId: String
    ): AppResult<MediaAttachment> = withContext(dispatchers.io) {
        try {
            val uri = Uri.parse(sourceUriString)
            val orientation = readExifOrientation(uri)
            val decoded = decodeSampledBitmap(uri, MAX_EDGE_PX)
                ?: return@withContext AppResult.Error(
                    AppError.Storage("Gagal membaca file gambar yang dipilih.")
                )

            val oriented = applyOrientation(decoded, orientation)
            val scaled = downscaleIfNeeded(oriented, MAX_EDGE_PX)
            if (oriented !== decoded) decoded.recycle()
            if (scaled !== oriented) oriented.recycle()

            val bytes = ByteArrayOutputStream().use { baos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
                scaled.recycle()
                baos.toByteArray()
            }

            val attachmentId = UUID.randomUUID().toString()
            val subFolder = ownerType.toSubFolder()
            val relativePath = "$subFolder/$attachmentId.jpg"
            val targetFile = File(mediaRootDir, relativePath)
            targetFile.parentFile?.mkdirs()

            FileOutputStream(targetFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }

            val sha256 = computeSha256(bytes)
            AppResult.Success(
                MediaAttachment(
                    id = attachmentId,
                    vehicleId = vehicleId,
                    ownerType = ownerType,
                    ownerId = ownerId,
                    relativePath = relativePath,
                    mimeType = "image/jpeg",
                    fileSizeBytes = targetFile.length(),
                    sha256Hash = sha256,
                    createdAt = dateTimeProvider.nowMillis()
                )
            )
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal mengompresi/menyimpan gambar", t)
            AppResult.Error(AppError.Storage("Gagal memproses foto. Pastikan ruang penyimpanan cukup."))
        }
    }

    override suspend fun deletePhysicalFile(relativePath: String) = withContext(dispatchers.io) {
        runCatching {
            val file = File(mediaRootDir, relativePath)
            if (file.exists()) file.delete()
        }.onFailure {
            logger.w(TAG, "Gagal menghapus file media: $relativePath", it)
        }
        Unit
    }

    override fun resolveAbsolutePath(relativePath: String): String {
        return File(mediaRootDir, relativePath).absolutePath
    }

    private fun readExifOrientation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun decodeSampledBitmap(uri: Uri, maxEdge: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOptions)
        }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

        val longest = max(boundsOptions.outWidth, boundsOptions.outHeight)
        var sampleSize = 1
        while (longest / (sampleSize * 2) >= maxEdge) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        }
    }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val newWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun computeSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun MediaOwnerType.toSubFolder(): String = when (this) {
        MediaOwnerType.VEHICLE_PHOTO -> "vehicles"
        MediaOwnerType.ODOMETER_PHOTO -> "odometer"
        MediaOwnerType.SERVICE_RECEIPT,
        MediaOwnerType.SERVICE_CONDITION,
        MediaOwnerType.SERVICE_OTHER -> "services"
        MediaOwnerType.DOCUMENT_PHOTO -> "documents"
        MediaOwnerType.CHECKLIST_PHOTO -> "checklists"
        MediaOwnerType.EXPENSE_RECEIPT -> "expenses"
    }

    companion object {
        private const val TAG = "InternalMediaStorage"
        private const val MEDIA_ROOT_FOLDER = "media"
        private const val CAMERA_TEMP_FOLDER = "camera_temp"
        private const val MAX_EDGE_PX = 1600
        private const val JPEG_QUALITY = 80
    }
}

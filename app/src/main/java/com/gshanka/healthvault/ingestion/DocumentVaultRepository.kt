package com.gshanka.healthvault.ingestion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.gshanka.healthvault.data.local.dao.MedicalRecordDao
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicalRecordCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class PreparedDocument(
    val title: String,
    val localFilePath: String,
    val mimeType: String,
    val extractedOcrText: String?,
    val suggestedRecordDateEpoch: Long?,
)

@Singleton
class DocumentVaultRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val medicalRecordDao: MedicalRecordDao,
) {
    private val vaultDir = File(context.filesDir, "vault_docs")
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun prepareDocuments(uris: List<Uri>): List<PreparedDocument> =
        withContext(Dispatchers.IO) {
            val prepared = mutableListOf<PreparedDocument>()
            try {
                for (uri in uris) {
                    prepared += prepareDocument(uri)
                }
                prepared
            } catch (error: Throwable) {
                prepared.forEach { deleteVaultFile(it.localFilePath) }
                throw error
            }
        }

    suspend fun saveDocuments(
        documents: List<PreparedDocument>,
        memberId: Long,
        category: MedicalRecordCategory,
        recordDateEpoch: Long,
    ) = withContext(Dispatchers.IO) {
        val createdAt = System.currentTimeMillis()
        medicalRecordDao.insertAll(
            documents.map { document ->
                MedicalRecord(
                    memberId = memberId,
                    title = document.title,
                    category = category,
                    recordDateEpoch = recordDateEpoch,
                    doctorOrHospitalName = null,
                    extractedOcrText = document.extractedOcrText,
                    localFilePath = document.localFilePath,
                    mimeType = document.mimeType,
                    createdAt = createdAt,
                )
            }
        )
    }

    fun discardDocuments(documents: List<PreparedDocument>) {
        documents.forEach { deleteVaultFile(it.localFilePath) }
    }

    private suspend fun prepareDocument(uri: Uri): PreparedDocument {
        val mimeType = resolveMimeType(uri)
        val displayName = queryDisplayName(uri)
        return when {
            mimeType == PDF_MIME_TYPE -> preparePdf(uri, displayName)
            mimeType != null && mimeType.startsWith("image/") -> prepareImage(uri, displayName)
            else -> throw IOException("Unsupported document type: ${mimeType ?: "unknown"}")
        }
    }

    private suspend fun preparePdf(uri: Uri, displayName: String?): PreparedDocument {
        val target = File(vaultDir, "${UUID.randomUUID()}.pdf")
        try {
            copyToVault(uri, target)
            val ocrText = extractPdfText(target)
            return PreparedDocument(
                title = displayName ?: target.name,
                localFilePath = target.absolutePath,
                mimeType = PDF_MIME_TYPE,
                extractedOcrText = ocrText.ifBlank { null },
                suggestedRecordDateEpoch = RecordDateSuggester.suggestRecordDateEpoch(ocrText),
            )
        } catch (error: Throwable) {
            target.delete()
            throw error
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun prepareImage(uri: Uri, displayName: String?): PreparedDocument {
        val target = File(vaultDir, "${UUID.randomUUID()}.webp")
        try {
            val decoded = decodeBoundedBitmap(uri)
            val oriented = applyExifOrientation(uri, decoded)
            val scaled = scaleToMaxWidth(oriented, MAX_IMAGE_WIDTH)
            FileOutputStream(target).use { output ->
                if (!scaled.compress(Bitmap.CompressFormat.WEBP, IMAGE_QUALITY, output)) {
                    throw IOException("WebP compression failed")
                }
            }
            if (scaled !== oriented) oriented.recycle()
            if (oriented !== decoded) decoded.recycle()
            if (scaled !== oriented) scaled.recycle()
            val ocrText = recognize(InputImage.fromFilePath(context, Uri.fromFile(target)))
            return PreparedDocument(
                title = displayName ?: target.name,
                localFilePath = target.absolutePath,
                mimeType = "image/webp",
                extractedOcrText = ocrText.ifBlank { null },
                suggestedRecordDateEpoch = RecordDateSuggester.suggestRecordDateEpoch(ocrText),
            )
        } catch (error: Throwable) {
            target.delete()
            throw error
        }
    }

    private fun copyToVault(uri: Uri, target: File) {
        vaultDir.mkdirs()
        val temp = File(vaultDir, ".${UUID.randomUUID()}.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open content URI: $uri")
            input.use { source ->
                FileOutputStream(temp).use { output -> source.copyTo(output) }
            }
            if (!temp.renameTo(target)) {
                throw IOException("Cannot move imported file into vault storage")
            }
        } catch (error: Throwable) {
            temp.delete()
            throw error
        }
    }

    private fun decodeBoundedBitmap(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri)
            ?: throw IOException("Cannot open content URI: $uri")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDimension = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDimension / (sampleSize * 2) >= DECODE_MAX_DIMENSION) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decodeStream = resolver.openInputStream(uri)
            ?: throw IOException("Cannot open content URI: $uri")
        return decodeStream.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Cannot decode image: $uri")
    }

    private fun applyExifOrientation(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.postRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(-90f)
        }
        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleToMaxWidth(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap
        val ratio = maxWidth.toFloat() / bitmap.width
        val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, maxWidth, targetHeight, true)
    }

    private suspend fun extractPdfText(file: File): String = withContext(Dispatchers.IO) {
        val text = StringBuilder()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                for (index in 0 until renderer.pageCount) {
                    val page = renderer.openPage(index)
                    try {
                        val bitmap = Bitmap.createBitmap(
                            (page.width * PDF_RENDER_SCALE).toInt().coerceAtLeast(1),
                            (page.height * PDF_RENDER_SCALE).toInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888,
                        )
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        val pageText = recognize(InputImage.fromBitmap(bitmap, 0))
                        bitmap.recycle()
                        if (text.isNotEmpty()) text.append('\n')
                        text.append(pageText)
                    } finally {
                        page.close()
                    }
                }
            }
        }
        text.toString()
    }

    private suspend fun recognize(image: InputImage): String =
        textRecognizer.process(image).await().text

    private fun resolveMimeType(uri: Uri): String? {
        val resolverType = context.contentResolver.getType(uri)
        if (!resolverType.isNullOrBlank() && resolverType != "application/octet-stream") {
            return resolverType
        }
        val fileName = queryDisplayName(uri) ?: uri.lastPathSegment.orEmpty()
        val extension = fileName.substringAfterLast('.', "")
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())
    }

    private fun queryDisplayName(uri: Uri): String? {
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        ) ?: return null
        cursor.use {
            if (it.moveToFirst() && !it.isNull(0)) return it.getString(0)
        }
        return null
    }

    private fun deleteVaultFile(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        if (file.canonicalFile.parentFile == vaultDir.canonicalFile) {
            file.delete()
        }
    }

    private companion object {
        const val PDF_MIME_TYPE = "application/pdf"
        const val MAX_IMAGE_WIDTH = 1600
        const val IMAGE_QUALITY = 80
        const val DECODE_MAX_DIMENSION = 2048
        const val PDF_RENDER_SCALE = 2f
    }
}

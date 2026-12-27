package com.gshanka.healthvault.summary

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.gshanka.healthvault.data.local.entity.FamilyMember
import com.gshanka.healthvault.data.local.entity.MedicalRecord
import com.gshanka.healthvault.data.local.entity.MedicationSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DoctorSummaryPdfGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun generatePdf(
        member: FamilyMember,
        medications: List<MedicationSchedule>,
        records: List<MedicalRecord>,
    ): File = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        val writer = PdfPageWriter(document)
        writer.title("Doctor Summary - ${member.name}")
        DoctorSummaryContent.buildSections(member, medications, records).forEach { section ->
            writer.sectionTitle(section.title)
            section.lines.forEach { line -> writer.body(line) }
        }
        writer.finish()

        val directory = File(context.filesDir, "vault_docs").apply { mkdirs() }
        val file = File(directory, "doctor-summary-${UUID.randomUUID()}.pdf")
        try {
            FileOutputStream(file).use { output -> document.writeTo(output) }
        } finally {
            document.close()
        }
        file
    }

    fun createShareIntent(pdfFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile,
        )
        return Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Doctor summary")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private class PdfPageWriter(private val document: PdfDocument) {
        private var page: PdfDocument.Page? = null
        private var pageNumber = 0
        private var y = MARGIN.toFloat()

        private val titlePaint = textPaint(TITLE_TEXT_SIZE, bold = true)
        private val sectionPaint = textPaint(SECTION_TEXT_SIZE, bold = true)
        private val bodyPaint = textPaint(BODY_TEXT_SIZE, bold = false)

        fun title(text: String) {
            drawWrapped(text, titlePaint)
            y += SECTION_GAP
        }

        fun sectionTitle(text: String) {
            y += SECTION_GAP
            drawWrapped(text, sectionPaint)
            y += SMALL_GAP
        }

        fun body(text: String) {
            drawWrapped(text, bodyPaint)
        }

        fun finish() {
            page?.let { document.finishPage(it) }
        }

        private fun drawWrapped(text: String, paint: Paint) {
            wrapText(text, paint).forEach { segment ->
                val lineHeight = paint.textSize * LINE_SPACING
                ensureSpace(lineHeight)
                canvas().drawText(segment, MARGIN.toFloat(), y + paint.textSize, paint)
                y += lineHeight
            }
        }

        private fun wrapText(text: String, paint: Paint): List<String> {
            if (text.isEmpty()) return listOf("")
            val maxWidth = A4_WIDTH - 2 * MARGIN
            val lines = mutableListOf<String>()
            var current = ""
            text.split(' ').forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (current.isEmpty() || paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    lines += current
                    current = word
                }
            }
            if (current.isNotEmpty()) lines += current
            return lines
        }

        private fun ensureSpace(height: Float) {
            val currentPage = page
            if (currentPage != null && y + height > A4_HEIGHT - MARGIN) {
                document.finishPage(currentPage)
                page = null
            }
            canvas()
        }

        private fun canvas(): Canvas {
            val currentPage = page ?: startNewPage()
            return currentPage.canvas
        }

        private fun startNewPage(): PdfDocument.Page {
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNumber).create()
            y = MARGIN.toFloat()
            return document.startPage(info).also { page = it }
        }

        private fun textPaint(size: Float, bold: Boolean): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                color = Color.BLACK
                if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

        private companion object {
            const val A4_WIDTH = 595
            const val A4_HEIGHT = 842
            const val MARGIN = 40
            const val TITLE_TEXT_SIZE = 22f
            const val SECTION_TEXT_SIZE = 15f
            const val BODY_TEXT_SIZE = 11f
            const val LINE_SPACING = 1.4f
            const val SECTION_GAP = 10f
            const val SMALL_GAP = 4f
        }
    }
}

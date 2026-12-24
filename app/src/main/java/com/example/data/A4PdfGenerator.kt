package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real A4-size PDF study sheets (595 x 842 pt) directly on-device using Android's PdfDocument API.
 */
object A4PdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun generateStudyPdf(
        context: Context,
        title: String,
        subject: String,
        chapter: String,
        topic: String,
        shortSummary: String,
        chapterNotes: String,
        definitions: List<String>,
        formulas: List<String>,
        importantPoints: List<String>,
        mcqs: List<AiMcqDraft>
    ): Result<File> {
        val doc = PdfDocument()
        return try {
            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = MARGIN

            val primaryColor = Color.parseColor("#1E3A8A")
            val amberBg = Color.parseColor("#FEF3C7")
            val amberBorder = Color.parseColor("#D97706")
            val bodyColor = Color.parseColor("#1F2937")
            val mutedColor = Color.parseColor("#6B7280")

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DBEAFE")
                textSize = 10.5f
            }
            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bodyColor
                textSize = 10.5f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bodyColor
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 9f
            }

            fun drawFooter() {
                canvas.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, footerPaint.apply { strokeWidth = 0.6f })
                canvas.drawText("LIFE EDUCATION • Bihar Board Class 10 Revision PDF", MARGIN, PAGE_HEIGHT - 20f, footerPaint)
                canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN - 45f, PAGE_HEIGHT - 20f, footerPaint)
            }

            fun newPage() {
                drawFooter()
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
            }

            fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
                val lines = mutableListOf<String>()
                text.split("\n").forEach { paragraph ->
                    if (paragraph.isBlank()) {
                        lines.add("")
                        return@forEach
                    }
                    val words = paragraph.split(" ")
                    var current = StringBuilder()
                    for (word in words) {
                        val candidate = if (current.isEmpty()) word else "$current $word"
                        if (paint.measureText(candidate) <= maxWidth) {
                            current = StringBuilder(candidate)
                        } else {
                            if (current.isNotEmpty()) lines.add(current.toString())
                            current = StringBuilder(word)
                        }
                    }
                    if (current.isNotEmpty()) lines.add(current.toString())
                }
                return lines
            }

            fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 15f, xOffset: Float = 0f) {
                wrapText(text, paint, CONTENT_WIDTH - xOffset).forEach { line ->
                    if (y > PAGE_HEIGHT - 55f) newPage()
                    canvas.drawText(line, MARGIN + xOffset, y, paint)
                    y += lineHeight
                }
            }

            fun drawSectionTitle(label: String) {
                if (y > PAGE_HEIGHT - 90f) newPage()
                y += 10f
                canvas.drawText(label, MARGIN, y, headingPaint)
                y += 5f
                val lineP = Paint().apply { color = primaryColor; strokeWidth = 1.2f }
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, lineP)
                y += 16f
            }

            // Header Banner
            val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f)
            canvas.drawRoundRect(headerRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor })
            canvas.drawText("LIFE EDUCATION — STUDENT HUBS", MARGIN + 16f, y + 22f, subPaint)
            canvas.drawText(title.take(44), MARGIN + 16f, y + 44f, titlePaint)
            canvas.drawText("$subject • $chapter • $topic".take(76), MARGIN + 16f, y + 60f, subPaint)
            y += 88f

            if (shortSummary.isNotBlank()) {
                drawSectionTitle("संक्षिप्त सारांश (Summary)")
                drawWrapped(shortSummary, bodyPaint)
            }

            if (definitions.isNotEmpty() || formulas.isNotEmpty()) {
                if (y > PAGE_HEIGHT - 120f) newPage()
                y += 6f
                val boxStart = y
                val defLines = definitions.flatMap { wrapText("• $it", bodyPaint, CONTENT_WIDTH - 24f) }
                val formLines = formulas.flatMap { wrapText("⇒ $it", boldPaint, CONTENT_WIDTH - 24f) }
                val estHeight = 28f + (defLines.size + formLines.size) * 15f + 12f
                val boxRect = RectF(MARGIN, boxStart, PAGE_WIDTH - MARGIN, (boxStart + estHeight).coerceAtMost(PAGE_HEIGHT - 55f))
                canvas.drawRoundRect(boxRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = amberBg })
                canvas.drawRoundRect(boxRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = amberBorder; style = Paint.Style.STROKE; strokeWidth = 1.2f
                })
                y += 18f
                canvas.drawText("महत्वपूर्ण परिभाषाएँ एवं सूत्र", MARGIN + 12f, y, boldPaint)
                y += 16f
                defLines.forEach { line ->
                    if (y > PAGE_HEIGHT - 55f) newPage()
                    canvas.drawText(line, MARGIN + 12f, y, bodyPaint); y += 15f
                }
                formLines.forEach { line ->
                    if (y > PAGE_HEIGHT - 55f) newPage()
                    canvas.drawText(line, MARGIN + 12f, y, boldPaint); y += 15f
                }
                y += 12f
            }

            if (importantPoints.isNotEmpty()) {
                drawSectionTitle("मुख्य बिंदु (Important Points)")
                importantPoints.forEachIndexed { idx, pt ->
                    drawWrapped("${idx + 1}. $pt", bodyPaint)
                }
            }

            if (chapterNotes.isNotBlank()) {
                drawSectionTitle("अध्याय नोट्स (Detailed Notes)")
                drawWrapped(chapterNotes, bodyPaint)
            }

            val approvedMcqs = mcqs.filter { it.approved }
            if (approvedMcqs.isNotEmpty()) {
                drawSectionTitle("अभ्यास प्रश्न (Approved MCQs)")
                approvedMcqs.forEachIndexed { idx, mcq ->
                    if (y > PAGE_HEIGHT - 110f) newPage()
                    drawWrapped("Q${idx + 1}. ${mcq.question}", boldPaint)
                    mcq.options.forEachIndexed { optIdx, opt ->
                        val mark = ('A' + optIdx)
                        drawWrapped("   $mark) $opt", bodyPaint, 14f, 6f)
                    }
                    val ansLetter = ('A' + mcq.correctIndex.coerceIn(0, 3))
                    drawWrapped("   सही उत्तर: $ansLetter — ${mcq.explanation}", footerPaint, 13f, 6f)
                    y += 6f
                }
            }

            drawFooter()
            doc.finishPage(page)

            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "study_sheet" }
            val outFile = File(pdfDir, "${safeName}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            doc.close()
        }
    }

    fun shareOrOpenPdf(context: Context, pdfFile: File, shareTitle: String): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, shareTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, shareTitle))
                Result.success(Unit)
            } catch (e2: Exception) {
                Result.failure(e2)
            }
        }
    }
}

package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.ExamBundle
import com.example.data.model.ExamQuestionType
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates crisp RTL Arabic PDF exams using Android PdfDocument + StaticLayout
 * with bundled Cairo/Tajawal fonts so Arabic letters connect and align properly.
 */
object ArabicPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 at 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()

    fun generateExamPdf(
        context: Context,
        exam: ExamBundle,
        includeAnswerKey: Boolean = true,
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeName = exam.topic.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(24).ifBlank { "exam" }
        val file = File(dir, "saboorty_${safeName}_${System.currentTimeMillis()}.pdf")

        val titleFont = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
        val bodyFont = ResourcesCompat.getFont(context, R.font.tajawal) ?: Typeface.DEFAULT

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 77, 100) }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(224, 142, 38) }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(190, 208, 212)
            strokeWidth = 1f
        }
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 249, 250)
            style = Paint.Style.FILL
        }

        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = titleFont
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 242, 244)
            textSize = 11.5f
            typeface = bodyFont
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 77, 100)
            textSize = 14f
            typeface = titleFont
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 40, 48)
            textSize = 12f
            typeface = bodyFont
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(85, 108, 118)
            textSize = 10.5f
            typeface = bodyFont
        }

        fun drawRtlText(text: String, paint: TextPaint, xOffset: Float = 0f): Float {
            val width = (CONTENT_WIDTH - xOffset).toInt().coerceAtLeast(100)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2f, 1.15f)
                .setIncludePad(true)
                .build()
            canvas.save()
            canvas.translate(MARGIN, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun newPage() {
            // Footer
            val footer = "سبورتي — صفحة $pageNumber"
            val fl = StaticLayout.Builder.obtain(footer, 0, footer.length, mutedPaint, CONTENT_WIDTH)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .build()
            canvas.save()
            canvas.translate(MARGIN, PAGE_HEIGHT - 32f)
            fl.draw(canvas)
            canvas.restore()

            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 48f) {
                newPage()
            }
        }

        // Top Banner
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 68f), 12f, 12f, headerPaint)
        canvas.drawRect(MARGIN, y + 62f, PAGE_WIDTH - MARGIN, y + 68f, accentPaint)
        val bannerSavedY = y
        y += 10f
        drawRtlText("امتحان سبورتي — ${exam.topic}", headerTextPaint, xOffset = 14f)
        y += 28f
        drawRtlText("المرحلة: ${exam.gradeLabel}   |   إجمالي الدرجات: ${exam.questions.sumOf { it.points }} درجة", subHeaderPaint, xOffset = 14f)
        y = bannerSavedY + 82f

        // Student info box
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 36f), 8f, 8f, boxPaint)
        y += 8f
        drawRtlText("اسم الطالب: ..............................    التاريخ: .... / .... / ........    الدرجة: ...... / ${exam.questions.sumOf { it.points }}", mutedPaint, xOffset = 12f)
        y += 38f

        // Questions
        val grouped = exam.questions.groupBy { it.type }
        listOf(ExamQuestionType.MCQ, ExamQuestionType.TRUE_FALSE, ExamQuestionType.ESSAY).forEach { type ->
            val list = grouped[type].orEmpty()
            if (list.isEmpty()) return@forEach

            ensureSpace(55f)
            val secTitle = when (type) {
                ExamQuestionType.MCQ -> "أولاً: اختر الإجابة الصحيحة"
                ExamQuestionType.TRUE_FALSE -> "ثانياً: ضع علامة (✓) أو (✗)"
                ExamQuestionType.ESSAY -> "ثالثاً: الأسئلة المقالية"
            }
            y += drawRtlText(secTitle, sectionPaint) + 8f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 10f

            list.forEachIndexed { idx, q ->
                val estimated = when (q.type) {
                    ExamQuestionType.MCQ -> 95f
                    ExamQuestionType.TRUE_FALSE -> 60f
                    ExamQuestionType.ESSAY -> 110f
                }
                ensureSpace(estimated)
                y += drawRtlText("${idx + 1}) ${q.question}  (${q.points} درجة)", bodyPaint) + 6f

                when (q.type) {
                    ExamQuestionType.MCQ -> {
                        q.options.forEachIndexed { oIdx, opt ->
                            val letter = listOf("أ", "ب", "ج", "د").getOrElse(oIdx) { "${oIdx + 1}" }
                            y += drawRtlText("   ○  ($letter) $opt", bodyPaint, xOffset = 10f) + 3f
                        }
                    }
                    ExamQuestionType.TRUE_FALSE -> {
                        y += drawRtlText("   (   ) صح          (   ) غلط", bodyPaint, xOffset = 10f) + 4f
                    }
                    ExamQuestionType.ESSAY -> {
                        repeat(3) {
                            y += 20f
                            canvas.drawLine(MARGIN + 10f, y, PAGE_WIDTH - MARGIN - 10f, y, linePaint)
                        }
                    }
                }
                y += 10f
            }
            y += 8f
        }

        // Answer key page
        if (includeAnswerKey && exam.questions.isNotEmpty()) {
            newPage()
            y += drawRtlText("نموذج الإجابات وشرح الأخطاء (سبورتي)", headerTextPaint.apply {
                color = Color.rgb(14, 77, 100)
            }) + 10f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, accentPaint)
            y += 14f

            exam.questions.forEachIndexed { idx, q ->
                ensureSpace(75f)
                y += drawRtlText("${idx + 1}) الإجابة الصحيحة: ${q.correctAnswer}", sectionPaint.apply { textSize = 12f }) + 3f
                y += drawRtlText("الشرح: ${q.explanation}", mutedPaint, xOffset = 8f) + 10f
            }
        }

        // Last footer
        val footer = "سبورتي — صفحة $pageNumber"
        val fl = StaticLayout.Builder.obtain(footer, 0, footer.length, mutedPaint, CONTENT_WIDTH)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .build()
        canvas.save()
        canvas.translate(MARGIN, PAGE_HEIGHT - 32f)
        fl.draw(canvas)
        canvas.restore()

        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "امتحان سبورتي")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملف الامتحان PDF"))
    }

    fun printPdf(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}

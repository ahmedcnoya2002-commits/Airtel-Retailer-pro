package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportAndShareCsv(
        context: Context,
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): Result<Unit> = runCatching {
        val safeName = title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val file = File(reportsDir(context), "${safeName}.csv")
        val content = buildString {
            appendLine(headers.joinToString(",") { escapeCsv(it) })
            rows.forEach { row ->
                appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
        file.writeText(content, Charsets.UTF_8)
        shareFile(context, file, "text/csv", "Share Excel/CSV Report — $title")
    }

    fun exportAndSharePdf(
        context: Context,
        title: String,
        subtitle: String,
        lines: List<String>,
    ): Result<Unit> = runCatching {
        val safeName = title.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val file = File(reportsDir(context), "${safeName}.pdf")
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val headerPaint = Paint().apply {
            color = Color.rgb(217, 4, 41)
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(255, 229, 233)
            textSize = 11f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(23, 28, 38)
            textSize = 11f
            isAntiAlias = true
        }
        val footPaint = Paint().apply {
            color = Color.rgb(107, 114, 128)
            textSize = 9f
            isAntiAlias = true
        }

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        var pageNum = 1
        var y = 112f
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        fun drawHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerPaint)
            canvas.drawText("Airtel Retailer Pro — $title", 28f, 38f, titlePaint)
            canvas.drawText("$subtitle · Generated $timestamp (Demo Data)", 28f, 60f, subPaint)
        }

        fun drawFooter() {
            canvas.drawText(
                "Independent demonstration platform — not affiliated with Airtel Malawi. Page $pageNum",
                28f,
                pageHeight - 24f,
                footPaint,
            )
        }

        drawHeader()

        lines.forEach { rawLine ->
            if (y > pageHeight - 54f) {
                drawFooter()
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawHeader()
                y = 112f
            }
            val truncated = if (rawLine.length > 86) rawLine.take(83) + "..." else rawLine
            canvas.drawText(truncated, 28f, y, bodyPaint)
            y += 18f
        }

        drawFooter()
        pdf.finishPage(page)

        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        shareFile(context, file, "application/pdf", "Share PDF Report — $title")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}

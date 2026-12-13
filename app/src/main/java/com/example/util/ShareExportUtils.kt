package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.ui.theme.NanaThemeTemplate
import java.io.File
import java.io.FileOutputStream

data class ShareExportPayload(
    val title: String,
    val subtitle: String,
    val sections: List<ShareSection>
)

data class ShareSection(
    val heading: String,
    val lines: List<String>,
    val isPrivate: Boolean = false
)

object ShareExportUtils {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun formatPayloadAsText(payload: ShareExportPayload): String {
        val sb = StringBuilder()
        sb.appendLine("✨ ${payload.title} ✨")
        sb.appendLine(payload.subtitle)
        sb.appendLine("────────────────────")
        payload.sections.forEach { sec ->
            if (sec.lines.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("🌸 ${sec.heading}")
                sec.lines.forEach { sb.appendLine("  • $it") }
            }
        }
        sb.appendLine()
        sb.appendLine("NanaDay • Rencanakan Harimu, Rangkai Ceritamu.")
        return sb.toString()
    }

    fun renderPreviewBitmap(payload: ShareExportPayload, theme: NanaThemeTemplate): Bitmap {
        val width = 1080
        val lineCount = payload.sections.sumOf { it.lines.size + 2 }.coerceAtLeast(6)
        val height = (480 + lineCount * 54).coerceIn(960, 2400)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.background.toArgb() }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Soft decorative header blob
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.primaryContainer.toArgb() }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, 270f), 44f, 44f, headerPaint)

        // Accent pill
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.primary.toArgb() }
        canvas.drawRoundRect(RectF(88f, 84f, 280f, 134f), 25f, 25f, accentPaint)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${theme.badgeEmoji} NanaDay", 110f, 119f, badgeTextPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onBackground.toArgb()
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(payload.title.take(32), 88f, 198f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onSurfaceMuted.toArgb()
            textSize = 28f
        }
        canvas.drawText(payload.subtitle.take(52), 88f, 240f, subPaint)

        // Content card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.surface.toArgb() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.outline.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val cardRect = RectF(48f, 300f, width - 48f, height - 110f)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primary.toArgb()
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onBackground.toArgb()
            textSize = 29f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondary.toArgb()
        }

        var y = 370f
        payload.sections.forEach { sec ->
            if (sec.lines.isNotEmpty() && y < height - 170f) {
                canvas.drawText(sec.heading.take(40), 92f, y, secPaint)
                y += 46f
                sec.lines.forEach { line ->
                    if (y < height - 140f) {
                        canvas.drawCircle(104f, y - 10f, 8f, dotPaint)
                        canvas.drawText(line.take(56), 128f, y, itemPaint)
                        y += 46f
                    }
                }
                y += 18f
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onSurfaceMuted.toArgb()
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "NanaDay • Rencanakan Harimu, Rangkai Ceritamu.",
            width / 2f,
            height - 50f,
            footerPaint
        )
        return bmp
    }

    fun shareBitmapAsPng(context: Context, bmp: Bitmap, filePrefix: String, chooserTitle: String) {
        val file = saveBitmapToCache(context, bmp, "${filePrefix}.png")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun saveBitmapToDownloads(context: Context, bmp: Bitmap, fileName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NanaDay")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                } != null
            } else {
                val dir = File(context.filesDir, "exports").apply { mkdirs() }
                FileOutputStream(File(dir, "$fileName.png")).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun createPdfFile(context: Context, payload: ShareExportPayload, theme: NanaThemeTemplate, fileName: String): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = theme.background.toArgb() }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.primaryContainer.toArgb() }
        canvas.drawRoundRect(RectF(28f, 28f, 567f, 130f), 20f, 20f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onBackground.toArgb()
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${theme.badgeEmoji} ${payload.title}", 48f, 74f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onSurfaceMuted.toArgb()
            textSize = 12f
        }
        canvas.drawText(payload.subtitle, 48f, 100f, subPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.surface.toArgb() }
        canvas.drawRoundRect(RectF(28f, 148f, 567f, 790f), 18f, 18f, cardPaint)

        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primary.toArgb()
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onBackground.toArgb()
            textSize = 12f
        }

        var y = 182f
        payload.sections.forEach { sec ->
            if (sec.lines.isNotEmpty() && y < 760f) {
                canvas.drawText(sec.heading, 48f, y, secPaint)
                y += 22f
                sec.lines.forEach { line ->
                    if (y < 770f) {
                        canvas.drawText("• ${line.take(78)}", 58f, y, linePaint)
                        y += 20f
                    }
                }
                y += 12f
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.onSurfaceMuted.toArgb()
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("NanaDay • Rencanakan Harimu, Rangkai Ceritamu.", 297.5f, 818f, footerPaint)

        doc.finishPage(page)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun sharePdf(context: Context, pdfFile: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun savePdfToDownloads(context: Context, pdfFile: File, fileName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "$fileName.pdf")
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "Download/NanaDay")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { out ->
                        pdfFile.inputStream().use { input -> input.copyTo(out) }
                    }
                } != null
            } else {
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    pdfFile.inputStream().use { input ->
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

    fun shareJsonFile(context: Context, jsonContent: String, fileName: String, chooserTitle: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.json")
        file.writeText(jsonContent)
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, jsonContent)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun saveBitmapToCache(context: Context, bmp: Bitmap, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }
}

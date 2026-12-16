package com.example.data.io

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

data class ImportedScriptResult(
    val title: String,
    val content: String,
    val sourceFormat: String
)

object DocumentImportExportManager {

    suspend fun importDocument(context: Context, uri: Uri): Result<ImportedScriptResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = resolveFileName(context, uri)
                val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
                val lowerName = fileName.lowercase()
                val title = fileName.substringBeforeLast('.').ifBlank { "Imported Script" }

                context.contentResolver.openInputStream(uri)?.use { input ->
                    when {
                        lowerName.endsWith(".docx") || mimeType.contains("wordprocessingml") -> {
                            val text = extractDocxText(input)
                            if (text.isBlank()) error("No readable text found inside this DOCX file.")
                            ImportedScriptResult(title, text, "DOCX")
                        }
                        lowerName.endsWith(".pdf") || mimeType.contains("pdf") -> {
                            val bytes = input.readBytes()
                            val text = extractPdfText(bytes)
                            if (text.isBlank()) {
                                error("Could not extract selectable text from this PDF (it may be scanned or encrypted).")
                            }
                            ImportedScriptResult(title, text, "PDF")
                        }
                        else -> {
                            val text = input.bufferedReader(StandardCharsets.UTF_8).readText().trim()
                            if (text.isBlank()) error("This text file appears to be empty.")
                            ImportedScriptResult(title, text, "TXT")
                        }
                    }
                } ?: error("Unable to open the selected file.")
            }
        }

    suspend fun exportTxt(context: Context, uri: Uri, title: String, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    val payload = buildString {
                        if (title.isNotBlank()) {
                            append(title.trim())
                            append("\n")
                            append("=".repeat(title.trim().length.coerceAtMost(48)))
                            append("\n\n")
                        }
                        append(content)
                    }
                    output.write(payload.toByteArray(StandardCharsets.UTF_8))
                    output.flush()
                } ?: error("Unable to write to destination file.")
            }
        }

    suspend fun exportPdf(context: Context, uri: Uri, title: String, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pdfDocument = PdfDocument()
                val pageWidth = 595 // A4 points
                val pageHeight = 842
                val marginHorizontal = 48f
                val marginTop = 56f
                val marginBottom = 56f
                val usableWidth = (pageWidth - marginHorizontal * 2).toInt()
                val usableHeight = (pageHeight - marginTop - marginBottom).toInt()

                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 20f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 13f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 10f
                }

                val bodyLayout = StaticLayout.Builder.obtain(
                    content.ifBlank { " " },
                    0,
                    content.ifBlank { " " }.length,
                    bodyPaint,
                    usableWidth
                )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(4f, 1.3f)
                    .setIncludePad(true)
                    .build()

                var currentLine = 0
                var pageNumber = 1
                val totalLines = bodyLayout.lineCount

                while (currentLine < totalLines || pageNumber == 1) {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas

                    var yOffset = marginTop
                    if (pageNumber == 1 && title.isNotBlank()) {
                        canvas.drawText(title.take(64), marginHorizontal, yOffset + 18f, titlePaint)
                        yOffset += 38f
                        val dividerPaint = Paint().apply {
                            color = Color.rgb(245, 158, 11)
                            strokeWidth = 2f
                        }
                        canvas.drawLine(marginHorizontal, yOffset - 10f, pageWidth - marginHorizontal, yOffset - 10f, dividerPaint)
                        yOffset += 8f
                    }

                    val availableForBody = (pageHeight - marginBottom - yOffset).toInt().coerceAtLeast(100)
                    val startTop = if (currentLine < totalLines) bodyLayout.getLineTop(currentLine) else 0

                    var endLine = currentLine
                    while (endLine < totalLines) {
                        val lineBottom = bodyLayout.getLineBottom(endLine)
                        if (lineBottom - startTop > availableForBody && endLine > currentLine) {
                            break
                        }
                        endLine++
                    }

                    canvas.save()
                    canvas.translate(marginHorizontal, yOffset)
                    canvas.clipRect(0, 0, usableWidth, availableForBody)
                    canvas.translate(0f, -startTop.toFloat())
                    bodyLayout.draw(canvas)
                    canvas.restore()

                    canvas.drawText(
                        "TelePrompt — Page $pageNumber",
                        marginHorizontal,
                        pageHeight - 24f,
                        footerPaint
                    )

                    pdfDocument.finishPage(page)
                    currentLine = endLine
                    pageNumber++
                    if (currentLine >= totalLines) break
                }

                context.contentResolver.openOutputStream(uri)?.use { out ->
                    pdfDocument.writeTo(out)
                    out.flush()
                } ?: error("Unable to write PDF file.")
                pdfDocument.close()
            }
        }

    suspend fun writeRawText(context: Context, uri: Uri, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(text.toByteArray(StandardCharsets.UTF_8))
                    output.flush()
                } ?: error("Unable to write backup file.")
            }
        }

    suspend fun readRawText(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(StandardCharsets.UTF_8).readText()
                } ?: error("Unable to read backup file.")
            }
        }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        return cursor.getString(idx) ?: "Imported Script"
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Imported Script"
    }

    private fun extractDocxText(inputStream: InputStream): String {
        val result = StringBuilder()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val parser = Xml.newPullParser()
                    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    parser.setInput(zis, "UTF-8")

                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        when (eventType) {
                            XmlPullParser.START_TAG -> {
                                when (parser.name) {
                                    "w:t" -> {
                                        val text = parser.nextText()
                                        result.append(text)
                                    }
                                    "w:tab" -> result.append("    ")
                                    "w:br", "w:cr" -> result.append("\n")
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                if (parser.name == "w:p") {
                                    result.append("\n")
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                    break
                }
                entry = zis.nextEntry
            }
        }
        return result.toString()
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * Lightweight offline PDF text extractor supporting uncompressed and FlateDecode content streams.
     */
    private fun extractPdfText(pdfBytes: ByteArray): String {
        val rawLatin = String(pdfBytes, StandardCharsets.ISO_8859_1)
        val extracted = StringBuilder()

        // Extract directly visible BT..ET blocks first
        extractTextFromPdfContentStream(rawLatin, extracted)

        // Locate stream ... endstream blocks and attempt FlateDecode decompression
        var searchIdx = 0
        while (true) {
            val streamStart = rawLatin.indexOf("stream", searchIdx)
            if (streamStart == -1) break
            var dataStart = streamStart + 6
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\n'.code.toByte()) dataStart++

            val streamEnd = rawLatin.indexOf("endstream", dataStart)
            if (streamEnd == -1) break

            val streamLength = (streamEnd - dataStart).coerceAtLeast(0)
            if (streamLength in 4..4_000_000) {
                val inflated = tryInflate(pdfBytes, dataStart, streamLength)
                if (inflated != null) {
                    val decoded = String(inflated, StandardCharsets.ISO_8859_1)
                    if (decoded.contains("BT") && (decoded.contains("Tj") || decoded.contains("TJ"))) {
                        extractTextFromPdfContentStream(decoded, extracted)
                    }
                }
            }
            searchIdx = streamEnd + 9
        }

        return extracted.toString()
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun tryInflate(source: ByteArray, offset: Int, length: Int): ByteArray? {
        return runCatching {
            val inflater = Inflater()
            inflater.setInput(source, offset, length)
            val buffer = ByteArray(4096)
            val out = ByteArrayOutputStream()
            var loops = 0
            while (!inflater.finished() && loops < 1000) {
                val count = inflater.inflate(buffer)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buffer, 0, count)
                }
                loops++
            }
            inflater.end()
            out.toByteArray().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun extractTextFromPdfContentStream(stream: String, target: StringBuilder) {
        val btRegex = Regex("BT(.*?)ET", setOf(RegexOption.DOT_MATCHES_ALL))
        val tjRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)\\s*Tj")
        val tjArrayRegex = Regex("\\[(.*?)\\]\\s*TJ", setOf(RegexOption.DOT_MATCHES_ALL))
        val innerParenRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)")

        btRegex.findAll(stream).forEach { blockMatch ->
            val block = blockMatch.groupValues[1]
            val lineBuilder = StringBuilder()

            tjRegex.findAll(block).forEach { match ->
                lineBuilder.append(unescapePdfLiteral(match.groupValues[1]))
            }
            tjArrayRegex.findAll(block).forEach { arrMatch ->
                innerParenRegex.findAll(arrMatch.groupValues[1]).forEach { part ->
                    lineBuilder.append(unescapePdfLiteral(part.groupValues[1]))
                }
            }

            val cleaned = lineBuilder.toString().trim()
            if (cleaned.isNotEmpty() && cleaned.any { it.isLetterOrDigit() }) {
                target.append(cleaned).append("\n")
            }
        }
    }

    private fun unescapePdfLiteral(raw: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '(', ')', '\\' -> sb.append(next)
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}

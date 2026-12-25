package com.example.pipeline

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.domain.model.ExtractedDocument
import com.example.domain.model.SourcePage
import com.example.util.BackupExporter
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.util.UUID
import java.util.zip.ZipInputStream

sealed class ExtractionOutcome {
    data class Success(val document: ExtractedDocument) : ExtractionOutcome()
    data class PasswordRequired(val fileName: String, val message: String) : ExtractionOutcome()
    data class Error(val message: String) : ExtractionOutcome()
}

class DocumentExtractor(private val context: Context) {

    companion object {
        const val MAX_FILE_SIZE_BYTES = 50L * 1024L * 1024L // 50 MB safety cap
        const val MAX_PDF_PAGES = 150
        private const val LOW_TEXT_CHAR_THRESHOLD = 45
    }

    suspend fun extractFromUri(uri: Uri, pdfPassword: String? = null): ExtractionOutcome =
        withContext(Dispatchers.IO) {
            val fileMeta = queryFileMeta(uri)
            val fileName = fileMeta.first
            val mimeType = fileMeta.second
            val reportedSize = fileMeta.third

            if (reportedSize > MAX_FILE_SIZE_BYTES) {
                return@withContext ExtractionOutcome.Error(
                    "حجم الملف يتجاوز الحد المسموح به محلياً (50 MB). يرجى تقسيم الدرس إلى أجزاء أصغر."
                )
            }

            val ext = fileName.substringAfterLast('.', "").lowercase()
            val tempFile = copyUriToTempFile(uri, ext.ifEmpty { "bin" })
                ?: return@withContext ExtractionOutcome.Error("تعذر فتح الملف المحدد أو قراءة محتواه.")

            try {
                val actualSize = tempFile.length()
                if (actualSize == 0L) {
                    return@withContext ExtractionOutcome.Error("الملف فارغ ولا يحتوي على بيانات قابلة للقراءة.")
                }
                if (actualSize > MAX_FILE_SIZE_BYTES) {
                    return@withContext ExtractionOutcome.Error(
                        "حجم الملف يتجاوز الحد الآمن للمعالجة المحلية (50 MB)."
                    )
                }

                when {
                    ext == "pdf" || mimeType == "application/pdf" ->
                        extractPdf(tempFile, fileName, actualSize, pdfPassword)

                    ext == "txt" || ext == "md" || mimeType.startsWith("text/") ->
                        extractTxt(tempFile, fileName, mimeType.ifEmpty { "text/plain" }, actualSize)

                    ext == "docx" || mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ->
                        extractDocx(tempFile, fileName, actualSize)

                    ext == "pptx" || mimeType == "application/vnd.openxmlformats-officedocument.presentationml.presentation" ->
                        extractPptx(tempFile, fileName, actualSize)

                    ext in listOf("html", "htm") || mimeType == "text/html" ->
                        extractHtml(tempFile, fileName, actualSize)

                    ext in listOf("csv", "tsv") || mimeType == "text/csv" || mimeType == "text/tab-separated-values" ->
                        extractDelimited(tempFile, fileName, if (ext == "tsv" || mimeType == "text/tab-separated-values") "\t" else ",", actualSize)

                    ext in listOf("srt", "vtt") ->
                        extractSubtitles(tempFile, fileName, actualSize)

                    ext in listOf("jpg", "jpeg", "png", "webp") || mimeType.startsWith("image/") ->
                        ExtractionOutcome.Success(
                            ExtractedDocument(
                                id = UUID.randomUUID().toString(),
                                fileName = fileName,
                                mimeType = mimeType.ifEmpty { "image/*" },
                                formatLabel = ext.uppercase().ifEmpty { "IMAGE" },
                                fileSizeBytes = actualSize,
                                pages = listOf(SourcePage(1, "", isLowTextWarning = true)),
                                detectedSections = emptyList(),
                                lowTextPageNumbers = listOf(1),
                                detectedLanguage = "ar",
                                warningMessage = "تم اختيار صورة درس. محرك OCR المحلي (Tesseract) غير مضمّن في هذه النسخة الأساسية للحفاظ على حجم APK؛ يرجى استخدام ملف PDF نصي أو TXT/DOCX/PPTX/HTML/SRT أو لصق النص مباشرة.",
                                isImageOnly = true
                            )
                        )

                    else -> ExtractionOutcome.Error(
                        "صيغة الملف غير مدعومة حالياً ($ext). الصيغ المدعومة: PDF، TXT، MD، DOCX، PPTX، HTML، CSV، TSV، SRT، VTT."
                    )
                }
            } catch (e: Exception) {
                ExtractionOutcome.Error("تعذر استخراج النص من الملف: ${e.localizedMessage ?: "خطأ غير متوقع"}")
            } finally {
                // Privacy rule: delete temporary copied file immediately after extraction
                runCatching { tempFile.delete() }
            }
        }

    suspend fun extractFromMultipleUris(uris: List<Uri>): ExtractionOutcome = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext ExtractionOutcome.Error("لم يتم اختيار أي ملف.")
        if (uris.size == 1) return@withContext extractFromUri(uris.first())

        val combinedPages = mutableListOf<SourcePage>()
        val combinedSections = mutableListOf<String>()
        val combinedLowText = mutableListOf<Int>()
        val warnings = mutableListOf<String>()
        var totalSize = 0L
        var pageOffset = 0
        var successCount = 0

        for (uri in uris.take(10)) {
            when (val res = extractFromUri(uri)) {
                is ExtractionOutcome.Success -> {
                    val doc = res.document
                    successCount++
                    totalSize += doc.fileSizeBytes
                    doc.pages.forEach { p ->
                        val newPageNum = pageOffset + p.pageNumber
                        combinedPages.add(
                            p.copy(
                                pageNumber = newPageNum,
                                sectionTitle = p.sectionTitle ?: doc.fileName.substringBeforeLast('.')
                            )
                        )
                        if (p.isLowTextWarning) combinedLowText.add(newPageNum)
                    }
                    combinedSections.add(doc.fileName.substringBeforeLast('.'))
                    combinedSections.addAll(doc.detectedSections)
                    doc.warningMessage?.let { warnings.add("${doc.fileName}: $it") }
                    pageOffset += doc.pageCount
                }
                is ExtractionOutcome.PasswordRequired -> warnings.add("${res.fileName}: محمي بكلمة مرور وتم تجاوزه.")
                is ExtractionOutcome.Error -> warnings.add(res.message)
            }
        }

        if (successCount == 0 || combinedPages.isEmpty()) {
            return@withContext ExtractionOutcome.Error(
                warnings.firstOrNull() ?: "تعذر قراءة أي ملف من الملفات المختارة."
            )
        }

        val allText = combinedPages.joinToString("\n") { it.rawText }
        ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = "درس مدمج ($successCount ملفات)",
                mimeType = "multipart/mixed",
                formatLabel = "MULTI ($successCount)",
                fileSizeBytes = totalSize,
                pages = combinedPages,
                detectedSections = combinedSections.distinct().take(24),
                lowTextPageNumbers = combinedLowText,
                detectedLanguage = TextCleanerAndChunker.detectLanguage(allText),
                warningMessage = warnings.joinToString(" | ").ifBlank { null },
                isImageOnly = allText.isBlank() && combinedLowText.isNotEmpty()
            )
        )
    }

    fun extractFromPastedText(rawText: String, title: String = "درس ملصق"): ExtractionOutcome {
        val cleaned = rawText.trim()
        if (cleaned.length < 20) {
            return ExtractionOutcome.Error("يرجى لصق نص درس أطول قليلاً (20 حرفاً على الأقل) لتوليد بطاقات مفيدة.")
        }
        val sections = TextCleanerAndChunker.splitIntoLogicalPages(cleaned)
        val pages = sections.mapIndexed { idx, text ->
            val heading = TextCleanerAndChunker.detectFirstHeading(text)
            SourcePage(
                pageNumber = idx + 1,
                rawText = text,
                sectionTitle = heading,
                isLowTextWarning = false
            )
        }
        val docTitle = title.trim().ifEmpty { "درس ملصق" }
        val detectedSections = pages.mapNotNull { it.sectionTitle }.distinct()
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = "$docTitle.txt",
                mimeType = "text/plain",
                formatLabel = "TEXT",
                fileSizeBytes = cleaned.toByteArray(Charsets.UTF_8).size.toLong(),
                pages = pages,
                detectedSections = detectedSections,
                lowTextPageNumbers = emptyList(),
                detectedLanguage = TextCleanerAndChunker.detectLanguage(cleaned)
            )
        )
    }

    private fun extractPdf(
        file: File,
        fileName: String,
        sizeBytes: Long,
        password: String?
    ): ExtractionOutcome {
        var document: PDDocument? = null
        return try {
            val memSetting = MemoryUsageSetting.setupTempFileOnly()
            document = if (password.isNullOrEmpty()) {
                PDDocument.load(file, memSetting)
            } else {
                PDDocument.load(file, password, memSetting)
            }
            val totalPages = document.numberOfPages
            if (totalPages == 0) {
                return ExtractionOutcome.Error("ملف PDF لا يحتوي على أي صفحات.")
            }
            val maxPages = dynamicMaxPdfPages()
            val pagesToProcess = minOf(totalPages, maxPages)
            val stripper = PDFTextStripper().apply {
                sortByPosition = true
            }
            val pages = mutableListOf<SourcePage>()
            val lowTextPages = mutableListOf<Int>()

            for (pageIdx in 1..pagesToProcess) {
                stripper.startPage = pageIdx
                stripper.endPage = pageIdx
                val text = TextCleanerAndChunker.normalizeRawPage(stripper.getText(document) ?: "")
                val isLowText = text.length < LOW_TEXT_CHAR_THRESHOLD
                if (isLowText) lowTextPages.add(pageIdx)
                pages.add(
                    SourcePage(
                        pageNumber = pageIdx,
                        rawText = text,
                        sectionTitle = TextCleanerAndChunker.detectFirstHeading(text),
                        isLowTextWarning = isLowText
                    )
                )
            }

            val cleanedPages = TextCleanerAndChunker.removeRepeatedHeadersFooters(pages)
            val allText = cleanedPages.joinToString("\n") { it.rawText }
            val detectedSections = cleanedPages.mapNotNull { it.sectionTitle }.distinct()
            val warning = buildString {
                if (totalPages > maxPages) {
                    append("تمت قراءة أول $maxPages صفحة من أصل $totalPages للحفاظ على الذاكرة. ")
                }
                if (lowTextPages.isNotEmpty()) {
                    append("تم رصد ${lowTextPages.size} صفحة ذات نص قليل أو مصوّرة (قد تحتاج OCR محلي).")
                }
            }.trim().ifEmpty { null }

            ExtractionOutcome.Success(
                ExtractedDocument(
                    id = UUID.randomUUID().toString(),
                    fileName = fileName,
                    mimeType = "application/pdf",
                    formatLabel = "PDF",
                    fileSizeBytes = sizeBytes,
                    pages = cleanedPages,
                    detectedSections = detectedSections,
                    lowTextPageNumbers = lowTextPages,
                    detectedLanguage = TextCleanerAndChunker.detectLanguage(allText),
                    warningMessage = warning,
                    isImageOnly = allText.isBlank() && lowTextPages.isNotEmpty()
                )
            )
        } catch (_: InvalidPasswordException) {
            ExtractionOutcome.PasswordRequired(
                fileName = fileName,
                message = "ملف PDF محمي بكلمة مرور. أدخل كلمة المرور للمتابعة."
            )
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("password", ignoreCase = true) || msg.contains("encrypt", ignoreCase = true)) {
                ExtractionOutcome.PasswordRequired(
                    fileName = fileName,
                    message = "ملف PDF محمي بكلمة مرور. أدخل كلمة المرور للمتابعة."
                )
            } else {
                ExtractionOutcome.Error("تعذر قراءة ملف PDF: ${e.localizedMessage ?: "تلف محتمل في الملف"}")
            }
        } finally {
            runCatching { document?.close() }
        }
    }

    private fun extractTxt(
        file: File,
        fileName: String,
        mimeType: String,
        sizeBytes: Long
    ): ExtractionOutcome {
        val raw = readTextSmartEncoding(file).removePrefix("\uFEFF")
        val normalized = TextCleanerAndChunker.normalizeRawPage(raw)
        if (normalized.isBlank()) {
            return ExtractionOutcome.Error("ملف TXT فارغ أو لا يحتوي على نص قابل للاستخراج.")
        }
        val logicalPages = TextCleanerAndChunker.splitIntoLogicalPages(normalized)
        val pages = logicalPages.mapIndexed { idx, chunk ->
            SourcePage(
                pageNumber = idx + 1,
                rawText = chunk,
                sectionTitle = TextCleanerAndChunker.detectFirstHeading(chunk),
                isLowTextWarning = false
            )
        }
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                mimeType = mimeType,
                formatLabel = "TXT",
                fileSizeBytes = sizeBytes,
                pages = pages,
                detectedSections = pages.mapNotNull { it.sectionTitle }.distinct(),
                lowTextPageNumbers = emptyList(),
                detectedLanguage = TextCleanerAndChunker.detectLanguage(normalized)
            )
        )
    }

    private fun extractDocx(file: File, fileName: String, sizeBytes: Long): ExtractionOutcome {
        var documentXmlBytes: ByteArray? = null
        var footnotesXmlBytes: ByteArray? = null
        var wasTruncated = false
        ZipInputStream(file.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "word/document.xml" -> {
                        val (bytes, trunc) = readEntryLimited(zis, 15 * 1024 * 1024)
                        documentXmlBytes = bytes
                        if (trunc) wasTruncated = true
                    }
                    "word/footnotes.xml" -> {
                        val (bytes, _) = readEntryLimited(zis, 4 * 1024 * 1024)
                        footnotesXmlBytes = bytes
                    }
                }
                entry = zis.nextEntry
            }
        }
        val bytes = documentXmlBytes
            ?: return ExtractionOutcome.Error("تعذر العثور على محتوى DOCX داخل الملف.")
        val mainText = parseOpenXmlParagraphs(bytes, textTag = "t", paragraphTag = "p")
        val footnoteText = footnotesXmlBytes?.let {
            runCatching { parseOpenXmlParagraphs(it, textTag = "t", paragraphTag = "p") }.getOrNull()
        }.orEmpty()
        val extractedText = listOf(mainText, footnoteText).filter { it.isNotBlank() }.joinToString("\n\n")
        if (extractedText.isBlank()) {
            return ExtractionOutcome.Error("ملف DOCX لا يحتوي على نص قابل للاستخراج.")
        }
        val logicalPages = TextCleanerAndChunker.splitIntoLogicalPages(extractedText)
        val pages = logicalPages.mapIndexed { idx, text ->
            SourcePage(
                pageNumber = idx + 1,
                rawText = text,
                sectionTitle = TextCleanerAndChunker.detectFirstHeading(text)
            )
        }
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                formatLabel = "DOCX",
                fileSizeBytes = sizeBytes,
                pages = pages,
                detectedSections = pages.mapNotNull { it.sectionTitle }.distinct(),
                lowTextPageNumbers = emptyList(),
                detectedLanguage = TextCleanerAndChunker.detectLanguage(extractedText),
                warningMessage = if (wasTruncated) "ملف DOCX ضخم جداً؛ تمت قراءة الجزء الأول منه للحفاظ على الذاكرة." else null
            )
        )
    }

    private fun extractPptx(file: File, fileName: String, sizeBytes: Long): ExtractionOutcome {
        val slides = mutableMapOf<Int, String>()
        val notes = mutableMapOf<Int, String>()
        val slideRegex = Regex("^ppt/slides/slide(\\d+)\\.xml$")
        val notesRegex = Regex("^ppt/notesSlides/notesSlide(\\d+)\\.xml$")
        ZipInputStream(file.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val slideMatch = slideRegex.matchEntire(entry.name)
                val noteMatch = notesRegex.matchEntire(entry.name)
                when {
                    slideMatch != null -> {
                        val num = slideMatch.groupValues[1].toIntOrNull() ?: 0
                        val (bytes, _) = readEntryLimited(zis, 5 * 1024 * 1024)
                        slides[num] = TextCleanerAndChunker.normalizeRawPage(
                            parseOpenXmlParagraphs(bytes, textTag = "t", paragraphTag = "p")
                        )
                    }
                    noteMatch != null -> {
                        val num = noteMatch.groupValues[1].toIntOrNull() ?: 0
                        val (bytes, _) = readEntryLimited(zis, 2 * 1024 * 1024)
                        val noteText = TextCleanerAndChunker.normalizeRawPage(
                            parseOpenXmlParagraphs(bytes, textTag = "t", paragraphTag = "p")
                        )
                        if (noteText.length > 10) notes[num] = noteText
                    }
                }
                entry = zis.nextEntry
            }
        }
        if (slides.isEmpty()) {
            return ExtractionOutcome.Error("تعذر العثور على شرائح داخل ملف PPTX.")
        }
        val sortedNums = slides.keys.sorted()
        val lowTextSlides = mutableListOf<Int>()
        val pages = sortedNums.map { num ->
            val slideBody = slides[num].orEmpty()
            val noteBody = notes[num]?.let { "\nملاحظات المحاضر: $it" }.orEmpty()
            val combined = (slideBody + noteBody).trim()
            val isLow = combined.length < 20
            if (isLow) lowTextSlides.add(num)
            SourcePage(
                pageNumber = num,
                rawText = combined,
                sectionTitle = TextCleanerAndChunker.detectFirstHeading(slideBody),
                isLowTextWarning = isLow
            )
        }
        val allText = pages.joinToString("\n") { it.rawText }
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                formatLabel = "PPTX",
                fileSizeBytes = sizeBytes,
                pages = pages,
                detectedSections = pages.mapNotNull { it.sectionTitle }.distinct(),
                lowTextPageNumbers = lowTextSlides,
                detectedLanguage = TextCleanerAndChunker.detectLanguage(allText),
                warningMessage = if (lowTextSlides.isNotEmpty()) {
                    "بعض الشرائح (${lowTextSlides.size}) تحتوي على صور فقط أو نص قليل."
                } else null
            )
        )
    }

    private fun extractHtml(file: File, fileName: String, sizeBytes: Long): ExtractionOutcome {
        val raw = readTextSmartEncoding(file)
        val stripped = stripHtmlToText(raw)
        val normalized = TextCleanerAndChunker.normalizeRawPage(stripped)
        if (normalized.length < 20) return ExtractionOutcome.Error("ملف HTML لا يحتوي على نص تعليمي كافٍ.")
        val logicalPages = TextCleanerAndChunker.splitIntoLogicalPages(normalized)
        val pages = logicalPages.mapIndexed { idx, text ->
            SourcePage(idx + 1, text, TextCleanerAndChunker.detectFirstHeading(text))
        }
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                mimeType = "text/html",
                formatLabel = "HTML",
                fileSizeBytes = sizeBytes,
                pages = pages,
                detectedSections = pages.mapNotNull { it.sectionTitle }.distinct(),
                lowTextPageNumbers = emptyList(),
                detectedLanguage = TextCleanerAndChunker.detectLanguage(normalized)
            )
        )
    }

    private fun extractDelimited(file: File, fileName: String, sep: String, sizeBytes: Long): ExtractionOutcome {
        val raw = readTextSmartEncoding(file).removePrefix("\uFEFF")
        val sepChar = if (sep == "\t") '\t' else ','
        val rows = BackupExporter.parseDelimitedRecords(raw, sepChar).filter { r -> r.any { it.isNotBlank() } }
        if (rows.isEmpty()) return ExtractionOutcome.Error("الملف الجدولي فارغ.")
        val formatted = rows.mapIndexedNotNull { idx, rawCols ->
            val cols = rawCols.map { it.trim() }
            if (cols.size >= 2) {
                val isHeader = idx == 0 && cols[0].lowercase() in setOf("front", "question", "السؤال", "term")
                if (isHeader) null else "س: ${cols[0]}\nج: ${cols[1]}"
            } else cols.firstOrNull()?.takeIf { it.isNotEmpty() }
        }.joinToString("\n\n")
        if (formatted.isBlank()) return ExtractionOutcome.Error("تعذر استخراج صفوف صالحة من الملف الجدولي.")
        val logicalPages = TextCleanerAndChunker.splitIntoLogicalPages(formatted)
        val pages = logicalPages.mapIndexed { idx, text -> SourcePage(idx + 1, text, "جدول بيانات") }
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                mimeType = if (sep == "\t") "text/tab-separated-values" else "text/csv",
                formatLabel = if (sep == "\t") "TSV" else "CSV",
                fileSizeBytes = sizeBytes,
                pages = pages,
                detectedSections = listOf("جدول بيانات"),
                lowTextPageNumbers = emptyList(),
                detectedLanguage = TextCleanerAndChunker.detectLanguage(formatted)
            )
        )
    }

    private fun extractSubtitles(file: File, fileName: String, sizeBytes: Long): ExtractionOutcome {
        val raw = readTextSmartEncoding(file).removePrefix("\uFEFF")
        val cleaned = raw.lines()
            .map { it.trim() }
            .filterNot { line ->
                line.isEmpty() ||
                    line == "WEBVTT" ||
                    line.matches(Regex("^\\d+$")) ||
                    line.contains("-->")
            }
            .joinToString(" ")
            .replace(Regex("<[^>]+>"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.length < 20) return ExtractionOutcome.Error("ملف الترجمة/التفريغ لا يحتوي على نص كافٍ.")
        val logicalPages = TextCleanerAndChunker.splitIntoLogicalPages(cleaned)
        val pages = logicalPages.mapIndexed { idx, text -> SourcePage(idx + 1, text, "تفريغ محاضرة") }
        return ExtractionOutcome.Success(
            ExtractedDocument(
                id = UUID.randomUUID().toString(),
                fileName = fileName,
                mimeType = "text/plain",
                formatLabel = "TRANSCRIPT",
                fileSizeBytes = sizeBytes,
                pages = pages,
                detectedSections = listOf("تفريغ محاضرة"),
                lowTextPageNumbers = emptyList(),
                detectedLanguage = TextCleanerAndChunker.detectLanguage(cleaned)
            )
        )
    }

    private fun readTextSmartEncoding(file: File): String {
        val bytes = file.readBytes()
        val utf8 = bytes.toString(Charsets.UTF_8)
        val replacementCount = utf8.count { it == '\uFFFD' }
        return if (replacementCount > 2) {
            runCatching { bytes.toString(Charset.forName("windows-1256")) }.getOrDefault(utf8)
        } else utf8
    }

    private fun parseOpenXmlParagraphs(bytes: ByteArray, textTag: String, paragraphTag: String): String {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        val output = StringBuilder()
        val currentParagraph = StringBuilder()
        var inText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val localName = parser.name
                    if (localName == textTag) {
                        inText = true
                    } else if (localName == "tab" || localName == "tc") {
                        currentParagraph.append(" | ")
                    } else if (localName == "br") {
                        currentParagraph.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inText) {
                        currentParagraph.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    val localName = parser.name
                    if (localName == textTag) {
                        inText = false
                    } else if (localName == paragraphTag) {
                        val line = currentParagraph.toString().trim().trim('|').trim()
                        if (line.isNotEmpty()) {
                            output.append(line).append('\n')
                        }
                        currentParagraph.clear()
                    }
                }
            }
            event = parser.next()
        }
        return TextCleanerAndChunker.normalizeRawPage(output.toString())
    }

    private fun readEntryLimited(zis: ZipInputStream, maxBytes: Int): Pair<ByteArray, Boolean> {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        var truncated = false
        while (true) {
            val read = zis.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                truncated = true
                break
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray() to truncated
    }

    private fun queryFileMeta(uri: Uri): Triple<String, String, Long> {
        var name = "lesson_file"
        var size = -1L
        val mime = context.contentResolver.getType(uri).orEmpty()
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) {
                    name = cursor.getString(nameIndex) ?: name
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }
        return Triple(name, mime, size)
    }

    private fun copyUriToTempFile(uri: Uri, ext: String): File? {
        return try {
            val tempDir = File(context.cacheDir, "import_temp").apply { mkdirs() }
            val tempFile = File(tempDir, "src_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            } ?: return null
            tempFile
        } catch (_: Exception) {
            null
        }
    }

    private fun dynamicMaxPdfPages(): Int {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            val totalGb = info.totalMem / (1024L * 1024L * 1024L)
            when {
                totalGb >= 10L -> 400
                totalGb >= 6L -> 250
                else -> MAX_PDF_PAGES
            }
        } catch (_: Exception) {
            MAX_PDF_PAGES
        }
    }

    fun clearTempCache(): Long {
        val tempDir = File(context.cacheDir, "import_temp")
        if (!tempDir.exists()) return 0L
        var freed = 0L
        tempDir.listFiles()?.forEach { file ->
            freed += file.length()
            file.delete()
        }
        return freed
    }
}

internal fun stripHtmlToText(raw: String): String {
    val noTags = raw
        .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("</?(h[1-6]|p|div|li|br|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
    val decodedHex = Regex("&#x([0-9a-fA-F]+);").replace(noTags) { m ->
        val code = m.groupValues[1].toIntOrNull(16)
        if (code != null && code in 1..0xFFFF) code.toChar().toString() else " "
    }
    return Regex("&#(\\d+);").replace(decodedHex) { m ->
        val code = m.groupValues[1].toIntOrNull()
        if (code != null && code in 1..0xFFFF) code.toChar().toString() else " "
    }.replace('\u00A0', ' ')
}

package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.zip.Inflater
import java.util.zip.ZipInputStream

private const val INGEST_TAG = "KnowledgeIngestion"
private const val MAX_FILE_BYTES = 8 * 1024 * 1024 // 8 MB safety limit
private const val MAX_CONTENT_CHARS = 28_000
private const val MAX_LINES = 1_500

class KnowledgeIngestionService(private val appContext: Context) {

    companion object {
        val SUPPORTED_DOCUMENT_MIME_TYPES = arrayOf(
            "text/plain",
            "text/markdown",
            "text/csv",
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/octet-stream"
        )
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val pdfExtractionModel by lazy {
        Firebase.ai.generativeModel(DEFAULT_LIVE_GEMINI_MODEL)
    }

    suspend fun ingestDocumentUri(uri: Uri): Result<IngestedDocument> = withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(uri)?.takeIf { it.isNotBlank() } ?: "uploaded_document"
            val mimeType = appContext.contentResolver.getType(uri).orEmpty().lowercase()
            val ext = fileName.substringAfterLast('.', "").lowercase()

            val bytes = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > MAX_FILE_BYTES) {
                        throw IllegalArgumentException("File exceeds 8 MB size limit.")
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(IllegalStateException("Could not open selected file."))

            if (bytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("The selected file '$fileName' is empty."))
            }

            val sourceType = detectDocumentType(ext, mimeType, bytes)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Unsupported file type '$fileName'. Please select a TXT, PDF, or DOCX file.")
                )

            val rawText = when (sourceType) {
                "TXT" -> decodePlainText(bytes)
                "DOCX" -> extractDocxText(bytes)
                "PDF" -> extractPdfTextWithFallback(bytes)
                else -> ""
            }

            val cleaned = cleanExtractedLines(rawText)
            if (cleaned.first.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("No readable text could be extracted from $fileName.")
                )
            }

            Result.success(
                IngestedDocument(
                    title = fileName.take(200),
                    sourceType = sourceType,
                    origin = fileName.take(1000),
                    extractedContent = cleaned.first,
                    lineCount = cleaned.second
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(INGEST_TAG, "Failed to ingest document", e)
            Result.failure(e)
        }
    }

    private fun detectDocumentType(ext: String, mimeType: String, bytes: ByteArray): String? {
        if (ext == "pdf" || mimeType == "application/pdf") return "PDF"
        if (ext == "docx" || mimeType.contains("wordprocessingml")) return "DOCX"
        if (ext == "txt" || ext == "md" || ext == "csv" || mimeType.startsWith("text/")) return "TXT"

        // Magic-byte sniffing for Android content URIs that omit extensions or report octet-stream
        if (bytes.size >= 5 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()
        ) {
            return "PDF"
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
        ) {
            val isDocx = runCatching {
                ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name.equals("word/document.xml", ignoreCase = true)) return@use true
                        entry = zis.nextEntry
                    }
                    false
                }
            }.getOrDefault(false)
            if (isDocx) return "DOCX"
        }

        // Fall back to TXT if bytes are predominantly printable text
        val sampleSize = minOf(bytes.size, 512)
        val nonTextCount = (0 until sampleSize).count { idx ->
            val b = bytes[idx].toInt() and 0xFF
            b == 0 || (b < 9) || (b in 14..31)
        }
        return if (nonTextCount == 0) "TXT" else null
    }

    private fun decodePlainText(bytes: ByteArray): String {
        val text = when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() -> String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE)
            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() -> String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16LE)
            else -> String(bytes, StandardCharsets.UTF_8)
        }
        return text.replace("\r\n", "\n").replace('\r', '\n')
    }

    suspend fun ingestUrl(rawUrl: String): Result<IngestedDocument> = withContext(Dispatchers.IO) {
        try {
            val trimmed = rawUrl.trim().trim('"', '\'', '<', '>')
            if (trimmed.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Please enter a website URL."))
            }
            val normalizedUrl = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }

            val parsedUri = try {
                URI(normalizedUrl)
            } catch (_: Exception) {
                return@withContext Result.failure(IllegalArgumentException("Invalid URL format. Check for spaces or typos."))
            }

            val scheme = parsedUri.scheme?.lowercase()
            val host = parsedUri.host?.lowercase()
            if ((scheme != "http" && scheme != "https") || host.isNullOrBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Only valid http:// or https:// URLs are allowed."))
            }

            // Block loopback and private network addresses to prevent SSRF
            val addresses = InetAddress.getAllByName(host)
            if (addresses.any {
                    it.isLoopbackAddress || it.isSiteLocalAddress || it.isLinkLocalAddress ||
                        it.isAnyLocalAddress || it.isMulticastAddress
                }
            ) {
                return@withContext Result.failure(
                    IllegalArgumentException("Local or private network URLs cannot be fetched.")
                )
            }

            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", "ChatbotAcademy/1.0 (Android Knowledge Base Reader)")
                .header("Accept", "text/html,application/xhtml+xml,text/plain;q=0.9,*/*;q=0.5")
                .build()

            val responseBody = httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Server returned HTTP ${resp.code} for $host.")
                    )
                }
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val charset = resp.body?.contentType()?.charset(StandardCharsets.UTF_8) ?: StandardCharsets.UTF_8
                val rawBytes = resp.body?.byteStream()?.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    val maxWebBytes = 512 * 1024 // 512 KB cap
                    while (total < maxWebBytes) {
                        val read = stream.read(buf, 0, minOf(buf.size, maxWebBytes - total))
                        if (read == -1) break
                        out.write(buf, 0, read)
                        total += read
                    }
                    out.toByteArray()
                } ?: ByteArray(0)
                contentType to String(rawBytes, charset)
            }

            val (contentType, bodyText) = responseBody
            val (pageTitle, extractedRaw) = if (contentType.contains("text/plain") || contentType.contains("application/json")) {
                host to bodyText
            } else {
                extractHtmlTitleAndText(bodyText, host)
            }

            val cleaned = cleanExtractedLines(extractedRaw)
            if (cleaned.first.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Could not find readable text content at $normalizedUrl.")
                )
            }

            Result.success(
                IngestedDocument(
                    title = pageTitle.take(200),
                    sourceType = "URL",
                    origin = normalizedUrl.take(1000),
                    extractedContent = cleaned.first,
                    lineCount = cleaned.second
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(INGEST_TAG, "Failed to fetch URL", e)
            Result.failure(e)
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val xmlParts = mutableListOf<Pair<String, ByteArray>>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                if (name == "word/document.xml" ||
                    (name.startsWith("word/header") && name.endsWith(".xml")) ||
                    (name.startsWith("word/footer") && name.endsWith(".xml")) ||
                    name == "word/footnotes.xml"
                ) {
                    xmlParts.add(name to zis.readBytes())
                }
                entry = zis.nextEntry
            }
        }
        if (xmlParts.none { it.first == "word/document.xml" }) {
            throw IllegalArgumentException("Invalid DOCX archive: word/document.xml not found.")
        }

        // Process main document first, then headers/footers/footnotes
        val orderedParts = xmlParts.sortedBy { if (it.first == "word/document.xml") 0 else 1 }
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val sb = StringBuilder()

        for ((_, xmlBytes) in orderedParts) {
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name
                        when {
                            tag.endsWith(":t") || tag == "t" -> sb.append(parser.nextText())
                            tag.endsWith(":tab") || tag == "tab" -> sb.append(" ")
                            tag.endsWith(":br") || tag == "br" -> sb.append("\n")
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name
                        when {
                            tag.endsWith(":tc") || tag == "tc" -> sb.append(" | ")
                            tag.endsWith(":p") || tag == "p" || tag.endsWith(":tr") || tag == "tr" -> sb.append("\n")
                        }
                    }
                }
                eventType = parser.next()
            }
            sb.append("\n")
        }
        return sb.toString()
    }

    private suspend fun extractPdfTextWithFallback(bytes: ByteArray): String {
        val localText = extractPdfTextLocally(bytes)
        if (localText.length >= 40) {
            return localText
        }
        // Fallback to Firebase AI Logic multimodal PDF reading for scanned/font-encoded PDFs
        return try {
            val response = withTimeout(45_000L) {
                pdfExtractionModel.generateContent(
                    content {
                        inlineData(bytes, "application/pdf")
                        text("Extract the clean factual plain text from this PDF document, one fact or paragraph per line. Do not add commentary or markdown.")
                    }
                )
            }
            response.text?.takeIf { it.isNotBlank() } ?: localText
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(INGEST_TAG, "Gemini PDF extraction fallback unavailable: ${e.message}")
            localText
        }
    }

    private fun extractPdfTextLocally(bytes: ByteArray): String {
        val latin1 = String(bytes, StandardCharsets.ISO_8859_1)
        val extracted = StringBuilder()
        val streamRegex = Regex("stream\\r?\\n([\\s\\S]*?)\\r?\\n?endstream")

        for (match in streamRegex.findAll(latin1)) {
            val rawStream = match.groupValues[1].toByteArray(StandardCharsets.ISO_8859_1)
            val contentStr = inflateIfFlate(rawStream) ?: String(rawStream, StandardCharsets.ISO_8859_1)
            if (contentStr.contains("BT") && contentStr.contains("ET")) {
                extractPdfOperators(contentStr, extracted)
            }
        }
        return extracted.toString()
    }

    private fun inflateIfFlate(data: ByteArray): String? {
        return try {
            val inflater = Inflater()
            inflater.setInput(data)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var guard = 0
            while (!inflater.finished() && guard < 256) {
                val count = inflater.inflate(buf)
                if (count == 0) break
                out.write(buf, 0, count)
                guard++
            }
            inflater.end()
            val result = out.toByteArray()
            if (result.isNotEmpty()) String(result, StandardCharsets.ISO_8859_1) else null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractPdfOperators(stream: String, out: StringBuilder) {
        val btRegex = Regex("BT([\\s\\S]*?)ET")
        val tokenRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)|<([0-9A-Fa-f\\s]{2,})>")
        for (block in btRegex.findAll(stream)) {
            val body = block.groupValues[1]
            var hadText = false
            for (match in tokenRegex.findAll(body)) {
                val literalGroup = match.groupValues[1]
                val hexGroup = match.groupValues[2]
                val decoded = if (literalGroup.isNotEmpty()) {
                    unescapePdfLiteral(literalGroup)
                } else if (hexGroup.isNotEmpty()) {
                    decodePdfHexString(hexGroup)
                } else {
                    ""
                }
                if (decoded.isNotBlank()) {
                    out.append(decoded)
                    hadText = true
                }
            }
            if (hadText) out.append("\n")
        }
    }

    private fun decodePdfHexString(hexRaw: String): String {
        val clean = hexRaw.filter { !it.isWhitespace() }
        if (clean.length < 2) return ""
        val padded = if (clean.length % 2 != 0) "${clean}0" else clean
        val bytes = ByteArray(padded.length / 2)
        for (i in bytes.indices) {
            bytes[i] = padded.substring(i * 2, i * 2 + 2).toIntOrNull(16)?.toByte() ?: 0
        }
        val raw = if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            String(bytes, 2, bytes.size - 2, StandardCharsets.UTF_16BE)
        } else {
            String(bytes, StandardCharsets.ISO_8859_1)
        }
        return raw.filter { it.code in 32..126 || it == '\n' }
    }

    private fun unescapePdfLiteral(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[++i]) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append(' ')
                    't' -> sb.append(' ')
                    '(', ')', '\\' -> sb.append(next)
                    else -> sb.append(next)
                }
            } else if (c.code in 32..126 || c == '\n') {
                sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    private fun extractHtmlTitleAndText(html: String, fallbackHost: String): Pair<String, String> {
        val titleMatch = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE).find(html)
        val rawTitle = titleMatch?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it).trim() }
            ?.ifBlank { null } ?: fallbackHost

        val metaDescMatch = Regex(
            "<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']+)[\"']",
            RegexOption.IGNORE_CASE
        ).find(html) ?: Regex(
            "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+name=[\"']description[\"']",
            RegexOption.IGNORE_CASE
        ).find(html)
        val metaDescription = metaDescMatch?.groupValues?.getOrNull(1)
            ?.let { decodeHtmlEntities(it).trim() }
            ?.takeIf { it.length >= 10 }

        var cleaned = html
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<noscript[^>]*>[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<svg[^>]*>[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<nav[^>]*>[\\s\\S]*?</nav>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<footer[^>]*>[\\s\\S]*?</footer>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<aside[^>]*>[\\s\\S]*?</aside>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<form[^>]*>[\\s\\S]*?</form>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<!--([\\s\\S]*?)-->"), "\n")
            .replace(Regex("</?(p|div|li|h[1-6]|tr|td|th|br|section|article|blockquote)[^>]*>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), " ")

        cleaned = decodeHtmlEntities(cleaned)
        val combined = buildString {
            if (metaDescription != null) {
                append("Summary: ")
                append(metaDescription)
                append('\n')
            }
            append(cleaned)
        }
        return rawTitle to combined
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&rsquo;", "'")
            .replace("&lsquo;", "'")
            .replace("&rdquo;", "\"")
            .replace("&ldquo;", "\"")
            .replace(Regex("&#x([0-9a-fA-F]+);")) { m ->
                m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: ""
            }
            .replace(Regex("&#(\\d+);")) { m ->
                m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
            }
    }

    private fun cleanExtractedLines(raw: String): Pair<String, Int> {
        val lines = raw.lines()
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 3 }
            .distinct()
            .take(MAX_LINES)

        val sb = StringBuilder()
        var count = 0
        for (line in lines) {
            if (sb.length + line.length + 1 > MAX_CONTENT_CHARS) break
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(line)
            count++
        }
        return sb.toString() to count
    }
}

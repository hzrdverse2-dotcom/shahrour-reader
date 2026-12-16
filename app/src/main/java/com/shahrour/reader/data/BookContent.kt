package com.shahrour.reader.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jsoup.Jsoup
import java.io.File
import java.util.zip.ZipInputStream
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class Para(val text: String, val kind: String = "p")

@Serializable
data class Chapter(
    val id: Int,
    val title: String,
    val subtitle: String = "",
    val paragraphs: List<Para>,
    val startPage: Int = 0,
    val endPage: Int = 0,
    val pages: List<Int> = emptyList()
)

@Serializable
data class BookText(
    val id: String,
    val title: String,
    val author: String = "",
    val translator: String = "",
    val source: String = "",
    val chapters: List<Chapter>
)

object BookContent {
    private val cache = ConcurrentHashMap<String, BookText>()

    fun load(ctx: Context, book: Book): BookText {
        cache[book.id]?.let { return it }
        val text: BookText = when {
            book.builtIn -> loadBuiltIn(ctx)
            book.format == "pdf" -> loadPdf(ctx, book)
            book.format == "epub" -> loadEpub(ctx, book)
            else -> loadPlain(ctx, book)
        }
        cache[book.id] = text
        return text
    }

    private fun loadBuiltIn(ctx: Context): BookText {
        val json = ctx.assets.open("book.json").bufferedReader().use { it.readText() }
        return Json { ignoreUnknownKeys = true }.decodeFromString(BookText.serializer(), json)
    }

    private fun loadPlain(ctx: Context, book: Book): BookText {
        val f = File(book.filePath)
        val raw = if (f.exists()) f.readText() else "فایل کتاب پیدا نشد."
        return fromPlainText(book.id, book.title, book.author, book.translator, raw)
    }

    /** Splits a TXT/HTML text into chapters by "فصل"/"Chapter" headings, else every ~9000 chars. */
    fun fromPlainText(id: String, title: String, author: String, translator: String, raw: String): BookText {
        val lines = raw.replace("\r\n", "\n").split('\n')
        val chapters = ArrayList<Chapter>()
        var curTitle = "آغاز کتاب"
        var buf = StringBuilder()
        var cid = 0
        val headRe = Regex("^\\s*(فصل|بخش|Chapter|CHAPTER|پرده)\\b.{0,80}$")
        fun flush() {
            val paras = buf.toString().split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
                .flatMap { block ->
                    if (block.length > 1200) block.chunked(1000).map { Para(it, "p") } else listOf(Para(block, "p"))
                }
            if (paras.isNotEmpty()) {
                chapters.add(Chapter(cid++, curTitle, "", paras))
            }
            buf = StringBuilder()
        }
        for (l in lines) {
            if (headRe.matches(l.trim()) && l.trim().length < 90) {
                flush()
                curTitle = l.trim()
            } else {
                buf.append(l).append('\n')
            }
        }
        flush()
        if (chapters.isEmpty()) chapters.add(Chapter(0, title, "", listOf(Para(raw))))
        return BookText(id, title, author, translator, "TXT", chapters)
    }

    private fun loadEpub(ctx: Context, book: Book): BookText {
        val chapters = ArrayList<Chapter>()
        var title = book.title
        var author = book.author
        val zipFile = File(book.filePath)
        var order = ArrayList<String>()
        val html = HashMap<String, String>()
        ZipInputStream(zipFile.inputStream()).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                val name = e.name
                if (name.endsWith(".opf", true)) {
                    val xml = zis.readBytes().toString(Charsets.UTF_8)
                    val doc = Jsoup.parse(xml, "", org.jsoup.parser.Parser.xmlParser())
                    doc.selectFirst("dc|title")?.let { title = it.text() }
                    doc.selectFirst("dc|creator")?.let { author = it.text() }
                    doc.select("manifest item").forEach { it ->
                        val href = it.attr("href")
                        if (href.endsWith(".html") || href.endsWith(".xhtml") || href.endsWith(".htm"))
                            order.add(href)
                    }
                } else if (name.endsWith(".html", true) || name.endsWith(".xhtml", true) || name.endsWith(".htm", true)) {
                    html[name] = zis.readBytes().toString(Charsets.UTF_8)
                }
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        val keys = if (order.isNotEmpty()) order.mapNotNull { o ->
            html.keys.firstOrNull { it.endsWith(o.substringAfterLast('/')) }
        } else html.keys.sorted()
        keys.forEachIndexed { idx, k ->
            val doc = Jsoup.parse(html[k] ?: "")
            val h = doc.selectFirst("h1,h2,h3,title")?.text() ?: "بخش ${idx + 1}"
            val paras = doc.select("p,h1,h2,h3,blockquote").map { Para(it.text(), if (it.tagName().startsWith("h")) "h" else "p") }
                .filter { it.text.isNotBlank() }
            if (paras.isNotEmpty()) chapters.add(Chapter(idx, h, "", paras))
        }
        if (chapters.isEmpty()) chapters.add(Chapter(0, title, "", listOf(Para("محتوای EPUB خوانده نشد."))))
        return BookText(book.id, title, author, book.translator, "EPUB", chapters)
    }

    private fun loadPdf(ctx: Context, book: Book): BookText {
        // Native PDF text extraction is limited; we extract what we can with a lightweight parser.
        val pages = PdfText.extractPages(File(book.filePath))
        if (pages.isEmpty()) {
            return BookText(
                book.id, book.title, book.author, book.translator, "PDF",
                listOf(Chapter(0, book.title, "", listOf(Para("این PDF متن قابل استخراج ندارد؛ صفحه‌ها به‌صورت تصویری نمایش داده می‌شوند."))))
            )
        }
        val chapters = pages.mapIndexed { i, p -> Chapter(i, "صفحه ${i + 1}", "", listOf(Para(p))) }
        return BookText(book.id, book.title, book.author, book.translator, "PDF", chapters)
    }

    /** Cover for a book: extracts the first image of an EPUB or renders the PDF first page. */
    fun extractCover(ctx: Context, book: Book): String? {
        val out = File(Library.coversDir(), "${book.id}.png")
        if (out.exists()) return out.absolutePath
        return try {
            when (book.format) {
                "epub" -> {
                    var bitmap: Bitmap? = null
                    ZipInputStream(File(book.filePath).inputStream()).use { zis ->
                        var e = zis.nextEntry
                        while (e != null && bitmap == null) {
                            val n = e.name.lowercase()
                            if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png")) {
                                val bytes = zis.readBytes()
                                bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            }
                            zis.closeEntry()
                            e = zis.nextEntry
                        }
                    }
                    bitmap?.let { saveScaled(it, out) }
                }
                "pdf" -> PdfText.renderPage(File(book.filePath), 0, 600)?.let { saveScaled(it, out) }
                else -> null
            }
        } catch (t: Throwable) {
            null
        }
    }

    private fun saveScaled(bmp: Bitmap, out: File): String {
        val w = 480
        val h = (bmp.height * (w.toFloat() / bmp.width)).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
        out.outputStream().use { scaled.compress(Bitmap.CompressFormat.PNG, 90, it) }
        return out.absolutePath
    }

    fun displayName(ctx: Context, uri: Uri): String {
        var name = uri.lastPathSegment ?: "book"
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) name = c.getString(i) ?: name
        }
        return name
    }
}

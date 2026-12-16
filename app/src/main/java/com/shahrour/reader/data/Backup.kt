package com.shahrour.reader.data


import android.content.Context
import android.content.Intent
import android.net.Uri

import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val books: List<Book> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val highlights: List<Highlight> = emptyList(),
    val sessions: List<ReadingSession> = emptyList()
)

/** Backup / restore and notes export. */
object Backup {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun create(ctx: Context): File {
        val payload = BackupPayload(
            books = Library.books.toList(),
            bookmarks = Library.bookmarks.toList(),
            highlights = Library.highlights.toList(),
            sessions = Library.allSessions()
        )
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val file = File(Library.exportDir(), "backup-$stamp.zip")
        ZipOutputStream(file.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(json.encodeToString(BackupPayload.serializer(), payload).toByteArray())
            zos.closeEntry()
            // include imported book files so the backup restores the library itself
            for (b in Library.books.filter { !it.builtIn }) {
                val f = File(b.filePath)
                if (f.exists()) {
                    zos.putNextEntry(ZipEntry("books/${f.name}"))
                    f.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        return file
    }

    fun restore(ctx: Context, payload: BackupPayload) {
        payload.books.forEach { b ->
            val existing = Library.find(b.id)
            Library.upsert(if (existing == null) b else existing)
        }
        payload.bookmarks.forEach { Library.addBookmark(it) }
        payload.highlights.forEach { Library.addHighlight(it) }
        payload.sessions.forEach { Library.addSession(it.bookId, it.startedAt, it.seconds, it.pages) }
    }

    fun parse(bytes: ByteArray): BackupPayload? = try {
        json.decodeFromString(BackupPayload.serializer(), bytes.toString(Charsets.UTF_8))
    } catch (t: Throwable) {
        null
    }

    /** Writes notes + highlights of a book to a text file, returns its uri. */
    fun exportNotes(ctx: Context, book: Book): Uri {
        val sb = StringBuilder()
        sb.append("یادداشت‌ها و هایلایت‌های کتاب «${book.title}»\n")
        sb.append("نویسنده: ${book.author}\n")
        sb.append("تاریخ خروجی: ${SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())}\n")
        sb.append("─────────────────────────────\n\n")
        val hs = Library.highlights.filter { it.bookId == book.id }
        sb.append("هایلایت‌ها (${hs.size})\n\n")
        hs.forEachIndexed { i, h ->
            sb.append("${i + 1}. [فصل ${h.chapter + 1}]\n${h.text}\n")
            if (h.note.isNotBlank()) sb.append("   یادداشت: ${h.note}\n")
            sb.append('\n')
        }
        val bs = Library.bookmarks.filter { it.bookId == book.id }
        sb.append("\nبوکمارک‌ها (${bs.size})\n\n")
        bs.forEachIndexed { i, b -> sb.append("${i + 1}. فصل ${b.chapter + 1} — ${b.preview}\n") }

        val safe = book.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(40)
        val file = File(Library.exportDir(), "notes-$safe.txt")
        file.writeText(sb.toString())
        return Uri.fromFile(file)
    }

    fun share(ctx: Context, uri: Uri, mime: String, subject: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, "اشتراک‌گذاری"))
    }

    fun importBookFromUri(ctx: Context, uri: Uri, name: String): Book? {
        val lower = name.lowercase()
        val format = when {
            lower.endsWith(".pdf") -> "pdf"
            lower.endsWith(".epub") -> "epub"
            lower.endsWith(".zip") -> "zip"
            else -> "txt"
        }
        val target = File(Library.booksDir(), "${System.currentTimeMillis()}-$name")
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { input.copyTo(it) }
        } ?: return null
        if (format == "zip") return importFromZip(ctx, target)
        val id = target.nameWithoutExtension.hashCode().toString()
        val book = Book(
            id = id,
            title = name.substringBeforeLast('.').replace('_', ' '),
            author = "",
            format = format,
            filePath = target.absolutePath,
            addedAt = System.currentTimeMillis()
        )
        Library.upsert(book)
        return book
    }

    private fun importFromZip(ctx: Context, zip: File): Book? {
        var imported: Book? = null
        java.util.zip.ZipInputStream(zip.inputStream()).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                val n = e.name
                if (!e.isDirectory && (n.endsWith(".epub") || n.endsWith(".pdf") || n.endsWith(".txt"))) {
                    val out = File(Library.booksDir(), File(n).name)
                    out.outputStream().use { zis.copyTo(it) }
                    val fmt = n.substringAfterLast('.').lowercase()
                    val id = out.nameWithoutExtension.hashCode().toString()
                    val b = Book(
                        id = id,
                        title = out.nameWithoutExtension.replace('_', ' '),
                        format = fmt,
                        filePath = out.absolutePath
                    )
                    Library.upsert(b)
                    if (imported == null) imported = b
                }
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        return imported
    }
}

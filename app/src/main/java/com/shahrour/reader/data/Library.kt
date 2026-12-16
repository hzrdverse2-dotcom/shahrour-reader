package com.shahrour.reader.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String = "",
    val translator: String = "",
    val format: String = "txt",          // txt | pdf | epub | html
    val filePath: String = "",           // asset name for built-in, or absolute path
    val builtIn: Boolean = false,
    val coverPath: String = "",
    val coverColor: Int = 0,
    val shelf: String = "کتابخانه",
    val addedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0,
    val totalChapters: Int = 0,
    val totalChars: Int = 0,
    val chapter: Int = 0,
    val offset: Int = 0,
    val progress: Float = 0f,
    val tags: List<String> = emptyList(),
    val pagesRead: Int = 0,
    val lastPage: Int = 0,
    val totalPages: Int = 0
)

@Serializable
data class Bookmark(
    val id: Long = 0,
    val bookId: String,
    val chapter: Int,
    val offset: Int,
    val preview: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class Highlight(
    val id: Long = 0,
    val bookId: String,
    val chapter: Int,
    val text: String,
    val note: String = "",
    val color: Int = 0xFFFFE082.toInt(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class ReadingSession(
    val id: Long = 0,
    val bookId: String,
    val startedAt: Long,
    val seconds: Int,
    val pages: Int
)

/** Simple SQLite store for library + annotations + sessions. */
object Library {
    private lateinit var db: SQLiteDatabase
    private lateinit var ctx: Context

    val books = mutableStateListOf<Book>()
    var loaded by mutableStateOf(false)

    val bookmarks = mutableStateListOf<Bookmark>()
    val highlights = mutableStateListOf<Highlight>()
    val sessions = mutableStateListOf<ReadingSession>()

    fun init(context: Context) {
        ctx = context.applicationContext
        db = object : SQLiteOpenHelper(ctx, "library.db", null, 1) {
            override fun onCreate(d: SQLiteDatabase) {
                d.execSQL(
                    """CREATE TABLE books(
                    id TEXT PRIMARY KEY, title TEXT, author TEXT, translator TEXT,
                    format TEXT, file_path TEXT, built_in INTEGER, cover_path TEXT,
                    cover_color INTEGER, shelf TEXT, added_at INTEGER, last_opened INTEGER,
                    chapters INTEGER, chars INTEGER, chapter INTEGER, off INTEGER,
                    progress REAL, pages_read INTEGER, last_page INTEGER, total_pages INTEGER)"""
                )
                d.execSQL(
                    """CREATE TABLE bookmarks(
                    id INTEGER PRIMARY KEY AUTOINCREMENT, book_id TEXT, chapter INTEGER,
                    off INTEGER, preview TEXT, created_at INTEGER)"""
                )
                d.execSQL(
                    """CREATE TABLE highlights(
                    id INTEGER PRIMARY KEY AUTOINCREMENT, book_id TEXT, chapter INTEGER,
                    text TEXT, note TEXT, color INTEGER, created_at INTEGER)"""
                )
                d.execSQL(
                    """CREATE TABLE sessions(
                    id INTEGER PRIMARY KEY AUTOINCREMENT, book_id TEXT, started_at INTEGER,
                    seconds INTEGER, pages INTEGER)"""
                )
            }

            override fun onUpgrade(d: SQLiteDatabase, o: Int, n: Int) {}
        }.writableDatabase
        reload()
        loaded = true
    }

    fun reload() {
        books.clear()
        db.rawQuery("SELECT * FROM books ORDER BY last_opened DESC", null).use { c ->
            while (c.moveToNext()) {
                books.add(
                    Book(
                        id = c.getString(0),
                        title = c.getString(1) ?: "",
                        author = c.getString(2) ?: "",
                        translator = c.getString(3) ?: "",
                        format = c.getString(4) ?: "txt",
                        filePath = c.getString(5) ?: "",
                        builtIn = c.getInt(6) == 1,
                        coverPath = c.getString(7) ?: "",
                        coverColor = c.getInt(8),
                        shelf = c.getString(9) ?: "کتابخانه",
                        addedAt = c.getLong(10),
                        lastOpenedAt = c.getLong(11),
                        totalChapters = c.getInt(12),
                        totalChars = c.getInt(13),
                        chapter = c.getInt(14),
                        offset = c.getInt(15),
                        progress = c.getFloat(16),
                        pagesRead = c.getInt(17),
                        lastPage = c.getInt(18),
                        totalPages = c.getInt(19)
                    )
                )
            }
        }
        reloadMarks(null)
        seedBuiltIn()
    }

    /** کتاب همراه برنامه: اگر کتابخانه خالی باشد، کتاب «سنت رسولی و سنت نبوی» افزوده می‌شود. */
    private fun seedBuiltIn() {
        if (books.any { it.builtIn } || books.isNotEmpty()) return
        try {
            val json = ctx.assets.open("book.json").bufferedReader().use { it.readText() }
            val t = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                .decodeFromString(BookText.serializer(), json)
            upsert(
                Book(
                    id = t.id,
                    title = t.title,
                    author = t.author,
                    translator = t.translator,
                    format = "txt",
                    filePath = "book.json",
                    builtIn = true,
                    shelf = "کتابخانه",
                    totalChapters = t.chapters.size,
                    totalChars = t.chapters.sumOf { ch -> ch.paragraphs.sumOf { it.text.length } },
                    totalPages = t.chapters.sumOf { ch -> (ch.paragraphs.sumOf { it.text.length } / 900).coerceAtLeast(1) }
                )
            )
        } catch (_: Throwable) {
        }
    }

    fun upsert(b: Book) {
        val idx = books.indexOfFirst { it.id == b.id }
        if (idx >= 0) books[idx] = b else books.add(0, b)
        db.execSQL(
            """INSERT OR REPLACE INTO books VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""",
            arrayOf(
                b.id, b.title, b.author, b.translator, b.format, b.filePath,
                if (b.builtIn) 1 else 0, b.coverPath, b.coverColor, b.shelf, b.addedAt,
                b.lastOpenedAt, b.totalChapters, b.totalChars, b.chapter, b.offset,
                b.progress, b.pagesRead, b.lastPage, b.totalPages
            )
        )
    }

    fun delete(bookId: String) {
        books.removeAll { it.id == bookId }
        db.delete("books", "id=?", arrayOf(bookId))
        db.delete("bookmarks", "book_id=?", arrayOf(bookId))
        db.delete("highlights", "book_id=?", arrayOf(bookId))
        db.delete("sessions", "book_id=?", arrayOf(bookId))
    }

    fun find(id: String): Book? = books.firstOrNull { it.id == id }

    // ----- bookmarks & highlights -----
    fun reloadMarks(bookId: String?) {
        bookmarks.clear()
        highlights.clear()
        val where = if (bookId != null) " WHERE book_id=?" else ""
        val args = if (bookId != null) arrayOf(bookId) else null
        db.rawQuery("SELECT * FROM bookmarks$where ORDER BY created_at DESC", args).use { c ->
            while (c.moveToNext()) bookmarks.add(
                Bookmark(c.getLong(0), c.getString(1), c.getInt(2), c.getInt(3), c.getString(4) ?: "", c.getLong(5))
            )
        }
        db.rawQuery("SELECT * FROM highlights$where ORDER BY created_at DESC", args).use { c ->
            while (c.moveToNext()) highlights.add(
                Highlight(c.getLong(0), c.getString(1), c.getInt(2), c.getString(3) ?: "", c.getString(4) ?: "", c.getInt(5), c.getLong(6))
            )
        }
    }

    fun addBookmark(b: Bookmark): Long {
        val id = db.insert("bookmarks", null, android.content.ContentValues().apply {
            put("book_id", b.bookId); put("chapter", b.chapter); put("off", b.offset)
            put("preview", b.preview); put("created_at", b.createdAt)
        })
        reloadMarks(null)
        return id
    }

    fun removeBookmark(id: Long) {
        db.delete("bookmarks", "id=?", arrayOf(id.toString()))
        reloadMarks(null)
    }

    fun addHighlight(h: Highlight): Long {
        val id = db.insert("highlights", null, android.content.ContentValues().apply {
            put("book_id", h.bookId); put("chapter", h.chapter); put("text", h.text)
            put("note", h.note); put("color", h.color); put("created_at", h.createdAt)
        })
        reloadMarks(null)
        return id
    }

    fun updateHighlightNote(id: Long, note: String) {
        db.execSQL("UPDATE highlights SET note=? WHERE id=?", arrayOf(note, id))
        reloadMarks(null)
    }

    fun removeHighlight(id: Long) {
        db.delete("highlights", "id=?", arrayOf(id.toString()))
        reloadMarks(null)
    }

    fun addSession(bookId: String, startedAt: Long, seconds: Int, pages: Int) {
        db.execSQL(
            "INSERT INTO sessions(book_id,started_at,seconds,pages) VALUES(?,?,?,?)",
            arrayOf(bookId, startedAt, seconds, pages)
        )
    }

    fun sessionsFor(bookId: String): List<ReadingSession> {
        val out = ArrayList<ReadingSession>()
        db.rawQuery("SELECT * FROM sessions WHERE book_id=? ORDER BY started_at DESC", arrayOf(bookId)).use { c ->
            while (c.moveToNext()) out.add(ReadingSession(c.getLong(0), c.getString(1), c.getLong(2), c.getInt(3), c.getInt(4)))
        }
        return out
    }

    fun allSessions(): List<ReadingSession> {
        val out = ArrayList<ReadingSession>()
        db.rawQuery("SELECT * FROM sessions ORDER BY started_at DESC", null).use { c ->
            while (c.moveToNext()) out.add(ReadingSession(c.getLong(0), c.getString(1), c.getLong(2), c.getInt(3), c.getInt(4)))
        }
        return out
    }

    fun booksDir(): File = File(ctx.filesDir, "books").apply { mkdirs() }
    fun coversDir(): File = File(ctx.filesDir, "covers").apply { mkdirs() }
    fun exportDir(): File = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "export").apply { mkdirs() }
}

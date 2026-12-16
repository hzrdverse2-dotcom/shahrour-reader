package com.shahrour.reader.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shahrour.reader.data.Book
import com.shahrour.reader.data.BookContent
import com.shahrour.reader.data.Bookmark
import com.shahrour.reader.data.BookText
import com.shahrour.reader.data.Chapter
import com.shahrour.reader.data.Highlight
import com.shahrour.reader.data.Library
import com.shahrour.reader.data.Para
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.data.TtsController
import com.shahrour.reader.ui.theme.AppFonts
import com.shahrour.reader.ui.theme.HighlightColors
import com.shahrour.reader.ui.theme.paletteFor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.shahrour.reader.data.Sfx
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.graphics.asImageBitmap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    bookId: String,
    onBack: () -> Unit,
    onToc: () -> Unit,
    onSearchInBook: () -> Unit,
    onAnnotations: () -> Unit,
    onDictionary: (String) -> Unit,
    onTranslate: (String) -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit = {},
    jumpChapter: Int? = null,
    onJumpHandled: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var book by remember { mutableStateOf(Library.find(bookId)) }
    var content by remember { mutableStateOf<BookText?>(null) }
    var chapterIndex by remember { mutableIntStateOf(book?.chapter ?: 0) }
    var showUi by remember { mutableStateOf(true) }
    var showStyle by remember { mutableStateOf(false) }
    var showTts by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showGoTo by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<SelectedText?>(null) }
    var sessionStart by remember { mutableStateOf(System.currentTimeMillis()) }
    var pagesThisSession by remember { mutableIntStateOf(0) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var showPageActions by remember { mutableStateOf(false) }
    var pageDirection by remember { mutableStateOf(SettingsStore.pageDirection) }
    var showAllPages by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    LaunchedEffect(jumpChapter) {
        val j = jumpChapter ?: return@LaunchedEffect
        chapterIndex = j.coerceAtLeast(0)
        onJumpHandled()
    }

    LaunchedEffect(bookId) {
        val b = Library.find(bookId) ?: return@LaunchedEffect
        book = b
        SettingsStore.applyBookStyle(bookId)
        content = BookContent.load(ctx, b)
        Library.upsert(b.copy(lastOpenedAt = System.currentTimeMillis()))
        Library.reloadMarks(bookId)
        chapterIndex = b.chapter.coerceIn(0, (content!!.chapters.size - 1).coerceAtLeast(0))
        pageIndex = (b.lastPage - 1).coerceIn(0, (b.totalPages - 1).coerceAtLeast(0))
    }

    // save progress on leave
    DisposableEffect(Unit) {
        onDispose {
            val b = Library.find(bookId) ?: return@onDispose
            val c = content ?: return@onDispose
            val frac = if (b.totalPages > 0) (pageIndex + 1f) / b.totalPages
                       else if (c.chapters.isEmpty()) 0f else (chapterIndex + 1f) / c.chapters.size
            Library.upsert(b.copy(chapter = chapterIndex, progress = frac, lastPage = pageIndex + 1,
                pagesRead = b.pagesRead + pagesThisSession))
            val secs = ((System.currentTimeMillis() - sessionStart) / 1000).toInt()
            if (secs > 20) Library.addSession(bookId, sessionStart, secs, pagesThisSession)
            SettingsStore.save()
        }
    }

    val pal = paletteFor(SettingsStore.readingTheme)
    val bgBrush = Brush.verticalGradient(listOf(pal.bg, pal.surface.copy(alpha = 0.75f), pal.bg))
    val textStyle = TextStyle(
        fontFamily = AppFonts.pick(SettingsStore.fontFamily),
        fontSize = SettingsStore.fontSize.sp,
        lineHeight = (SettingsStore.fontSize * SettingsStore.lineHeight).sp,
        color = if (SettingsStore.textColor == 0) pal.text else Color(SettingsStore.textColor),
        textAlign = TextAlign.Justify
    )

    val data = content
    if (data == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val bk = book ?: return
    val isImageBook = bk.builtIn && bk.format == "jpg"
    val chapter: Chapter = data.chapters.getOrNull(chapterIndex) ?: data.chapters.first()
    val progress = if (isImageBook) (pageIndex + 1f) / bk.totalPages.coerceAtLeast(1)
                   else if (data.chapters.isEmpty()) 0f else (chapterIndex + 1f) / data.chapters.size

    fun sharePage(page: Int) {
        val file = java.io.File(ctx.cacheDir, "page-$page.jpg")
        try {
            if (!file.exists()) ctx.assets.open("pages/p%03d.jpg".format(page + 1)).use { ins ->
                file.outputStream().use { ins.copyTo(it) }
            }
            val uri = androidx.core.content.FileProvider.getUriForFile(
                ctx, ctx.packageName + ".fileprovider", file
            )
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "«${data.title}» — صفحهٔ ${page + 1}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(i, "فرستادن صفحه به…"))
        } catch (_: Throwable) {
            scope.launch { snackbar.showSnackbar("فرستادن صفحه ممکن نشد") }
        }
    }

    fun copyPageText(page: Int) {
        val ch = data.chapters.firstOrNull { page + 1 in it.pages } ?: chapter
        val txt = ch.paragraphs.joinToString("\n") { it.text }
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("book", txt))
        scope.launch { snackbar.showSnackbar("متن صفحهٔ ${page + 1} کپی شد") }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = Color.Transparent,
        modifier = Modifier.background(bgBrush)
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (isImageBook) {
                ImageReader(
                    book = bk,
                    startPage = pageIndex + 1,
                    onPage = { pageIndex = it - 1 },
                    pal = pal,
                    onTapCenter = { showUi = !showUi },
                    onPrev = {
                        pagesThisSession++
                        pageIndex = (pageIndex - 1).coerceAtLeast(0)
                    },
                    onNext = {
                        pagesThisSession++
                        pageIndex = (pageIndex + 1).coerceAtMost(bk.totalPages - 1)
                    },
                    onSharePage = { p -> sharePage(p) },
                    onCopyPageText = { p -> copyPageText(p) },
                    onLongPressPage = { showPageActions = true },
                    direction = pageDirection,
                    onDirectionChange = { d ->
                        pageDirection = d
                        SettingsStore.pageDirection = d
                        SettingsStore.save()
                    }
                )
            } else if (SettingsStore.readingMode == "paged") {
                PagedChapter(
                    chapter = chapter,
                    textStyle = textStyle,
                    pal = pal,
                    onTapCenter = { showUi = !showUi },
                    onPageTurn = { pagesThisSession++ }
                )
            } else {
                ScrollChapter(
                    chapter = chapter,
                    listState = listState,
                    textStyle = textStyle,
                    pal = pal,
                    highlights = Library.highlights.filter { it.bookId == bookId && it.chapter == chapterIndex },
                    onLongPressPara = { text -> selected = SelectedText(text) },
                    onTap = { zone ->
                        when {
                            zone == "center" -> showUi = !showUi
                            zone == "left" -> { pagesThisSession++; chapterIndex = (chapterIndex - 1).coerceAtLeast(0) }
                            zone == "right" -> { pagesThisSession++; chapterIndex = (chapterIndex + 1).coerceAtMost(data.chapters.size - 1) }
                        }
                    }
                )
            }

            // نوار تنظیمات سریع — همیشه بالای صفحه، با یک لمس
            AnimatedVisibility(visible = showUi, modifier = Modifier.align(Alignment.TopCenter)) {
                QuickBar(
                    isImage = isImageBook,
                    onStyle = { showStyle = true },
                    onTextMode = {
                        SettingsStore.pageDirection =
                            if (SettingsStore.pageDirection == "vertical") "horizontal" else "vertical"
                        SettingsStore.save()
                    },
                    onToc = onToc,
                    onSearch = onSearchInBook,
                    onAnnotations = onAnnotations,
                    onSettings = onSettings
                )
            }

            // top bar
            AnimatedVisibility(visible = showUi, modifier = Modifier.align(Alignment.TopCenter)) {
                ReaderTopBar(
                    title = data.title,
                    chapterTitle = if (isImageBook) "صفحهٔ ${pageIndex + 1} — ${chapter.title}" else chapter.title,
                    onBack = if (isImageBook) null else onBack,
                    onToc = onToc,
                    onSearch = onSearchInBook,
                    onStyle = { showStyle = true },
                    menuOpen = showMenu,
                    onMenu = { showMenu = it },
                    onBookmark = {
                        scope.launch {
                            Library.addBookmark(
                                Bookmark(
                                    bookId = bookId, chapter = if (isImageBook) pageIndex + 1 else chapterIndex, offset = 0,
                                    preview = if (isImageBook) "صفحهٔ ${pageIndex + 1} — ${bk.title}"
                                              else (chapter.paragraphs.firstOrNull()?.text?.take(90) ?: chapter.title)
                                )
                            )
                            snackbar.showSnackbar("بوکمارک افزوده شد")
                        }
                    },
                    onGoTo = { showGoTo = true },
                    onAnnotations = onAnnotations,
                    onTts = { showStyle = false; showTts = true },
                    onStats = onStats,
                    onDict = { onDictionary(chapter.paragraphs.firstOrNull()?.text?.take(20) ?: "") },
                    onSettings = onSettings
                )
            }

            if (showAllPages) {
                AllPagesGrid(
                    book = bk,
                    currentPage = pageIndex + 1,
                    onPick = { p ->
                        Sfx.tap()
                        pageIndex = (p - 1).coerceIn(0, bk.totalPages - 1)
                        showAllPages = false
                    },
                    onClose = { Sfx.close(); showAllPages = false }
                )
            }

            // bottom bar
            AnimatedVisibility(visible = showUi, modifier = Modifier.align(Alignment.BottomCenter)) {
                if (isImageBook) {
                    ReaderBottomBar(
                        chapter = pageIndex + 1,
                        chapters = bk.totalPages.coerceAtLeast(1),
                        percent = progress,
                        clock = SettingsStore.showClock,
                        pageLabel = "صفحه",
                        onPrev = { pagesThisSession++; pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                        onNext = { pagesThisSession++; pageIndex = (pageIndex + 1).coerceAtMost(bk.totalPages - 1) },
                        onSeek = { f -> pageIndex = ((f * (bk.totalPages - 1)).toInt()).coerceIn(0, bk.totalPages - 1) },
                        onAnnotations = onAnnotations,
                        persianBar = {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MiniPill("صفحهٔ قبل", pageIndex > 0) {
                                    Sfx.page(); pagesThisSession++
                                    pageIndex = (pageIndex - 1).coerceAtLeast(0)
                                }
                                MiniPill(
                                    if (pageDirection == "vertical") "فارسی · عمودی" else "فارسی · افقی",
                                    true, highlight = true
                                ) {
                                    Sfx.tap()
                                    val d = if (pageDirection == "vertical") "horizontal" else "vertical"
                                    pageDirection = d
                                    SettingsStore.pageDirection = d
                                    SettingsStore.save()
                                }
                                MiniPill("صفحهٔ بعد", pageIndex < bk.totalPages - 1) {
                                    Sfx.page(); pagesThisSession++
                                    pageIndex = (pageIndex + 1).coerceAtMost(bk.totalPages - 1)
                                }
                                MiniPill("همهٔ صفحات", true, highlight = true) {
                                    Sfx.open(); showAllPages = true
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    )
                } else {
                    ReaderBottomBar(
                        chapter = chapterIndex + 1,
                        chapters = data.chapters.size,
                        percent = progress,
                        clock = SettingsStore.showClock,
                        onPrev = { pagesThisSession++; chapterIndex = (chapterIndex - 1).coerceAtLeast(0) },
                        onNext = { pagesThisSession++; chapterIndex = (chapterIndex + 1).coerceAtMost(data.chapters.size - 1) },
                        onSeek = { f -> chapterIndex = ((f * (data.chapters.size - 1)).toInt()).coerceIn(0, data.chapters.size - 1) },
                        onAnnotations = onAnnotations
                    )
                }
            }
        }
    }

    if (showStyle) {
        TextSettingsSheet(onDismiss = { showStyle = false })
    }

    if (showPageActions && isImageBook) {
        val pageNo = pageIndex + 1
        val ch = data.chapters.firstOrNull { pageNo in it.pages } ?: chapter
        PageActionsSheet(
            pageNumber = pageNo,
            pageText = ch.paragraphs.joinToString("\n") { it.text },
            bookTitle = data.title,
            onShareImage = { showPageActions = false; sharePage(pageIndex) },
            onDismiss = { showPageActions = false }
        )
    }

    if (showTts) {
        TtsSheet(
            text = chapter.paragraphs.joinToString("\n") { it.text },
            onDismiss = { showTts = false }
        )
    }

    if (showGoTo) {
        GoToDialog(
            chapters = data.chapters,
            onDismiss = { showGoTo = false },
            onPick = { idx -> chapterIndex = idx; showGoTo = false }
        )
    }

    val sel = selected
    if (sel != null) {
        SelectionSheet(
            text = sel.text,
            onDismiss = { selected = null },
            onHighlight = { color ->
                Library.addHighlight(Highlight(bookId = bookId, chapter = chapterIndex, text = sel.text, color = color))
                selected = null
                scope.launch { snackbar.showSnackbar("هایلایت ذخیره شد") }
            },
            onNote = { note ->
                Library.addHighlight(Highlight(bookId = bookId, chapter = chapterIndex, text = sel.text, note = note))
                selected = null
            },
            onCopy = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("book", sel.text))
                selected = null
                scope.launch { snackbar.showSnackbar("کپی شد") }
            },
            onShare = {
                val i = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "«${sel.text}»\n— ${data.title}")
                }
                ctx.startActivity(Intent.createChooser(i, "اشتراک‌گذاری"))
                selected = null
            },
            onDictionary = { onDictionary(sel.text.trim().take(30)); selected = null },
            onTranslate = { onTranslate(sel.text.trim().take(400)); selected = null }
        )
    }
}

data class SelectedText(val text: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderTopBar(
    title: String,
    chapterTitle: String,
    onBack: (() -> Unit)?,
    onToc: () -> Unit,
    onSearch: () -> Unit,
    onStyle: () -> Unit,
    menuOpen: Boolean,
    onMenu: (Boolean) -> Unit,
    onBookmark: () -> Unit,
    onGoTo: () -> Unit,
    onAnnotations: () -> Unit,
    onTts: () -> Unit,
    onStats: () -> Unit,
    onDict: () -> Unit,
    onSettings: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), shadowElevation = 2.dp, modifier = Modifier.padding(top = 44.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = { Sfx.tap(); onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") }
            }
            Column(Modifier.weight(1f)) {
                Text(title, maxLines = 1, style = MaterialTheme.typography.titleMedium)
                Text(chapterTitle, maxLines = 1, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { Sfx.tap(); onToc() }) { Icon(Icons.Filled.List, "فهرست") }
            IconButton(onClick = { Sfx.tap(); onSearch() }) { Icon(Icons.Filled.Search, "جست‌وجو") }
            IconButton(onClick = { Sfx.tap(); onStyle() }) { Icon(Icons.Filled.FormatSize, "ظاهر متن") }
            Box {
                IconButton(onClick = { Sfx.tap(); onMenu(true) }) { Icon(Icons.Filled.MoreVert, "بیشتر") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenu(false) }) {
                    DropdownMenuItem(text = { Text("بوکمارک صفحه") }, leadingIcon = { Icon(Icons.Filled.BookmarkBorder, null) }, onClick = { onMenu(false); onBookmark() })
                    DropdownMenuItem(text = { Text("رفتن به فصل…") }, leadingIcon = { Icon(Icons.Filled.List, null) }, onClick = { onMenu(false); onGoTo() })
                    DropdownMenuItem(text = { Text("یادداشت‌ها و هایلایت‌ها") }, leadingIcon = { Icon(Icons.Filled.Bookmarks, null) }, onClick = { onMenu(false); onAnnotations() })
                    DropdownMenuItem(text = { Text("خواندن صوتی") }, leadingIcon = { Icon(Icons.Filled.Headphones, null) }, onClick = { onMenu(false); onTts() })
                    DropdownMenuItem(text = { Text("آمار مطالعه") }, leadingIcon = { Icon(Icons.Filled.Timer, null) }, onClick = { onMenu(false); onStats() })
                    DropdownMenuItem(text = { Text("واژه‌نامه") }, leadingIcon = { Icon(Icons.Filled.TextFields, null) }, onClick = { onMenu(false); onDict() })
                    DropdownMenuItem(text = { Text("تنظیمات برنامه") }, leadingIcon = { Icon(Icons.Filled.Settings, null) }, onClick = { onMenu(false); onSettings() })
                }
            }
        }
    }
}

@Composable
private fun ReaderBottomBar(
    chapter: Int,
    chapters: Int,
    percent: Float,
    clock: Boolean,
    pageLabel: String = "فصل",
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onAnnotations: () -> Unit,
    persianBar: (@Composable () -> Unit)? = null
) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f), shadowElevation = 2.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            if (persianBar != null) {
                persianBar()
                HorizontalDivider(Modifier.padding(vertical = 2.dp), thickness = 0.6.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$pageLabel $chapter / $chapters", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                if (clock) {
                    Text(
                        SimpleDateFormat("HH:mm", Locale.US).format(Date()),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text("${(percent * 100).toInt()}٪", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Slider(value = percent.coerceIn(0f, 1f), onValueChange = onSeek, modifier = Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { Sfx.tap(); onPrev() }) { Icon(Icons.Filled.SkipPrevious, "فصل قبل") }
                IconButton(onClick = { Sfx.tap(); onNext() }) { Icon(Icons.Filled.SkipNext, "فصل بعد") }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { Sfx.tap(); onAnnotations() }) { Icon(Icons.Filled.Bookmarks, "یادداشت‌ها") }
            }
        }
    }
}

@Composable
private fun ScrollChapter(
    chapter: Chapter,
    listState: androidx.compose.foundation.lazy.LazyListState,
    textStyle: TextStyle,
    pal: com.shahrour.reader.ui.theme.Palette,
    highlights: List<Highlight>,
    onLongPressPara: (String) -> Unit,
    onTap: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = SettingsStore.pageMargin.dp,
            end = SettingsStore.pageMargin.dp,
            top = 84.dp,
            bottom = 120.dp
        ),
        verticalArrangement = Arrangement.spacedBy((SettingsStore.paragraphSpacing * SettingsStore.fontSize).dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                if (chapter.subtitle.isNotBlank()) {
                    Text(
                        chapter.subtitle,
                        fontFamily = AppFonts.pick(SettingsStore.fontFamily),
                        fontSize = 12.sp,
                        color = pal.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    chapter.title,
                    fontFamily = AppFonts.pick(SettingsStore.fontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = (SettingsStore.fontSize * 1.35f).sp,
                    color = pal.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(56.dp)
                        .height(2.dp)
                        .background(pal.muted.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                )
            }
        }
        items(chapter.paragraphs.size) { i ->
            val p = chapter.paragraphs[i]
            ParagraphBlock(
                para = p,
                textStyle = textStyle,
                pal = pal,
                highlight = highlights.firstOrNull { h -> p.text.contains(h.text.take(40)) },
                onLongPress = { onLongPressPara(p.text) },
                onTap = onTap
            )
        }
    }
}

@Composable
private fun ParagraphBlock(
    para: Para,
    textStyle: TextStyle,
    pal: com.shahrour.reader.ui.theme.Palette,
    highlight: Highlight?,
    onLongPress: () -> Unit,
    onTap: (String) -> Unit
) {
    val style = when (para.kind) {
        "h" -> textStyle.copy(fontWeight = FontWeight.Bold, fontSize = (textStyle.fontSize.value * 1.15f).sp, textAlign = TextAlign.Start)
        "note" -> textStyle.copy(fontSize = (textStyle.fontSize.value * 0.85f).sp, color = pal.muted, textAlign = TextAlign.Start)
        "li" -> textStyle.copy(textAlign = TextAlign.Start)
        else -> textStyle
    }
    val annotated = remember(para.text, highlight) {
        buildAnnotatedString {
            if (highlight != null && para.text.contains(highlight.text)) {
                val start = para.text.indexOf(highlight.text)
                append(para.text.substring(0, start))
                withStyle(SpanStyle(background = Color(highlight.color).copy(alpha = 0.45f))) {
                    append(highlight.text)
                }
                append(para.text.substring(start + highlight.text.length))
            } else append(para.text)
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .pointerInput(para.text) {
                detectTapGestures(
                    onLongPress = { onLongPress() },
                    onDoubleTap = { },
                    onTap = { offset ->
                        val w = size.width
                        val zone = when {
                            offset.x < w * 0.28 -> "left"
                            offset.x > w * 0.72 -> "right"
                            else -> "center"
                        }
                        onTap(if (SettingsStore.tapZones == "rl") zone.reversedZone() else zone)
                    }
                )
            }
    ) {
        SelectionContainer {
            Text(text = annotated, style = style)
        }
    }
}

private fun String.reversedZone() = when (this) {
    "left" -> "right"
    "right" -> "left"
    else -> this
}

@Composable
private fun PagedChapter(
    chapter: Chapter,
    textStyle: TextStyle,
    pal: com.shahrour.reader.ui.theme.Palette,
    onTapCenter: () -> Unit,
    onPageTurn: () -> Unit
) {
    // split chapter paragraphs into screen-sized pages
    val pages = remember(chapter, SettingsStore.fontSize, SettingsStore.lineHeight) {
        paginate(chapter, 1400)
    }
    val pager = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    LaunchedEffect(pager.currentPage) { onPageTurn() }
    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = SettingsStore.pageMargin.dp, vertical = 90.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { off ->
                            val w = size.width
                            when {
                                off.x < w * 0.3 -> onPageTurn()
                                off.x > w * 0.7 -> onPageTurn()
                                else -> onTapCenter()
                            }
                        }
                    )
                }
        ) {
            Column {
                SelectionContainer {
                    Text(pages.getOrElse(page) { "" }, style = textStyle)
                }
            }
            Text(
                "${page + 1} / ${pages.size}",
                fontSize = 11.sp,
                color = pal.muted,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private fun paginate(chapter: Chapter, charsPerPage: Int): List<String> {
    val out = ArrayList<String>()
    val sb = StringBuilder(chapter.title + "\n\n")
    for (p in chapter.paragraphs) {
        if (sb.length + p.text.length > charsPerPage && sb.isNotEmpty()) {
            out.add(sb.toString())
            sb.setLength(0)
        }
        sb.append(p.text).append("\n\n")
    }
    if (sb.isNotEmpty()) out.add(sb.toString())
    if (out.isEmpty()) out.add("")
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StyleSheet(bookId: String, onDismiss: () -> Unit, onChanged: () -> Unit) {
    // پنجرهٔ پایینی طوری باز می‌ماند که متن بالای آن دیده و همزمان ویرایش شود
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var size by remember { mutableStateOf(SettingsStore.fontSize) }
    var lh by remember { mutableStateOf(SettingsStore.lineHeight) }
    var margin by remember { mutableStateOf(SettingsStore.pageMargin) }
    var spacing by remember { mutableStateOf(SettingsStore.paragraphSpacing) }
    var brightness by remember { mutableStateOf(SettingsStore.brightness) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("ظاهر متن", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text("تم مطالعه", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("light" to "روز", "sepia" to "سپیا", "dark" to "شب", "night-paper" to "کاغذی").forEach { (k, v) ->
                    FilterChip(selected = SettingsStore.readingTheme == k, onClick = {
                        SettingsStore.readingTheme = k; SettingsStore.save(); onChanged()
                    }, label = { Text(v) })
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("فونت", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppFonts.options.forEach { (k, v) ->
                    FilterChip(selected = SettingsStore.fontFamily == k, onClick = {
                        SettingsStore.fontFamily = k; SettingsStore.save(); onChanged()
                    }, label = { Text(v, fontSize = 11.sp) })
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("اندازهٔ فونت: ${size.toInt()}", fontSize = 12.sp)
            Slider(value = size, onValueChange = { size = it; SettingsStore.fontSize = it; SettingsStore.save(); onChanged() }, valueRange = 13f..32f)
            Text("فاصلهٔ خطوط: ${String.format(Locale.US, "%.1f", lh)}", fontSize = 12.sp)
            Slider(value = lh, onValueChange = { lh = it; SettingsStore.lineHeight = it; SettingsStore.save(); onChanged() }, valueRange = 1.2f..2.6f)
            Text("فاصلهٔ پاراگراف‌ها", fontSize = 12.sp)
            Slider(value = spacing, onValueChange = { spacing = it; SettingsStore.paragraphSpacing = it; SettingsStore.save(); onChanged() }, valueRange = 0.2f..2.0f)
            Text("حاشیهٔ صفحه: ${margin.toInt()}", fontSize = 12.sp)
            Slider(value = margin, onValueChange = { margin = it; SettingsStore.pageMargin = it; SettingsStore.save(); onChanged() }, valueRange = 8f..48f)
            Text("روشنایی صفحه", fontSize = 12.sp)
            Slider(value = brightness, onValueChange = {
                brightness = it; SettingsStore.brightness = it; SettingsStore.save()
                (ReaderApp_activity())?.applyBrightness()
            }, valueRange = -1f..1f)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {
                    SettingsStore.saveBookStyle(bookId, size, lh, SettingsStore.readingTheme, SettingsStore.fontFamily)
                    onDismiss()
                }, label = { Text("ذخیره برای این کتاب") })
                AssistChip(onClick = {
                    SettingsStore.clearBookStyle(bookId)
                    onDismiss()
                }, label = { Text("حذف تنظیم اختصاصی") })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun ReaderApp_activity(): com.shahrour.reader.MainActivity? =
    com.shahrour.reader.CurrentActivity.weak?.get()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TtsSheet(text: String, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tts = remember { TtsController() }
    var ready by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(SettingsStore.ttsSpeed) }
    var pitch by remember { mutableStateOf(SettingsStore.ttsPitch) }

    DisposableEffect(Unit) {
        tts.init { ready = it }
        onDispose { tts.release() }
    }

    ModalBottomSheet(onDismissRequest = { tts.stop(); onDismiss() }, sheetState = sheetState) {
        Column(Modifier.padding(24.dp)) {
            Text("خواندن صوتی", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                if (!ready) "در حال آماده‌سازی موتور گفتار…" else "متن این فصل خوانده می‌شود.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { Sfx.tap(); tts.previous() }) { Icon(Icons.Filled.SkipPrevious, null) }
                IconButton(onClick = {
                    if (speaking) { tts.pause(); speaking = false }
                    else { tts.speak(text, 0, speed, pitch); speaking = true }
                }) {
                    Icon(if (speaking) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { Sfx.tap(); tts.next() }) { Icon(Icons.Filled.SkipNext, null) }
            }
            Spacer(Modifier.height(12.dp))
            Text("سرعت: ${String.format(Locale.US, "%.1f", speed)}×", fontSize = 12.sp)
            Slider(value = speed, onValueChange = { speed = it; SettingsStore.ttsSpeed = it; SettingsStore.save() }, valueRange = 0.5f..2.0f)
            Text("زیر و بمی صدا", fontSize = 12.sp)
            Slider(value = pitch, onValueChange = { pitch = it; SettingsStore.ttsPitch = it; SettingsStore.save() }, valueRange = 0.7f..1.4f)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GoToDialog(chapters: List<Chapter>, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    var q by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رفتن به فصل") },
        text = {
            Column {
                OutlinedTextField(q, { q = it }, label = { Text("جست‌وجوی عنوان یا شماره") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.height(280.dp)) {
                    items(chapters.size) { i ->
                        val c = chapters[i]
                        if (q.isBlank() || c.title.contains(q, true) || (i + 1).toString() == q) {
                            Text(
                                "${i + 1}. ${c.title}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { Sfx.tap(); onPick(i) }
                                    .padding(vertical = 10.dp),
                                fontSize = 14.sp
                            )
                            Divider()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun SelectionSheet(
    text: String,
    onDismiss: () -> Unit,
    onHighlight: (Int) -> Unit,
    onNote: (String) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDictionary: () -> Unit,
    onTranslate: () -> Unit
) {
    var showNote by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (showNote) "یادداشت" else "متن انتخاب‌شده") },
        text = {
            Column {
                Text(text.take(400) + if (text.length > 400) "…" else "", fontSize = 13.sp, maxLines = 6)
                Spacer(Modifier.height(12.dp))
                if (showNote) {
                    OutlinedTextField(note, { note = it }, label = { Text("یادداشت شما") }, minLines = 2)
                } else {
                    Text("رنگ هایلایت", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HighlightColors.forEach { c ->
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(c))
                                    .clickable { Sfx.tap(); onHighlight(c) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (showNote) onNote(note) else showNote = true }) {
                Text(if (showNote) "ذخیرهٔ یادداشت" else "افزودن یادداشت")
            }
        },
        dismissButton = {
            Row {
                IconButton(onClick = { Sfx.tap(); onCopy() }) { Icon(Icons.Filled.Highlight, "کپی") }
                IconButton(onClick = { Sfx.tap(); onShare() }) { Icon(Icons.Filled.Bookmarks, "اشتراک") }
                IconButton(onClick = { Sfx.tap(); onDictionary() }) { Icon(Icons.Filled.TextFields, "واژه‌نامه") }
                IconButton(onClick = { Sfx.tap(); onTranslate() }) { Icon(Icons.Filled.Translate, "ترجمه") }
            }
        }
    )
}

/** دکمهٔ کوچک فارسی برای نوار پایین. */
@Composable
private fun MiniPill(
    label: String,
    enabled: Boolean,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            label,
            fontSize = 10.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        )
    }
}

/** نمای همهٔ صفحات: شبکهٔ بندانگشتی همهٔ صفحه‌های کتاب، فقط برای انتخاب صفحه. */
@Composable
private fun AllPagesGrid(
    book: com.shahrour.reader.data.Book,
    currentPage: Int,
    onPick: (Int) -> Unit,
    onClose: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val thumbs = remember { androidx.compose.runtime.mutableStateMapOf<Int, androidx.compose.ui.graphics.ImageBitmap>() }
    val listState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
        initialFirstVisibleItemIndex = ((currentPage - 1) / 3).coerceAtLeast(0)
    )
    // دسته‌های ۱۰ صفحه‌ای: فقط صفحه‌های نزدیک ناحیهٔ دیده‌شدن بارگذاری می‌شوند
    val firstVisible by androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex }
    // حافظهٔ بندانگشتی محدود می‌ماند: دور از دید پاک می‌شود
    androidx.compose.runtime.LaunchedEffect(firstVisible) {
        val lo = (firstVisible / 3) - 12
        val hi = (firstVisible / 3) + 30
        thumbs.keys.toList().forEach { k -> if (k !in lo..hi) thumbs.remove(k) }
    }
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.98f))
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("همهٔ صفحات (${book.totalPages})", fontSize = 14.sp, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.TextButton(onClick = onClose) { Text("بستن") }
            }
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(book.totalPages) { idx ->
                    val pageNo = idx + 1
                    val bmp = thumbs[pageNo]
                    val inWindow = pageNo - 1 >= firstVisible - 3 && pageNo - 1 <= firstVisible + 12
                    androidx.compose.runtime.LaunchedEffect(pageNo, inWindow) {
                        if (inWindow && thumbs[pageNo] == null) {
                            val b = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                try {
                                    ctx.assets.open("pages/p%03d.jpg".format(pageNo)).use { st ->
                                        val o = android.graphics.BitmapFactory.Options().apply {
                                            inSampleSize = 4
                                            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                                        }
                                        android.graphics.BitmapFactory.decodeStream(st, null, o)
                                            ?.asImageBitmap()
                                    }
                                } catch (_: Throwable) { null }
                            }
                            if (b != null) thumbs[pageNo] = b
                        }
                    }
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (pageNo == currentPage) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .clickable { onPick(pageNo) }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (bmp != null) {
                            androidx.compose.foundation.Image(
                                bitmap = bmp,
                                contentDescription = "صفحهٔ $pageNo",
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(150.dp)
                            )
                        } else {
                            androidx.compose.foundation.layout.Box(
                                Modifier.fillMaxWidth().height(150.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("…", fontSize = 12.sp) }
                        }
                        Text("$pageNo", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

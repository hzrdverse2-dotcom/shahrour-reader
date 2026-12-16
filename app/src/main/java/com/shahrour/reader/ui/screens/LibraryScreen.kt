package com.shahrour.reader.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.Book
import com.shahrour.reader.data.Library
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.ui.components.BookCover
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    onOpen: (Book) -> Unit,
    onImport: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onSearch: () -> Unit,
    onAbout: () -> Unit,
    onAnnotations: () -> Unit,
    toast: String?,
    clearToast: () -> Unit
) {
    val ctx = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var query by remember { mutableStateOf("") }
    var shelf by remember { mutableStateOf("همه") }
    var sortMenu by remember { mutableStateOf(false) }
    var overflow by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Book?>(null) }
    var deleting by remember { mutableStateOf<Book?>(null) }

    LaunchedEffect(toast) {
        if (toast != null) {
            snackbar.showSnackbar(toast)
            clearToast()
        }
    }

    val books = Library.books
    val shelves = listOf("همه") + books.map { it.shelf }.distinct()
    val filtered = remember(books.toList(), query, shelf, SettingsStore.sortOrder) {
        books.filter { b ->
            (shelf == "همه" || b.shelf == shelf) &&
                (query.isBlank() || b.title.contains(query, true) || b.author.contains(query, true))
        }.sortedWith(
            when (SettingsStore.sortOrder) {
                "title" -> compareBy { it.title }
                "author" -> compareBy { it.author }
                "progress" -> compareByDescending { it.progress }
                else -> compareByDescending { it.lastOpenedAt }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("کتابخانه", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${books.size} کتاب • ${books.count { it.progress > 0.02 }} در حال مطالعه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, "جست‌وجو") }
                    IconButton(onClick = onStats) { Icon(Icons.Filled.Timer, "آمار") }
                    IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "تنظیمات") }
                    Box {
                        IconButton(onClick = { overflow = true }) { Icon(Icons.Filled.MoreVert, "بیشتر") }
                        DropdownMenu(expanded = overflow, onDismissRequest = { overflow = false }) {
                            DropdownMenuItem(text = { Text("یادداشت‌ها و هایلایت‌ها") }, leadingIcon = { Icon(Icons.Filled.Bookmarks, null) }, onClick = {
                                overflow = false; onAnnotations()
                            })
                            DropdownMenuItem(text = { Text(if (SettingsStore.libraryView == "grid") "نمایش فهرستی" else "نمایش شبکه‌ای") },
                                leadingIcon = { Icon(if (SettingsStore.libraryView == "grid") Icons.Filled.List else Icons.Filled.GridView, null) },
                                onClick = {
                                    overflow = false
                                    SettingsStore.libraryView = if (SettingsStore.libraryView == "grid") "list" else "grid"
                                    SettingsStore.save()
                                })
                            DropdownMenuItem(text = { Text("دربارهٔ برنامه") }, leadingIcon = { Icon(Icons.Filled.Info, null) }, onClick = {
                                overflow = false; onAbout()
                            })
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onImport,
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("افزودن کتاب") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("جست‌وجوی نام کتاب یا نویسنده…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, null) }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    shelves.take(4).forEach { s ->
                        FilterChip(selected = shelf == s, onClick = { shelf = s }, label = { Text(s, fontSize = 12.sp) })
                    }
                }
                Box {
                    IconButton(onClick = { sortMenu = true }) { Icon(Icons.Filled.Sort, "مرتب‌سازی") }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        listOf(
                            "recent" to "آخرین مطالعه",
                            "title" to "نام کتاب",
                            "author" to "نویسنده",
                            "progress" to "بیشترین پیشرفت"
                        ).forEach { (k, v) ->
                            DropdownMenuItem(text = { Text(v) }, onClick = {
                                SettingsStore.sortOrder = k; SettingsStore.save(); sortMenu = false
                            })
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyLibrary(onImport)
            } else if (SettingsStore.libraryView == "grid") {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(filtered, key = { it.id }) { b ->
                        BookTile(
                            book = b,
                            onClick = { onOpen(b) },
                            onLongClick = { editing = b },
                            onDelete = { deleting = b }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { b ->
                        BookRow(book = b, onClick = { onOpen(b) }, onLongClick = { editing = b }, onDelete = { deleting = b })
                    }
                }
            }
        }
    }

    editing?.let { b ->
        EditBookDialog(book = b, onDismiss = { editing = null }, onSave = { nb ->
            Library.upsert(nb); editing = null
        })
    }
    deleting?.let { b ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف کتاب") },
            text = { Text("«${b.title}» از کتابخانه حذف شود؟ یادداشت‌ها و بوکمارک‌های آن هم پاک می‌شوند.") },
            confirmButton = {
                TextButton(onClick = { Library.delete(b.id); deleting = null }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("انصراف") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookTile(book: Book, onClick: () -> Unit, onLongClick: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
        ) {
            BookCover(book, Modifier.fillMaxSize())
            if (book.progress > 0.005f) {
                LinearProgressIndicator(
                    progress = { book.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color(0x33000000)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(book.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        if (book.author.isNotBlank()) {
            Text(
                book.author,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (book.lastOpenedAt > 0) lastReadLabel(book.lastOpenedAt) else "افزوده‌شده",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Filled.Delete, "حذف", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookRow(book: Book, onClick: () -> Unit, onLongClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(book, Modifier.size(width = 52.dp, height = 76.dp), showTitle = false)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(book.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(book.author.ifBlank { "—" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { book.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${(book.progress * 100).toInt()}٪ • ${if (book.lastOpenedAt > 0) lastReadLabel(book.lastOpenedAt) else "خوانده نشده"}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, "حذف", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onImport: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("کتابخانه خالی است", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "برای شروع، کتابی با فرمت PDF، EPUB یا TXT از حافظهٔ گوشی اضافه کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        ExtendedFloatingActionButton(onClick = onImport, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("افزودن کتاب") })
    }
}

@Composable
private fun EditBookDialog(book: Book, onDismiss: () -> Unit, onSave: (Book) -> Unit) {
    var title by remember { mutableStateOf(book.title) }
    var author by remember { mutableStateOf(book.author) }
    var shelf by remember { mutableStateOf(book.shelf) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ویرایش اطلاعات کتاب") },
        text = {
            Column {
                OutlinedTextField(title, { title = it }, label = { Text("نام کتاب") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(author, { author = it }, label = { Text("نویسنده") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(shelf, { shelf = it }, label = { Text("قفسه") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(book.copy(title = title, author = author, shelf = shelf.ifBlank { "کتابخانه" })) }) {
                Text("ذخیره")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

fun lastReadLabel(millis: Long): String {
    val days = ((System.currentTimeMillis() - millis) / 86_400_000L).toInt()
    return when {
        days <= 0 -> "امروز"
        days == 1 -> "دیروز"
        days < 7 -> "$days روز پیش"
        days < 30 -> "${days / 7} هفته پیش"
        else -> SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(millis))
    }
}

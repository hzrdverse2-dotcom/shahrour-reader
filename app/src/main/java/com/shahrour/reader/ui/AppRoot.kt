package com.shahrour.reader.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shahrour.reader.data.Backup
import com.shahrour.reader.data.BookContent
import com.shahrour.reader.data.Library
import com.shahrour.reader.data.Reminders
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.ui.screens.AboutScreen
import com.shahrour.reader.ui.screens.AnnotationsScreen
import com.shahrour.reader.ui.screens.DictionaryScreen
import com.shahrour.reader.ui.screens.LibraryScreen
import com.shahrour.reader.ui.screens.LockScreen
import com.shahrour.reader.ui.screens.OnboardingScreen
import com.shahrour.reader.ui.screens.ReaderScreen
import com.shahrour.reader.ui.screens.SearchScreen
import com.shahrour.reader.ui.screens.SettingsScreen
import com.shahrour.reader.ui.screens.StatsScreen
import com.shahrour.reader.ui.screens.TocScreen
import com.shahrour.reader.ui.screens.TranslateScreen

@Composable
fun AppRoot(
    unlocked: Boolean,
    onUnlock: () -> Unit,
    openUri: Uri?,
    onUriConsumed: () -> Unit
) {
    val ctx = LocalContext.current
    val nav = rememberNavController()
    var gotoChapter by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var importedToast by remember { mutableStateOf<String?>(null) }
    var pickerFor by remember { mutableStateOf("book") }

    val pickBook = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = BookContent.displayName(ctx, uri)
            val b = Backup.importBookFromUri(ctx, uri, name)
            importedToast = if (b != null) "کتاب «${b.title}» افزوده شد" else "افزودن کتاب ناموفق بود"
            if (b != null) {
                BookContent.extractCover(ctx, b)?.let { Library.upsert(b.copy(coverPath = it)) }
                nav.navigate("reader/${b.id}")
            }
        }
    }
    val pickRestore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            val payload = bytes?.let { Backup.parse(it) }
            if (payload != null) {
                Backup.restore(ctx, payload)
                importedToast = "نسخهٔ پشتیبان بازیابی شد"
            } else importedToast = "فایل پشتیبان معتبر نبود"
        }
    }

    // handle "open with" from another app
    LaunchedEffect(openUri) {
        val uri = openUri ?: return@LaunchedEffect
        val name = BookContent.displayName(ctx, uri)
        val b = Backup.importBookFromUri(ctx, uri, name)
        if (b != null) {
            importedToast = "کتاب «${b.title}» افزوده شد"
            nav.navigate("reader/${b.id}")
        }
        onUriConsumed()
    }

    // notification permission + reminder scheduling
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (SettingsStore.reminderOn) Reminders.schedule(ctx, SettingsStore.reminderHour, SettingsStore.reminderMinute)
    }

    if (!unlocked) {
        LockScreen(onUnlock = onUnlock)
        return
    }

    var splashDone by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {
        val builtIn = Library.books.firstOrNull { it.builtIn }
        NavHost(
            navController = nav,
            startDestination = if (builtIn != null) "reader/${builtIn.id}" else "library"
        ) {
            composable("library") {
                LibraryScreen(
                    onOpen = { book -> nav.navigate("reader/${book.id}") },
                    onImport = { },
                    onSettings = { nav.navigate("settings") },
                    onStats = { nav.navigate("stats") },
                    onSearch = { nav.navigate("search") },
                    onAbout = { nav.navigate("about") },
                    onAnnotations = { nav.navigate("annotations") },
                    toast = importedToast,
                    clearToast = { importedToast = null }
                )
            }
            composable("reader/{id}") { entry ->
                val id = entry.arguments?.getString("id") ?: return@composable
                ReaderScreen(
                    bookId = id,
                    jumpChapter = gotoChapter?.takeIf { it.first == id }?.second,
                    onJumpHandled = { gotoChapter = null },
                    onBack = { nav.popBackStack() },
                    onToc = { nav.navigate("toc/$id") },
                    onSearchInBook = { nav.navigate("search/$id") },
                    onAnnotations = { nav.navigate("annotations/$id") },
                    onDictionary = { word -> nav.navigate("dict/$word") },
                    onTranslate = { text -> nav.navigate("translate/$text") },
                    onStats = { nav.navigate("stats/$id") },
                    onSettings = { nav.navigate("settings") }
                )
            }
            composable("toc/{id}") { entry ->
                TocScreen(
                    bookId = entry.arguments?.getString("id") ?: "",
                    onBack = { nav.popBackStack() },
                    onPick = { idx ->
                        gotoChapter = (entry.arguments?.getString("id") ?: "") to idx
                        nav.popBackStack()
                    }
                )
            }
            composable("search/{id}") { entry ->
                SearchScreen(entry.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() })
            }
            composable("search") { SearchScreen(null, onBack = { nav.popBackStack() }) }
            composable("annotations/{id}") { entry ->
                AnnotationsScreen(entry.arguments?.getString("id"), onBack = { nav.popBackStack() })
            }
            composable("annotations") { AnnotationsScreen(null, onBack = { nav.popBackStack() }) }
            composable("dict/{word}") { entry ->
                DictionaryScreen(entry.arguments?.getString("word") ?: "", onBack = { nav.popBackStack() })
            }
            composable("translate/{text}") { entry ->
                TranslateScreen(entry.arguments?.getString("text") ?: "", onBack = { nav.popBackStack() })
            }
            composable("stats") { StatsScreen(null, onBack = { nav.popBackStack() }) }
            composable("stats/{id}") { entry ->
                StatsScreen(entry.arguments?.getString("id"), onBack = { nav.popBackStack() })
            }
            composable("settings") {
                SettingsScreen(
                    onBack = { nav.popBackStack() },
                    onBackup = { pickRestore.launch(arrayOf("application/zip", "*/*")) }
                )
            }
            composable("about") { AboutScreen(onBack = { nav.popBackStack() }) }
        }
        if (!splashDone) {
            com.shahrour.reader.ui.screens.SplashOverlay(onFinished = { splashDone = true })
        }
    }
}

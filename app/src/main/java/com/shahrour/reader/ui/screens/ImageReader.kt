package com.shahrour.reader.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.Book
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the bundled book as page images (159 scanned pages) — no import, fully offline. */
@Composable
fun ImageReader(
    book: Book,
    startPage: Int,
    onPage: (Int) -> Unit,
    pal: Palette,
    onTapCenter: () -> Unit
) {
    val ctx = LocalContext.current
    val total = book.totalPages.coerceAtLeast(1)
    val pager = rememberPagerState(
        initialPage = (startPage - 1).coerceIn(0, total - 1),
        pageCount = { total }
    )
    LaunchedEffect(pager.currentPage) { onPage(pager.currentPage + 1) }

    HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
        val asset = "pages/p%03d.jpg".format(page + 1)
        var bmp by remember(asset) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(asset) {
            bmp = withContext(Dispatchers.IO) {
                try {
                    ctx.assets.open(asset).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                } catch (_: Throwable) {
                    null
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(pal.bg)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { off ->
                            val w = size.width
                            when {
                                off.x < w * 0.28 -> onTapCenter()
                                off.x > w * 0.72 -> onTapCenter()
                                else -> onTapCenter()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val img = bmp
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = "صفحهٔ ${page + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 52.dp)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("…", fontSize = 28.sp, color = pal.muted)
                    Text("در حال بارگذاری صفحه", fontSize = 12.sp, color = pal.muted)
                }
            }
            Text(
                "${page + 1} / $total",
                fontSize = 11.sp,
                color = pal.muted,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
            )
        }
    }
}

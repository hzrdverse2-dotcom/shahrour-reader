package com.shahrour.reader.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.Book
import com.shahrour.reader.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the bundled book as page images (159 pages) — no import, fully offline. */
@Composable
fun ImageReader(
    book: Book,
    startPage: Int,
    onPage: (Int) -> Unit,
    pal: Palette,
    onTapCenter: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val ctx = LocalContext.current
    val total = book.totalPages.coerceAtLeast(1)
    val pager = rememberPagerState(
        initialPage = (startPage - 1).coerceIn(0, total - 1),
        pageCount = { total }
    )
    LaunchedEffect(pager.currentPage) { onPage(pager.currentPage + 1) }

    // دکمه‌های «صفحهٔ قبل/بعد» پایین صفحه، پاگر را هم همراه می‌کنند
    LaunchedEffect(startPage) {
        val target = (startPage - 1).coerceIn(0, total - 1)
        if (pager.currentPage != target) pager.animateScrollToPage(target)
    }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var boxW by remember { mutableFloatStateOf(1f) }
    var boxH by remember { mutableFloatStateOf(1f) }
    val maxZoom = 5f

    // وقتی صفحه عوض می‌شود، بزرگ‌نمایی به حالت عادی برمی‌گردد
    LaunchedEffect(pager.currentPage) {
        zoom = 1f; panX = 0f; panY = 0f
    }

    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = zoom <= 1.01f
    ) { page ->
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
                .onSizeChanged { boxW = it.width.toFloat().coerceAtLeast(1f); boxH = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { off ->
                            val w = size.width
                            if (zoom <= 1.01f) {
                                // راست‌به‌چپ: نیمهٔ راست = صفحهٔ قبل، نیمهٔ چپ = صفحهٔ بعد
                                if (off.x > w / 2) onPrev() else onNext()
                            } else {
                                onTapCenter()
                            }
                        },
                        onDoubleTap = {
                            if (zoom > 1.01f) { zoom = 1f; panX = 0f; panY = 0f } else zoom = 2.5f
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        val newZoom = (zoom * zoomChange).coerceIn(1f, maxZoom)
                        if (newZoom > 1.01f) {
                            val maxX = (boxW * (newZoom - 1f)) / 2f
                            val maxY = (boxH * (newZoom - 1f)) / 2f
                            panX = (panX + pan.x).coerceIn(-maxX, maxX)
                            panY = (panY + pan.y).coerceIn(-maxY, maxY)
                        } else {
                            panX = 0f; panY = 0f
                        }
                        zoom = newZoom
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val img = bmp
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = "صفحهٔ ${page + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panX
                            translationY = panY
                        }
                        .padding(horizontal = 4.dp, vertical = 52.dp)
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("…", fontSize = 28.sp, color = pal.muted)
                    Text("در حال بارگذاری صفحه", fontSize = 12.sp, color = pal.muted)
                }
            }
            if (zoom <= 1.01f) {
                Text(
                    "${page + 1} / $total",
                    fontSize = 11.sp,
                    color = pal.muted,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
                )
            }
        }
    }
}

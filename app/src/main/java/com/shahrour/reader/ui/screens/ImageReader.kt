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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateMapOf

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

    // فقط چند صفحهٔ نزدیک نگه داشته می‌شود تا حافظه پر نشود و برنامه هنگ نکند
    val cache = remember { mutableStateMapOf<Int, ImageBitmap>() }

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

    Box(Modifier.fillMaxSize()) {
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = zoom <= 1.01f
    ) { page ->
        // بارگذاری تنبل: صفحهٔ جاری و همسایه‌ها، بقیه رها می‌شوند
        LaunchedEffect(page) {
            val need = listOf(page - 1, page, page + 1).filter { it in 0 until total }
            // پاک کردن صفحه‌های دورتر از پنجرهٔ ۳ تایی
            cache.keys.toList().forEach { k ->
                if (k !in need) cache.remove(k)
            }
            need.forEach { p ->
                if (cache[p] == null) {
                    val bmp = withContext(Dispatchers.IO) {
                        try {
                            ctx.assets.open("pages/p%03d.jpg".format(p + 1)).use { stream ->
                                val opts = BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 }
                                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                            }
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    if (bmp != null) cache[p] = bmp
                }
            }
        }
        val bmp = cache[page]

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

        // دکمه‌های همیشگی پایین صفحه — راست‌به‌چپ: راست «صفحهٔ قبل»، چپ «صفحهٔ بعد»
        if (zoom <= 1.01f) {
            NavButton(
                left = false,
                enabled = pager.currentPage > 0,
                pal = pal,
                onClick = onPrev,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
            )
            NavButton(
                left = true,
                enabled = pager.currentPage < total - 1,
                pal = pal,
                onClick = onNext,
                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
            )
        }
    }
}

@Composable
private fun NavButton(
    left: Boolean,
    enabled: Boolean,
    pal: Palette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(46.dp),
        colors = androidx.compose.material3.IconButtonDefaults.filledIconButtonColors(
            containerColor = pal.surface.copy(alpha = 0.85f),
            contentColor = pal.text,
            disabledContainerColor = pal.surface.copy(alpha = 0.35f),
            disabledContentColor = pal.muted
        )
    ) {
        Icon(
            imageVector = if (left) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (left) "صفحهٔ بعد" else "صفحهٔ قبل"
        )
    }
}

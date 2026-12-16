package com.shahrour.reader.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.ui.theme.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** یک صفحهٔ کتاب با زوم، جابه‌جایی و لمس برای ورق زدن. */
@Composable
fun PageContent(
    page: Int,
    total: Int,
    cache: MutableMap<Int, ImageBitmap>,
    ctx: Context,
    pal: Palette,
    zoom: Float,
    panX: Float,
    panY: Float,
    boxW: Float,
    boxH: Float,
    maxZoom: Float,
    onZoom: (Float, Float, Float) -> Unit,
    onSize: (Float, Float) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTapCenter: () -> Unit,
    onLongPressPage: () -> Unit,
    onSharePage: () -> Unit,
    onCopyPage: () -> Unit
) {
    // بارگذاری تنبل: صفحهٔ جاری و همسایه‌ها
    LaunchedEffect(page) {
        val need = listOf(page - 1, page, page + 1).filter { it in 0 until total }
        cache.keys.toList().forEach { k -> if (k !in need) cache.remove(k) }
        need.forEach { p ->
            if (cache[p] == null) {
                val bmp = withContext(Dispatchers.IO) {
                    try {
                        ctx.assets.open("pages/p%03d.jpg".format(p + 1)).use { stream ->
                            val opts = BitmapFactory.Options().apply {
                                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                            }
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

    Box(
        Modifier
            .fillMaxSize()
            .background(pal.bg)
            .onSizeChanged { onSize(it.width.toFloat().coerceAtLeast(1f), it.height.toFloat().coerceAtLeast(1f)) }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { off ->
                        val w = size.width
                        if (zoom <= 1.01f) {
                            // راست‌به‌چپ: نیمهٔ راست = صفحهٔ قبل، نیمهٔ چپ = صفحهٔ بعد
                            if (off.x > w / 2) onPrev() else onNext()
                        } else onTapCenter()
                    },
                    onDoubleTap = {
                        if (zoom > 1.01f) onZoom(1f, 0f, 0f) else onZoom(2.5f, 0f, 0f)
                    },
                    onLongPress = { onLongPressPage() }
                )
            }
            .pointerInput(Unit) {
                // فقط حرکت دو انگشتی برای زوم؛ کشیدن یک انگشتی به پاگر می‌رسد تا صفحه عوض شود
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val newZoom = (zoom * zoomChange).coerceIn(1f, maxZoom)
                            if (newZoom > 1.01f) {
                                val maxX = (boxW * (newZoom - 1f)) / 2f
                                val maxY = (boxH * (newZoom - 1f)) / 2f
                                onZoom(
                                    newZoom,
                                    (panX + pan.x).coerceIn(-maxX, maxX),
                                    (panY + pan.y).coerceIn(-maxY, maxY)
                                )
                            } else onZoom(newZoom, 0f, 0f)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = cache[page]
        if (bmp != null) {
            Image(
                bitmap = bmp,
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

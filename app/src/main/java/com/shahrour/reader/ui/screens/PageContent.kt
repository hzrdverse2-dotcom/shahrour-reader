package com.shahrour.reader.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.roundToInt

/** وضعیت زوم/جابه‌جایی مشترک بین همهٔ صفحه‌ها (مستقل از اینکه کدام صفحه دیده می‌شود). */
class ZoomState {
    var scale by androidx.compose.runtime.mutableFloatStateOf(1f)
    var offset by androidx.compose.runtime.mutableStateOf(Offset.Zero)
    var boxW by androidx.compose.runtime.mutableFloatStateOf(1f)
    var boxH by androidx.compose.runtime.mutableFloatStateOf(1f)
    val maxZoom = 16f
}

/** یک صفحهٔ کتاب با زوم آزاد، جابه‌جایی و لمس برای ورق زدن. */
@Composable
fun PageContent(
    page: Int,
    total: Int,
    cache: MutableMap<Int, ImageBitmap>,
    ctx: Context,
    pal: Palette,
    zs: ZoomState,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTapCenter: () -> Unit,
    onLongPressPage: () -> Unit,
    onSwipeAxis: (Boolean) -> Unit = {},
    tint: androidx.compose.ui.graphics.Color? = null
) {
    // بارگذاری تنبل: صفحهٔ جاری و همسایه‌ها؛ تصویر با کیفیت کامل برای زوم عمیق
    LaunchedEffect(page) {
        val need = listOf(page - 1, page, page + 1).filter { it in 0 until total }
        cache.keys.toList().forEach { k -> if (k !in need) cache.remove(k) }
        need.forEach { p ->
            if (cache[p] == null) {
                val bmp = withContext(Dispatchers.IO) {
                    try {
                        ctx.assets.open("pages/p%03d.jpg".format(p + 1)).use { stream ->
                            val opts = BitmapFactory.Options().apply {
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                                inScaled = false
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
            .onSizeChanged {
                zs.boxW = it.width.toFloat().coerceAtLeast(1f)
                zs.boxH = it.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { off ->
                        val w = size.width
                        if (zs.scale <= 1.01f) {
                            // راست‌به‌چپ: نیمهٔ راست = صفحهٔ قبل، نیمهٔ چپ = صفحهٔ بعد
                            if (off.x > w / 2) onPrev() else onNext()
                        } else onTapCenter()
                    },
                    onDoubleTap = {
                        if (zs.scale > 1.01f) {
                            zs.scale = 1f; zs.offset = Offset.Zero
                        } else zs.scale = 2.5f
                    },
                    onLongPress = { onLongPressPage() }
                )
            }
            .pointerInput(Unit) {
                // زوم با دو انگشت (تا ۱۶ برابر) و جابه‌جایی با انگشت روی صفحهٔ بزرگ‌شده
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed >= 2) {
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val newScale = (zs.scale * zoomChange).coerceIn(1f, zs.maxZoom)
                            val maxX = (zs.boxW * (newScale - 1f)) / 2f
                            val maxY = (zs.boxH * (newScale - 1f)) / 2f
                            zs.scale = newScale
                            zs.offset = Offset(
                                (zs.offset.x + pan.x).coerceIn(-maxX, maxX),
                                (zs.offset.y + pan.y).coerceIn(-maxY, maxY)
                            )
                            event.changes.forEach { it.consume() }
                        } else if (pressed == 1 && zs.scale > 1.01f) {
                            // یک انگشت روی صفحهٔ بزرگ‌شده = جابه‌جایی
                            val pan = event.calculatePan()
                            if (pan != Offset.Zero) {
                                val maxX = (zs.boxW * (zs.scale - 1f)) / 2f
                                val maxY = (zs.boxH * (zs.scale - 1f)) / 2f
                                zs.offset = Offset(
                                    (zs.offset.x + pan.x).coerceIn(-maxX, maxX),
                                    (zs.offset.y + pan.y).coerceIn(-maxY, maxY)
                                )
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                // تشخیص جهت از حرکت انگشت: عمودی = اسکرول، افقی = ورق زدن
                var start: Offset? = null
                var used = false
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    start = down.position
                    var decided = false
                    do {
                        val ev = awaitPointerEvent()
                        val change = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.first()
                        if (!decided && !used && zs.scale <= 1.01f) {
                            val d = change.position - start!!
                            if (kotlin.math.abs(d.x) > 28f || kotlin.math.abs(d.y) > 28f) {
                                decided = true
                                used = true
                                onSwipeAxis(kotlin.math.abs(d.y) > kotlin.math.abs(d.x))
                            }
                        }
                    } while (ev.changes.any { it.pressed })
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
                colorFilter = if (tint != null) androidx.compose.ui.graphics.ColorFilter.tint(
                    tint, androidx.compose.ui.graphics.BlendMode.Modulate
                ) else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zs.scale
                        scaleY = zs.scale
                        translationX = zs.offset.x
                        translationY = zs.offset.y
                    }
                    .padding(horizontal = 2.dp, vertical = 34.dp)
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("…", fontSize = 28.sp, color = pal.muted)
                Text("در حال بارگذاری صفحه", fontSize = 12.sp, color = pal.muted)
            }
        }
        if (zs.scale <= 1.01f) {
            Text(
                "${page + 1} / $total",
                fontSize = 11.sp,
                color = pal.muted,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
            )
        }
    }
}

/** درصد زوم برای نشان دادن به کاربر. */
fun zoomPercent(zs: ZoomState): Int = (zs.scale * 100).roundToInt()

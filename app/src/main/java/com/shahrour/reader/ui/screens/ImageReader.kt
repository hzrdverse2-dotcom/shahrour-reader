package com.shahrour.reader.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shahrour.reader.data.Book
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.ui.theme.Palette

/** کتاب تصویری: هم ورق زدن افقی (راست‌به‌چپ) و هم اسکرول عمودی، با زوم و اشتراک‌گذاری. */
@Composable
fun ImageReader(
    book: Book,
    startPage: Int,
    onPage: (Int) -> Unit,
    pal: Palette,
    onTapCenter: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSharePage: (Int) -> Unit,
    onCopyPageText: (Int) -> Unit,
    onLongPressPage: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val total = book.totalPages.coerceAtLeast(1)
    val pager = rememberPagerState(
        initialPage = (startPage - 1).coerceIn(0, total - 1),
        pageCount = { total }
    )
    LaunchedEffect(pager.currentPage) { onPage(pager.currentPage + 1) }

    LaunchedEffect(startPage) {
        val target = (startPage - 1).coerceIn(0, total - 1)
        if (pager.currentPage != target) pager.animateScrollToPage(target)
    }

    val cache = remember { mutableStateMapOf<Int, ImageBitmap>() }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var boxW by remember { mutableFloatStateOf(1f) }
    var boxH by remember { mutableFloatStateOf(1f) }
    val maxZoom = 5f

    LaunchedEffect(pager.currentPage) { zoom = 1f; panX = 0f; panY = 0f }

    val vertical = SettingsStore.pageDirection == "vertical"
    val current = pager.currentPage

    Box(Modifier.fillMaxSize()) {
        if (vertical) {
            VerticalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = zoom <= 1.01f
            ) { page ->
                PageContent(
                    page = page, total = total, cache = cache, ctx = ctx, pal = pal,
                    zoom = zoom, panX = panX, panY = panY, boxW = boxW, boxH = boxH, maxZoom = maxZoom,
                    onZoom = { z, px, py -> zoom = z; panX = px; panY = py },
                    onSize = { w, h -> boxW = w; boxH = h },
                    onPrev = onPrev, onNext = onNext, onTapCenter = onTapCenter,
                    onLongPressPage = onLongPressPage,
                    onSharePage = { onSharePage(page) },
                    onCopyPage = { onCopyPageText(page) }
                )
            }
        } else {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = zoom <= 1.01f
            ) { page ->
                PageContent(
                    page = page, total = total, cache = cache, ctx = ctx, pal = pal,
                    zoom = zoom, panX = panX, panY = panY, boxW = boxW, boxH = boxH, maxZoom = maxZoom,
                    onZoom = { z, px, py -> zoom = z; panX = px; panY = py },
                    onSize = { w, h -> boxW = w; boxH = h },
                    onPrev = onPrev, onNext = onNext, onTapCenter = onTapCenter,
                    onLongPressPage = onLongPressPage,
                    onSharePage = { onSharePage(page) },
                    onCopyPage = { onCopyPageText(page) }
                )
            }
        }

        // فرستادن صفحه و کپی متن آن
        FilledTonalIconButton(
            onClick = { onSharePage(current) },
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(40.dp)
        ) { Icon(Icons.Filled.Share, contentDescription = "فرستادن صفحه") }

        FilledTonalIconButton(
            onClick = { onCopyPageText(current) },
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp).size(40.dp)
        ) { Icon(Icons.Filled.ContentCopy, contentDescription = "کپی متن صفحه") }

        // دکمه‌های پایین — راست‌به‌چپ: راست «صفحهٔ قبل»، چپ «صفحهٔ بعد»
        if (zoom <= 1.01f) {
            NavButton(false, current > 0, pal, onPrev, Modifier.align(Alignment.BottomStart).padding(10.dp))
            NavButton(true, current < total - 1, pal, onNext, Modifier.align(Alignment.BottomEnd).padding(10.dp))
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
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(46.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = pal.surface.copy(alpha = 0.85f),
            contentColor = pal.text,
            disabledContainerColor = pal.surface.copy(alpha = 0.35f),
            disabledContentColor = pal.muted
        )
    ) {
        Icon(
            imageVector = if (left) Icons.AutoMirrored.Filled.KeyboardArrowLeft
            else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (left) "صفحهٔ بعد" else "صفحهٔ قبل"
        )
    }
}

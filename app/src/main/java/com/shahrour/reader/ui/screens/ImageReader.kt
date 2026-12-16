package com.shahrour.reader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.Book
import com.shahrour.reader.ui.theme.Palette

/**
 * کتاب تصویری: ورق زدن افقی و اسکرول عمودی، زوم آزاد تا ۱۶ برابر که تا برگرداندن دستی باقی می‌ماند،
 * با تشخیص خودکار جهت از روی حرکت انگشت.
 */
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
    // زوم بین صفحه‌ها حفظ می‌شود؛ فقط با زوم دستی به عقب برمی‌گردد
    val zs = remember { ZoomState() }

    // جهت: دستی (از دکمه) یا خودکار از روی حرکت انگشت
    var direction by remember { mutableFloatStateOf(if (com.shahrour.reader.data.SettingsStore.pageDirection == "vertical") 1f else 0f) }
    LaunchedEffect(Unit) {
        com.shahrour.reader.data.SettingsStore.pageDirectionFlow.collect { d ->
            direction = if (d == "vertical") 1f else 0f
        }
    }

    val vertical = direction >= 0.5f
    val current = pager.currentPage

    Box(Modifier.fillMaxSize()) {
        if (vertical) {
            VerticalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = zs.scale <= 1.01f
            ) { page ->
                PageContent(
                    page = page, total = total, cache = cache, ctx = ctx, pal = pal, zs = zs,
                    onPrev = onPrev, onNext = onNext, onTapCenter = onTapCenter,
                    onLongPressPage = onLongPressPage,
                    onSwipeAxis = { isVertical ->
                        val want = if (isVertical) "vertical" else "horizontal"
                        if (com.shahrour.reader.data.SettingsStore.pageDirection != want) {
                            com.shahrour.reader.data.SettingsStore.pageDirection = want
                            com.shahrour.reader.data.SettingsStore.save()
                        }
                    }
                )
            }
        } else {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = zs.scale <= 1.01f
            ) { page ->
                PageContent(
                    page = page, total = total, cache = cache, ctx = ctx, pal = pal, zs = zs,
                    onPrev = onPrev, onNext = onNext, onTapCenter = onTapCenter,
                    onLongPressPage = onLongPressPage,
                    onSwipeAxis = { isVertical ->
                        val want = if (isVertical) "vertical" else "horizontal"
                        if (com.shahrour.reader.data.SettingsStore.pageDirection != want) {
                            com.shahrour.reader.data.SettingsStore.pageDirection = want
                            com.shahrour.reader.data.SettingsStore.save()
                        }
                    }
                )
            }
        }

        // جهت‌ها: بکشید تا خودکار تشخیص داده شود؛ دکمه هم برای تغییر دستی
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .background(pal.surface.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                if (vertical) "اسکرول عمودی" else "ورق افقی",
                fontSize = 10.sp,
                color = pal.muted
            )
        }

        // کارهای صفحه — بالای تصویر، همیشه در دسترس
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp)
                .background(pal.surface.copy(alpha = 0.92f), RoundedCornerShape(20.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TopAction(Icons.Filled.Edit, "ویرایش متن", pal) { onLongPressPage() }
            TopAction(Icons.Filled.Palette, "رنگ متن", pal) { onLongPressPage() }
            TopAction(Icons.Filled.ContentCopy, "کپی متن", pal) { onCopyPageText(current) }
            TopAction(Icons.Filled.Share, "فرستادن صفحه", pal) { onSharePage(current) }
        }

        // بازگشت سریع زوم به ۱۰۰٪
        if (zs.scale > 1.01f) {
            FilledTonalIconButton(
                onClick = { com.shahrour.reader.data.Sfx.click(); zs.scale = 1f; zs.offset = Offset.Zero },
                modifier = Modifier.align(Alignment.CenterStart).padding(8.dp).size(40.dp)
            ) { Icon(Icons.Filled.ZoomOutMap, contentDescription = "بازگشت زوم") }
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(8.dp)
                    .background(pal.surface.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("${zoomPercent(zs)}٪", fontSize = 10.sp, color = pal.muted)
            }
        }

        // نوار پایین: «صفحهٔ قبل» — «فارسی/جهت» — «صفحهٔ بعد»
        if (zs.scale <= 1.01f) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // راست‌به‌چپ: سمت راست «صفحهٔ قبل»
                BottomPill("صفحهٔ قبل", pal, enabled = current > 0) {
                    com.shahrour.reader.data.Sfx.page(); onPrev()
                }
                BottomPill(
                    if (vertical) "فارسی · عمودی" else "فارسی · افقی",
                    pal,
                    enabled = true,
                    highlight = true
                ) {
                    com.shahrour.reader.data.Sfx.tap()
                    val want = if (vertical) "horizontal" else "vertical"
                    com.shahrour.reader.data.SettingsStore.pageDirection = want
                    com.shahrour.reader.data.SettingsStore.save()
                }
                BottomPill("صفحهٔ بعد", pal, enabled = current < total - 1) {
                    com.shahrour.reader.data.Sfx.page(); onNext()
                }
            }
        }
    }
}

@Composable
private fun BottomPill(
    label: String,
    pal: Palette,
    enabled: Boolean,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .background(
                if (highlight) pal.surface.copy(alpha = 0.95f) else pal.surface.copy(alpha = 0.85f),
                RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            fontSize = 12.sp,
            color = if (enabled) pal.text else pal.muted.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun TopAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    pal: Palette,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(50))
            .clickable { com.shahrour.reader.data.Sfx.tap(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = pal.text, modifier = Modifier.size(19.dp))
    }
}

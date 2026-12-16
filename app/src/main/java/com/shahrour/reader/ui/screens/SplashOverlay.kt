package com.shahrour.reader.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** نمایش جلد کتاب هنگام اجرا؛ پس از ۴ ثانیه آرام محو می‌شود و برنامه شروع می‌شود. */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember { mutableStateOf<ImageBitmap?>(null) }
    var visible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        bmp = withContext(Dispatchers.IO) {
            try {
                ctx.assets.open("splash.jpg").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            } catch (_: Throwable) {
                null
            }
        }
        kotlinx.coroutines.delay(4000)
        visible = false
        onFinished()
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(700))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFFF7F5F0)),
            contentAlignment = Alignment.Center
        ) {
            val img = bmp
            if (img != null) {
                Image(
                    bitmap = img,
                    contentDescription = "جلد کتاب",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(12.dp)
                )
            }
        }
    }
}

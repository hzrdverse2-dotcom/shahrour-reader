package com.shahrour.reader

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.ui.AppRoot
import com.shahrour.reader.ui.theme.ReaderTheme

class MainActivity : ComponentActivity() {

    private var pendingUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CurrentActivity.weak = java.lang.ref.WeakReference(this)
        pendingUri = intent?.data
        // همهٔ صفحه‌ها راست‌به‌چپ
        window.decorView.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
            ReaderTheme {
                var unlocked by remember { mutableStateOf(!SettingsStore.appLock || SettingsStore.pin.isBlank()) }
                AppRoot(
                    unlocked = unlocked,
                    onUnlock = { unlocked = true },
                    openUri = pendingUri,
                    onUriConsumed = { pendingUri = null }
                )
            }
            }
        }
        applyBrightness()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingUri = intent.data
    }

    override fun onResume() {
        super.onResume()
        applyBrightness()
        if (SettingsStore.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (SettingsStore.lockRotation) {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun applyBrightness() {
        val b = SettingsStore.brightness
        if (b < 0f) {
            window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
        } else {
            window.attributes = window.attributes.apply { screenBrightness = b.coerceIn(0.05f, 1f) }
        }
    }
}

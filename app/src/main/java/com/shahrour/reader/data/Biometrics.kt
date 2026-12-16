package com.shahrour.reader.data

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi

/** Fingerprint unlock without extra libraries (API 28+). */
object Biometrics {

    fun available(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 28) return false
        return try {
            val bm = ctx.getSystemService(BiometricManager::class.java)
            bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } catch (t: Throwable) {
            false
        }
    }

    @RequiresApi(28)
    fun prompt(ctx: Context, title: String, onSuccess: () -> Unit) {
        if (Build.VERSION.SDK_INT < 28) return
        try {
            val executor = ctx.mainExecutor
            val prompt = BiometricPrompt.Builder(ctx)
                .setTitle(title)
                .setNegativeButton("استفاده از رمز", executor) { _, _ -> }
                .build()
            prompt.authenticate(
                CancellationSignal(),
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }
                }
            )
        } catch (t: Throwable) {
            // device without biometrics
        }
    }
}

package com.aarush.localtally.listener

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.widget.Toast

object OtpClipboardHelper {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingClearRunnable: Runnable? = null

    fun copyOtpSecurely(context: Context, otp: String, clearAfterMs: Long = 120_000L) {
        val appContext = context.applicationContext
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return

        val clip = ClipData.newPlainText("OTP", otp).apply {
            description.extras = PersistableBundle().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                } else {
                    putBoolean("android.content.extra.IS_SENSITIVE", true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)

        // Suppress manual Toast on Android 13+ (system displays native masked clipboard overlay)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            mainHandler.post {
                Toast.makeText(appContext, "OTP copied (auto-clears)", Toast.LENGTH_SHORT).show()
            }
        }

        // Schedule clipboard scrub on OTP expiry (API 28+)
        pendingClearRunnable?.let { mainHandler.removeCallbacks(it) }
        val clearTask = Runnable {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val current = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                    if (current == otp) {
                        clipboard.clearPrimaryClip()
                    }
                }
            } catch (_: SecurityException) {
                // App not in foreground when clearing clipboard on newer Android versions; safe to ignore
            }
        }
        pendingClearRunnable = clearTask
        mainHandler.postDelayed(clearTask, clearAfterMs.coerceIn(15_000L, 600_000L))
    }
}

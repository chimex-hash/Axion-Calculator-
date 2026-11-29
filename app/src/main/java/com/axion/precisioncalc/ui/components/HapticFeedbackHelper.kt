package com.axion.precisioncalc.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

object HapticFeedbackHelper {
    @Suppress("DEPRECATION")
    fun performTap(view: View, context: Context, enabled: Boolean) {
        if (!enabled) return

        val handled = view.performHapticFeedback(
            HapticFeedbackConstants.KEYBOARD_TAP,
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
        )

        val systemTouchHapticsEnabled = try {
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            ) == 1
        } catch (_: Exception) {
            true
        }

        // On Android 13+ FLAG_IGNORE_GLOBAL_SETTING may be ignored when system touch feedback is off,
        // or some OEM devices return false; fall back to Vibrator/VibratorManager so the key click
        // reliably triggers crisp tactile feedback whenever the app's Haptic Feedback toggle is on.
        if (!handled || !systemTouchHapticsEnabled) {
            vibrateFallback(context)
        }
    }

    private fun vibrateFallback(context: Context) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator == null || !vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        } catch (_: Exception) {
            // Safely ignore if vibrator hardware is unavailable
        }
    }
}

@Composable
fun rememberAxionHapticTrigger(enabled: Boolean): () -> Unit {
    val view = LocalView.current
    val context = LocalContext.current
    val currentEnabled by rememberUpdatedState(enabled)
    return {
        HapticFeedbackHelper.performTap(view = view, context = context, enabled = currentEnabled)
    }
}

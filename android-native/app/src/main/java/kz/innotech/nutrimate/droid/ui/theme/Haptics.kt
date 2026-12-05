package kz.innotech.nutrimate.droid.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import kz.innotech.nutrimate.droid.data.Haptic

/** Вибро «как в iOS»: soft/light/medium/rigid/heavy/selection/success. */
class Haptics(context: Context?) {
    private val vibrator: Vibrator? = context?.let {
        if (Build.VERSION.SDK_INT >= 31) (it.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        else @Suppress("DEPRECATION") (it.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
    }

    fun play(h: Haptic) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = when (h) {
            Haptic.SELECTION -> VibrationEffect.createOneShot(6, 60)
            Haptic.SOFT -> VibrationEffect.createOneShot(14, 60)
            Haptic.LIGHT -> VibrationEffect.createOneShot(10, 90)
            Haptic.MEDIUM -> VibrationEffect.createOneShot(16, 150)
            Haptic.RIGID -> VibrationEffect.createOneShot(10, 220)
            Haptic.HEAVY -> VibrationEffect.createOneShot(28, 255)
            Haptic.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 14, 90, 22), intArrayOf(0, 140, 0, 220), -1)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            else v.vibrate(effect)
        }
    }
}

val LocalHaptics = staticCompositionLocalOf { Haptics(null) }

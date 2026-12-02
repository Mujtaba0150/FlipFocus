package dev.focusdown.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * The warning during the countdown after a pickup: a beep and a buzz each second, both
 * stronger as the session gets closer to failing, and doubled for the last three seconds.
 * Separate from the gentler "timer finished" alert, and played as an alarm so it's heard even
 * with the phone on silent.
 */
class PickupWarning(private val context: Context) {

    private var tones: ToneGenerator? = null
    private var tonesVolume = -1
    private var lastSecond = -1

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    /**
     * Called on each tick of the countdown, with [secondsLeft] of [totalSeconds]. Each second
     * warns once, however often it's called.
     */
    fun tick(secondsLeft: Int, totalSeconds: Int, sound: Boolean, vibrate: Boolean) {
        if (secondsLeft == lastSecond) return
        lastSecond = secondsLeft
        // 0 on the first second, 1 on the last.
        val level = if (totalSeconds <= 1) 1f else ((totalSeconds - secondsLeft).toFloat() / (totalSeconds - 1)).coerceIn(0f, 1f)
        val urgent = secondsLeft <= URGENT_SECONDS
        if (sound) beep(level, urgent)
        if (vibrate) buzz(level, urgent)
    }

    /** The phone is back down, or the countdown is over: silence, ready for the next pickup. */
    fun stop() {
        if (lastSecond == -1 && tones == null) return
        lastSecond = -1
        tones?.stopTone()
        tones?.release()
        tones = null
        tonesVolume = -1
        runCatching { vibrator.cancel() }
    }

    private fun beep(level: Float, urgent: Boolean) {
        val volume = (MIN_VOLUME + (ToneGenerator.MAX_VOLUME - MIN_VOLUME) * level).toInt()
        // A ToneGenerator's volume is fixed, so a louder second needs a new one.
        if (volume != tonesVolume) {
            tones?.release()
            tones = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, volume) }.getOrNull()
            tonesVolume = volume
        }
        val tone = if (urgent) ToneGenerator.TONE_CDMA_HIGH_PBX_SS else ToneGenerator.TONE_CDMA_HIGH_L
        tones?.startTone(tone, if (urgent) 900 else 350)
    }

    private fun buzz(level: Float, urgent: Boolean) {
        val effect = when {
            urgent -> VibrationEffect.createWaveform(longArrayOf(0, 300, 100, 400), intArrayOf(0, 255, 0, 255), -1)
            vibrator.hasAmplitudeControl() ->
                VibrationEffect.createOneShot((150 + 250 * level).toLong(), (MIN_AMPLITUDE + (255 - MIN_AMPLITUDE) * level).toInt())
            else -> VibrationEffect.createOneShot((150 + 250 * level).toLong(), VibrationEffect.DEFAULT_AMPLITUDE)
        }
        val alarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        @Suppress("DEPRECATION") // The AudioAttributes form still works, and covers Android 8 to 12.
        vibrator.vibrate(effect, alarm)
    }

    private companion object {
        const val MIN_VOLUME = 40
        const val MIN_AMPLITUDE = 70
        const val URGENT_SECONDS = 3
    }
}

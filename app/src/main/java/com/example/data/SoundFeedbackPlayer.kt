package com.example.data

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * Plays lightweight real system notification/feedback tones honoring user SoundPreferences.
 */
object SoundFeedbackPlayer {
    enum class SoundEvent {
        NOTIFICATION,
        LIVE_ALERT,
        CLASS_START,
        TEST_REMINDER,
        SUCCESS,
        ERROR,
        BUTTON_CLICK
    }

    fun playPreview(event: SoundEvent, masterEnabled: Boolean, volumeFraction: Float) {
        if (!masterEnabled || volumeFraction <= 0.01f) return
        try {
            val volPercent = (volumeFraction * 100).toInt().coerceIn(5, 100)
            val tone = when (event) {
                SoundEvent.NOTIFICATION -> ToneGenerator.TONE_PROP_BEEP
                SoundEvent.LIVE_ALERT -> ToneGenerator.TONE_PROP_BEEP2
                SoundEvent.CLASS_START -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
                SoundEvent.TEST_REMINDER -> ToneGenerator.TONE_SUP_CONFIRM
                SoundEvent.SUCCESS -> ToneGenerator.TONE_PROP_ACK
                SoundEvent.ERROR -> ToneGenerator.TONE_PROP_NACK
                SoundEvent.BUTTON_CLICK -> ToneGenerator.TONE_PROP_PROMPT
            }
            val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volPercent)
            generator.startTone(tone, 180)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try { generator.release() } catch (_: Exception) {}
            }, 350L)
        } catch (e: Exception) {
            Log.w("SoundFeedback", "Unable to play preview tone: ${e.message}")
        }
    }
}

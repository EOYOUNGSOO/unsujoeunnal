package com.dept.unsujoeunnal.utils

import android.media.AudioManager
import android.media.ToneGenerator

enum class SoundEffect {
    START, REVEAL, WIN, LOSE
}

class SoundPlayer {
    private var toneGenerator: ToneGenerator? = null

    fun playEffect(effect: SoundEffect, enabled: Boolean = true) {
        if (!enabled) return
        try {
            val generator = toneGenerator
                ?: ToneGenerator(AudioManager.STREAM_MUSIC, 80).also { toneGenerator = it }
            val (toneType, duration) = when (effect) {
                SoundEffect.START -> ToneGenerator.TONE_PROP_BEEP to 120
                SoundEffect.REVEAL -> ToneGenerator.TONE_PROP_ACK to 180
                SoundEffect.WIN -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 400
                SoundEffect.LOSE -> ToneGenerator.TONE_PROP_NACK to 250
            }
            generator.startTone(toneType, duration)
        } catch (_: Exception) {
            // 사운드 실패는 무시
        }
    }

    fun release() {
        toneGenerator?.release()
        toneGenerator = null
    }
}

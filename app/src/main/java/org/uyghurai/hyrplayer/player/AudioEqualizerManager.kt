package org.uyghurai.hyrplayer.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer

class AudioEqualizerManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    fun attachToSession(audioSessionId: Int) {
        release()
        if (audioSessionId <= 0) return
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply { enabled = true }
        }
    }

    fun getBandCount(): Int = equalizer?.numberOfBands?.toInt() ?: 5

    fun getBandLevelRange(): Pair<Short, Short> {
        val range = equalizer?.bandLevelRange ?: shortArrayOf(-1500, 1500)
        return range[0] to range[1]
    }

    fun setBandLevel(band: Int, levelMillibels: Short) {
        runCatching {
            equalizer?.setBandLevel(band.toShort(), levelMillibels)
        }
    }

    fun setBassStrength(strength: Short) {
        runCatching {
            bassBoost?.setStrength(strength.coerceIn(0, 1000))
        }
    }

    fun setVolumeBoostPercent(percent: Int) {
        runCatching {
            val clamped = percent.coerceIn(100, 200)
            val gainMb = (clamped - 100) * 10
            loudnessEnhancer?.setTargetGain(gainMb)
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
    }
}

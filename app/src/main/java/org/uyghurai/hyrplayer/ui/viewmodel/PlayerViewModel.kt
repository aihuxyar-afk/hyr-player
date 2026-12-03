package org.uyghurai.hyrplayer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.uyghurai.hyrplayer.HyrPlayerApp
import org.uyghurai.hyrplayer.data.model.AspectRatioMode
import org.uyghurai.hyrplayer.data.model.DecoderMode
import org.uyghurai.hyrplayer.data.model.WatchHistoryEntity
import org.uyghurai.hyrplayer.player.SubtitleCue
import org.uyghurai.hyrplayer.player.SubtitleParser

data class PlayerUiState(
    val title: String = "",
    val isPlaying: Boolean = true,
    val isLocked: Boolean = false,
    val isMuted: Boolean = false,
    val nightModeOverlay: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val decoderMode: DecoderMode = DecoderMode.HW,
    val sleepTimerMinutesRemaining: Int = 0,
    val volumeBoostPercent: Int = 100,
    val subtitleOffsetMs: Long = 0L,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val activeSubtitleText: String? = null,
    val abRepeatStartMs: Long? = null,
    val abRepeatEndMs: Long? = null,
    val errorMessageRes: Int? = null
)

class PlayerViewModel(private val app: HyrPlayerApp) : ViewModel() {

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var sleepTimerJob: Job? = null

    fun setTitle(title: String) = _state.update { it.copy(title = title) }
    fun setPlaying(playing: Boolean) = _state.update { it.copy(isPlaying = playing) }
    fun toggleLock() = _state.update { it.copy(isLocked = !it.isLocked) }
    fun toggleMute() = _state.update { it.copy(isMuted = !it.isMuted) }
    fun toggleNightMode() = _state.update { it.copy(nightModeOverlay = !it.nightModeOverlay) }
    fun setSpeed(speed: Float) = _state.update { it.copy(playbackSpeed = speed.coerceIn(0.25f, 4.0f)) }
    fun setDecoderMode(mode: DecoderMode) = _state.update { it.copy(decoderMode = mode) }
    fun setVolumeBoost(percent: Int) = _state.update { it.copy(volumeBoostPercent = percent.coerceIn(100, 200)) }
    fun setError(resId: Int?) = _state.update { it.copy(errorMessageRes = resId) }

    fun cycleAspectRatio(): AspectRatioMode {
        val all = AspectRatioMode.entries
        val next = all[(all.indexOf(_state.value.aspectRatioMode) + 1) % all.size]
        _state.update { it.copy(aspectRatioMode = next) }
        return next
    }

    fun setAbRepeatPoint(positionMs: Long) {
        _state.update { current ->
            when {
                current.abRepeatStartMs == null -> current.copy(abRepeatStartMs = positionMs, abRepeatEndMs = null)
                current.abRepeatEndMs == null && positionMs > current.abRepeatStartMs ->
                    current.copy(abRepeatEndMs = positionMs)
                else -> current.copy(abRepeatStartMs = null, abRepeatEndMs = null)
            }
        }
    }

    fun loadLocalSubtitles(rawText: String, offsetMs: Long = _state.value.subtitleOffsetMs) {
        val cues = SubtitleParser.parseSrtOrVtt(rawText, offsetMs)
        _state.update { it.copy(subtitleCues = cues, subtitleOffsetMs = offsetMs) }
    }

    fun shiftSubtitleOffset(deltaMs: Long, rawText: String?) {
        val newOffset = _state.value.subtitleOffsetMs + deltaMs
        if (rawText != null) {
            loadLocalSubtitles(rawText, newOffset)
        } else {
            _state.update { it.copy(subtitleOffsetMs = newOffset) }
        }
    }

    fun updatePlaybackPosition(positionMs: Long) {
        val cues = _state.value.subtitleCues
        val active = if (cues.isNotEmpty()) SubtitleParser.activeCueAt(cues, positionMs)?.text else null
        if (active != _state.value.activeSubtitleText) {
            _state.update { it.copy(activeSubtitleText = active) }
        }
    }

    fun startSleepTimer(minutes: Int, onExpired: () -> Unit) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = 0) }
            return
        }
        _state.update { it.copy(sleepTimerMinutesRemaining = minutes) }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerMinutesRemaining = remaining) }
            }
            onExpired()
        }
    }

    fun saveWatchProgress(uri: String, title: String, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        viewModelScope.launch {
            app.database.watchHistoryDao().upsert(
                WatchHistoryEntity(
                    mediaUri = uri,
                    title = title,
                    lastPositionMs = positionMs,
                    durationMs = durationMs,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}

package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.domain.model.SurahInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackState(
    val currentSurah: SurahInfo? = null,
    val customTrackTitle: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

class QuranAudioPlayer(
    private val scope: CoroutineScope,
    private val onTrackCompleted: (SurahInfo) -> Unit
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun playSurah(surah: SurahInfo) {
        val currentlyLoaded = _state.value.currentSurah?.number == surah.number
        if (currentlyLoaded && mediaPlayer != null && !_state.value.isBuffering && _state.value.errorMessage == null) {
            togglePlayPause()
            return
        }

        releasePlayer()
        _state.update {
            AudioPlaybackState(
                currentSurah = surah,
                customTrackTitle = null,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }

        val player = createConfiguredPlayer(
            onComplete = {
                _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                progressJob?.cancel()
                onTrackCompleted(surah)
            }
        )
        mediaPlayer = player

        try {
            player.setDataSource(surah.audioUrl)
            player.prepareAsync()
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = e.localizedMessage ?: "Audio stream unavailable"
                )
            }
        }
    }

    fun playLocalFile(file: File, title: String) {
        releasePlayer()
        _state.update {
            AudioPlaybackState(
                currentSurah = null,
                customTrackTitle = title,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }

        val player = createConfiguredPlayer(
            onComplete = {
                _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                progressJob?.cancel()
            }
        )
        mediaPlayer = player

        try {
            player.setDataSource(file.absolutePath)
            player.prepareAsync()
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = e.localizedMessage ?: "Generated audio could not be played"
                )
            }
        }
    }

    private fun createConfiguredPlayer(onComplete: () -> Unit): MediaPlayer {
        return MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { mp ->
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        durationMs = mp.duration.toLong().coerceAtLeast(0L)
                    )
                }
                mp.start()
                startProgressTicker()
            }
            setOnCompletionListener { onComplete() }
            setOnErrorListener { _, _, _ ->
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Audio playback error occurred."
                    )
                }
                true
            }
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (_state.value.isBuffering) return
        try {
            if (player.isPlaying) {
                player.pause()
                progressJob?.cancel()
                _state.update { it.copy(isPlaying = false) }
            } else {
                player.start()
                _state.update { it.copy(isPlaying = true) }
                startProgressTicker()
            }
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        if (_state.value.isBuffering) return
        runCatching {
            player.seekTo(positionMs.toInt().coerceAtLeast(0))
            _state.update { it.copy(positionMs = positionMs) }
        }
    }

    fun stop() {
        releasePlayer()
        _state.value = AudioPlaybackState()
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.toLong(),
                            durationMs = player.duration.toLong().coerceAtLeast(it.durationMs)
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    fun releasePlayer() {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }
}

package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Robust audio player manager:
 * - Plays real podcast audio streams over HTTP or cached local files using android.media.MediaPlayer.
 * - Tracks buffering state explicitly so the UI timer remains held at 00:00 or resume point while buffering.
 * - Never plays random songs or synthetic fallbacks.
 */
class PodcastAudioManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _isPrepared = MutableStateFlow(false)
    val isPrepared: StateFlow<Boolean> = _isPrepared.asStateFlow()

    private var isPlaybackRequested = false
    private var currentUrlOrPath: String? = null
    private var requestedStartPositionMs: Long = 0L
    private var pendingSeekMs: Long? = null
    private var currentVolume: Float = 1.0f
    private var currentSpeed: Float = 1.0f

    var onCompletionListener: (() -> Unit)? = null
    var onErrorListener: ((String) -> Unit)? = null

    @Synchronized
    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0.0f, 1.0f)
        try {
            mediaPlayer?.setVolume(currentVolume, currentVolume)
        } catch (_: Exception) {}
    }

    @Synchronized
    fun setPlaybackSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.5f, 3.0f)
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                mediaPlayer?.let { mp ->
                    if (_isPrepared.value) {
                        val params = mp.playbackParams
                        params.speed = currentSpeed
                        params.pitch = 1.0f // Guarantee natural voice pitch (no deep/lower pitch modulation)
                        params.audioFallbackMode = android.media.PlaybackParams.AUDIO_FALLBACK_MODE_DEFAULT
                        mp.playbackParams = params
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("PodcastAudioManager", "Could not set playback speed: ${e.message}")
        }
    }

    @Synchronized
    fun play(urlOrPath: String, startPositionMs: Long = 0) {
        stop()
        isPlaybackRequested = true
        currentUrlOrPath = urlOrPath
        requestedStartPositionMs = startPositionMs
        pendingSeekMs = null
        _isBuffering.value = true
        _isPrepared.value = false

        val msg = "[SYSTEM-CONSOLE-AUDIO] PLAYING target=$urlOrPath startPos=${startPositionMs}ms"
        Log.i("PodcastAudioManager", msg)
        System.out.println(msg)

        if (isLocalFile(urlOrPath)) {
            playLocalFile(urlOrPath, startPositionMs)
        } else if (isValidHttpUrl(urlOrPath)) {
            playHttpStream(urlOrPath, startPositionMs)
        } else {
            val errMsg = "[SYSTEM-CONSOLE-AUDIO] ERROR Invalid audio URL: $urlOrPath"
            Log.e("PodcastAudioManager", errMsg)
            System.err.println(errMsg)
            _isBuffering.value = false
            onErrorListener?.invoke("Invalid audio stream URL")
        }
    }

    private fun isLocalFile(path: String): Boolean {
        return try {
            val file = File(path)
            file.exists() && file.length() >= 5000L
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidHttpUrl(url: String): Boolean {
        return (url.startsWith("http://") || url.startsWith("https://")) &&
                !url.contains("example.com")
    }

    private fun playLocalFile(path: String, startPositionMs: Long) {
        try {
            val file = File(path)
            if (!file.exists() || file.length() < 5000L) {
                _isBuffering.value = false
                _isPrepared.value = false
                val err = "Lokale Audiodatei nicht gefunden oder beschädigt (${if (file.exists()) file.length() else 0} Bytes)"
                Log.e("PodcastAudioManager", err)
                onErrorListener?.invoke(err)
                return
            }

            mediaPlayer = MediaPlayer().apply {
                try {
                    setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                } catch (_: Exception) {}
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                java.io.FileInputStream(file).use { fis ->
                    setDataSource(fis.fd, 0, file.length())
                }
                setOnPreparedListener { mp ->
                    _isPrepared.value = true
                    _isBuffering.value = false
                    try {
                        mp.setVolume(currentVolume, currentVolume)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                            if (Math.abs(currentSpeed - 1.0f) >= 0.01f) {
                                val params = mp.playbackParams
                                params.speed = currentSpeed
                                params.pitch = 1.0f // Preserve natural original actor pitch
                                params.audioFallbackMode = android.media.PlaybackParams.AUDIO_FALLBACK_MODE_DEFAULT
                                mp.playbackParams = params
                            }
                        }
                    } catch (_: Exception) {}
                    Log.i("PodcastAudioManager", "Local file prepared successfully (${file.length()} bytes). Duration: ${mp.duration}ms")
                    applyPreparedStart(mp, startPositionMs)
                    if (isPlaybackRequested) {
                        mp.start()
                    }
                }
                setOnCompletionListener {
                    _isBuffering.value = false
                    onCompletionListener?.invoke()
                }
                setOnErrorListener { _, what, extra ->
                    _isBuffering.value = false
                    _isPrepared.value = false
                    Log.e("PodcastAudioManager", "Local MediaPlayer error: what=$what extra=$extra")
                    onErrorListener?.invoke("Lokale Wiedergabe fehlgeschlagen (Code $what)")
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            _isBuffering.value = false
            _isPrepared.value = false
            Log.e("PodcastAudioManager", "Error playing local file: ${e.message}", e)
            onErrorListener?.invoke("Dateifehler: ${e.message}")
        }
    }

    private fun playHttpStream(url: String, startPositionMs: Long) {
        try {
            mediaPlayer = MediaPlayer().apply {
                try {
                    setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
                } catch (_: Exception) {}
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, Uri.parse(url))

                setOnPreparedListener { mp ->
                    _isPrepared.value = true
                    _isBuffering.value = false
                    try {
                        mp.setVolume(currentVolume, currentVolume)
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                            if (Math.abs(currentSpeed - 1.0f) >= 0.01f) {
                                val params = mp.playbackParams
                                params.speed = currentSpeed
                                params.pitch = 1.0f // Preserve natural original actor pitch
                                params.audioFallbackMode = android.media.PlaybackParams.AUDIO_FALLBACK_MODE_DEFAULT
                                mp.playbackParams = params
                            }
                        }
                    } catch (_: Exception) {}
                    Log.i("PodcastAudioManager", "Stream prepared successfully. Duration: ${mp.duration}ms")
                    applyPreparedStart(mp, startPositionMs)
                    if (isPlaybackRequested) {
                        mp.start()
                    }
                }

                setOnInfoListener { _, what, _ ->
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                            _isBuffering.value = true
                            true
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                            _isBuffering.value = false
                            true
                        }
                        else -> false
                    }
                }

                setOnCompletionListener {
                    _isBuffering.value = false
                    onCompletionListener?.invoke()
                }

                setOnErrorListener { _, what, extra ->
                    _isBuffering.value = false
                    _isPrepared.value = false
                    Log.e("PodcastAudioManager", "Stream MediaPlayer error: what=$what extra=$extra")
                    onErrorListener?.invoke("Podcast stream error ($what)")
                    true
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            _isBuffering.value = false
            _isPrepared.value = false
            Log.e("PodcastAudioManager", "Error streaming audio: ${e.message}", e)
            onErrorListener?.invoke("Audio stream failed: ${e.message}")
        }
    }

    @Synchronized
    fun pause() {
        isPlaybackRequested = false
        val msg = "[SYSTEM-CONSOLE-AUDIO] PAUSED at ${getCurrentPosition()}ms"
        Log.i("PodcastAudioManager", msg)
        System.out.println(msg)
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Exception) {}
    }

    @Synchronized
    fun resume() {
        isPlaybackRequested = true
        val msg = "[SYSTEM-CONSOLE-AUDIO] RESUMED at ${getCurrentPosition()}ms"
        Log.i("PodcastAudioManager", msg)
        System.out.println(msg)
        try {
            if (mediaPlayer != null && _isPrepared.value) {
                mediaPlayer?.start()
            } else if (currentUrlOrPath != null) {
                play(currentUrlOrPath!!, requestedStartPositionMs)
            }
        } catch (e: Exception) {
            Log.e("PodcastAudioManager", "Error resuming audio: ${e.message}")
        }
    }

    @Synchronized
    fun seekTo(positionMs: Long) {
        requestedStartPositionMs = positionMs
        val msg = "[SYSTEM-CONSOLE-AUDIO] SEEK TO ${positionMs}ms"
        Log.i("PodcastAudioManager", msg)
        System.out.println(msg)

        if (!_isPrepared.value || mediaPlayer == null) {
            // Skipping an ad can happen before MediaPlayer finishes preparing. Keep the target
            // and apply it in onPrepared instead of silently dropping the seek.
            pendingSeekMs = positionMs
            return
        }
        try {
            mediaPlayer?.seekTo(positionMs.toInt())
        } catch (_: Exception) {}
    }

    private fun applyPreparedStart(mp: MediaPlayer, initialStartMs: Long) {
        val seekTarget = resolveInitialSeekPosition(
            pendingSeekMs = pendingSeekMs,
            fallbackStartMs = initialStartMs,
            durationMs = mp.duration.toLong()
        )
        pendingSeekMs = null
        requestedStartPositionMs = seekTarget
        if (seekTarget > 0L && seekTarget != mp.currentPosition.toLong()) {
            mp.seekTo(seekTarget.toInt())
        }
    }

    @Synchronized
    fun stop() {
        isPlaybackRequested = false
        pendingSeekMs = null
        _isBuffering.value = false
        _isPrepared.value = false
        val msg = "[SYSTEM-CONSOLE-AUDIO] STOPPED"
        Log.i("PodcastAudioManager", msg)
        System.out.println(msg)
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {}
    }

    fun getCurrentPosition(): Long {
        return try {
            if (mediaPlayer != null && _isPrepared.value) {
                mediaPlayer!!.currentPosition.toLong()
            } else {
                pendingSeekMs ?: requestedStartPositionMs
            }
        } catch (_: Exception) {
            requestedStartPositionMs
        }
    }

    fun getDuration(): Long {
        return try {
            if (mediaPlayer != null && _isPrepared.value) {
                mediaPlayer!!.duration.toLong()
            } else {
                -1L
            }
        } catch (_: Exception) {
            -1L
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }
}

/**
 * Chooses the position to apply once MediaPlayer is prepared. A seek requested while the player
 * was still preparing wins over the position the episode was originally started at.
 */
internal fun resolveInitialSeekPosition(
    pendingSeekMs: Long?,
    fallbackStartMs: Long,
    durationMs: Long
): Long {
    val requested = pendingSeekMs ?: fallbackStartMs
    if (requested <= 0L) return 0L
    return if (durationMs > 0L) requested.coerceAtMost(durationMs) else requested
}

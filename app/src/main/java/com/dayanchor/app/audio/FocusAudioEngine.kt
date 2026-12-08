package com.dayanchor.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.dayanchor.app.domain.media.FocusSoundId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Audio-focus-aware PCM playback engine for optional focus sounds.
 */
class FocusAudioEngine(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val generator = FocusSoundGenerator()

    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var focusRequest: AudioFocusRequest? = null

    @Volatile
    private var currentSoundId: FocusSoundId = FocusSoundId.NONE

    @Volatile
    private var currentVolume: Float = 0.6f

    @Volatile
    private var isMuted: Boolean = false

    @Volatile
    private var duckedBySystem: Boolean = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> duckedBySystem = true
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> duckedBySystem = true
            AudioManager.AUDIOFOCUS_GAIN -> duckedBySystem = false
        }
    }

    fun updatePlayback(soundId: FocusSoundId, volume: Float, muted: Boolean, shouldPlay: Boolean) {
        currentSoundId = soundId
        currentVolume = volume.coerceIn(0f, 1f)
        isMuted = muted

        if (!shouldPlay || soundId == FocusSoundId.NONE) {
            stop()
            return
        }
        if (playbackJob?.isActive == true) return
        startPlaybackLoop()
    }

    private fun startPlaybackLoop() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusListener)
            .build()
        focusRequest = req

        val granted = audioManager.requestAudioFocus(req)
        if (granted != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            return
        }

        val minBufBytes = AudioTrack.getMinBufferSize(
            FocusSoundGenerator.SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(FocusSoundGenerator.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build(),
            )
            .setBufferSizeInBytes(minBufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()

        val shortBuf = ShortArray(minBufBytes / 2)
        playbackJob = scope.launch {
            while (isActive) {
                val effectiveVol = when {
                    isMuted -> 0f
                    duckedBySystem -> currentVolume * 0.2f
                    else -> currentVolume
                }
                generator.fillStereoBuffer(currentSoundId, effectiveVol, shortBuf)
                track.write(shortBuf, 0, shortBuf.size)
            }
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
        focusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
        focusRequest = null
        duckedBySystem = false
    }

    fun release() {
        stop()
        scope.cancel()
    }
}


package ca.mathquest.kids.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/**
 * Sound effects + a gentle optional music loop, both fully synthesized —
 * the app ships no audio files, so there are no licensing concerns.
 * SFX use short system-style tones; music is a quiet sine-wave arpeggio
 * rendered with AudioTrack, started/stopped from the settings toggles.
 */
class SoundManager {

    @Volatile var effectsEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startMusic() else stopMusic()
        }

    private var tone: ToneGenerator? = null
    private val handler = Handler(Looper.getMainLooper())

    private fun tones(): ToneGenerator {
        if (tone == null) tone = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        return tone!!
    }

    fun correct() {
        if (!effectsEnabled) return
        tones().startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        handler.postDelayed({ if (effectsEnabled) tones().startTone(ToneGenerator.TONE_PROP_BEEP2, 160) }, 130)
    }

    fun tryAgain() {
        if (!effectsEnabled) return
        tones().startTone(ToneGenerator.TONE_PROP_PROMPT, 180)
    }

    fun celebration() {
        if (!effectsEnabled) return
        val notes = longArrayOf(0, 130, 260, 390)
        notes.forEachIndexed { i, delay ->
            handler.postDelayed({ if (effectsEnabled) tones().startTone(ToneGenerator.TONE_PROP_BEEP2, 170) }, delay)
        }
    }

    fun tap() {
        if (!effectsEnabled) return
        tones().startTone(ToneGenerator.TONE_PROP_BEEP, 60)
    }

    // ---- tiny synthesized music loop ----

    @Volatile private var musicThread: Thread? = null
    @Volatile private var musicRunning = false

    private fun startMusic() {
        if (musicRunning) return
        musicRunning = true
        musicThread = thread(name = "mathquest-music", isDaemon = true) {
            val sampleRate = 22050
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
            val bufferSize = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack(attrs, format, bufferSize, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE)
            track.play()
            // Calm C-major pentatonic arpeggio, loops until stopped.
            val scale = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25)
            val pattern = intArrayOf(0, 2, 4, 3, 5, 4, 2, 1)
            val noteSamples = sampleRate / 2 // half-second notes
            val buffer = ShortArray(noteSamples)
            var step = 0
            try {
                while (musicRunning) {
                    val freq = scale[pattern[step % pattern.size]]
                    for (i in buffer.indices) {
                        val t = i.toDouble() / sampleRate
                        val envelope = 1.0 - i.toDouble() / buffer.size
                        buffer[i] = (sin(2 * PI * freq * t) * 0.18 * envelope * Short.MAX_VALUE).toInt().toShort()
                    }
                    var offset = 0
                    while (offset < buffer.size && musicRunning) {
                        offset += track.write(buffer, offset, buffer.size - offset)
                    }
                    step++
                }
            } finally {
                runCatching { track.stop(); track.release() }
            }
        }
    }

    private fun stopMusic() {
        musicRunning = false
        musicThread = null
    }
}

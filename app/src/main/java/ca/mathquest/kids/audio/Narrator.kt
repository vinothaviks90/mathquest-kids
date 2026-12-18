package ca.mathquest.kids.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Optional spoken instructions using the device's built-in text-to-speech
 * (English by default; follows the device TTS language). The app is fully
 * usable with narration off — no answer ever depends on hearing audio.
 */
class Narrator(context: Context) {
    @Volatile var enabled: Boolean = true

    private var tts: TextToSpeech? = null
    @Volatile private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.ENGLISH
                ready = true
            }
        }
    }

    fun speak(text: String) {
        if (!enabled || !ready) return
        val plain = text.replace(Regex("[*_#]"), "")
        tts?.speak(plain, TextToSpeech.QUEUE_FLUSH, null, "mq-${plain.hashCode()}")
    }

    fun stop() {
        tts?.stop()
    }
}

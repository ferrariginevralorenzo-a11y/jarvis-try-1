package it.lorenzo.jarvis

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false

    fun init(ctx: Context) {
        if (tts != null) return
        tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.ITALIAN
                tts?.setPitch(0.8f)
                ready = true
            }
        }
    }

    fun say(text: String) {
        if (ready) tts?.speak(text.take(900), TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    val isSpeaking: Boolean get() = tts?.isSpeaking == true
}

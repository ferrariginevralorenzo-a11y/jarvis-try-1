package it.lorenzo.jarvis

import android.os.Handler
import android.os.Looper

// Messaggi dal servizio alla schermata: kind = "heard" | "answer".
object Bus {
    @Volatile var listener: ((String, String) -> Unit)? = null
    private val main = Handler(Looper.getMainLooper())

    fun post(kind: String, text: String) {
        val l = listener ?: return
        main.post { l(kind, text) }
    }
}

package it.lorenzo.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

// Servizio in primo piano: ascolta di continuo e reagisce alla parola "Jarvis".
class JarvisService : Service() {
    companion object {
        @Volatile var running = false
    }

    private val h = Handler(Looper.getMainLooper())
    private var rec: SpeechRecognizer? = null
    private var awake = false
    private val wake = listOf("jarvis", "giarvis", "jarves", "jarvi")

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(1, notif(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(1, notif())
        Speaker.init(this)
        if (!running) {
            running = true
            h.post { listen() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        h.removeCallbacksAndMessages(null)
        rec?.destroy()
        super.onDestroy()
    }

    private fun notif(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("jarvis", "Jarvis", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "jarvis")
            .setContentTitle("Jarvis è in ascolto")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private fun listen() {
        if (!running) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Bus.post("answer", "Il riconoscimento vocale non è disponibile su questo dispositivo.")
            return
        }
        if (Speaker.isSpeaking) { h.postDelayed({ listen() }, 600); return }
        rec?.destroy()
        rec = SpeechRecognizer.createSpeechRecognizer(this)
        rec?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t != null) handle(t)
                h.postDelayed({ listen() }, 300)
            }
            override fun onError(error: Int) {
                h.postDelayed({ listen() }, if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500 else 400)
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT")
        rec?.startListening(i)
    }

    private fun handle(text: String) {
        val low = text.lowercase()
        var idx = -1
        var len = 0
        for (w in wake) { val k = low.indexOf(w); if (k >= 0) { idx = k; len = w.length; break } }
        if (idx < 0 && !awake) return
        val cmd = (if (idx >= 0) text.substring(idx + len) else text).trim(' ', ',', '.', '!', '?')
        awake = false
        Bus.post("heard", text)
        if (cmd.isEmpty()) { awake = true; reply("Dimmi, Lorenzo."); return }
        Thread {
            val a = try { Commands.tryHandle(this, cmd) ?: Ai.ask(this, cmd) } catch (e: Exception) { "Errore: ${e.message}" }
            h.post { reply(a) }
        }.start()
    }

    private fun reply(text: String) {
        Bus.post("answer", text)
        Speaker.say(text)
    }
}

package it.lorenzo.jarvis

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        val g = findViewById<EditText>(R.id.keyGroq)
        val m = findViewById<EditText>(R.id.keyGemini)
        g.setText(Prefs.get(this, Prefs.GROQ))
        m.setText(Prefs.get(this, Prefs.GEMINI))
        findViewById<Button>(R.id.btnSave).setOnClickListener {
            Prefs.set(this, Prefs.GROQ, g.text.toString())
            Prefs.set(this, Prefs.GEMINI, m.text.toString())
            finish()
        }
        findViewById<Button>(R.id.btnAcc).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }
}

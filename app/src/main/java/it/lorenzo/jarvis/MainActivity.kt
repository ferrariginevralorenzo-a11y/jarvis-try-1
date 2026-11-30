package it.lorenzo.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var tvTitle: TextView
    private lateinit var tvAnswer: TextView
    private lateinit var tvBattery: TextView
    private lateinit var tvListen: TextView
    private lateinit var input: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Speaker.init(this)
        tvTitle = findViewById(R.id.tvTitle)
        tvAnswer = findViewById(R.id.tvAnswer)
        tvBattery = findViewById(R.id.tvBattery)
        tvListen = findViewById(R.id.tvListen)
        input = findViewById(R.id.input)
        findViewById<Button>(R.id.btnSend).setOnClickListener { send() }
        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.cardListen).setOnClickListener {
            if (JarvisService.running) stopService(Intent(this, JarvisService::class.java)) else startJarvis()
            tvListen.postDelayed({ refresh() }, 500)
        }
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(perms.toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        startJarvis()
        tvListen.postDelayed({ refresh() }, 500)
    }

    override fun onResume() {
        super.onResume()
        Bus.listener = { kind, text ->
            if (kind == "heard") tvTitle.text = "“$text”" else tvAnswer.text = text
        }
        refresh()
    }

    override fun onPause() {
        Bus.listener = null
        super.onPause()
    }

    private fun startJarvis() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
            startForegroundService(Intent(this, JarvisService::class.java))
    }

    private fun refresh() {
        tvListen.text = if (JarvisService.running) "Attivo" else "Spento"
        val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        tvBattery.text = if (level >= 0) "${level * 100 / scale}%" else "--"
    }

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")
        tvTitle.text = "“$text”"
        tvAnswer.text = "…"
        Thread {
            val a = try { Commands.tryHandle(this, text) ?: Ai.ask(this, text) } catch (e: Exception) { "Errore: ${e.message}" }
            runOnUiThread { tvAnswer.text = a; Speaker.say(a) }
        }.start()
    }
}

package it.lorenzo.jarvis

import android.content.Context

object Prefs {
    const val GROQ = "groq"
    const val GEMINI = "gemini"

    private fun sp(c: Context) = c.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
    fun get(c: Context, k: String): String = sp(c).getString(k, "") ?: ""
    fun set(c: Context, k: String, v: String) = sp(c).edit().putString(k, v.trim()).apply()
}

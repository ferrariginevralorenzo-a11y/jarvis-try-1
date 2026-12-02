package it.lorenzo.jarvis

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

// Smistatore: richieste brevi -> Groq, richieste complesse -> Gemini, con passaggio automatico all'altro in caso di errore.
object Ai {
    private const val GROQ_MODEL = "openai/gpt-oss-120b"
    private const val GEMINI_MODEL = "gemini-3.6-flash"
    private const val SYSTEM =
        "Sei Jarvis, assistente personale di Lorenzo. Rispondi sempre in italiano, in modo preciso e conciso, adatto a essere letto ad alta voce."
    private val heavy = listOf("mail", "riassum", "spiega", "analizza", "confronta", "scrivi", "traduc", "perché", "come funziona")

    fun ask(ctx: Context, text: String): String {
        val groqKey = Prefs.get(ctx, Prefs.GROQ)
        val gemKey = Prefs.get(ctx, Prefs.GEMINI)
        if (groqKey.isEmpty() && gemKey.isEmpty()) return "Mancano le chiavi API. Inseriscile nelle impostazioni."
        val complex = text.length > 80 || heavy.any { text.lowercase().contains(it) }
        val order = if (complex) listOf("gemini", "groq") else listOf("groq", "gemini")
        val errors = ArrayList<String>()
        for (p in order) {
            try {
                if (p == "groq" && groqKey.isNotEmpty()) return callGroq(groqKey, text)
                if (p == "gemini" && gemKey.isNotEmpty()) return withRetry { callGemini(gemKey, text) }
            } catch (e: Exception) {
                errors.add("${p.replaceFirstChar { it.uppercase() }}: ${(e.message ?: "errore").take(160)}")
            }
        }
        return "Non riesco a contattare i servizi. " + errors.joinToString(" | ")
    }

    // Riprova una volta se il servizio risponde 503 (sovraccarico) o 429 (troppe richieste).
    private fun <T> withRetry(block: () -> T): T {
        try {
            return block()
        } catch (e: Exception) {
            val m = e.message ?: ""
            if (m.startsWith("HTTP 503") || m.startsWith("HTTP 429")) {
                Thread.sleep(1500)
                return block()
            }
            throw e
        }
    }

    private fun callGroq(key: String, text: String): String {
        val msgs = JSONArray()
            .put(JSONObject().put("role", "system").put("content", SYSTEM))
            .put(JSONObject().put("role", "user").put("content", text))
        val body = JSONObject()
            .put("model", GROQ_MODEL)
            .put("reasoning_effort", "low")
            .put("messages", msgs)
        val r = Http.postJson(
            "https://api.groq.com/openai/v1/chat/completions",
            body.toString(),
            mapOf("Authorization" to "Bearer $key")
        )
        return JSONObject(r).getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content").trim()
    }

    private fun callGemini(key: String, text: String): String {
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM))))
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            )
        val r = Http.postJson(
            "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_MODEL:generateContent",
            body.toString(),
            mapOf("x-goog-api-key" to key)
        )
        return JSONObject(r).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
    }
}

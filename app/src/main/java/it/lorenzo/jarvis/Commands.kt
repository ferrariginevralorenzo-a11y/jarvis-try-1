package it.lorenzo.jarvis

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent

// Comandi locali sul dispositivo: se il testo ne corrisponde uno viene eseguito senza usare l'IA.
object Commands {
    private const val NEED_ACC = "Attiva prima il controllo del tablet nelle impostazioni di accessibilità."

    fun tryHandle(ctx: Context, raw: String): String? {
        val t = raw.lowercase().trim().trimEnd('.', '!', '?')
        val acc = JarvisAccessibility.instance
        if (t == "mostra le notifiche" || t == "apri le notifiche")
            return act(acc, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
        if (t.startsWith("apri ")) return openApp(acc ?: ctx, t.removePrefix("apri ").trim())
        if (t == "indietro" || t == "torna indietro") return act(acc, AccessibilityService.GLOBAL_ACTION_BACK)
        if (t == "home" || t == "vai alla home" || t == "schermata home")
            return act(acc, AccessibilityService.GLOBAL_ACTION_HOME)
        if (t.contains("leggi lo schermo") || t.contains("cosa c'è sullo schermo") || t.contains("cosa c’è sullo schermo"))
            return acc?.screenText() ?: NEED_ACC
        return null
    }

    private fun act(acc: JarvisAccessibility?, action: Int): String =
        if (acc == null) NEED_ACC else { acc.performGlobalAction(action); "Fatto." }

    private fun openApp(ctx: Context, name: String): String {
        val pm = ctx.packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val match = pm.queryIntentActivities(q, 0)
            .firstOrNull { it.loadLabel(pm).toString().lowercase().contains(name) }
            ?: return "Non trovo l'app $name."
        val i = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return "Non riesco ad aprire $name."
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return "Apro ${match.loadLabel(pm)}."
    }
}

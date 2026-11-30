package com.jarvis.mark

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.jarvis.mark.service.JarvisAccessibilityService

/** A plain-text health check of everything JARVIS depends on, so problems on a given phone are visible. */
object Diagnostics {
    fun report(ctx: Context): String {
        val prefs = Prefs(ctx)
        val pm = ctx.packageManager
        val sb = StringBuilder()
        fun line(k: String, v: String) { sb.append(k).append(": ").append(v).append('\n') }
        fun has(pkg: String) = try { pm.getPackageInfo(pkg, 0); true } catch (e: Exception) { false }

        line("Version", "0.3.0")
        line("Phone", "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        line("Google services", if (has("com.google.android.gms")) "yes" else "NO (normal on Huawei: use the Groq speech engine)")
        line("Huawei services", if (has("com.huawei.hwid") || has("com.huawei.hms")) "yes" else "no")
        line("Phone speech recognition", if (SpeechRecognizer.isRecognitionAvailable(ctx)) "available" else "NOT available (JARVIS will use Groq)")
        val tts = try {
            pm.queryIntentServices(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE), 0).map { it.serviceInfo.packageName }
        } catch (e: Exception) { emptyList() }
        line("Offline voice engines", if (tts.isEmpty()) "none found" else tts.joinToString(", "))
        line("Microphone permission", if (ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) "granted" else "NOT granted")
        line("Accessibility (screen + controls)", if (JarvisAccessibilityService.instance != null) "ON" else "off")
        val assistant = Settings.Secure.getString(ctx.contentResolver, "assistant")
        val vis = Settings.Secure.getString(ctx.contentResolver, "voice_interaction_service")
        line(
            "Default assistant",
            when {
                assistant == null && vis == null -> "unknown (check Settings, Default apps)"
                (assistant ?: "").contains(ctx.packageName) || (vis ?: "").contains(ctx.packageName) -> "JARVIS"
                else -> "not JARVIS"
            }
        )
        val ignoring = try {
            (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)
        } catch (e: Exception) { false }
        line("Allowed to run in background", if (ignoring) "yes" else "NO (phone may stop JARVIS)")
        val keys = Prefs.PROVIDERS.filter { it != "custom" && prefs.get("key_$it").isNotBlank() }
        line("AI keys", if (keys.isEmpty()) "none yet" else keys.joinToString(", "))
        line("Male voice (Gemini)", if (prefs.get("key_gemini").isNotBlank()) "ready (needs internet)" else "needs a Gemini key")
        line("Looking at pictures", if (prefs.get("key_gemini").isNotBlank()) "ready" else "needs a Gemini key")
        line("Screenshot from assistant swipe", if (ScreenCtx.fresh() != null) "received" else "none yet")
        return sb.toString()
    }
}

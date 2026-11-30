package com.jarvis.mark.commands

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Build
import com.jarvis.mark.service.JarvisAccessibilityService
import java.util.Locale

/** Phone-wide controls (back, home, notifications, lock...). They need the Accessibility permission. */
object ControlCommands {
    private fun norm(s: String): String {
        var x = s.lowercase(Locale.ROOT)
        x = x.replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        x = x.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
        return x.replace(Regex("[?؟!.,،]+"), " ").replace(Regex("\\s+"), " ").trim()
    }

    fun run(ctx: Context, raw: String): String? {
        val t = norm(raw)
        val ar = raw.any { it.code in 0x0600..0x06FF }
        fun r(en: String, arText: String) = if (ar) arText else en
        val action: Int = when {
            Regex("^(go back|back|press back|ارجع|رجوع|ارجع لورا)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_BACK
            Regex("^(go home|home|home screen|الرئيسيه|روح للرئيسيه|الشاشه الرئيسيه)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_HOME
            Regex("^(recent apps|recents|show recent apps|التطبيقات الاخيره)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_RECENTS
            Regex("^(open notifications|notifications|show notifications|الاشعارات|افتح الاشعارات)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            Regex("^(quick settings|open quick settings|الاعدادات السريعه)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
            Regex("^(power menu|power dialog|قايمه الطاقه)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
            Build.VERSION.SDK_INT >= 28 && Regex("^(lock screen|lock the phone|lock my phone|اقفل الشاشه|قفل الموبايل|اقفل الموبايل)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
            Build.VERSION.SDK_INT >= 28 && Regex("^(take a screenshot|screenshot|خد سكرين شوت|لقطه شاشه|اعمل سكرين شوت)$").matches(t) -> AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
            else -> return null
        }
        val svc = JarvisAccessibilityService.instance
            ?: return r(
                "I need the Accessibility permission for that. Open JARVIS settings, then Phone setup, then Accessibility.",
                "محتاج صلاحية إمكانية الوصول. افتح إعدادات JARVIS، ثم تجهيز الموبايل، ثم إمكانية الوصول."
            )
        svc.global(action)
        return r("Done.", "تمام.")
    }
}

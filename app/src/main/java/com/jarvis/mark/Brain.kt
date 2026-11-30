package com.jarvis.mark

import android.content.Context
import com.jarvis.mark.ai.AiRouter
import com.jarvis.mark.commands.CommandEngine
import com.jarvis.mark.commands.ControlCommands
import java.util.Locale

/** The shared thinking pipeline used by the main screen and the overlay. */
object Brain {
    sealed class Out {
        class Say(val text: String) : Out()
        class Look(val source: String, val prompt: String) : Out()   // source: screen, camera or gallery
        object Silent : Out()
    }

    private val history = mutableListOf<AiRouter.Turn>()

    private fun norm(s: String): String {
        var x = s.lowercase(Locale.ROOT)
        x = x.replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        x = x.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه').replace('ى', 'ي')
        return x.replace(Regex("[?؟!.,،]+"), " ").replace(Regex("\\s+"), " ").trim()
    }

    /** Instant offline step, call on the main thread. Null means: ask the AI. */
    fun local(ctx: Context, raw: String): Out? {
        val prefs = Prefs(ctx)
        val t = norm(raw)
        val ar = raw.any { it.code in 0x0600..0x06FF }
        val words = t.split(" ").size

        if (Regex("^(stop|quiet|silence|اسكت|بس|كفايه)$").matches(t)) return Out.Silent

        // remember the user's name
        Regex("^(?:my name is|i am called|اسمي|انا اسمي)\\s+(.{1,30})$", RegexOption.IGNORE_CASE)
            .find(raw.trim().trimEnd('.', '!', '؟', '?'))?.let { m ->
                val name = m.groupValues[1].trim().replaceFirstChar { it.uppercase() }
                if (name.isNotEmpty()) {
                    prefs.put("user_name", name)
                    return Out.Say(if (ar) "تشرفت يا $name." else "A pleasure, $name.")
                }
            }
        val known = prefs.get("user_name")
        if (known.isNotBlank() && Regex("^(what is my name|who am i|اسمي ايه|انا اسمي ايه|انا مين)$").matches(t)) {
            return Out.Say(if (ar) "اسمك $known." else "Your name is $known.")
        }

        // looking at things
        if (words <= 9 && Regex(
                "what is on my screen|whats on my screen|what is on the screen|look at my screen|read my screen|read the screen|see my screen|explain my screen|" +
                    "solve this question|solve this problem|solve the question|اقرا الشاشه|شوف الشاشه|بص علي الشاشه|ايه اللي علي الشاشه|اشرح الشاشه|حل السؤال|حل المساله|حل المسئله"
            ).containsMatchIn(t)
        ) return Out.Look("screen", raw)
        if (words <= 7 && Regex(
                "^(look at this|what is this|what is that|what am i looking at|identify this|use the camera|open the camera and look|شوف ده|شوف دي|ايه ده|ايه دي|بص علي ده|افتح الكاميرا وشوف|صور وقولي|استخدم الكاميرا)"
            ).containsMatchIn(t)
        ) return Out.Look("camera", raw)
        if (words <= 9 && Regex(
                "(analyze|analyse|describe|explain|read).*(image|photo|picture)|حلل.*(صوره)|اشرح.*(صوره)|اختار صوره"
            ).containsMatchIn(t)
        ) return Out.Look("gallery", raw)

        ControlCommands.run(ctx, raw)?.let { return Out.Say(it) }
        CommandEngine.run(ctx, raw)?.let { return Out.Say(it) }
        SmallTalk.reply(ctx, raw)?.let { return Out.Say(it) }
        return null
    }

    /** Blocking: call from a background thread. */
    fun ask(ctx: Context, text: String): Result<String> {
        val snapshot: List<AiRouter.Turn>
        synchronized(history) {
            history.add(AiRouter.Turn("user", text))
            while (history.size > 12) history.removeAt(0)
            snapshot = history.toList()
        }
        val r = AiRouter.ask(ctx, snapshot)
        r.onSuccess { reply -> synchronized(history) { history.add(AiRouter.Turn("assistant", reply)) } }
        return r
    }

    /** Blocking: call from a background thread. */
    fun see(ctx: Context, prompt: String, jpeg: ByteArray): Result<String> {
        val q = "The user said: \"$prompt\". Look at the image and answer helpfully and briefly in the user's language. " +
            "If it shows a question or a problem, solve it."
        return AiRouter.askImage(ctx, q, jpeg)
    }
}

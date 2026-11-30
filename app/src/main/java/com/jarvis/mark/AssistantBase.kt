package com.jarvis.mark

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.jarvis.mark.service.JarvisAccessibilityService
import com.jarvis.mark.voice.CloudStt
import com.jarvis.mark.voice.Listener
import com.jarvis.mark.voice.Speaker
import java.io.File

/** Everything the main screen and the overlay have in common: voice in, voice out, thinking, and looking at pictures. */
abstract class AssistantBase : AppCompatActivity() {

    protected lateinit var prefs: Prefs
    protected lateinit var speaker: Speaker
    protected lateinit var cloud: CloudStt
    protected lateinit var listener: Listener

    private val handler = Handler(Looper.getMainLooper())
    private var pendingPrompt = ""
    private var photoUri: Uri? = null

    protected abstract fun showLog(who: String, text: String)
    protected abstract fun setState(state: ReactorView.State, label: String)
    protected open fun hideForCapture() {}
    protected open fun showAfterCapture() {}
    protected open val canLookAtScreen: Boolean get() = true

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = photoUri
        if (ok && u != null) seeUri(u) else setState(ReactorView.State.IDLE, "READY")
    }

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) seeUri(uri) else setState(ReactorView.State.IDLE, "READY")
    }

    protected fun initBase() {
        prefs = Prefs(this)
        speaker = Speaker(this, prefs)
        cloud = CloudStt(this, prefs)
        listener = Listener(this, prefs, cloud)
        speaker.onStart = { runOnUiThread { setState(ReactorView.State.SPEAKING, "SPEAKING") } }
        speaker.onDone = { runOnUiThread { setState(ReactorView.State.IDLE, "READY") } }
        listener.onListening = { setState(ReactorView.State.LISTENING, "LISTENING") }
        listener.onIdle = { setState(ReactorView.State.IDLE, "READY") }
        listener.onMessage = { showLog("SYSTEM", it) }
        listener.onText = { handle(it) }
    }

    protected fun releaseBase() {
        listener.destroy()
        speaker.shutdown()
    }

    protected fun toggleMic() {
        if (listener.active) listener.stop() else { speaker.stop(); listener.start() }
    }

    protected fun handleLaunch(i: Intent?) {
        if (i == null) return
        val wake = i.getBooleanExtra("listen", false) || i.action == Intent.ACTION_ASSIST || i.action == Intent.ACTION_VOICE_COMMAND
        if (wake) window.decorView.post { speaker.stop(); listener.start() }
    }

    protected fun handle(textRaw: String) {
        val text = textRaw.trim()
        if (text.isEmpty()) return
        showLog("YOU", text)
        when (val out = Brain.local(this, text)) {
            is Brain.Out.Say -> say(out.text)
            is Brain.Out.Look -> look(out.source, out.prompt)
            is Brain.Out.Silent -> { speaker.stop(); setState(ReactorView.State.IDLE, "READY") }
            null -> askAi(text)
        }
    }

    protected fun say(text: String) {
        showLog("JARVIS", text)
        if (text.isNotBlank()) speaker.speak(text) else setState(ReactorView.State.IDLE, "READY")
    }

    private fun isArabic(s: String) = s.any { it.code in 0x0600..0x06FF }

    private fun failMessage(text: String, detail: String?): String =
        if (isArabic(text)) "مفيش اتصال بالذكاء الاصطناعي دلوقتي. أوامر الموبايل لسه شغالة بدون نت. ($detail)"
        else "I can't reach an AI right now. Phone commands still work offline. ($detail)"

    private fun askAi(text: String) {
        setState(ReactorView.State.THINKING, "THINKING")
        Thread {
            val r = Brain.ask(this, text)
            runOnUiThread {
                r.onSuccess { say(it) }.onFailure { say(failMessage(text, it.message)) }
            }
        }.start()
    }

    // ---------- looking at things ----------

    private fun look(source: String, prompt: String) {
        pendingPrompt = prompt
        when (source) {
            "camera" -> {
                try {
                    val f = File(cacheDir, "shot.jpg")
                    f.parentFile?.mkdirs()
                    f.createNewFile()
                    val u = FileProvider.getUriForFile(this, "$packageName.files", f)
                    photoUri = u
                    takePhoto.launch(u)
                } catch (e: Exception) {
                    say("I could not open the camera.")
                }
            }
            "gallery" -> pickImage.launch("image/*")
            else -> lookAtScreen()
        }
    }

    private fun lookAtScreen() {
        val shot = ScreenCtx.fresh()
        if (shot != null) { seeBitmap(shot); return }
        val svc = JarvisAccessibilityService.instance
        if (canLookAtScreen && svc != null && Build.VERSION.SDK_INT >= 30) {
            hideForCapture()
            handler.postDelayed({
                svc.screenshot { bmp ->
                    runOnUiThread {
                        showAfterCapture()
                        if (bmp != null) seeBitmap(bmp) else say("I could not capture the screen.")
                    }
                }
            }, 450)
            return
        }
        say(
            if (isArabic(pendingPrompt))
                "عشان أشوف الشاشة افتحني من سحب المساعد أو من زرار الإعدادات السريعة، وفعّل صلاحية إمكانية الوصول من إعداداتي."
            else
                "To look at your screen, open me with the assistant swipe or the quick-settings tile, and turn on my Accessibility permission in my settings."
        )
    }

    private fun seeUri(uri: Uri) {
        setState(ReactorView.State.THINKING, "LOOKING")
        Thread {
            val bmp = try { Images.load(this, uri) } catch (e: Exception) { null }
            runOnUiThread { if (bmp != null) seeBitmap(bmp) else say("I could not read that picture.") }
        }.start()
    }

    private fun seeBitmap(bmp: android.graphics.Bitmap) {
        setState(ReactorView.State.THINKING, "LOOKING")
        val p = pendingPrompt
        Thread {
            val jpeg = Images.toJpeg(bmp)
            val r = Brain.see(this, p, jpeg)
            runOnUiThread {
                r.onSuccess { say(it) }.onFailure { say(failMessage(p, it.message)) }
            }
        }.start()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) listener.start()
    }
}

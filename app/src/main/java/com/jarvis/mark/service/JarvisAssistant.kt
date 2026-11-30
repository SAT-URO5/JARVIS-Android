package com.jarvis.mark.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import com.jarvis.mark.OverlayActivity
import com.jarvis.mark.ScreenCtx

/** Makes JARVIS selectable as the phone's default digital assistant. */
class JarvisVoiceService : VoiceInteractionService()

class JarvisSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = JarvisSession(this)
}

/** Runs when the assistant gesture is used: remembers the screenshot and opens the overlay. */
class JarvisSession(ctx: Context) : VoiceInteractionSession(ctx) {
    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        ScreenCtx.clear()
        try { setUiEnabled(false) } catch (e: Exception) {}
        startAssistantActivity(Intent(context, OverlayActivity::class.java).putExtra("listen", true))
    }

    override fun onHandleScreenshot(screenshot: Bitmap?) {
        ScreenCtx.set(screenshot)
    }
}

/** Required by the assistant declaration. Real recognition happens in the app. */
class JarvisRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }
    override fun onCancel(listener: Callback?) {}
    override fun onStopListening(listener: Callback?) {}
}

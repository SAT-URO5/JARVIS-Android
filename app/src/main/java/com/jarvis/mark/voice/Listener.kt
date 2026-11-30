package com.jarvis.mark.voice

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.jarvis.mark.Prefs

/**
 * Microphone input. Uses the phone's speech engine when it exists, otherwise (Huawei and other phones
 * without Google services) records and sends the audio to Groq Whisper.
 */
class Listener(private val act: Activity, private val prefs: Prefs, private val cloud: CloudStt) {
    var onListening: (() -> Unit)? = null
    var onIdle: (() -> Unit)? = null
    var onText: ((String) -> Unit)? = null
    var onMessage: ((String) -> Unit)? = null

    var active = false
        private set
    private var recognizer: SpeechRecognizer? = null

    /** Returns false when it first had to ask for the microphone permission. */
    fun start(): Boolean {
        if (act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            return false
        }
        val mode = prefs.get("stt_mode", "auto")
        val systemOk = SpeechRecognizer.isRecognitionAvailable(act)
        if (mode == "groq" || (mode == "auto" && !systemOk)) { startCloud(); return true }
        if (!systemOk) {
            onMessage?.invoke("This phone has no speech engine. Set Speech engine to groq in Settings, or type.")
            return true
        }
        startSystem()
        return true
    }

    private fun startCloud() {
        if (prefs.get("key_groq").isBlank()) {
            onMessage?.invoke("No speech engine on this phone. Add a free Groq key in Settings (console.groq.com) so I can hear you, or type.")
            return
        }
        active = true
        onListening?.invoke()
        cloud.start { text, err ->
            active = false
            onIdle?.invoke()
            if (err != null) onMessage?.invoke(err) else if (!text.isNullOrBlank()) onText?.invoke(text)
        }
    }

    private fun startSystem() {
        recognizer?.destroy()
        val sr = SpeechRecognizer.createSpeechRecognizer(act)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { active = true; onListening?.invoke() }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                active = false
                onIdle?.invoke()
                if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    if (prefs.get("stt_mode", "auto") == "auto" && prefs.get("key_groq").isNotBlank()) startCloud()
                    else onMessage?.invoke("Speech recognition error $error.")
                }
            }
            override fun onResults(results: Bundle?) {
                active = false
                onIdle?.invoke()
                val said = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!said.isNullOrBlank()) onText?.invoke(said)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.get("stt_lang", "ar-EG"))
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        sr.startListening(i)
    }

    fun stop() {
        if (cloud.active) { cloud.stopNow(); return }
        recognizer?.stopListening()
        active = false
        onIdle?.invoke()
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
        cloud.release()
    }
}

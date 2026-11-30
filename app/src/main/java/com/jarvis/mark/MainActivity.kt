package com.jarvis.mark

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ScrollView
import android.widget.TextView
import com.jarvis.mark.ai.AiRouter

class MainActivity : AssistantBase() {

    private lateinit var reactor: ReactorView
    private lateinit var logView: TextView
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var btnLang: TextView

    override val canLookAtScreen: Boolean get() = false

    override fun showLog(who: String, text: String) {
        logView.append("$who> $text\n\n")
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun setState(state: ReactorView.State, label: String) {
        reactor.state = state
        status.text = label
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        reactor = findViewById(R.id.reactor)
        logView = findViewById(R.id.log)
        scroll = findViewById(R.id.scroll)
        input = findViewById(R.id.input)
        status = findViewById(R.id.status)
        btnLang = findViewById(R.id.btnLang)
        initBase()

        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<ImageButton>(R.id.btnSend).setOnClickListener { sendTyped() }
        input.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEND) { sendTyped(); true } else false
        }
        findViewById<ImageButton>(R.id.btnMic).setOnClickListener { toggleMic() }
        btnLang.setOnClickListener {
            prefs.put("stt_lang", if (prefs.get("stt_lang", "ar-EG") == "ar-EG") "en-US" else "ar-EG")
            refreshLang()
        }
        refreshLang()
        setState(ReactorView.State.IDLE, "READY")

        val name = prefs.get("user_name")
        showLog("JARVIS", if (name.isNotBlank()) "At your service, $name. تحت أمرك." else "At your service. تحت أمرك.")
        if (!AiRouter.hasAnyKey(this)) {
            showLog("SYSTEM", "No AI key yet. Phone commands and everyday chat work offline. Open settings to add a free key.")
        }
        handleLaunch(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunch(intent)
    }

    private fun refreshLang() {
        btnLang.text = if (prefs.get("stt_lang", "ar-EG") == "ar-EG") "AR" else "EN"
    }

    private fun sendTyped() {
        val t = input.text.toString().trim()
        input.setText("")
        if (t.isNotEmpty()) handle(t)
    }

    override fun onDestroy() {
        releaseBase()
        super.onDestroy()
    }
}

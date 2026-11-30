package com.jarvis.mark

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ScrollView
import android.widget.TextView

/**
 * The bottom-sheet assistant that appears over whatever app you are in
 * (assistant swipe, quick-settings tile, or the phone's voice-command button).
 */
class OverlayActivity : AssistantBase() {

    private lateinit var root: View
    private lateinit var card: View
    private lateinit var reactor: ReactorView
    private lateinit var reply: TextView
    private lateinit var replyScroll: ScrollView
    private lateinit var status: TextView
    private lateinit var chipScreen: TextView
    private lateinit var input: EditText

    override fun showLog(who: String, text: String) {
        when (who) {
            "YOU" -> reply.text = "› $text"
            else -> reply.append(if (reply.text.isEmpty()) text else "\n\n$text")
        }
        replyScroll.post { replyScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun setState(state: ReactorView.State, label: String) {
        reactor.state = state
        status.text = label
    }

    override fun hideForCapture() {
        card.visibility = View.INVISIBLE
        root.setBackgroundColor(Color.TRANSPARENT)
    }

    override fun showAfterCapture() {
        card.visibility = View.VISIBLE
        root.setBackgroundColor(Color.parseColor("#66000000"))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_overlay)
        root = findViewById(R.id.root)
        card = findViewById(R.id.card)
        reactor = findViewById(R.id.reactor)
        reply = findViewById(R.id.reply)
        replyScroll = findViewById(R.id.replyScroll)
        status = findViewById(R.id.status)
        chipScreen = findViewById(R.id.chipScreen)
        input = findViewById(R.id.input)
        initBase()

        root.setOnClickListener { finish() }
        card.setOnClickListener { }
        findViewById<View>(R.id.btnClose).setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.btnMic).setOnClickListener { toggleMic() }
        findViewById<ImageButton>(R.id.btnSend).setOnClickListener { sendTyped() }
        input.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEND) { sendTyped(); true } else false
        }
        chipScreen.setOnClickListener { handle("what is on my screen") }
        findViewById<View>(R.id.chipCamera).setOnClickListener { handle("look at this") }
        findViewById<View>(R.id.chipPhoto).setOnClickListener { handle("describe an image") }

        ScreenCtx.onShot = { runOnUiThread { chipScreen.text = "Screen ✓" } }
        if (ScreenCtx.fresh() != null) chipScreen.text = "Screen ✓"
        setState(ReactorView.State.IDLE, "READY")
        handleLaunch(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunch(intent)
    }

    private fun sendTyped() {
        val t = input.text.toString().trim()
        input.setText("")
        if (t.isNotEmpty()) handle(t)
    }

    override fun onDestroy() {
        ScreenCtx.onShot = null
        releaseBase()
        super.onDestroy()
    }
}

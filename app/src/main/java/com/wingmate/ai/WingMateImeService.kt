package com.wingmate.ai

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class WingMateImeService : InputMethodService() {

    private lateinit var qwertyBox: LinearLayout
    private lateinit var repliesBox: LinearLayout
    private lateinit var repliesList: LinearLayout
    private lateinit var toneRow: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var abcBtn: Button
    private lateinit var langBtn: TextView
    private lateinit var sizeLabel: TextView
    private lateinit var repliesScroll: ScrollView

    private var activeTone = "Witty"
    private var activeLang = "EN"
    private var kbScale = 1.0f // 0.80f (Compact) to 1.35f (Tall)
    private var lastText = ""

    private val prefs by lazy { getSharedPreferences("wingmate_prefs", Context.MODE_PRIVATE) }

    override fun onCreateInputView(): View {
        loadPrefs()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A12"))
            setPadding(dp(6), dp(8), dp(6), dp(10))
        }

        // Top toolbar: Scan & Reply | EN/Hinglish | Size -/+ | ABC
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(6))
        }

        val signBtn = Button(this).apply {
            text = "✦ Scan"
            isAllCaps = false
            textSize = 11f
            setTextColor(Color.WHITE)
            background = pillDrawable()
            setPadding(dp(12), dp(4), dp(12), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(32)
            )
            setOnClickListener { scanAndShow() }
        }

        langBtn = TextView(this).apply {
            text = activeLang
            textSize = 10f
            setTextColor(Color.WHITE)
            background = roundedBg("#1E1E32", 99)
            setPadding(dp(9), dp(6), dp(9), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(6) }
            setOnClickListener {
                activeLang = if (activeLang == "EN") "Hinglish" else "EN"
                prefs.edit().putString("language", activeLang).apply()
                text = activeLang
                if (repliesBox.visibility == View.VISIBLE) renderReplies()
            }
        }

        val sizeMinus = miniControl("−") { adjustScale(-0.1f) }
        sizeLabel = TextView(this).apply {
            text = "${(kbScale * 100).toInt()}%"
            textSize = 9f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(dp(3), 0, dp(3), 0)
        }
        val sizePlus = miniControl("+") { adjustScale(0.1f) }

        abcBtn = Button(this).apply {
            text = "ABC"
            isAllCaps = false
            textSize = 10f
            setTextColor(Color.WHITE)
            background = roundedBg("#1E1E32", 8)
            visibility = View.GONE
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            ).apply { marginStart = dp(4) }
            setOnClickListener { showQwerty() }
        }

        bar.addView(signBtn)
        bar.addView(langBtn)
        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        bar.addView(sizeMinus)
        bar.addView(sizeLabel)
        bar.addView(sizePlus)
        bar.addView(abcBtn)
        root.addView(bar)

        // QWERTY Container
        qwertyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rebuildQwerty()
        root.addView(qwertyBox)

        // Replies Panel
        repliesBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val toneScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        toneRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rebuildToneChips()
        toneScroll.addView(toneRow)
        repliesBox.addView(toneScroll)

        statusText = TextView(this).apply {
            textSize = 10f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(dp(4), dp(5), dp(4), dp(4))
        }
        repliesBox.addView(statusText)

        repliesList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        repliesScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp((165 * kbScale).toInt()))
            addView(repliesList)
        }
        repliesBox.addView(repliesScroll)
        root.addView(repliesBox)
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!::qwertyBox.isInitialized) return
        val prevScale = kbScale
        loadPrefs()
        langBtn.text = activeLang
        sizeLabel.text = "${(kbScale * 100).toInt()}%"
        if (prevScale != kbScale) {
            rebuildQwerty()
            repliesScroll.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp((165 * kbScale).toInt())
            )
        }
    }

    private fun loadPrefs() {
        activeLang = prefs.getString("language", "EN") ?: "EN"
        kbScale = prefs.getFloat("keyboard_scale", 1.0f).coerceIn(0.8f, 1.35f)
    }

    private fun adjustScale(delta: Float) {
        kbScale = (kbScale + delta).coerceIn(0.8f, 1.35f)
        prefs.edit().putFloat("keyboard_scale", kbScale).apply()
        sizeLabel.text = "${(kbScale * 100).toInt()}%"
        rebuildQwerty()
        repliesScroll.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp((165 * kbScale).toInt())
        )
    }

    private fun miniControl(symbol: String, onClick: () -> Unit) = TextView(this).apply {
        text = symbol
        textSize = 13f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        background = roundedBg("#1E1E32", 6)
        layoutParams = LinearLayout.LayoutParams(dp(24), dp(26))
        setOnClickListener { onClick() }
    }

    private fun rebuildToneChips() {
        toneRow.removeAllViews()
        WingMateEngine.tones.forEach { tone ->
            toneRow.addView(TextView(this).apply {
                text = tone
                textSize = 11f
                setTextColor(Color.WHITE)
                setPadding(dp(12), dp(6), dp(12), dp(6))
                background = roundedBg(if (tone == activeTone) "#FF4D6D" else "#1C1C2E", 99)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(6) }
                setOnClickListener {
                    activeTone = tone
                    rebuildToneChips()
                    renderReplies()
                }
            })
        }
    }

    private fun rebuildQwerty() {
        qwertyBox.removeAllViews()
        val keyHeight = dp((42 * kbScale).toInt())
        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEachIndexed { i, rowStr ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, keyHeight).apply {
                    topMargin = dp(4)
                }
            }
            if (i == 2) row.addView(key("⌫", 1.3f) { currentInputConnection?.deleteSurroundingText(1, 0) })
            rowStr.forEach { c -> row.addView(key(c.toString(), 1f) { currentInputConnection?.commitText(c.toString(), 1) }) }
            if (i == 2) row.addView(key("↵", 1.3f) {
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            })
            qwertyBox.addView(row)
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, keyHeight).apply { topMargin = dp(4) }
        }
        bottom.addView(key("😏", 1.2f) { currentInputConnection?.commitText("😏", 1) })
        bottom.addView(key("space", 4.5f) { currentInputConnection?.commitText(" ", 1) })
        bottom.addView(key("Send", 1.8f) {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        })
        qwertyBox.addView(bottom)
    }

    private fun key(label: String, weight: Float, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = (12f + (kbScale - 0.8f) * 4f)
        setTextColor(Color.WHITE)
        background = roundedBg("#1E1E32", 8)
        setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
            marginStart = dp(2); marginEnd = dp(2)
        }
        setOnClickListener { onClick() }
    }

    private fun scanAndShow() {
        val screen = if (ChatScannerAccessibilityService.isRunning()) {
            ChatScannerAccessibilityService.scanCurrentScreen()
        } else {
            ""
        }
        lastText = screen.ifBlank { readClipboard() }
        statusText.text = when {
            screen.isNotBlank() -> "Live scan ($activeLang): \"${screen.take(28)}${if (screen.length > 28) "…" else ""}\""
            lastText.isNotBlank() -> "Clipboard ($activeLang) • Enable Scanner for live scan"
            else -> "No text found • Fresh $activeLang $activeTone lines"
        }
        renderReplies()
        qwertyBox.visibility = View.GONE
        repliesBox.visibility = View.VISIBLE
        abcBtn.visibility = View.VISIBLE
    }

    private fun renderReplies() {
        repliesList.removeAllViews()
        WingMateEngine.generateReplies(lastText, activeTone, 2, activeLang).forEach { opt ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedBg("#141423", 12)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
                setOnClickListener {
                    currentInputConnection?.commitText(opt.text, 1)
                    showQwerty()
                }
            }
            card.addView(TextView(this).apply { text = opt.text; textSize = 13f; setTextColor(Color.WHITE) })
            card.addView(TextView(this).apply { text = "${opt.tip} • Tap to insert"; textSize = 10f; setTextColor(Color.parseColor("#FF4D6D")) })
            repliesList.addView(card)
        }
    }

    private fun showQwerty() {
        repliesBox.visibility = View.GONE
        qwertyBox.visibility = View.VISIBLE
        abcBtn.visibility = View.GONE
    }

    private fun readClipboard(): String {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return ""
        return if (clip.itemCount > 0) clip.getItemAt(0).text?.toString().orEmpty() else ""
    }

    private fun pillDrawable() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#FF4D6D"), Color.parseColor("#8B5CF6"))
    ).apply { cornerRadius = dp(99).toFloat() }

    private fun roundedBg(hex: String, radiusDp: Int) = GradientDrawable().apply {
        setColor(Color.parseColor(hex))
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

package com.wingmate.ai

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class WingMateImeService : InputMethodService() {

    private lateinit var qwertyBox: LinearLayout
    private lateinit var repliesBox: LinearLayout
    private lateinit var repliesList: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var abcBtn: Button
    private var activeTone = "Witty"
    private var lastText = ""

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A12"))
            setPadding(dp(6), dp(8), dp(6), dp(10))
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(6))
        }

        val signBtn = Button(this).apply {
            text = "✦ Scan & Reply"
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.WHITE)
            background = pillDrawable()
            setPadding(dp(14), dp(6), dp(14), dp(6))
            setOnClickListener { scanAndShow() }
        }
        abcBtn = Button(this).apply {
            text = "ABC"
            isAllCaps = false
            textSize = 11f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E1E32"))
            visibility = View.GONE
            setOnClickListener { showQwerty() }
        }
        val freeBadge = TextView(this).apply {
            text = "∞ Free"
            textSize = 11f
            setTextColor(Color.parseColor("#34D399"))
            setPadding(dp(10), 0, dp(4), 0)
        }
        bar.addView(signBtn)
        bar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        bar.addView(abcBtn)
        bar.addView(freeBadge)
        root.addView(bar)

        qwertyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        buildQwerty(qwertyBox)
        root.addView(qwertyBox)

        repliesBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        val toneScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val toneRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
                    renderReplies()
                }
            })
        }
        toneScroll.addView(toneRow)
        repliesBox.addView(toneScroll)

        statusText = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(dp(4), dp(6), dp(4), dp(4))
        }
        repliesBox.addView(statusText)

        repliesList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        repliesBox.addView(ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(170))
            addView(repliesList)
        })
        root.addView(repliesBox)
        return root
    }

    private fun buildQwerty(container: LinearLayout) {
        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEachIndexed { i, rowStr ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply {
                    topMargin = dp(4)
                }
            }
            if (i == 2) row.addView(key("⌫", 1.3f) { currentInputConnection?.deleteSurroundingText(1, 0) })
            rowStr.forEach { c -> row.addView(key(c.toString(), 1f) { currentInputConnection?.commitText(c.toString(), 1) }) }
            if (i == 2) row.addView(key("↵", 1.3f) {
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            })
            container.addView(row)
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply { topMargin = dp(4) }
        }
        bottom.addView(key("😏", 1.2f) { currentInputConnection?.commitText("😏", 1) })
        bottom.addView(key("space", 4.5f) { currentInputConnection?.commitText(" ", 1) })
        bottom.addView(key("Send", 1.8f) {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        })
        container.addView(bottom)
    }

    private fun key(label: String, weight: Float, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 13f
        setTextColor(Color.WHITE)
        background = roundedBg("#1E1E32", 8)
        setPadding(0, 0, 0, 0)
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
            marginStart = dp(2); marginEnd = dp(2)
        }
        setOnClickListener { onClick() }
    }

    private fun scanAndShow() {
        val screen = if (ChatScannerAccessibilityService.isRunning()) ChatScannerAccessibilityService.scanCurrentScreen() else ""
        lastText = screen.ifBlank { readClipboard() }
        statusText.text = when {
            screen.isNotBlank() -> "Scanned screen • Tap to insert"
            lastText.isNotBlank() -> "Read clipboard • Tap to insert"
            else -> "No text found • Fresh $activeTone replies"
        }
        renderReplies()
        qwertyBox.visibility = View.GONE
        repliesBox.visibility = View.VISIBLE
        abcBtn.visibility = View.VISIBLE
    }

    private fun renderReplies() {
        repliesList.removeAllViews()
        WingMateEngine.generateReplies(lastText, activeTone, 2).forEach { opt ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedBg("#141423", 12)
                setPadding(dp(12), dp(10), dp(12), dp(10))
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

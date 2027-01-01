package com.wingmate.ai

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Live screen chat scanner.
 * Only reads visible non-password text bubbles and skips WingMate's own UI,
 * timestamps, and status-bar clutter.
 */
class ChatScannerAccessibilityService : AccessibilityService() {

    private val timeRegex = Regex("^\\d{1,2}:\\d{2}(\\s?[ap]m)?$", RegexOption.IGNORE_CASE)
    private val ignoredExact = setOf("type a message", "message", "send", "online", "typing...", "today", "yesterday", "seen", "sent")

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Keep the latest chat preview warm whenever the active chat window changes.
        val pkg = event?.packageName?.toString().orEmpty()
        if (pkg == packageName || pkg.startsWith("com.android.systemui")) return
        val scanned = readLatestVisibleText()
        if (scanned.isNotBlank()) {
            lastLiveChat = scanned
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun readLatestVisibleText(): String {
        val root = rootInActiveWindow ?: return ""
        val lines = mutableListOf<String>()
        collect(root, lines)
        val cleaned = lines
            .map { it.trim() }
            .filter { txt ->
                txt.length in 2..200 &&
                    !timeRegex.matches(txt) &&
                    txt.lowercase() !in ignoredExact &&
                    !txt.endsWith("%")
            }
            .distinct()
        return cleaned.takeLast(4).joinToString(" | ")
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        if (node.isPassword) return // Never read password/OTP fields
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let(out::add)
        for (i in 0 until node.childCount) {
            collect(node.getChild(i), out)
        }
    }

    companion object {
        @Volatile
        private var instance: ChatScannerAccessibilityService? = null

        @Volatile
        var lastLiveChat: String = ""
            private set

        fun isRunning(): Boolean = instance != null

        fun scanCurrentScreen(): String {
            val fresh = instance?.readLatestVisibleText().orEmpty()
            if (fresh.isNotBlank()) {
                lastLiveChat = fresh
                return fresh
            }
            return lastLiveChat
        }
    }
}

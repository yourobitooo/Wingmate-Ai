package com.wingmate.ai

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ChatScannerAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive by design: scans only when the user taps Scan & Reply.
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
        return lines.map { it.trim() }.filter { it.length in 2..180 }.distinct().takeLast(4).joinToString(" | ")
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let(out::add)
        for (i in 0 until node.childCount) collect(node.getChild(i), out)
    }

    companion object {
        @Volatile
        private var instance: ChatScannerAccessibilityService? = null

        fun isRunning(): Boolean = instance != null
        fun scanCurrentScreen(): String = instance?.readLatestVisibleText().orEmpty()
    }
}

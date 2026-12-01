package com.bharat.jarvis.assistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * User-initiated screen text bridge, adapted from the architecture used by
 * tokenarc/open-jarvis. It does not watch, store, click, type, or send anything.
 * Text is read only when the user explicitly asks from the chat.
 */
class UserInitiatedAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = 0
            notificationTimeout = 250
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Call only after an explicit user command. Password fields are always skipped. */
    fun readVisibleText(maxChars: Int = 6000): String {
        val root = rootInActiveWindow ?: return "स्क्रीन का टेक्स्ट उपलब्ध नहीं है। पहले BHARAT JARVIS को Accessibility अनुमति दें और फिर दोबारा कोशिश करें।"
        val output = StringBuilder()
        try {
            collectText(root, output, maxChars.coerceIn(500, 10000))
        } finally {
            root.recycle()
        }
        return output.toString().trim().ifBlank { "इस स्क्रीन पर पढ़ने योग्य टेक्स्ट नहीं मिला।" }
    }

    private fun collectText(node: AccessibilityNodeInfo, output: StringBuilder, maxChars: Int) {
        if (output.length >= maxChars || node.isPassword) return

        val text = node.text?.toString()?.trim().orEmpty()
        if (text.isNotBlank()) appendUnique(output, text, maxChars)

        if (output.length >= maxChars || node.isPassword) return
        val description = node.contentDescription?.toString()?.trim().orEmpty()
        if (description.isNotBlank()) appendUnique(output, description, maxChars)

        for (index in 0 until node.childCount) {
            if (output.length >= maxChars) break
            val child = try { node.getChild(index) } catch (_: Exception) { null } ?: continue
            try {
                collectText(child, output, maxChars)
            } finally {
                child.recycle()
            }
        }
    }

    private fun appendUnique(output: StringBuilder, value: String, maxChars: Int) {
        if (output.contains(value)) return
        if (output.isNotEmpty()) output.append('\n')
        val remaining = maxChars - output.length
        if (remaining > 0) output.append(value.take(remaining))
    }

    companion object {
        @Volatile
        var instance: UserInitiatedAccessibilityService? = null
            private set
    }
}

package com.gunturaa.pocketcare.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Assists the user in pressing "Force stop" on the Android App Info screen
 * strictly during an explicit PocketCare hibernation session.
 */
class PocketHibernateAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!HibernateSession.isActive()) return
        val root = rootInActiveWindow ?: return

        // Check confirmation dialog first to avoid re-clicking the trigger button beneath it.
        if (HibernateSession.awaitingConfirmation) {
            val confirmClicked = clickFirstMatching(root, CONFIRM_LABELS)
            if (confirmClicked) {
                HibernateSession.markCompleted()
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
            return
        }

        val forceStopClicked = clickFirstMatching(root, FORCE_STOP_LABELS)
        if (forceStopClicked) {
            HibernateSession.awaitingConfirmation = true
        }
    }

    override fun onInterrupt() {
        HibernateSession.reset()
    }

    private fun clickFirstMatching(root: AccessibilityNodeInfo, labels: List<String>): Boolean {
        for (label in labels) {
            val nodes = root.findAccessibilityNodeInfosByText(label) ?: continue
            for (node in nodes) {
                val target = findClickableAncestor(node)
                if (target != null && target.isEnabled) {
                    return target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }
        }
        return false
    }

    private fun findClickableAncestor(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        var current = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable) return current
            current = current.parent
            depth++
        }
        return null
    }

    companion object {
        private val FORCE_STOP_LABELS = listOf("Paksa berhenti", "Force stop", "Hentikan paksa")
        private val CONFIRM_LABELS = listOf("OK", "Paksa berhenti", "Force stop", "Ya")
    }
}

object HibernateSession {
    @Volatile
    private var expiresAtMs: Long = 0L

    @Volatile
    var awaitingConfirmation: Boolean = false

    fun arm(durationMs: Long = 10_000L) {
        awaitingConfirmation = false
        expiresAtMs = System.currentTimeMillis() + durationMs
    }

    fun isActive(): Boolean = System.currentTimeMillis() < expiresAtMs

    fun markCompleted() {
        awaitingConfirmation = false
        expiresAtMs = 0L
    }

    fun reset() {
        awaitingConfirmation = false
        expiresAtMs = 0L
    }
}

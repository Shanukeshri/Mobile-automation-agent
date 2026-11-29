package com.tva.assistant.core.accessibility

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.delay

object ActionDispatcher {

    fun launchApp(context: Context, packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    suspend fun performClick(node: SemanticNode): Boolean {
        val service = TVAAccessibilityService.instance ?: return false

        // 1. Try clicking via resourceId if available
        if (!node.resourceId.isNullOrEmpty()) {
            if (service.clickNodeById(node.resourceId)) {
                return true
            }
        }

        // 2. Click center coordinates of node bounds as high-reliability fallback
        val centerX = (node.bounds.left + node.bounds.right) / 2f
        val centerY = (node.bounds.top + node.bounds.bottom) / 2f
        return service.clickCoordinates(centerX, centerY)
    }

    suspend fun performTypeText(node: SemanticNode, text: String): Boolean {
        val service = TVAAccessibilityService.instance ?: return false

        // First click into the field to focus
        performClick(node)
        delay(300)

        if (!node.resourceId.isNullOrEmpty()) {
            if (service.typeTextIntoNode(node.resourceId, text)) {
                return true
            }
        }

        // Fallback: try root active window search
        val root = service.rootInActiveWindow
        if (root != null) {
            val nodes = root.findAccessibilityNodeInfosByText(node.text ?: "")
            for (n in nodes) {
                if (n.isEditable) {
                    val bundle = android.os.Bundle().apply {
                        putCharSequence(
                            android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                            text
                        )
                    }
                    val success = n.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SET_TEXT, bundle)
                    n.recycle()
                    root.recycle()
                    return success
                }
                n.recycle()
            }
            root.recycle()
        }

        return false
    }

    fun performScroll(direction: String): Boolean {
        val service = TVAAccessibilityService.instance ?: return false
        return service.scroll(direction)
    }

    fun performGlobalBack(): Boolean {
        val service = TVAAccessibilityService.instance ?: return false
        return service.pressGlobalBack()
    }

    fun performGlobalHome(): Boolean {
        val service = TVAAccessibilityService.instance ?: return false
        return service.pressGlobalHome()
    }
}

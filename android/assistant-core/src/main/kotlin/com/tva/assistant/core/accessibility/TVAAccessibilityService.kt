package com.tva.assistant.core.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class TVAAccessibilityService : AccessibilityService() {

    companion object {
        var instance: TVAAccessibilityService? = null
            private set

        val isServiceRunning: Boolean
            get() = instance != null
    }

    var currentPackageName: String = ""
        private set

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()
        if (!pkg.isNullOrEmpty() && pkg != "com.tva.assistant") {
            currentPackageName = pkg
        }
    }

    override fun onInterrupt() {
        // Accessibility service interrupted
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
    }

    /**
     * Captures and parses the active screen state into a SemanticScreenState
     */
    fun captureScreenState(): SemanticScreenState {
        val root = rootInActiveWindow
        val pkg = currentPackageName.ifEmpty { root?.packageName?.toString() ?: "unknown" }
        val state = HierarchyFlattener.parseScreen(root, pkg)
        root?.recycle()
        return state
    }

    /**
     * Finds node matching viewId or text and performs an action
     */
    fun clickNodeById(viewId: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
            if (node.isClickable) {
                val success = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                node.recycle()
                root.recycle()
                return success
            }
            // Check parent clickable container
            var parent = node.parent
            while (parent != null) {
                if (parent.isClickable) {
                    val success = parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    parent.recycle()
                    root.recycle()
                    return success
                }
                val nextParent = parent.parent
                parent.recycle()
                parent = nextParent
            }
            node.recycle()
        }
        root.recycle()
        return false
    }

    /**
     * Types text into target editable node
     */
    fun typeTextIntoNode(viewId: String, text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = root.findAccessibilityNodeInfosByViewId(viewId)
        for (node in nodes) {
            if (node.isEditable) {
                val arguments = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
                }
                val success = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
                node.recycle()
                root.recycle()
                return success
            }
            node.recycle()
        }
        root.recycle()
        return false
    }

    /**
     * Clears text in target editable node
     */
    fun clearTextInNode(viewId: String): Boolean {
        return typeTextIntoNode(viewId, "")
    }

    /**
     * Dispatches physical touch gesture via AccessibilityService GestureDescription
     */
    fun clickCoordinates(x: Float, y: Float): Boolean {
        val path = Path().apply {
            moveTo(x, y)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 100)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    /**
     * Performs scroll gesture in active scrollable view
     */
    fun scroll(direction: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val action = if (direction.equals("DOWN", ignoreCase = true)) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }

        fun findAndScroll(node: AccessibilityNodeInfo): Boolean {
            if (node.isScrollable) {
                return node.performAction(action)
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    val scrolled = findAndScroll(child)
                    child.recycle()
                    if (scrolled) return true
                }
            }
            return false
        }

        val success = findAndScroll(root)
        root.recycle()
        return success
    }

    /**
     * Dispatches global back or home button
     */
    fun pressGlobalBack(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun pressGlobalHome(): Boolean {
        return performGlobalAction(GLOBAL_ACTION_HOME)
    }

    /**
     * Walks the active window tree and clicks the first visible node matching [predicate].
     * Falls back to clicking the node's clickable parent or center coordinates.
     */
    fun clickFirstMatchingNode(predicate: (AccessibilityNodeInfo) -> Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        var matchedNode: AccessibilityNodeInfo? = null

        fun traverse(node: AccessibilityNodeInfo): Boolean {
            if (node.isVisibleToUser && predicate(node)) {
                matchedNode = AccessibilityNodeInfo.obtain(node)
                return true
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    val found = traverse(child)
                    child.recycle()
                    if (found) return true
                }
            }
            return false
        }

        traverse(root)
        root.recycle()

        val target = matchedNode ?: return false
        var clicked = false
        if (target.isClickable) {
            clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }
        if (!clicked) {
            var parent = target.parent
            while (parent != null) {
                if (parent.isClickable) {
                    clicked = parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    parent.recycle()
                    break
                }
                val next = parent.parent
                parent.recycle()
                parent = next
            }
        }
        if (!clicked) {
            val rect = Rect()
            target.getBoundsInScreen(rect)
            if (rect.width() > 0 && rect.height() > 0) {
                clicked = clickCoordinates(rect.exactCenterX(), rect.exactCenterY())
            }
        }
        target.recycle()
        return clicked
    }

    fun clickNodeByContentDesc(desc: String, exact: Boolean = false): Boolean {
        return clickFirstMatchingNode { node ->
            val nodeDesc = node.contentDescription?.toString()?.trim() ?: return@clickFirstMatchingNode false
            if (exact) nodeDesc.equals(desc, ignoreCase = true) else nodeDesc.contains(desc, ignoreCase = true)
        }
    }

    fun clickNodeByText(text: String, exact: Boolean = false): Boolean {
        return clickFirstMatchingNode { node ->
            val nodeText = node.text?.toString()?.trim() ?: return@clickFirstMatchingNode false
            if (exact) nodeText.equals(text, ignoreCase = true) else nodeText.contains(text, ignoreCase = true)
        }
    }

    /**
     * Finds the first visible editable field in the active window and sets [text] into it.
     */
    fun typeTextInFirstEditable(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        var editableNode: AccessibilityNodeInfo? = null

        fun findEditable(node: AccessibilityNodeInfo): Boolean {
            if (node.isVisibleToUser && node.isEditable) {
                editableNode = AccessibilityNodeInfo.obtain(node)
                return true
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    val found = findEditable(child)
                    child.recycle()
                    if (found) return true
                }
            }
            return false
        }

        findEditable(root)
        root.recycle()

        val target = editableNode ?: return false
        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val success = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
        target.recycle()
        return success
    }

    /**
     * Triggers IME Enter/Search action on the first visible editable node (API 30+).
     */
    fun submitImeActionInFirstEditable(): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return false
        val root = rootInActiveWindow ?: return false
        var editableNode: AccessibilityNodeInfo? = null

        fun findEditable(node: AccessibilityNodeInfo): Boolean {
            if (node.isVisibleToUser && node.isEditable) {
                editableNode = AccessibilityNodeInfo.obtain(node)
                return true
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    val found = findEditable(child)
                    child.recycle()
                    if (found) return true
                }
            }
            return false
        }

        findEditable(root)
        root.recycle()

        val target = editableNode ?: return false
        val success = target.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        target.recycle()
        return success
    }
}

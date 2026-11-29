package com.tva.assistant.core.accessibility

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

object HierarchyFlattener {

    fun mapRole(className: CharSequence?, isEditable: Boolean): String {
        val name = className?.toString()?.lowercase() ?: ""
        return when {
            isEditable || name.contains("edittext") -> "EditText"
            name.contains("button") -> "Button"
            name.contains("checkbox") -> "CheckBox"
            name.contains("switch") || name.contains("toggle") -> "Switch"
            name.contains("imageview") || name.contains("image") -> "ImageView"
            name.contains("textview") -> "TextView"
            name.contains("recyclerview") || name.contains("scrollview") -> "ViewGroup"
            else -> "Other"
        }
    }

    fun flattenTree(
        root: AccessibilityNodeInfo?,
        currentPath: String = "0",
        interactiveOnly: Boolean = true
    ): List<SemanticNode> {
        val result = mutableListOf<SemanticNode>()
        if (root == null) return result

        val rect = Rect()
        root.getBoundsInScreen(rect)
        val bounds = SemanticBounds(rect.left, rect.top, rect.right, rect.bottom)
        val width = rect.width()
        val height = rect.height()

        val isVisible = root.isVisibleToUser && width > 0 && height > 0
        val text = root.text?.toString()?.trim()
        val desc = root.contentDescription?.toString()?.trim()
        val hasText = !text.isNullOrEmpty() || !desc.isNullOrEmpty()
        val isInteractive = root.isClickable || root.isEditable || root.isScrollable

        val shouldKeep = isVisible && (!interactiveOnly || isInteractive || hasText)

        if (shouldKeep) {
            val role = mapRole(root.className, root.isEditable)
            val resId = root.viewIdResourceName
            val nodeId = resId ?: "node_${currentPath}_${role.lowercase()}"

            result.add(
                SemanticNode(
                    id = nodeId,
                    resourceId = resId,
                    className = root.className?.toString() ?: "android.view.View",
                    role = role,
                    text = text,
                    contentDescription = desc,
                    bounds = bounds,
                    isClickable = root.isClickable,
                    isEditable = root.isEditable,
                    isScrollable = root.isScrollable,
                    isVisibleToUser = isVisible,
                    isEnabled = root.isEnabled,
                    childrenCount = root.childCount,
                    accessibilityPath = currentPath
                )
            )
        }

        for (i in 0 until root.childCount) {
            val child = root.getChild(i)
            if (child != null) {
                val childNodes = flattenTree(child, "$currentPath.$i", interactiveOnly)
                result.addAll(childNodes)
                child.recycle()
            }
        }

        return result
    }

    fun generateScreenSignature(nodes: List<SemanticNode>, packageName: String): String {
        val tokens = mutableListOf(packageName)
        for (node in nodes) {
            when {
                node.resourceId != null -> tokens.add(node.resourceId)
                !node.contentDescription.isNullOrEmpty() -> tokens.add("desc:${node.contentDescription.take(20)}")
                !node.text.isNullOrEmpty() && node.isClickable -> tokens.add("btn:${node.text.take(20)}")
            }
        }
        tokens.sort()
        val combined = tokens.joinToString("|")
        return "sig_${combined.hashCode().toUInt().toString(16)}"
    }

    fun parseScreen(root: AccessibilityNodeInfo?, packageName: String): SemanticScreenState {
        val interactiveNodes = flattenTree(root, "0", interactiveOnly = true)
        val signature = generateScreenSignature(interactiveNodes, packageName)
        return SemanticScreenState(
            packageName = packageName,
            activityName = null,
            screenSignature = signature,
            interactiveNodes = interactiveNodes
        )
    }
}

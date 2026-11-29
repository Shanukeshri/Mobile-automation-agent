package com.tva.assistant.core.accessibility

import android.graphics.Rect

data class SemanticBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class SemanticNode(
    val id: String,
    val resourceId: String?,
    val className: String,
    val role: String,
    val text: String?,
    val contentDescription: String?,
    val bounds: SemanticBounds,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val isScrollable: Boolean,
    val isVisibleToUser: Boolean,
    val isEnabled: Boolean,
    val childrenCount: Int,
    val accessibilityPath: String
)

data class SemanticScreenState(
    val packageName: String,
    val activityName: String?,
    val screenSignature: String,
    val interactiveNodes: List<SemanticNode>,
    val timestamp: Long = System.currentTimeMillis()
)

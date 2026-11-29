package com.tva.assistant.core.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

object WindowManagerService {

    private var glowingOverlay: GlowingBordersOverlay? = null
    private var floatingOrbView: FloatingOrbView? = null

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun showOverlay(context: Context, taskName: String) {
        val a11yService = com.tva.assistant.core.accessibility.TVAAccessibilityService.instance
        val useA11yOverlay = a11yService != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1

        if (!useA11yOverlay && !canDrawOverlays(context)) return

        val overlayContext: Context = if (useA11yOverlay) a11yService!! else context
        val wm = overlayContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val windowType = when {
            useA11yOverlay -> WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else -> @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }

        // 1. Attach Full-Screen Glowing Borders (Non-touchable, transparent)
        if (glowingOverlay == null) {
            glowingOverlay = GlowingBordersOverlay(overlayContext)
            val borderParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            wm.addView(glowingOverlay, borderParams)
        }

        // 2. Attach Floating Interactive Orb / HUD
        if (floatingOrbView == null) {
            val orbSize = (56 * context.resources.displayMetrics.density).toInt()
            val orbParams = WindowManager.LayoutParams(
                orbSize,
                orbSize,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (context.resources.displayMetrics.widthPixels - orbSize - 40)
                y = 200
            }

            floatingOrbView = FloatingOrbView(overlayContext, wm, orbParams)
            wm.addView(floatingOrbView, orbParams)
        }

        updateStatus(taskName, 0)
    }

    fun setBorderColor(colorName: String) {
        glowingOverlay?.setBorderColor(colorName)
    }

    fun updateStatus(taskName: String, progressPercent: Int) {
        floatingOrbView?.updateProgress(taskName, progressPercent)
    }

    fun hideOverlay(context: Context) {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        glowingOverlay?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
            glowingOverlay = null
        }
        floatingOrbView?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {}
            floatingOrbView = null
        }
    }
}

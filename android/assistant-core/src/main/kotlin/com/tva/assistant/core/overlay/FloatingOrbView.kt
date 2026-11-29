package com.tva.assistant.core.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class FloatingOrbView(
    context: Context,
    private val windowManager: WindowManager,
    private val layoutParams: WindowManager.LayoutParams,
    private val onActionListener: OnOverlayActionListener? = null
) : FrameLayout(context) {

    interface OnOverlayActionListener {
        fun onPauseClicked()
        fun onResumeClicked()
        fun onStopClicked()
        fun onOpenChatClicked()
    }

    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isExpanded = false

    private val orbContainer: FrameLayout
    private val hudContainer: LinearLayout
    private val taskTextView: TextView
    private val progressBar: ProgressBar

    init {
        // 1. Draggable Glowing Orb (Collapsed Mode)
        orbContainer = FrameLayout(context).apply {
            val size = (52 * resources.displayMetrics.density).toInt()
            layoutParams = LayoutParams(size, size).apply {
                gravity = Gravity.CENTER
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E60F172A"))
                setStroke((2 * resources.displayMetrics.density).toInt(), Color.parseColor("#3B82F6"))
            }

            val innerCore = View(context).apply {
                val coreSize = (20 * resources.displayMetrics.density).toInt()
                layoutParams = LayoutParams(coreSize, coreSize).apply {
                    gravity = Gravity.CENTER
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#3B82F6"))
                }
            }
            addView(innerCore)
        }

        // 2. Translucent HUD Control Panel (Expanded Mode)
        hudContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (12 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            visibility = View.GONE
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f
                setColor(Color.parseColor("#F20F172A"))
                setStroke((1.5f * resources.displayMetrics.density).toInt(), Color.parseColor("#3B82F6"))
            }
        }

        taskTextView = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            text = "Executing task..."
        }
        hudContainer.addView(taskTextView)

        progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 10
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (6 * resources.displayMetrics.density).toInt()
            ).apply {
                topMargin = (8 * resources.displayMetrics.density).toInt()
                bottomMargin = (10 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }
        hudContainer.addView(progressBar)

        // Control buttons row
        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }

        fun createBtn(title: String, bgColor: String, textColor: String, onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = title
                textSize = 11f
                setTextColor(Color.parseColor(textColor))
                val pX = (10 * resources.displayMetrics.density).toInt()
                val pY = (4 * resources.displayMetrics.density).toInt()
                setPadding(pX, pY, pX, pY)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 12f
                    setColor(Color.parseColor(bgColor))
                }
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = (6 * resources.displayMetrics.density).toInt()
                }
                layoutParams = lp
                setOnClickListener { onClick() }
            }
        }

        btnRow.addView(createBtn("Pause", "#334155", "#E2E8F0") { onActionListener?.onPauseClicked() })
        btnRow.addView(createBtn("Resume", "#334155", "#E2E8F0") { onActionListener?.onResumeClicked() })
        btnRow.addView(createBtn("Stop", "#7F1D1D", "#FCA5A5") { onActionListener?.onStopClicked() })
        btnRow.addView(createBtn("Collapse", "#2563EB", "#FFFFFF") { toggleExpand() })
        hudContainer.addView(btnRow)

        addView(orbContainer)
        addView(hudContainer)

        setupDragAndClick()
    }

    private fun setupDragAndClick() {
        orbContainer.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    layoutParams.x = initialX + (event.rawX - initialTouchX).toInt()
                    layoutParams.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(this, layoutParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val diffX = Math.abs(event.rawX - initialTouchX)
                    val diffY = Math.abs(event.rawY - initialTouchY)
                    if (diffX < 10 && diffY < 10) {
                        toggleExpand()
                    }
                    true
                }
                else -> false
            }
        }
    }

    fun toggleExpand() {
        isExpanded = !isExpanded
        if (isExpanded) {
            orbContainer.visibility = View.GONE
            hudContainer.visibility = View.VISIBLE
            layoutParams.width = (300 * resources.displayMetrics.density).toInt()
            layoutParams.height = WindowManager.LayoutParams.WRAP_CONTENT
        } else {
            hudContainer.visibility = View.GONE
            orbContainer.visibility = View.VISIBLE
            val size = (52 * resources.displayMetrics.density).toInt()
            layoutParams.width = size
            layoutParams.height = size
        }
        windowManager.updateViewLayout(this, layoutParams)
    }

    fun updateProgress(taskText: String, progressPercent: Int) {
        taskTextView.text = taskText
        progressBar.progress = progressPercent
    }
}

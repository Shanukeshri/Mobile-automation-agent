package com.tva.assistant

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.tva.assistant.core.accessibility.TVAAccessibilityService
import com.tva.assistant.core.intent.SemanticIntentParser
import com.tva.assistant.core.overlay.WindowManagerService
import com.tva.assistant.core.service.AssistantForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var messageContainer: LinearLayout
    private lateinit var inputField: EditText
    private lateinit var sendButton: Button
    private lateinit var logContainer: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var scrollView: ScrollView

    private val mainScope = CoroutineScope(Dispatchers.Main)
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            val pad = (14 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (12 * resources.displayMetrics.density).toInt()
                topMargin = (16 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        val title = TextView(this).apply {
            text = "⚡ TVA Assistant"
            textSize = 20f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val offlineBadge = TextView(this).apply {
            text = "100% OFFLINE"
            textSize = 10f
            setTextColor(Color.parseColor("#86EFAC"))
            val pX = (10 * resources.displayMetrics.density).toInt()
            val pY = (4 * resources.displayMetrics.density).toInt()
            setPadding(pX, pY, pX, pY)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 16f
                setColor(Color.parseColor("#166534"))
            }
        }
        header.addView(title)
        header.addView(offlineBadge)
        root.addView(header)

        // Quick Command Chips
        val chipsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (12 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        val chipsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        fun createChip(label: String, action: () -> Unit) {
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(Color.parseColor("#E2E8F0"))
                val pX = (12 * resources.displayMetrics.density).toInt()
                val pY = (6 * resources.displayMetrics.density).toInt()
                setPadding(pX, pY, pX, pY)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 20f
                    setColor(Color.parseColor("#1E293B"))
                    setStroke(2, Color.parseColor("#334155"))
                }
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    rightMargin = (8 * resources.displayMetrics.density).toInt()
                }
                layoutParams = lp
                setOnClickListener { action() }
            }
            chipsLayout.addView(chip)
        }

        createChip("👟 Add shoes to cart on Amazon") {
            handleCommand("Add shoes to cart on Amazon")
        }
        createChip("💬 Message 9510014815 hi on WhatsApp") {
            handleCommand("Message 9510014815 hi on WhatsApp")
        }
        chipsScroll.addView(chipsLayout)
        root.addView(chipsScroll)

        // Status Card
        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (12 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 16f
                setColor(Color.parseColor("#1E293B"))
                setStroke(2, Color.parseColor("#2563EB"))
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = (12 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        statusText = TextView(this).apply {
            text = "Ready for instructions."
            setTextColor(Color.WHITE)
            textSize = 13f
        }
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (4 * resources.displayMetrics.density).toInt()
            ).apply {
                topMargin = (8 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }
        statusCard.addView(statusText)
        statusCard.addView(progressBar)
        root.addView(statusCard)

        // Message Scroll area
        scrollView = ScrollView(this).apply {
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            layoutParams = lp
        }
        messageContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scrollView.addView(messageContainer)
        root.addView(scrollView)

        // Input row
        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (10 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        inputField = EditText(this).apply {
            hint = "Ask assistant to do anything..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 14f
            val pX = (14 * resources.displayMetrics.density).toInt()
            val pY = (10 * resources.displayMetrics.density).toInt()
            setPadding(pX, pY, pX, pY)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f
                setColor(Color.parseColor("#1E293B"))
            }
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = (8 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        sendButton = Button(this).apply {
            text = "Run"
            setTextColor(Color.WHITE)
            textSize = 13f
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f
                setColor(Color.parseColor("#2563EB"))
            }
            setOnClickListener {
                val txt = inputField.text.toString().trim()
                if (txt.isNotEmpty()) {
                    inputField.setText("")
                    handleCommand(txt)
                }
            }
        }

        inputRow.addView(inputField)
        inputRow.addView(sendButton)
        root.addView(inputRow)

        setContentView(root)

        // Welcome bubble
        addMessage(false, "Hello! I am your offline AI assistant. Tap a chip above or type any task.")

        checkAndPromptAccessibility()
    }

    override fun onResume() {
        super.onResume()
        if (isAccessibilityEnabled()) {
            if (statusText.text.toString().contains("Accessibility", ignoreCase = true)) {
                statusText.text = "Ready for instructions."
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        if (com.tva.assistant.core.accessibility.TVAAccessibilityService.isServiceRunning) return true
        val enabled = android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains("${packageName}/com.tva.assistant.core.accessibility.TVAAccessibilityService")
    }

    private fun checkAndPromptAccessibility() {
        if (isAccessibilityEnabled()) return

        android.app.AlertDialog.Builder(this)
            .setTitle("Allow Accessibility Permission")
            .setMessage("TVA Assistant needs Accessibility permission to automate WhatsApp, Amazon, and show the glowing overlay.")
            .setPositiveButton("Allow") { _, _ ->
                openAccessibilitySettings()
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun openAccessibilitySettings() {
        val componentName = "${packageName}/com.tva.assistant.core.accessibility.TVAAccessibilityService"
        val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            val bundle = Bundle().apply {
                putString(":settings:fragment_args_key", componentName)
            }
            putExtra(":settings:fragment_args_key", componentName)
            putExtra(":settings:show_fragment_args", bundle)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun addMessage(isUser: Boolean, text: String) {
        val bubble = TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.WHITE)
            val p = (12 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.parseColor(if (isUser) "#2563EB" else "#1E293B"))
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = if (isUser) Gravity.END else Gravity.START
                topMargin = (8 * resources.displayMetrics.density).toInt()
                bottomMargin = (4 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }
        messageContainer.addView(bubble)
        scrollView.post { scrollView.fullScroll(View.FOCUS_DOWN) }
    }

    private fun handleCommand(cmd: String) {
        addMessage(true, cmd)
        statusText.text = "Understanding instruction..."
        progressBar.progress = 20

        mainScope.launch {
            val parsed = SemanticIntentParser.parse(cmd)
            statusText.text = "Resolved: ${parsed.intent}"
            progressBar.progress = 40

            when {
                parsed.intent == "whatsapp.send_message" -> {
                    val recipient = parsed.parameters["recipient"] ?: "9510014815"
                    val message = parsed.parameters["message"] ?: "hi"
                    executeWhatsAppMessage(recipient, message)
                }
                parsed.intent.endsWith(".add_product_to_cart") -> {
                    val productQuery = parsed.parameters["query"] ?: "running shoes"
                    val appName = parsed.parameters["app"] ?: "Amazon"
                    executeShoppingAddToCart(parsed.packageName, appName, productQuery)
                }
                parsed.intent.endsWith(".search_product") -> {
                    val productQuery = parsed.parameters["query"] ?: "running shoes"
                    executeAmazonSearch(productQuery)
                }
                parsed.intent.endsWith(".view_cart") -> {
                    executeAmazonViewCart()
                }
                parsed.intent == "youtube.search_video" -> {
                    val query = parsed.parameters["query"] ?: "video"
                    executeYouTubeSearch(query)
                }
                else -> {
                    addMessage(false, "Executing general task on ${parsed.packageName}: ${parsed.actionSummary}")
                }
            }
        }
    }

    private suspend fun executeShoppingAddToCart(packageName: String, appName: String, productQuery: String) {
        statusText.text = "Starting $appName automation for \"$productQuery\"..."
        progressBar.progress = 30
        addMessage(false, "Launching $appName with glowing overlay to add \"$productQuery\" to cart...")

        com.tva.assistant.core.service.AutomationExecutor.runShoppingAddToCart(this, packageName, appName, productQuery) { update ->
            runOnUiThread {
                statusText.text = update
                progressBar.progress = 100
                addMessage(false, update)
            }
        }
    }

    private suspend fun executeAmazonSearch(productQuery: String) {
        statusText.text = "Searching Amazon for \"$productQuery\"..."
        progressBar.progress = 50
        addMessage(false, "Searching Amazon India for \"$productQuery\"...")

        try {
            val intent = packageManager.getLaunchIntentForPackage("in.amazon.mShop.android.shopping")
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                delay(1500)
                statusText.text = "Search active for: $productQuery"
                progressBar.progress = 85
            }
        } catch (e: Exception) {
            addMessage(false, "Error: ${e.message}")
        }
    }

    private suspend fun executeAmazonViewCart() {
        statusText.text = "Opening Amazon Cart..."
        progressBar.progress = 70
        addMessage(false, "Opening Amazon shopping cart...")
        try {
            val intent = packageManager.getLaunchIntentForPackage("in.amazon.mShop.android.shopping")
            intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) startActivity(intent)
        } catch (e: Exception) {
            addMessage(false, "Error: ${e.message}")
        }
    }

    private suspend fun executeYouTubeSearch(query: String) {
        statusText.text = "Opening YouTube for \"$query\"..."
        progressBar.progress = 60
        addMessage(false, "Searching YouTube for \"$query\"...")
        try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            addMessage(false, "YouTube error: ${e.message}")
        }
    }

    private suspend fun executeWhatsAppMessage(phone: String, msg: String) {
        statusText.text = "Starting WhatsApp automation for $phone..."
        progressBar.progress = 30
        addMessage(false, "Opening WhatsApp with glowing overlay to send \"$msg\" to $phone...")

        com.tva.assistant.core.service.AutomationExecutor.runWhatsAppSend(this, phone, msg) { update ->
            runOnUiThread {
                statusText.text = update
                progressBar.progress = 100
                addMessage(false, update)
            }
        }
    }
}

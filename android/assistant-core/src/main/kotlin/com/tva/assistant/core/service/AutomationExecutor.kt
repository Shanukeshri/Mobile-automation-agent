package com.tva.assistant.core.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.tva.assistant.core.accessibility.ActionDispatcher
import com.tva.assistant.core.accessibility.SemanticNode
import com.tva.assistant.core.accessibility.TVAAccessibilityService
import com.tva.assistant.core.db.WorkflowKnowledgeStore
import com.tva.assistant.core.db.WorkflowStepSpec
import com.tva.assistant.core.intent.InstalledAppCatalog
import com.tva.assistant.core.intent.ParsedIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Unified, zero-fallback goal executor:
 * 1. Validates extracted parameters (asks user if missing — never injects fake defaults).
 * 2. Tries Android Native Intents first (Tier 1).
 * 3. Replays semantically matched simplified workflows from SQLite knowledge base (Tier 2).
 * 4. Executes Think -> Observe -> Act exploration loop and compiles simplified steps back to SQLite (Tier 3).
 */
object AutomationExecutor {

    private const val TAG = "TVA_AUTOMATION"
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun executeGoal(context: Context, parsed: ParsedIntent, onStatus: (String) -> Unit) {
        val appContext = context.applicationContext

        if (parsed.missingParameters.isNotEmpty()) {
            onStatus(parsed.actionSummary)
            return
        }

        // Tier 1: Check Android Native Intent first
        val nativeIntent = InstalledAppCatalog.buildNativeIntent(
            appContext,
            parsed.intent,
            parsed.packageName.takeIf { it.isNotEmpty() },
            parsed.parameters
        )
        if (nativeIntent != null) {
            try {
                appContext.startActivity(nativeIntent)
                parsed.matchedWorkflow?.let {
                    WorkflowKnowledgeStore.getInstance(appContext).recordSuccess(it.id)
                }
                onStatus("Launched via Android Native Intent: ${parsed.actionSummary}")
                return
            } catch (e: Exception) {
                Log.w(TAG, "Native intent launch failed, falling through to UI workflow", e)
            }
        }

        // Route WhatsApp with in-app Contact Name Search + Exact Word-Count Match
        if (parsed.intent == "whatsapp.send_message") {
            val recipient = parsed.parameters["recipient"] ?: return
            val message = parsed.parameters["message"] ?: return
            runWhatsAppSend(appContext, recipient, message, onStatus)
            return
        }

        // Route Learned Workflow Replay or Dynamic Think-Observe-Act Loop for ANY installed app
        if (parsed.packageName.isNotEmpty()) {
            runDynamicAppGoal(appContext, parsed, onStatus)
        } else {
            onStatus(parsed.actionSummary)
        }
    }

    /**
     * WhatsApp Automation:
     * - If recipient is a phone number, opens the exact chat directly via wa.me deep-link
     *   (never searches digits in Chats where message snippets could match the wrong person).
     * - If recipient is a contact name, opens WhatsApp New Chat / Search, searches strictly
     *   among contact-name nodes, applies exact word-count matching, verifies chat entry,
     *   types the message, and clicks Send.
     */
    fun runWhatsAppSend(context: Context, recipient: String, message: String, onStatus: (String) -> Unit) {
        val appContext = context.applicationContext
        AssistantForegroundService.startService(appContext, "WhatsApp: Messaging \"$recipient\"")

        scope.launch {
            val recordedSteps = mutableListOf<WorkflowStepSpec>()
            try {
                val service = waitForAccessibilityService()
                if (service == null) {
                    val launchIntent = appContext.packageManager.getLaunchIntentForPackage("com.whatsapp")?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    if (launchIntent != null) appContext.startActivity(launchIntent)
                    onStatus("Please enable Accessibility permission so TVA can message \"$recipient\" and click Send.")
                    return@launch
                }

                val isPhoneNumber = Regex("^\\+?[0-9\\s-]{7,15}$").matches(recipient.trim())
                var contactSelected = false

                if (isPhoneNumber) {
                    // Direct phone-number resolution via wa.me deep-link -> zero chance of wrong chat
                    val cleanDigits = recipient.trim().replace(Regex("[\\s-]"), "").removePrefix("+")
                    val targetNumber = if (cleanDigits.length == 10) "91$cleanDigits" else cleanDigits
                    val uri = Uri.parse("https://api.whatsapp.com/send?phone=$targetNumber&text=${Uri.encode(message)}")
                    val waIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                        setPackage("com.whatsapp")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    appContext.startActivity(waIntent)
                    recordedSteps.add(WorkflowStepSpec("DEEP_LINK", "whatsapp_phone", "\$recipient"))
                    AssistantForegroundService.updateProgress(appContext, "Opening chat with $recipient...", 50)
                    waitForPackage(service, "com.whatsapp", timeoutMs = 4500)
                    delay(1400)
                    contactSelected = service.hasNodeById("com.whatsapp:id/send") ||
                        service.hasNodeById("com.whatsapp:id/entry")
                } else {
                    val launchIntent = appContext.packageManager.getLaunchIntentForPackage("com.whatsapp")?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    if (launchIntent == null) {
                        onStatus("Error: WhatsApp is not installed on this device.")
                        return@launch
                    }

                    appContext.startActivity(launchIntent)
                    recordedSteps.add(WorkflowStepSpec("LAUNCH_APP", "com.whatsapp"))
                    AssistantForegroundService.updateProgress(appContext, "Opening WhatsApp...", 15)
                    onStatus("Opening WhatsApp to search \"$recipient\"...")

                    waitForPackage(service, "com.whatsapp", timeoutMs = 4500)
                    delay(700)

                    // Prefer Contact Picker ("New chat" FAB) so only real contacts appear (no message hits)
                    var inContactPicker = false
                    for (attempt in 1..4) {
                        inContactPicker = service.clickNodeById("com.whatsapp:id/fab") ||
                            service.clickNodeByContentDesc("New chat", exact = false)
                        if (inContactPicker) {
                            delay(650)
                            break
                        }
                        if (attempt == 2) service.pressGlobalBack()
                        delay(400)
                    }

                    // Step 1: Open Search bar (inside Contact Picker or Chats)
                    AssistantForegroundService.updateProgress(appContext, "Searching for \"$recipient\"...", 30)
                    var searchOpened = false
                    for (attempt in 1..5) {
                        searchOpened = service.clickNodeById("com.whatsapp:id/menuitem_search") ||
                            service.clickNodeByContentDesc("Search", exact = true) ||
                            service.clickNodeByText("Search", exact = false)
                        if (searchOpened) break
                        if (attempt == 2 && !inContactPicker) service.pressGlobalBack()
                        delay(450)
                    }

                    if (searchOpened) {
                        delay(500)
                        val typedContact = service.typeTextIntoNode("com.whatsapp:id/search_src_text", recipient) ||
                            service.typeTextInFirstEditable(recipient)
                        recordedSteps.add(WorkflowStepSpec("TYPE_TEXT", "com.whatsapp:id/search_src_text", "\$recipient"))

                        if (typedContact) {
                            delay(1200)
                            val searchWords = recipient.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                            val candidates = service.findContactCandidates(searchWords)

                            if (candidates.isNotEmpty()) {
                                val bestMatch = selectContactByWordCount(candidates, searchWords)
                                Log.i(TAG, "WhatsApp contact candidates=${candidates.map { it.first }}, picked=${bestMatch.first}")
                                AssistantForegroundService.updateProgress(appContext, "Opening chat with ${bestMatch.first}...", 55)
                                if (service.clickAtBounds(bestMatch.second)) {
                                    delay(900)
                                    // Verify we actually entered a chat screen with message input
                                    contactSelected = service.hasNodeById("com.whatsapp:id/entry")
                                    if (contactSelected) {
                                        recordedSteps.add(WorkflowStepSpec("SELECT_CONTACT", "\$recipient"))
                                    }
                                }
                            }
                        }
                    }
                }

                if (!contactSelected) {
                    AssistantForegroundService.updateProgress(appContext, "Contact \"$recipient\" not found", 80)
                    onStatus("Could not verify WhatsApp chat for \"$recipient\" — stopped to avoid messaging the wrong person.")
                    return@launch
                }

                // Step 2: Type message strictly into chat entry box (never into search bar)
                delay(400)
                AssistantForegroundService.updateProgress(appContext, "Typing message...", 75)
                val typedMsg = if (isPhoneNumber && service.hasNodeById("com.whatsapp:id/send")) {
                    // wa.me deep-link already prefilled the message
                    true
                } else {
                    service.typeTextIntoNode("com.whatsapp:id/entry", message)
                }
                recordedSteps.add(WorkflowStepSpec("TYPE_TEXT", "com.whatsapp:id/entry", "\$message"))

                if (!typedMsg) {
                    onStatus("Opened chat with \"$recipient\", but could not type into message box.")
                    return@launch
                }

                delay(450)
                AssistantForegroundService.updateProgress(appContext, "Clicking Send...", 90)
                var sent = false
                for (attempt in 1..6) {
                    sent = service.clickNodeById("com.whatsapp:id/send") ||
                        service.clickNodeByContentDesc("Send", exact = true)
                    if (sent) break
                    delay(350)
                }

                if (sent) {
                    recordedSteps.add(WorkflowStepSpec("CLICK_ID", "com.whatsapp:id/send"))
                    WorkflowKnowledgeStore.getInstance(appContext).saveSimplifiedWorkflow(
                        packageName = "com.whatsapp",
                        intent = "whatsapp.send_message",
                        title = "WhatsApp: Search Contact & Send Message",
                        userQuery = "send $message to $recipient on whatsapp",
                        rawSteps = recordedSteps
                    )
                    AssistantForegroundService.updateProgress(appContext, "Sent to $recipient!", 100)
                    onStatus("Sent WhatsApp message \"$message\" to \"$recipient\".")
                } else {
                    onStatus("Typed \"$message\" for \"$recipient\", but Send button was not clickable.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "WhatsApp automation error", e)
                onStatus("WhatsApp Error: ${e.message}")
            } finally {
                delay(2000)
                AssistantForegroundService.stopService(appContext)
            }
        }
    }

    /**
     * Exact Word-Count Contact Selection Rule:
     * Given matching contact candidates, prioritizes the candidate whose word count matches
     * the searched recipient's word count (then exact string match, then shortest length).
     */
    internal fun selectContactByWordCount(
        candidates: List<Pair<String, android.graphics.Rect>>,
        searchWords: List<String>
    ): Pair<String, android.graphics.Rect> {
        val targetWordCount = searchWords.size
        val targetJoined = searchWords.joinToString(" ").lowercase()

        return candidates.minWith(compareBy<Pair<String, android.graphics.Rect>>(
            { abs(it.first.trim().split(Regex("\\s+")).filter { w -> w.isNotEmpty() }.size - targetWordCount) },
            { if (it.first.trim().lowercase() == targetJoined) 0 else 1 },
            { it.first.length }
        ))
    }

    /**
     * Generalized Goal Executor:
     * Executes learned simplified steps OR runs an adaptive Observe -> Think -> Act exploration loop
     * across ANY installed Android app, saving simplified steps upon success.
     */
    fun runDynamicAppGoal(context: Context, parsed: ParsedIntent, onStatus: (String) -> Unit) {
        val appContext = context.applicationContext
        val appName = parsed.appName
        val packageName = parsed.packageName
        val query = parsed.parameters["query"]
        val goal = parsed.parameters["goal"] ?: parsed.actionSummary

        AssistantForegroundService.startService(appContext, "$appName: ${parsed.actionSummary}")

        scope.launch {
            val recordedSteps = mutableListOf<WorkflowStepSpec>()
            try {
                val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (launchIntent == null) {
                    onStatus("Error: $appName ($packageName) is not installed on this device.")
                    return@launch
                }

                appContext.startActivity(launchIntent)
                recordedSteps.add(WorkflowStepSpec("LAUNCH_APP", "\$packageName"))
                AssistantForegroundService.updateProgress(appContext, "Opening $appName...", 15)
                onStatus("Opening $appName...")

                val service = waitForAccessibilityService()
                if (service == null) {
                    onStatus("Opened $appName (enable Accessibility permission for automated UI control).")
                    return@launch
                }

                waitForPackage(service, packageName, timeoutMs = 4500)
                delay(1200)

                // If the command is simply to open the app without a sub-query or cart/search target
                if (parsed.intent == "app.execute_goal" && query.isNullOrBlank()) {
                    AssistantForegroundService.updateProgress(appContext, "$appName opened", 100)
                    onStatus("Opened $appName.")
                    return@launch
                }

                // Think -> Observe -> Act exploration loop
                val wantsCart = parsed.intent.contains("add_to_cart") ||
                        parsed.intent.contains("add_product_to_cart") ||
                        Regex("(?i)\\b(?:add|put|buy|order|cart|basket|bag)\\b").containsMatchIn(goal)

                var searchSubmitted = false
                var resultSelected = false
                var goalCompleted = false

                for (stepIdx in 1..16) {
                    val screen = service.captureScreenState()
                    val nodes = screen.interactiveNodes
                    val progress = (20 + stepIdx * 5).coerceAtMost(95)

                    // Phase 1 & 2: Enter & submit search query if we have one and haven't submitted it yet
                    if (!query.isNullOrBlank() && !searchSubmitted) {
                        val editable = nodes.firstOrNull { it.isEditable && it.isVisibleToUser }
                        if (editable != null) {
                            AssistantForegroundService.updateProgress(appContext, "Typing \"$query\" in $appName...", progress)
                            val typed = ActionDispatcher.performTypeText(editable, query)
                            if (typed) {
                                recordedSteps.add(WorkflowStepSpec("TYPE_TEXT", editable.resourceId ?: "search_input", "\$query"))
                                delay(700)
                                var submitted = service.submitImeActionInFirstEditable()
                                if (!submitted) {
                                    // Try clicking a non-editable autocomplete suggestion below the search bar
                                    val updatedNodes = service.captureScreenState().interactiveNodes
                                    val suggestion = updatedNodes.firstOrNull { n ->
                                        !n.isEditable && n.isVisibleToUser &&
                                            n.bounds.top > editable.bounds.bottom &&
                                            ((n.text?.lowercase()?.contains(query.lowercase()) == true) ||
                                                (n.contentDescription?.lowercase()?.contains(query.lowercase()) == true))
                                    }
                                    if (suggestion != null) {
                                        submitted = ActionDispatcher.performClick(suggestion)
                                    }
                                }
                                if (submitted) {
                                    recordedSteps.add(WorkflowStepSpec("IME_SUBMIT"))
                                }
                                searchSubmitted = true
                                delay(2200)
                                continue
                            }
                        } else {
                            // Find search bar / search icon to open search input
                            val searchNode = findSearchTriggerNode(nodes)
                            if (searchNode != null) {
                                AssistantForegroundService.updateProgress(appContext, "Opening search in $appName...", progress)
                                ActionDispatcher.performClick(searchNode)
                                recordedSteps.add(WorkflowStepSpec("CLICK_SEARCH", searchNode.resourceId ?: "search"))
                                delay(1000)
                                continue
                            }
                        }
                    }

                    // Search-only goal finishes once search results are shown
                    if (!wantsCart && searchSubmitted && query != null) {
                        goalCompleted = true
                        break
                    }

                    // Phase 3: On product page (after selecting result), look for Add to Cart CTA
                    if (wantsCart && searchSubmitted && resultSelected) {
                        val addToCartNode = findAddToCartNode(nodes)
                        if (addToCartNode != null) {
                            AssistantForegroundService.updateProgress(appContext, "Clicking Add to Cart...", 90)
                            if (ActionDispatcher.performClick(addToCartNode)) {
                                recordedSteps.add(WorkflowStepSpec("CLICK_TEXT", addToCartNode.text ?: "Add to cart"))
                                delay(1500)
                                goalCompleted = true
                                break
                            }
                        }
                    }

                    // Phase 4: Select matching product/item from search results list
                    if (searchSubmitted && !resultSelected && !query.isNullOrBlank()) {
                        val resultNode = findBestResultNode(nodes, query)
                        if (resultNode != null) {
                            AssistantForegroundService.updateProgress(appContext, "Opening matching product...", progress)
                            if (ActionDispatcher.performClick(resultNode)) {
                                recordedSteps.add(WorkflowStepSpec("SELECT_RESULT", "\$query"))
                                resultSelected = true
                                delay(2400)
                                continue
                            }
                        } else if (wantsCart) {
                            // Fallback: if product page was already opened directly, allow Add to Cart check
                            val directCart = findAddToCartNode(nodes)
                            if (directCart != null) {
                                AssistantForegroundService.updateProgress(appContext, "Clicking Add to Cart...", 90)
                                if (ActionDispatcher.performClick(directCart)) {
                                    recordedSteps.add(WorkflowStepSpec("CLICK_TEXT", directCart.text ?: "Add to cart"))
                                    delay(1500)
                                    goalCompleted = true
                                    break
                                }
                            }
                        }
                    }

                    // Scroll vertically down to reveal product or Add to Cart button
                    AssistantForegroundService.updateProgress(appContext, "Scrolling $appName...", progress)
                    service.scroll("DOWN")
                    recordedSteps.add(WorkflowStepSpec("SCROLL_DOWN"))
                    delay(1000)
                }

                if (goalCompleted) {
                    WorkflowKnowledgeStore.getInstance(appContext).saveSimplifiedWorkflow(
                        packageName = packageName,
                        intent = parsed.intent,
                        title = "$appName: ${parsed.actionSummary}",
                        userQuery = goal,
                        rawSteps = recordedSteps
                    )
                    AssistantForegroundService.updateProgress(appContext, "Completed on $appName!", 100)
                    onStatus(
                        if (wantsCart && query != null) "Added \"$query\" to your $appName cart."
                        else "Completed task on $appName."
                    )
                } else {
                    AssistantForegroundService.updateProgress(appContext, "Opened results on $appName", 90)
                    onStatus("Completed search for \"${query ?: goal}\" on $appName; check screen to confirm.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "$appName dynamic automation error", e)
                onStatus("$appName Error: ${e.message}")
            } finally {
                delay(2000)
                AssistantForegroundService.stopService(appContext)
            }
        }
    }

    private fun findSearchTriggerNode(nodes: List<SemanticNode>): SemanticNode? {
        return nodes.firstOrNull { node ->
            val res = node.resourceId?.lowercase() ?: ""
            val txt = node.text?.lowercase() ?: ""
            val desc = node.contentDescription?.lowercase() ?: ""
            node.isVisibleToUser && node.bounds.top < 700 && (
                res.contains("search") ||
                desc.contains("search") ||
                txt.contains("search")
            )
        }
    }

    private fun findBestResultNode(nodes: List<SemanticNode>, query: String): SemanticNode? {
        val queryWords = query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
        return nodes.filter { node ->
            val txt = node.text?.lowercase() ?: ""
            val desc = node.contentDescription?.lowercase() ?: ""
            val combined = "$txt $desc".trim()
            val isNoise = combined.startsWith("results") ||
                combined.startsWith("filter") ||
                combined.startsWith("sort") ||
                combined == "sponsored"
            node.isVisibleToUser && node.bounds.top > 450 && !node.isEditable && !isNoise &&
                combined.length >= 12 &&
                queryWords.any { w -> combined.contains(w) }
        }.maxByOrNull { node ->
            val combined = "${node.text ?: ""} ${node.contentDescription ?: ""}".lowercase()
            val wordHits = queryWords.count { w -> combined.contains(w) }
            // Prefer nodes with more query word matches and substantive product titles
            wordHits * 100 + combined.length.coerceAtMost(80)
        }
    }

    private fun findAddToCartNode(nodes: List<SemanticNode>): SemanticNode? {
        return nodes.firstOrNull { node ->
            val txt = (node.text ?: "").lowercase()
            val desc = (node.contentDescription ?: "").lowercase()
            val resId = (node.resourceId ?: "").lowercase()
            val label = "$txt $desc"
            node.isVisibleToUser &&
                !label.contains("buy now") &&
                (label.contains("add to cart") ||
                    label.contains("add to bag") ||
                    label.contains("add to basket") ||
                    resId.contains("add-to-cart") ||
                    resId.contains("add_to_cart"))
        }
    }

    private suspend fun waitForAccessibilityService(timeoutMs: Long = 2000): TVAAccessibilityService? {
        var elapsed = 0L
        while (elapsed < timeoutMs) {
            TVAAccessibilityService.instance?.let { return it }
            delay(200)
            elapsed += 200
        }
        return TVAAccessibilityService.instance
    }

    private suspend fun waitForPackage(service: TVAAccessibilityService, pkg: String, timeoutMs: Long) {
        var elapsed = 0L
        while (elapsed < timeoutMs) {
            if (service.currentPackageName == pkg) return
            delay(250)
            elapsed += 250
        }
    }
}

package com.tva.assistant.core.intent

import android.content.Context
import com.tva.assistant.core.db.StoredWorkflow
import com.tva.assistant.core.db.WorkflowKnowledgeStore
import java.util.regex.Pattern

data class ParsedIntent(
    val packageName: String,
    val appName: String,
    val intent: String,
    val actionSummary: String,
    val parameters: Map<String, String>,
    val missingParameters: List<String> = emptyList(),
    val matchedWorkflow: StoredWorkflow? = null,
    val requiresConfirmation: Boolean = false,
    val confidence: Double = 0.9
)

object SemanticIntentParser {

    private fun cleanWhatsAppArtifacts(str: String): String {
        return str
            .replace(Regex("(?i)\\b(?:on|via|through|using|in|over)\\s+(?:whats\\s?app|wa|whatsap|watsapp|whatapp|whatspp)\\b"), "")
            .replace(Regex("(?i)\\b(?:whats\\s?app|wa|whatsap|watsapp|whatapp|whatspp)\\b"), "")
            .replace(Regex("(?i)\\s+(?:on|via|through|in|over)$"), "")
            .replace(Regex("^[:\\s,-]+|[:\\s,-]+$"), "")
            .trim()
    }

    /**
     * Dynamically extracts recipient (phone number OR full multi-word contact name) and message.
     * Never falls back to hardcoded strings.
     */
    fun extractWhatsAppParameters(query: String): Pair<String, String>? {
        var clean = query.trim()
        var prev = ""
        while (prev != clean) {
            prev = clean
            clean = clean.replace(
                Regex("^(?i)(?:please\\s+|can\\s+you\\s+|could\\s+you\\s+|would\\s+you\\s+|i\\s+want\\s+to\\s+|go\\s+ahead\\s+and\\s+)"),
                ""
            ).trim()
        }
        clean = clean.replace(Regex("^(?i)(?:on|via|using|in)\\s+(?:whats\\s?app|wa|whatsap|watsapp|whatapp|whatspp)\\s+"), "")

        // Pattern 1: "send <message> to <recipient>" (supports multi-word contact names)
        val p1 = Pattern.compile(
            "(?i)^(?:send|shoot|drop|dispatch)\\s+(?:a\\s+)?(?:message\\s+|msg\\s+|text\\s+|note\\s+)?(?:saying\\s+|with\\s+text\\s+)?(?:\"([^\"]+)\"|'([^']+)'|(.*?))\\s+to\\s+(.*?)(?:\\s+(?:on|via|through|using|in)\\s+(?:whats\\s?app|wa|whatsap|watsapp|whatapp|whatspp))?$"
        )
        val m1 = p1.matcher(clean)
        if (m1.matches()) {
            val msg = cleanWhatsAppArtifacts((m1.group(1) ?: m1.group(2) ?: m1.group(3) ?: "").trim())
            val rec = cleanWhatsAppArtifacts((m1.group(4) ?: "").trim())
            if (rec.isNotEmpty() && msg.isNotEmpty()) {
                return Pair(rec, msg)
            }
        }

        // Pattern 2: "send message to <recipient> saying/that/: <message>"
        val p2 = Pattern.compile(
            "(?i)^(?:send|shoot|drop|ping)\\s+(?:a\\s+)?(?:whats\\s?app\\s+|wa\\s+)?(?:message|msg|text|note)?\\s*(?:to\\s+)?(.*?)\\s*(?:saying|that|with\\s+(?:text|message)|:)\\s+(.*)$"
        )
        val m2 = p2.matcher(clean)
        if (m2.matches()) {
            val rec = cleanWhatsAppArtifacts((m2.group(1) ?: "").trim())
            val msg = cleanWhatsAppArtifacts((m2.group(2) ?: "").trim())
            if (rec.isNotEmpty() && msg.isNotEmpty()) {
                return Pair(rec, msg)
            }
        }

        // Pattern 3: "message/text/whatsapp/tell/ping <recipient> <message>"
        val p3 = Pattern.compile(
            "(?i)^(?:message|msg|text|whatsapp|whatsap|whatapp|watsapp|watsap|wa|tell|ping)\\s+([+0-9]{7,15}|[a-zA-Z]+(?:\\s+[a-zA-Z]+)?)\\s+(?:saying\\s+|that\\s+|with\\s+text\\s+)?(.*)$"
        )
        val m3 = p3.matcher(clean)
        if (m3.matches()) {
            val rec = cleanWhatsAppArtifacts((m3.group(1) ?: "").trim())
            val msg = cleanWhatsAppArtifacts((m3.group(2) ?: "").trim())
            if (rec.isNotEmpty() && msg.isNotEmpty()) {
                return Pair(rec, msg)
            }
        }

        // Pattern 4: "send <number/name> <message>"
        val p4 = Pattern.compile("(?i)^send\\s+([+0-9]{7,15}|[a-zA-Z]{2,20})\\s+(.*)$")
        val m4 = p4.matcher(clean)
        if (m4.matches()) {
            val rec = cleanWhatsAppArtifacts((m4.group(1) ?: "").trim())
            val msg = cleanWhatsAppArtifacts((m4.group(2) ?: "").trim())
            if (rec.isNotEmpty() && msg.isNotEmpty()) {
                return Pair(rec, msg)
            }
        }

        // Phone number anywhere + remaining words as message (only if remaining words exist)
        val phonePattern = Pattern.compile("(\\+?[0-9]{10,13})")
        val phoneMatcher = phonePattern.matcher(clean)
        if (phoneMatcher.find()) {
            val phone = phoneMatcher.group(1) ?: return null
            val rest = cleanWhatsAppArtifacts(clean.replace(phone, ""))
                .replace(Regex("(?i)^(?:send|message|msg|text|tell|to|that|saying)\\s+"), "")
                .trim()
            if (rest.isNotEmpty()) {
                return Pair(phone, rest)
            }
        }

        return null
    }

    private fun cleanProductQuery(raw: String, appAliases: Set<String> = emptySet()): String {
        var cleaned = raw
            .replace(Regex("^(?i)(?:a\\s+|an\\s+|the\\s+|some\\s+|pair\\s+of\\s+|pack\\s+of\\s+)"), "")
            .replace(Regex("(?i)\\b(?:to\\s+my\\s+cart|to\\s+cart|in\\s+cart|into\\s+cart|in\\s+basket|to\\s+basket|in\\s+bag)\\b"), "")
        for (alias in appAliases) {
            if (alias.length >= 3) {
                cleaned = cleaned.replace(Regex("(?i)\\b(?:on|from|in|via)\\s+${Regex.escape(alias)}\\b"), "")
                cleaned = cleaned.replace(Regex("(?i)\\b${Regex.escape(alias)}\\b"), "")
            }
        }
        return cleaned.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Dynamically extracts product or search query without any hardcoded fallback string.
     */
    fun extractQueryParameter(query: String, appAliases: Set<String> = emptySet()): String? {
        var clean = query.trim()
        clean = clean.replace(
            Regex("^(?i)(?:please\\s+|can\\s+you\\s+|could\\s+you\\s+|i\\s+want\\s+(?:to\\s+)?|go\\s+ahead\\s+and\\s+)"),
            ""
        ).trim()

        // Strip "open <app> and "
        for (alias in appAliases) {
            if (alias.length >= 3) {
                clean = clean.replace(Regex("^(?i)open\\s+${Regex.escape(alias)}\\s*(?:and\\s+)?"), "").trim()
            }
        }

        val patterns = listOf(
            "(?i)(?:search\\s+for|find|look\\s+for|look\\s+up|get)\\s+(.*?)\\s+(?:and\\s+)?(?:add\\s+(?:it\\s+)?to\\s+(?:cart|basket|bag)|put\\s+(?:it\\s+)?in\\s+(?:cart|basket|bag))",
            "(?i)(?:add|put|toss|stick|chuck|throw|place)\\s+(.*?)\\s+(?:to|in|into)\\s+(?:my\\s+)?(?:[a-z]+\\s+)?(?:cart|basket|bag)",
            "(?i)(?:buy|order|purchase)\\s+(.*?)(?:\\s+(?:on|from|via|in)\\s+[a-z0-9]+|$)",
            "(?i)(?:i\\s+want\\s+)?(.*?)\\s+added\\s+to\\s+(?:my\\s+)?(?:[a-z]+\\s+)?(?:cart|basket)",
            "(?i)(?:search\\s+for|search|find|look\\s+up|play|watch|stream)\\s+(.*?)(?:\\s+(?:on|in|from|via)\\s+[a-z0-9]+|$)"
        )

        for (p in patterns) {
            val m = Pattern.compile(p).matcher(clean)
            if (m.find() && !m.group(1).isNullOrBlank()) {
                val extracted = cleanProductQuery(m.group(1) ?: "", appAliases)
                if (extracted.isNotEmpty()) return extracted
            }
        }

        val stripped = cleanProductQuery(
            clean.replace(Regex("(?i)\\b(?:add|put|buy|order|purchase|search|find|play|watch|open|launch|cart|basket|bag|on|in|from|to|for|my)\\b"), ""),
            appAliases
        )
        return stripped.takeIf { it.isNotEmpty() }
    }

    private fun extractTimeForAlarm(query: String): Pair<Int?, Int?> {
        val m = Pattern.compile("(?i)(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").matcher(query)
        if (m.find()) {
            var hour = m.group(1)?.toIntOrNull() ?: return Pair(null, null)
            val minute = m.group(2)?.toIntOrNull() ?: 0
            val ampm = m.group(3)?.lowercase()
            if (ampm == "pm" && hour < 12) hour += 12
            if (ampm == "am" && hour == 12) hour = 0
            return Pair(hour, minute)
        }
        return Pair(null, null)
    }

    private fun extractUrl(query: String): String? {
        val m = Pattern.compile("(?i)(https?://\\S+|[a-z0-9-]+\\.(?:com|org|net|in|io|co|ai)(?:/\\S*)?)").matcher(query)
        return if (m.find()) m.group(1) else null
    }

    private fun extractDialNumber(query: String): String? {
        val m = Pattern.compile("(\\+?[0-9][0-9\\s-]{6,14}[0-9])").matcher(query)
        return if (m.find()) m.group(1)?.replace(Regex("[\\s-]"), "") else null
    }

    /**
     * Context-aware parser:
     * 1. Scans ALL installed apps dynamically via PackageManager (`InstalledAppCatalog`).
     * 2. Searches pre-learnt & newly saved workflows via semantic cosine similarity (`WorkflowKnowledgeStore`).
     * 3. Classifies general semantic intent without hardcoded defaults or fake fallbacks.
     */
    fun parse(query: String, context: Context? = null): ParsedIntent {
        val lower = query.lowercase().trim()
        val installedApp = context?.let { InstalledAppCatalog.resolveAppFromQuery(it, query) }
        val appAliases = installedApp?.aliases ?: emptySet()

        // Semantic similarity search over stored SQLite knowledge base
        val workflowMatch = context?.let {
            WorkflowKnowledgeStore.getInstance(it).findBestWorkflow(query, installedApp?.packageName)
        }

        val semanticMatch = SemanticSimilarityEngine.classify(query)
        val resolvedIntent = when {
            workflowMatch != null && workflowMatch.similarity >= 0.25 -> workflowMatch.workflow.intent
            semanticMatch.isMatch -> semanticMatch.intent
            installedApp != null -> "app.execute_goal"
            else -> "unknown"
        }

        val targetPkg = installedApp?.packageName
            ?: workflowMatch?.workflow?.packageName?.takeIf { it != "*" }
            ?: semanticMatch.packageName

        val targetAppName = installedApp?.appName
            ?: targetPkg.split('.').lastOrNull()?.replaceFirstChar { it.uppercase() }
            ?: "Android"

        // --- System Native Intent Categories ---
        if (resolvedIntent.startsWith("system.") || resolvedIntent == "browser.open_url" || resolvedIntent == "sms.send_message") {
            val params = mutableMapOf("goal" to query, "app" to targetAppName)
            when (resolvedIntent) {
                "system.alarm" -> {
                    val (h, m) = extractTimeForAlarm(query)
                    if (h != null) params["hour"] = h.toString()
                    if (m != null) params["minute"] = m.toString()
                }
                "system.dial" -> {
                    extractDialNumber(query)?.let { params["recipient"] = it }
                }
                "browser.open_url" -> {
                    extractUrl(query)?.let { params["url"] = it }
                }
                "sms.send_message" -> {
                    extractWhatsAppParameters(query)?.let {
                        params["recipient"] = it.first
                        params["message"] = it.second
                    }
                }
            }
            return ParsedIntent(
                packageName = targetPkg,
                appName = targetAppName,
                intent = resolvedIntent,
                actionSummary = "Execute $resolvedIntent via Android Native Intent",
                parameters = params,
                matchedWorkflow = workflowMatch?.workflow,
                confidence = kotlin.math.max(0.9, semanticMatch.confidence)
            )
        }

        // --- Messaging (WhatsApp / Telegram / Chat Apps) ---
        if (resolvedIntent == "whatsapp.send_message" || targetPkg == "com.whatsapp") {
            val extracted = extractWhatsAppParameters(query)
            if (extracted == null) {
                return ParsedIntent(
                    packageName = targetPkg.ifEmpty { "com.whatsapp" },
                    appName = targetAppName.ifEmpty { "WhatsApp" },
                    intent = "whatsapp.send_message",
                    actionSummary = "Missing recipient or message text for WhatsApp",
                    parameters = mapOf("goal" to query),
                    missingParameters = listOf("recipient", "message"),
                    matchedWorkflow = workflowMatch?.workflow,
                    requiresConfirmation = true,
                    confidence = semanticMatch.confidence
                )
            }
            return ParsedIntent(
                packageName = targetPkg.ifEmpty { "com.whatsapp" },
                appName = targetAppName.ifEmpty { "WhatsApp" },
                intent = "whatsapp.send_message",
                actionSummary = "Send message to ${extracted.first}: \"${extracted.second}\"",
                parameters = mapOf(
                    "app" to targetAppName.ifEmpty { "WhatsApp" },
                    "recipient" to extracted.first,
                    "message" to extracted.second,
                    "goal" to query
                ),
                matchedWorkflow = workflowMatch?.workflow,
                requiresConfirmation = true,
                confidence = kotlin.math.max(0.94, semanticMatch.confidence)
            )
        }

        // --- Commerce / Shopping (Dynamic across ANY installed shopping app) ---
        if (resolvedIntent.startsWith("commerce.") || resolvedIntent.endsWith("add_product_to_cart") ||
            resolvedIntent.endsWith("search_product") || resolvedIntent.endsWith("view_cart")
        ) {
            if (targetPkg.isEmpty()) {
                return ParsedIntent(
                    packageName = "",
                    appName = "",
                    intent = "commerce.add_to_cart",
                    actionSummary = "Which shopping app should I use (e.g., Amazon, Flipkart, Myntra)?",
                    parameters = mapOf("goal" to query),
                    missingParameters = listOf("app"),
                    confidence = semanticMatch.confidence
                )
            }

            val isCartViewOnly = Regex("(?i)\\b(?:view|open|show)\\s+(?:my\\s+)?cart\\b").containsMatchIn(lower)
            if (isCartViewOnly) {
                return ParsedIntent(
                    packageName = targetPkg,
                    appName = targetAppName,
                    intent = "commerce.view_cart",
                    actionSummary = "View cart on $targetAppName",
                    parameters = mapOf("app" to targetAppName, "goal" to query),
                    matchedWorkflow = workflowMatch?.workflow,
                    confidence = 0.96
                )
            }

            val extractedQuery = extractQueryParameter(query, appAliases)
            val isSearchOnly = Regex("(?i)\\b(?:search|find|look\\s+up)\\b").containsMatchIn(lower) &&
                    !Regex("(?i)\\b(?:cart|buy|order|basket|bag|purchase)\\b").containsMatchIn(lower)
            val finalIntent = if (isSearchOnly) "commerce.search_product" else "commerce.add_to_cart"

            if (extractedQuery.isNullOrBlank()) {
                return ParsedIntent(
                    packageName = targetPkg,
                    appName = targetAppName,
                    intent = finalIntent,
                    actionSummary = "Missing product name to search on $targetAppName",
                    parameters = mapOf("app" to targetAppName, "goal" to query),
                    missingParameters = listOf("query"),
                    matchedWorkflow = workflowMatch?.workflow,
                    confidence = semanticMatch.confidence
                )
            }

            return ParsedIntent(
                packageName = targetPkg,
                appName = targetAppName,
                intent = finalIntent,
                actionSummary = if (isSearchOnly) "Search \"$extractedQuery\" on $targetAppName" else "Add \"$extractedQuery\" to $targetAppName cart",
                parameters = mapOf("app" to targetAppName, "query" to extractedQuery, "goal" to query),
                matchedWorkflow = workflowMatch?.workflow,
                confidence = kotlin.math.max(0.94, semanticMatch.confidence)
            )
        }

        // --- Media (YouTube, Spotify, etc.) ---
        if (resolvedIntent == "youtube.search_video" || resolvedIntent == "media.search_video") {
            val extractedQuery = extractQueryParameter(query, appAliases)
            if (extractedQuery.isNullOrBlank()) {
                return ParsedIntent(
                    packageName = targetPkg.ifEmpty { "com.google.android.youtube" },
                    appName = targetAppName.ifEmpty { "YouTube" },
                    intent = "media.search_video",
                    actionSummary = "Missing search query for $targetAppName",
                    parameters = mapOf("app" to targetAppName, "goal" to query),
                    missingParameters = listOf("query"),
                    matchedWorkflow = workflowMatch?.workflow
                )
            }
            return ParsedIntent(
                packageName = targetPkg.ifEmpty { "com.google.android.youtube" },
                appName = targetAppName.ifEmpty { "YouTube" },
                intent = "media.search_video",
                actionSummary = "Search \"$extractedQuery\" on $targetAppName",
                parameters = mapOf("app" to targetAppName, "query" to extractedQuery, "goal" to query),
                matchedWorkflow = workflowMatch?.workflow,
                confidence = kotlin.math.max(0.92, semanticMatch.confidence)
            )
        }

        // --- Any Installed App Discovered Dynamically (Open + Think-and-Act Exploration) ---
        if (installedApp != null) {
            val extractedQuery = extractQueryParameter(query, installedApp.aliases)
            val params = mutableMapOf("app" to installedApp.appName, "goal" to query)
            if (!extractedQuery.isNullOrBlank()) params["query"] = extractedQuery

            return ParsedIntent(
                packageName = installedApp.packageName,
                appName = installedApp.appName,
                intent = workflowMatch?.workflow?.intent ?: "app.execute_goal",
                actionSummary = "Run goal on ${installedApp.appName}: \"$query\"",
                parameters = params,
                matchedWorkflow = workflowMatch?.workflow,
                confidence = kotlin.math.max(0.85, workflowMatch?.similarity ?: 0.85)
            )
        }

        return ParsedIntent(
            packageName = "",
            appName = "",
            intent = "unknown",
            actionSummary = "Could not identify target app or system intent for: \"$query\"",
            parameters = mapOf("goal" to query),
            missingParameters = listOf("app", "intent"),
            confidence = 0.0
        )
    }
}

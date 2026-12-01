package com.tva.assistant.core.intent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val aliases: Set<String>,
    val supportsSearchIntent: Boolean,
    val supportsViewIntent: Boolean,
    val supportsSendIntent: Boolean
)

/**
 * Dynamically discovers every launchable app installed on the Android device via PackageManager
 * and checks native Android Intent capabilities before resorting to UI automation.
 */
object InstalledAppCatalog {

    @Volatile
    private var cachedApps: List<InstalledAppInfo>? = null

    private val COMMON_SHORTHANDS = mapOf(
        "wa" to "whatsapp",
        "yt" to "youtube",
        "amzn" to "amazon",
        "fk" to "flipkart",
        "ig" to "instagram",
        "fb" to "facebook",
        "tg" to "telegram",
        "gm" to "gmail"
    )

    fun refresh(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)

        val seen = mutableSetOf<String>()
        val result = mutableListOf<InstalledAppInfo>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (!seen.add(pkg)) continue

            val label = ri.loadLabel(pm)?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val lowerLabel = label.lowercase()

            val aliases = mutableSetOf(lowerLabel)
            lowerLabel.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }.forEach { aliases.add(it) }

            // Add package short segment if helpful (e.g., com.flipkart.android -> flipkart)
            pkg.lowercase().split('.').filter {
                it.length >= 3 && it !in setOf("com", "org", "net", "android", "app", "google", "apps", "mshop", "shopping")
            }.forEach { aliases.add(it) }

            val supportsSearch = canResolve(pm, Intent(Intent.ACTION_SEARCH).setPackage(pkg))
            val supportsView = canResolve(pm, Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).setPackage(pkg))
            val supportsSend = canResolve(pm, Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(pkg))

            result.add(
                InstalledAppInfo(
                    packageName = pkg,
                    appName = label,
                    aliases = aliases,
                    supportsSearchIntent = supportsSearch,
                    supportsViewIntent = supportsView,
                    supportsSendIntent = supportsSend
                )
            )
        }

        cachedApps = result
        return result
    }

    fun getInstalledApps(context: Context): List<InstalledAppInfo> {
        return cachedApps ?: refresh(context)
    }

    private fun canResolve(pm: PackageManager, intent: Intent): Boolean {
        return intent.resolveActivity(pm) != null
    }

    /**
     * Resolves the best matching installed app referenced in [query] across ALL installed apps.
     */
    fun resolveAppFromQuery(context: Context, query: String): InstalledAppInfo? {
        val apps = getInstalledApps(context)
        if (apps.isEmpty()) return null

        val lower = query.lowercase()
        val expandedWords = lower.split(Regex("[^a-z0-9+]+"))
            .filter { it.isNotEmpty() }
            .map { COMMON_SHORTHANDS[it] ?: it }
        val expandedQuery = expandedWords.joinToString(" ")

        var bestApp: InstalledAppInfo? = null
        var bestScore = 0.0

        for (app in apps) {
            val labelLower = app.appName.lowercase()
            var score = 0.0

            // Exact phrase match on full app label (highest priority)
            if (Regex("(?i)\\b${Regex.escape(labelLower)}\\b").containsMatchIn(expandedQuery)) {
                score = 1.0 + labelLower.length * 0.01
            } else {
                // Match distinct tokens/aliases
                for (alias in app.aliases) {
                    if (alias.length >= 3 && expandedWords.contains(alias)) {
                        val candidate = 0.8 + alias.length * 0.01
                        if (candidate > score) score = candidate
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestApp = app
            }
        }

        return if (bestScore >= 0.8) bestApp else null
    }

    /**
     * Tier 1: Attempts to build a standard Android Native Intent when a system action or
     * app-supported native intent directly satisfies the goal without brittle UI automation.
     */
    fun buildNativeIntent(
        context: Context,
        intentName: String,
        targetPackage: String?,
        parameters: Map<String, String>
    ): Intent? {
        val pm = context.packageManager
        val lowerIntent = intentName.lowercase()

        val candidate: Intent? = when {
            lowerIntent == "system.wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            lowerIntent == "system.bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            lowerIntent == "system.display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            lowerIntent == "system.battery" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            lowerIntent == "system.sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            lowerIntent == "system.settings" -> Intent(Settings.ACTION_SETTINGS)
            lowerIntent == "system.alarm" -> {
                val hour = parameters["hour"]?.toIntOrNull()
                val minute = parameters["minute"]?.toIntOrNull()
                Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    if (hour != null) putExtra(AlarmClock.EXTRA_HOUR, hour)
                    if (minute != null) putExtra(AlarmClock.EXTRA_MINUTES, minute)
                    parameters["label"]?.let { putExtra(AlarmClock.EXTRA_MESSAGE, it) }
                }
            }
            lowerIntent == "system.dial" -> {
                val number = parameters["recipient"] ?: parameters["number"]
                if (!number.isNullOrBlank()) Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")) else null
            }
            lowerIntent == "browser.open_url" -> {
                val url = parameters["url"]
                if (!url.isNullOrBlank()) {
                    val normalized = if (url.startsWith("http")) url else "https://$url"
                    Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                } else null
            }
            lowerIntent.endsWith("search_video") || lowerIntent.endsWith("search_media") -> {
                val q = parameters["query"]
                if (!q.isNullOrBlank() && !targetPackage.isNullOrBlank()) {
                    Intent(Intent.ACTION_SEARCH).apply {
                        setPackage(targetPackage)
                        putExtra("query", q)
                    }
                } else null
            }
            lowerIntent == "sms.send_message" -> {
                val rec = parameters["recipient"]
                val msg = parameters["message"]
                if (!rec.isNullOrBlank()) {
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$rec")).apply {
                        if (!msg.isNullOrBlank()) putExtra("sms_body", msg)
                    }
                } else null
            }
            else -> null
        }

        return candidate?.takeIf { canResolve(pm, it) }?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

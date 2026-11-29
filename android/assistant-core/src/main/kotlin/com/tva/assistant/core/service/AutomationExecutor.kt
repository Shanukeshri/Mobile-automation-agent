package com.tva.assistant.core.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.tva.assistant.core.accessibility.TVAAccessibilityService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Runs multi-step UI automation in a background-safe coroutine while
 * keeping AssistantForegroundService + GlowingBordersOverlay active over target apps.
 */
object AutomationExecutor {

    private const val TAG = "TVA_AUTOMATION"
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun runWhatsAppSend(context: Context, phone: String, message: String, onStatus: (String) -> Unit) {
        val appContext = context.applicationContext
        AssistantForegroundService.startService(appContext, "WhatsApp: Sending \"$message\"")

        scope.launch {
            try {
                val cleanPhone = if (phone.startsWith("+")) phone.substring(1) else phone
                val targetNumber = if (cleanPhone.length == 10) "91$cleanPhone" else cleanPhone
                val uri = Uri.parse("https://api.whatsapp.com/send?phone=$targetNumber&text=${Uri.encode(message)}")
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.whatsapp")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(intent)
                AssistantForegroundService.updateProgress(appContext, "Opening WhatsApp chat...", 35)
                onStatus("Opening WhatsApp chat for $phone...")

                // Poll for WhatsApp Send button
                var sent = false
                for (attempt in 1..12) {
                    delay(500)
                    val service = TVAAccessibilityService.instance
                    if (service == null) {
                        Log.w(TAG, "TVAAccessibilityService not connected")
                        break
                    }
                    if (service.currentPackageName == "com.whatsapp") {
                        AssistantForegroundService.updateProgress(appContext, "Clicking Send button...", 75)
                        sent = service.clickNodeById("com.whatsapp:id/send") ||
                               service.clickNodeByContentDesc("Send", exact = true)
                        if (sent) {
                            Log.i(TAG, "WhatsApp Send button clicked on attempt $attempt")
                            break
                        }
                    }
                }

                if (sent) {
                    AssistantForegroundService.updateProgress(appContext, "Message sent to $phone!", 100)
                    onStatus("WhatsApp message \"$message\" sent to $phone.")
                } else {
                    AssistantForegroundService.updateProgress(appContext, "Could not auto-click Send", 90)
                    onStatus("Opened WhatsApp with \"$message\" (enable Accessibility to auto-send).")
                }
            } catch (e: Exception) {
                Log.e(TAG, "WhatsApp automation error", e)
                onStatus("WhatsApp Error: ${e.message}")
            } finally {
                delay(2500)
                AssistantForegroundService.stopService(appContext)
            }
        }
    }

    fun runAmazonAddToCart(context: Context, productQuery: String, onStatus: (String) -> Unit) {
        runShoppingAddToCart(context, "in.amazon.mShop.android.shopping", "Amazon", productQuery, onStatus)
    }

    fun runShoppingAddToCart(
        context: Context,
        packageName: String,
        appName: String,
        productQuery: String,
        onStatus: (String) -> Unit
    ) {
        val appContext = context.applicationContext
        AssistantForegroundService.startService(appContext, "$appName: Adding \"$productQuery\"")

        scope.launch {
            try {
                val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent == null) {
                    onStatus("Error: $appName app ($packageName) not found on device.")
                    AssistantForegroundService.stopService(appContext)
                    return@launch
                }
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(launchIntent)
                AssistantForegroundService.updateProgress(appContext, "Opening $appName...", 20)
                onStatus("Opening $appName for \"$productQuery\"...")

                val service = TVAAccessibilityService.instance
                if (service == null) {
                    delay(2000)
                    onStatus("$appName opened (enable Accessibility Service for full automation).")
                    AssistantForegroundService.stopService(appContext)
                    return@launch
                }

                // Step 1: Click search box (Amazon / Flipkart / generic)
                var searchBoxClicked = false
                for (i in 1..10) {
                    delay(500)
                    searchBoxClicked = service.clickNodeById("in.amazon.mShop.android.shopping:id/chrome_search_box") ||
                                       service.clickNodeByContentDesc("Search", exact = false) ||
                                       service.clickNodeByText("Search", exact = false)
                    if (searchBoxClicked) break
                }

                if (!searchBoxClicked) {
                    onStatus("Could not locate $appName search box.")
                    AssistantForegroundService.stopService(appContext)
                    return@launch
                }

                AssistantForegroundService.updateProgress(appContext, "Typing \"$productQuery\"...", 40)
                delay(700)

                // Step 2: Type product query
                val typed = service.typeTextIntoNode("in.amazon.mShop.android.shopping:id/rs_search_src_text", productQuery) ||
                            service.typeTextInFirstEditable(productQuery)
                if (!typed) {
                    onStatus("Could not type into $appName search bar.")
                    AssistantForegroundService.stopService(appContext)
                    return@launch
                }

                delay(800)
                AssistantForegroundService.updateProgress(appContext, "Searching for \"$productQuery\"...", 55)

                // Step 3: Submit via IME Search/Enter or click first search suggestion
                service.submitImeActionInFirstEditable() ||
                    service.clickNodeById("in.amazon.mShop.android.shopping:id/iss_search_dropdown_item_text") ||
                    service.clickNodeByText(productQuery, exact = false)

                delay(2500)
                AssistantForegroundService.updateProgress(appContext, "Selecting matching product...", 70)

                // Step 4: Click a product from search results (skip top search bar)
                service.clickFirstMatchingNode { node ->
                    val rect = android.graphics.Rect()
                    node.getBoundsInScreen(rect)
                    val txt = node.text?.toString() ?: ""
                    val desc = node.contentDescription?.toString() ?: ""
                    rect.top > 520 && (txt.contains(productQuery, ignoreCase = true) || desc.contains(productQuery, ignoreCase = true))
                }
                delay(2500)

                // Step 5: Click Add to Cart on product page
                var addedToCart = false
                for (attempt in 1..6) {
                    addedToCart = service.clickNodeByText("Add to cart", exact = false) ||
                                  service.clickNodeByContentDesc("Add to cart", exact = false)
                    if (addedToCart) break
                    service.scroll("DOWN")
                    delay(800)
                }

                if (addedToCart) {
                    AssistantForegroundService.updateProgress(appContext, "Added \"$productQuery\" to Cart!", 100)
                    onStatus("Added \"$productQuery\" to your $appName cart.")
                } else {
                    AssistantForegroundService.updateProgress(appContext, "Search results ready for \"$productQuery\"", 85)
                    onStatus("Searched $appName for \"$productQuery\".")
                }
            } catch (e: Exception) {
                Log.e(TAG, "$appName automation error", e)
                onStatus("$appName Error: ${e.message}")
            } finally {
                delay(2500)
                AssistantForegroundService.stopService(appContext)
            }
        }
    }
}

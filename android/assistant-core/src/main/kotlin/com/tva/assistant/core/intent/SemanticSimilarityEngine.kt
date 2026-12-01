package com.tva.assistant.core.intent

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

data class SemanticClassificationResult(
    val intent: String,
    val packageName: String,
    val confidence: Double,
    val isMatch: Boolean,
    val scores: Map<String, Double>
)

object SemanticSimilarityEngine {

    val CALIBRATED_THRESHOLDS = mapOf(
        "whatsapp.send_message" to 0.153,
        "commerce.add_to_cart" to 0.160,
        "youtube.search_video" to 0.250,
        "system.wifi" to 0.220,
        "system.bluetooth" to 0.220,
        "system.display" to 0.220,
        "system.alarm" to 0.220,
        "system.dial" to 0.220,
        "sms.send_message" to 0.220,
        "browser.open_url" to 0.220
    )

    private val CONCEPT_CLUSTERS = mapOf(
        "whatsapp.send_message" to mapOf(
            "whatsapp" to 4.0, "wa" to 3.8, "whatsap" to 3.8, "whatapp" to 3.8,
            "watsapp" to 3.8, "whatspp" to 3.8, "watsap" to 3.8, "whatsappp" to 3.8,
            "message" to 2.5, "msg" to 2.5, "text" to 2.5, "ping" to 2.3, "dm" to 2.3,
            "tell" to 2.0, "shoot" to 2.0, "drop" to 2.0, "notify" to 2.2, "inform" to 2.2,
            "saying" to 1.8, "chat" to 2.0, "reach" to 1.6, "write" to 1.8, "shout" to 1.8, "dispatch" to 2.0
        ),
        "commerce.add_to_cart" to mapOf(
            "amazon" to 2.5, "flipkart" to 2.5, "myntra" to 2.5, "swiggy" to 2.5, "zomato" to 2.5,
            "blinkit" to 2.5, "zepto" to 2.5, "amzn" to 2.5, "fk" to 2.5,
            "cart" to 3.4, "basket" to 3.2, "bag" to 2.6,
            "buy" to 2.6, "purchase" to 2.6, "order" to 2.6,
            "toss" to 2.2, "stick" to 2.0, "chuck" to 2.0, "throw" to 2.0, "place" to 2.0, "put" to 2.0, "add" to 2.2,
            "shopping" to 2.0, "item" to 1.5, "product" to 1.5
        ),
        "youtube.search_video" to mapOf(
            "youtube" to 3.5, "yt" to 3.4, "spotify" to 3.0, "video" to 2.6, "play" to 2.6,
            "stream" to 2.5, "watch" to 2.3, "song" to 2.4, "music" to 2.4, "track" to 2.2, "tutorial" to 2.0
        ),
        "system.wifi" to mapOf("wifi" to 4.0, "wi-fi" to 4.0, "wireless" to 2.0, "internet" to 1.8, "network" to 1.8),
        "system.bluetooth" to mapOf("bluetooth" to 4.0, "bt" to 3.2, "pair" to 2.2, "earbuds" to 1.6, "headset" to 1.6),
        "system.display" to mapOf("brightness" to 3.5, "display" to 3.2, "screen" to 2.2, "dark" to 2.0),
        "system.alarm" to mapOf("alarm" to 4.0, "wake" to 2.6, "reminder" to 2.0, "clock" to 2.4),
        "system.dial" to mapOf("call" to 3.5, "dial" to 3.8, "phone" to 2.2, "ring" to 2.4),
        "sms.send_message" to mapOf("sms" to 4.0, "text" to 1.5),
        "browser.open_url" to mapOf("website" to 3.2, "url" to 3.5, "http" to 3.5, "https" to 3.5, "browse" to 2.6, "chrome" to 2.5)
    )

    private val INTENT_PROTOTYPES = mapOf(
        "whatsapp.send_message" to listOf(
            "send message on whatsapp to recipient with text",
            "message someone hi on whatsapp",
            "text contact please call me urgently on whatsapp",
            "whatsapp someone hello bro",
            "tell friend on whatsapp that dinner is ready",
            "ping bro on wa saying yo what is up",
            "shoot a message on whatsapp to someone",
            "drop a text to mom on whatsapp",
            "dispatch whatsapp text to contact",
            "on whatsapp send message to recipient",
            "watsap dad on my way",
            "dm on whatsapp message"
        ),
        "commerce.add_to_cart" to listOf(
            "add product to my cart",
            "add items to cart on shopping app",
            "put product into my cart",
            "buy running shoes",
            "order product from store",
            "search for item and put it in cart",
            "add product to basket",
            "toss product into my basket",
            "purchase item online",
            "find item and add to cart",
            "add to flipkart cart",
            "add to amazon cart",
            "order food on swiggy or zomato",
            "buy clothes on myntra"
        ),
        "youtube.search_video" to listOf(
            "search video on youtube",
            "open youtube and play song",
            "find tutorial on yt",
            "stream music on youtube",
            "watch video on youtube",
            "play music on spotify"
        ),
        "system.wifi" to listOf("turn on wifi", "turn off wifi", "open wifi settings", "toggle wifi network"),
        "system.bluetooth" to listOf("turn on bluetooth", "turn off bluetooth", "open bluetooth settings", "pair bluetooth"),
        "system.display" to listOf("open display settings", "adjust screen brightness", "enable dark mode"),
        "system.alarm" to listOf("set an alarm for morning", "wake me up at 7 am", "create alarm"),
        "system.dial" to listOf("call phone number", "dial contact number", "make a voice call"),
        "sms.send_message" to listOf("send an sms message", "send regular sms text"),
        "browser.open_url" to listOf("open website url", "browse webpage in chrome")
    )

    private val STOPWORDS = setOf(
        "a", "an", "the", "and", "or", "to", "in", "on", "at", "by", "for", "with",
        "about", "against", "between", "into", "through", "during", "before", "after",
        "above", "below", "from", "up", "down", "is", "are", "was", "were", "be",
        "been", "being", "have", "has", "had", "do", "does", "did", "can", "could",
        "would", "should", "shall", "will", "may", "might", "must", "i", "you", "he",
        "she", "it", "we", "they", "my", "your", "his", "her", "its", "our", "their",
        "me", "him", "us", "them", "please", "help"
    )

    private val prototypeVectors: Map<String, List<Map<String, Double>>>
    private val intentCentroids: Map<String, Map<String, Double>>

    init {
        val pVecs = mutableMapOf<String, List<Map<String, Double>>>()
        val cVecs = mutableMapOf<String, Map<String, Double>>()

        for ((intent, examples) in INTENT_PROTOTYPES) {
            val list = examples.map { vectorize(it) }
            pVecs[intent] = list

            val centroid = mutableMapOf<String, Double>()
            for (vec in list) {
                for ((k, v) in vec) {
                    centroid[k] = (centroid[k] ?: 0.0) + v
                }
            }
            var sumSq = 0.0
            for (v in centroid.values) sumSq += v * v
            val norm = sqrt(sumSq)
            if (norm > 0) {
                for (k in centroid.keys) {
                    centroid[k] = centroid[k]!! / norm
                }
            }
            cVecs[intent] = centroid
        }

        prototypeVectors = pVecs
        intentCentroids = cVecs
    }

    fun tokenize(text: String): List<String> {
        val clean = text.lowercase().replace(Regex("[^a-z0-9_+]"), " ")
        val words = clean.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val tokens = mutableListOf<String>()

        for (w in words) {
            tokens.add(w)
            if (w.length >= 3 && !w.all { it.isDigit() }) {
                for (i in 0..w.length - 3) {
                    tokens.add("\$${w.substring(i, i + 3)}")
                }
                if (w.length >= 4) {
                    for (i in 0..w.length - 4) {
                        tokens.add("\$\$${w.substring(i, i + 4)}")
                    }
                }
            }
        }
        return tokens
    }

    fun vectorize(text: String): Map<String, Double> {
        val tokens = tokenize(text)
        val tf = mutableMapOf<String, Double>()
        for (t in tokens) tf[t] = (tf[t] ?: 0.0) + 1.0

        val vec = mutableMapOf<String, Double>()
        for ((t, count) in tf) {
            var boost = 1.0
            for (cluster in CONCEPT_CLUSTERS.values) {
                val b = cluster[t]
                if (b != null && b > boost) boost = b
            }

            if (t.startsWith("$")) {
                val root = t.replace("$", "")
                if (root in listOf("wha", "hat", "ats", "tsa", "sap", "app", "wat", "wats")) {
                    boost = max(boost, 2.5)
                } else if (root in listOf("ama", "maz", "azo", "zon", "amz", "fli", "lip", "ipk", "pka", "kar", "art")) {
                    boost = max(boost, 2.4)
                } else if (root in listOf("car", "bas", "ask", "ske", "ket")) {
                    boost = max(boost, 2.0)
                }
            }

            if (STOPWORDS.contains(t)) {
                boost *= 0.25
            }

            vec[t] = (1.0 + ln(count)) * boost
        }

        var sumSq = 0.0
        for (v in vec.values) sumSq += v * v
        val norm = sqrt(sumSq)
        if (norm > 0) {
            for (k in vec.keys) {
                vec[k] = vec[k]!! / norm
            }
        }
        return vec
    }

    fun cosineSimilarity(v1: Map<String, Double>, v2: Map<String, Double>): Double {
        var score = 0.0
        val (smaller, larger) = if (v1.size < v2.size) Pair(v1, v2) else Pair(v2, v1)
        for ((k, val1) in smaller) {
            val val2 = larger[k]
            if (val2 != null) {
                score += val1 * val2
            }
        }
        return score
    }

    fun computeIntentScores(query: String): Map<String, Double> {
        val queryVec = vectorize(query)
        val scores = mutableMapOf<String, Double>()

        for ((intent, pVecs) in prototypeVectors) {
            val centroid = intentCentroids[intent] ?: emptyMap()
            val centroidSim = cosineSimilarity(queryVec, centroid)

            var maxExemplar = 0.0
            for (pv in pVecs) {
                val sim = cosineSimilarity(queryVec, pv)
                if (sim > maxExemplar) maxExemplar = sim
            }

            val combined = 0.55 * maxExemplar + 0.45 * centroidSim
            scores[intent] = combined
        }
        return scores
    }

    fun classify(query: String): SemanticClassificationResult {
        val scores = computeIntentScores(query)

        var bestIntent = "app.execute_goal"
        var bestPackage = ""
        var bestScore = 0.0
        var isMatch = false

        val pkgByIntent = mapOf(
            "whatsapp.send_message" to "com.whatsapp",
            "commerce.add_to_cart" to "",
            "youtube.search_video" to "com.google.android.youtube",
            "system.wifi" to "com.android.settings",
            "system.bluetooth" to "com.android.settings",
            "system.display" to "com.android.settings",
            "system.alarm" to "com.android.deskclock",
            "system.dial" to "com.android.dialer",
            "sms.send_message" to "com.google.android.apps.messaging",
            "browser.open_url" to "com.android.chrome"
        )

        for ((intent, threshold) in CALIBRATED_THRESHOLDS) {
            val score = scores[intent] ?: 0.0
            if (score >= threshold && score > bestScore) {
                bestIntent = intent
                bestPackage = pkgByIntent[intent] ?: ""
                bestScore = score
                isMatch = true
            }
        }

        return SemanticClassificationResult(
            intent = bestIntent,
            packageName = bestPackage,
            confidence = bestScore,
            isMatch = isMatch,
            scores = scores
        )
    }
}

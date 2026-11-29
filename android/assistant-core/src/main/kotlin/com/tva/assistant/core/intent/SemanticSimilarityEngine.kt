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
        "amazon.add_product_to_cart" to 0.160,
        "youtube.search_video" to 0.280
    )

    private val CONCEPT_CLUSTERS = mapOf(
        "whatsapp.send_message" to mapOf(
            "whatsapp" to 4.0, "wa" to 3.8, "whatsap" to 3.8, "whatapp" to 3.8,
            "watsapp" to 3.8, "whatspp" to 3.8, "watsap" to 3.8, "whatsappp" to 3.8,
            "message" to 2.5, "msg" to 2.5, "text" to 2.5, "ping" to 2.3, "dm" to 2.3,
            "tell" to 2.0, "shoot" to 2.0, "drop" to 2.0, "notify" to 2.2, "inform" to 2.2,
            "saying" to 1.8, "chat" to 2.0, "reach" to 1.6, "write" to 1.8, "shout" to 1.8, "dispatch" to 2.0
        ),
        "amazon.add_product_to_cart" to mapOf(
            "amazon" to 4.0, "amzn" to 3.8, "amazn" to 3.8, "amzon" to 3.8, "amazone" to 3.8,
            "cart" to 3.2, "basket" to 3.0, "bag" to 2.5,
            "buy" to 2.5, "purchase" to 2.5, "order" to 2.5,
            "toss" to 2.2, "stick" to 2.0, "chuck" to 2.0, "throw" to 2.0, "place" to 2.0, "put" to 2.0, "add" to 2.0,
            "shopping" to 2.0, "item" to 1.5, "product" to 1.5
        ),
        "youtube.search_video" to mapOf(
            "youtube" to 4.0, "yt" to 3.8, "video" to 2.5, "play" to 2.5, "stream" to 2.5, "watch" to 2.2,
            "song" to 2.2, "music" to 2.2, "track" to 2.0, "tutorial" to 2.0
        )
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
            "whatsapp doctor can we reschedule appointment",
            "watsapp text to someone how are you",
            "msg contact on whatspp call me",
            "inform contact on whatsapp update",
            "send whatsap to contact message sent",
            "quick text to alex on whatsapp where are you",
            "via whatsapp send to contact here is the address",
            "notify boss on whatsapp task completed",
            "let contact know on whatsapp that i arrived",
            "watsap dad on my way",
            "dm on whatsapp message"
        ),
        "amazon.add_product_to_cart" to listOf(
            "add product to my amazon cart",
            "add items to cart on amazon",
            "put product into my amazon cart",
            "buy running shoes on amazon",
            "order product from amazon",
            "search for item on amazon and put it in cart",
            "amazon add product to cart",
            "toss product into my amazon basket",
            "purchase item on amazon",
            "find item on amazon and add to cart",
            "add stainless steel water bottle to my cart",
            "put product in cart on amazon",
            "tuck item in amazon basket",
            "stick item into amazon cart",
            "place product in my cart",
            "order product pack from amazon",
            "chuck items into my amazon cart",
            "amazon put item in cart",
            "shopping bag add product amazon",
            "throw item in amazon basket"
        ),
        "youtube.search_video" to listOf(
            "search video on youtube",
            "open youtube and play song",
            "find tutorial on yt",
            "stream music on youtube",
            "watch video on youtube",
            "play latest tracks on youtube",
            "look up tutorials on yt"
        )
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
                } else if (root in listOf("ama", "maz", "azo", "zon", "amz")) {
                    boost = max(boost, 2.5)
                } else if (root in listOf("car", "art", "bas", "ask", "ske", "ket")) {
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

        var bestIntent = "device.general_action"
        var bestPackage = "com.android.launcher"
        var bestScore = 0.0
        var isMatch = false

        val waThreshold = CALIBRATED_THRESHOLDS["whatsapp.send_message"] ?: 0.153
        val waScore = scores["whatsapp.send_message"] ?: 0.0
        if (waScore >= waThreshold && waScore > bestScore) {
            bestIntent = "whatsapp.send_message"
            bestPackage = "com.whatsapp"
            bestScore = waScore
            isMatch = true
        }

        val amzThreshold = CALIBRATED_THRESHOLDS["amazon.add_product_to_cart"] ?: 0.160
        val amzScore = scores["amazon.add_product_to_cart"] ?: 0.0
        if (amzScore >= amzThreshold && amzScore > bestScore) {
            bestIntent = "amazon.add_product_to_cart"
            bestPackage = "in.amazon.mShop.android.shopping"
            bestScore = amzScore
            isMatch = true
        }

        val ytThreshold = CALIBRATED_THRESHOLDS["youtube.search_video"] ?: 0.280
        val ytScore = scores["youtube.search_video"] ?: 0.0
        if (ytScore >= ytThreshold && ytScore > bestScore) {
            bestIntent = "youtube.search_video"
            bestPackage = "com.google.android.youtube"
            bestScore = ytScore
            isMatch = true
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

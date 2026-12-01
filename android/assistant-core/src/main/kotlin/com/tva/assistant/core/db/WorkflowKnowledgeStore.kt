package com.tva.assistant.core.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tva.assistant.core.intent.SemanticSimilarityEngine
import org.json.JSONArray
import org.json.JSONObject

data class WorkflowStepSpec(
    val action: String,       // LAUNCH_APP, CLICK_SEARCH, TYPE_TEXT, IME_SUBMIT, CLICK_TEXT, CLICK_ID, SELECT_CONTACT, SELECT_RESULT, SCROLL_DOWN, NATIVE_INTENT
    val target: String = "",  // resourceId, label, or "$recipient" / "$message" / "$query"
    val payload: String = ""  // text to type, e.g. "$query", "$message", "$recipient"
)

data class StoredWorkflow(
    val id: String,
    val packageName: String,  // specific pkg OR "*" for generalized cross-app workflow
    val intent: String,
    val title: String,
    val description: String,
    val exemplars: List<String>,
    val steps: List<WorkflowStepSpec>,
    val preferNativeIntent: Boolean,
    val successCount: Int,
    val updatedAt: Long
)

data class WorkflowMatchResult(
    val workflow: StoredWorkflow,
    val similarity: Double
)

/**
 * Persistent SQLite Knowledge Base containing pre-learnt Android workflows +
 * dynamically discovered simplified workflows, indexed by Semantic Cosine Similarity.
 */
class WorkflowKnowledgeStore private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "tva_knowledge.db"
        private const val DB_VERSION = 1
        private const val TABLE_WORKFLOWS = "learned_workflows"

        @Volatile
        private var instance: WorkflowKnowledgeStore? = null

        fun getInstance(context: Context): WorkflowKnowledgeStore {
            return instance ?: synchronized(this) {
                instance ?: WorkflowKnowledgeStore(context).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WORKFLOWS (
                id TEXT PRIMARY KEY,
                packageName TEXT NOT NULL,
                intent TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                exemplarsJson TEXT NOT NULL,
                stepsJson TEXT NOT NULL,
                preferNativeIntent INTEGER NOT NULL DEFAULT 0,
                successCount INTEGER NOT NULL DEFAULT 1,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        seedPreLearntLibrary(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_WORKFLOWS")
        onCreate(db)
    }

    private fun seedPreLearntLibrary(db: SQLiteDatabase) {
        val preLearnt = listOf(
            // --- Android Native Intent Workflows (Tier 1 priority) ---
            StoredWorkflow(
                id = "pre_sys_wifi",
                packageName = "com.android.settings",
                intent = "system.wifi",
                title = "Open Wi-Fi Settings",
                description = "Turn on, turn off, toggle, or connect wifi in settings",
                exemplars = listOf("turn on wifi", "open wifi settings", "toggle wifi", "connect to wifi network", "disable wifi"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.settings.WIFI_SETTINGS")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_sys_bluetooth",
                packageName = "com.android.settings",
                intent = "system.bluetooth",
                title = "Open Bluetooth Settings",
                description = "Turn on, turn off, toggle, or pair bluetooth devices",
                exemplars = listOf("turn on bluetooth", "open bluetooth settings", "pair bluetooth device", "disable bluetooth"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.settings.BLUETOOTH_SETTINGS")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_sys_display",
                packageName = "com.android.settings",
                intent = "system.display",
                title = "Open Display Settings",
                description = "Adjust brightness, dark mode, or display timeout",
                exemplars = listOf("open display settings", "change screen brightness", "turn on dark mode"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.settings.DISPLAY_SETTINGS")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_sys_alarm",
                packageName = "com.android.deskclock",
                intent = "system.alarm",
                title = "Set Alarm",
                description = "Set an alarm or wake up reminder at a specific time",
                exemplars = listOf("set an alarm for 7 am", "wake me up at 6:30", "create morning alarm"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.intent.action.SET_ALARM")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_sys_dial",
                packageName = "com.android.dialer",
                intent = "system.dial",
                title = "Dial Phone Number",
                description = "Call or dial a phone number using the phone dialer",
                exemplars = listOf("call 9510014815", "dial phone number", "make a phone call"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.intent.action.DIAL")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_sms_send",
                packageName = "com.google.android.apps.messaging",
                intent = "sms.send_message",
                title = "Send SMS",
                description = "Send a standard SMS text message via default messaging app",
                exemplars = listOf("send sms to 9510014815", "send regular text sms"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.intent.action.SENDTO")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_browser_url",
                packageName = "com.android.chrome",
                intent = "browser.open_url",
                title = "Open Website URL",
                description = "Open a webpage or domain in the browser",
                exemplars = listOf("open google.com", "visit website in chrome", "go to url"),
                steps = listOf(WorkflowStepSpec("NATIVE_INTENT", "android.intent.action.VIEW")),
                preferNativeIntent = true,
                successCount = 10,
                updatedAt = System.currentTimeMillis()
            ),

            // --- Generalized Pre-Learnt App Workflows ---
            StoredWorkflow(
                id = "pre_whatsapp_send",
                packageName = "com.whatsapp",
                intent = "whatsapp.send_message",
                title = "WhatsApp: Search Contact & Send Message",
                description = "Launch WhatsApp, search contact by exact word count or phone, type message, and click Send",
                exemplars = listOf(
                    "send message on whatsapp to contact",
                    "whatsapp mom dinner is ready",
                    "ping alex on wa",
                    "tell rahul on whatsapp i am coming",
                    "text 9510014815 on whatsapp"
                ),
                steps = listOf(
                    WorkflowStepSpec("LAUNCH_APP", "com.whatsapp"),
                    WorkflowStepSpec("CLICK_SEARCH", "com.whatsapp:id/menuitem_search"),
                    WorkflowStepSpec("TYPE_TEXT", "com.whatsapp:id/search_src_text", "\$recipient"),
                    WorkflowStepSpec("SELECT_CONTACT", "\$recipient"),
                    WorkflowStepSpec("TYPE_TEXT", "com.whatsapp:id/entry", "\$message"),
                    WorkflowStepSpec("CLICK_ID", "com.whatsapp:id/send")
                ),
                preferNativeIntent = false,
                successCount = 20,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_commerce_add_to_cart",
                packageName = "*",
                intent = "commerce.add_to_cart",
                title = "Shopping: Search Product & Add to Cart",
                description = "Open any shopping app (Amazon, Flipkart, Myntra, Swiggy, Zomato), search product, select match, and click Add to Cart",
                exemplars = listOf(
                    "add product to cart",
                    "put item into my basket",
                    "buy shoes on flipkart",
                    "order charger from amazon",
                    "search product and add to cart",
                    "add item on myntra",
                    "order food on swiggy or zomato"
                ),
                steps = listOf(
                    WorkflowStepSpec("LAUNCH_APP", "\$packageName"),
                    WorkflowStepSpec("CLICK_SEARCH", "search"),
                    WorkflowStepSpec("TYPE_TEXT", "search_input", "\$query"),
                    WorkflowStepSpec("IME_SUBMIT"),
                    WorkflowStepSpec("SELECT_RESULT", "\$query"),
                    WorkflowStepSpec("CLICK_TEXT", "Add to cart")
                ),
                preferNativeIntent = false,
                successCount = 20,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_commerce_search",
                packageName = "*",
                intent = "commerce.search_product",
                title = "Shopping: Search Product",
                description = "Open any shopping app and search for a product",
                exemplars = listOf("search for shoes on flipkart", "find headphones on amazon", "look up tshirts on myntra"),
                steps = listOf(
                    WorkflowStepSpec("LAUNCH_APP", "\$packageName"),
                    WorkflowStepSpec("CLICK_SEARCH", "search"),
                    WorkflowStepSpec("TYPE_TEXT", "search_input", "\$query"),
                    WorkflowStepSpec("IME_SUBMIT")
                ),
                preferNativeIntent = false,
                successCount = 15,
                updatedAt = System.currentTimeMillis()
            ),
            StoredWorkflow(
                id = "pre_media_search_play",
                packageName = "*",
                intent = "media.search_video",
                title = "Media: Search & Play",
                description = "Search or play video/music on YouTube or media apps using native intent first",
                exemplars = listOf("search lofi on youtube", "play coldplay on youtube", "watch video on yt", "play music on spotify"),
                steps = listOf(
                    WorkflowStepSpec("NATIVE_INTENT", "android.intent.action.SEARCH", "\$query"),
                    WorkflowStepSpec("LAUNCH_APP", "\$packageName"),
                    WorkflowStepSpec("CLICK_SEARCH", "search"),
                    WorkflowStepSpec("TYPE_TEXT", "search_input", "\$query"),
                    WorkflowStepSpec("IME_SUBMIT")
                ),
                preferNativeIntent = true,
                successCount = 15,
                updatedAt = System.currentTimeMillis()
            )
        )

        for (wf in preLearnt) {
            insertInternal(db, wf)
        }
    }

    private fun insertInternal(db: SQLiteDatabase, wf: StoredWorkflow) {
        val exemplarsArr = JSONArray().apply { wf.exemplars.forEach { put(it) } }
        val stepsArr = JSONArray().apply {
            wf.steps.forEach { s ->
                put(JSONObject().apply {
                    put("action", s.action)
                    put("target", s.target)
                    put("payload", s.payload)
                })
            }
        }

        val cv = ContentValues().apply {
            put("id", wf.id)
            put("packageName", wf.packageName)
            put("intent", wf.intent)
            put("title", wf.title)
            put("description", wf.description)
            put("exemplarsJson", exemplarsArr.toString())
            put("stepsJson", stepsArr.toString())
            put("preferNativeIntent", if (wf.preferNativeIntent) 1 else 0)
            put("successCount", wf.successCount)
            put("updatedAt", wf.updatedAt)
        }
        db.insertWithOnConflict(TABLE_WORKFLOWS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllWorkflows(): List<StoredWorkflow> {
        val list = mutableListOf<StoredWorkflow>()
        val db = readableDatabase
        db.rawQuery("SELECT * FROM $TABLE_WORKFLOWS ORDER BY successCount DESC, updatedAt DESC", null).use { c ->
            while (c.moveToNext()) {
                val exemplars = mutableListOf<String>()
                val exArr = JSONArray(c.getString(c.getColumnIndexOrThrow("exemplarsJson")))
                for (i in 0 until exArr.length()) exemplars.add(exArr.getString(i))

                val steps = mutableListOf<WorkflowStepSpec>()
                val stArr = JSONArray(c.getString(c.getColumnIndexOrThrow("stepsJson")))
                for (i in 0 until stArr.length()) {
                    val o = stArr.getJSONObject(i)
                    steps.add(
                        WorkflowStepSpec(
                            action = o.getString("action"),
                            target = o.optString("target", ""),
                            payload = o.optString("payload", "")
                        )
                    )
                }

                list.add(
                    StoredWorkflow(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        packageName = c.getString(c.getColumnIndexOrThrow("packageName")),
                        intent = c.getString(c.getColumnIndexOrThrow("intent")),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        description = c.getString(c.getColumnIndexOrThrow("description")),
                        exemplars = exemplars,
                        steps = steps,
                        preferNativeIntent = c.getInt(c.getColumnIndexOrThrow("preferNativeIntent")) == 1,
                        successCount = c.getInt(c.getColumnIndexOrThrow("successCount")),
                        updatedAt = c.getLong(c.getColumnIndexOrThrow("updatedAt"))
                    )
                )
            }
        }
        return list
    }

    /**
     * Semantic search over all stored & pre-learnt workflows using cosine similarity.
     */
    fun findBestWorkflow(query: String, targetPackage: String? = null, minSimilarity: Double = 0.14): WorkflowMatchResult? {
        val all = getAllWorkflows()
        if (all.isEmpty()) return null

        val queryVec = SemanticSimilarityEngine.vectorize(query)
        var bestMatch: WorkflowMatchResult? = null

        for (wf in all) {
            // Skip workflows bound to a *different* specific app
            if (targetPackage != null && wf.packageName != "*" && wf.packageName != targetPackage) {
                continue
            }

            var maxSim = SemanticSimilarityEngine.cosineSimilarity(
                queryVec,
                SemanticSimilarityEngine.vectorize("${wf.title} ${wf.description}")
            )
            for (ex in wf.exemplars) {
                val sim = SemanticSimilarityEngine.cosineSimilarity(queryVec, SemanticSimilarityEngine.vectorize(ex))
                if (sim > maxSim) maxSim = sim
            }

            // Slight bonus for exact package-specific learned workflows over wildcard "*"
            val adjustedScore = if (targetPackage != null && wf.packageName == targetPackage) maxSim + 0.05 else maxSim

            if (adjustedScore >= minSimilarity && (bestMatch == null || adjustedScore > bestMatch.similarity)) {
                bestMatch = WorkflowMatchResult(wf, adjustedScore)
            }
        }

        return bestMatch
    }

    /**
     * Compiles, simplifies (collapsing redundant scrolls/duplicates), and saves a newly discovered workflow.
     */
    fun saveSimplifiedWorkflow(
        packageName: String,
        intent: String,
        title: String,
        userQuery: String,
        rawSteps: List<WorkflowStepSpec>
    ) {
        // Simplify: remove consecutive duplicate actions (like repeated SCROLL_DOWN)
        val simplified = mutableListOf<WorkflowStepSpec>()
        for (step in rawSteps) {
            if (simplified.isNotEmpty() && simplified.last() == step && step.action.startsWith("SCROLL")) {
                continue
            }
            simplified.add(step)
        }
        if (simplified.isEmpty()) return

        val existing = getAllWorkflows().find { it.packageName == packageName && it.intent == intent }
        val wf = if (existing != null) {
            val mergedExemplars = (existing.exemplars + userQuery).distinct().takeLast(12)
            existing.copy(
                exemplars = mergedExemplars,
                steps = simplified,
                successCount = existing.successCount + 1,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            StoredWorkflow(
                id = "learned_${packageName.replace('.', '_')}_${intent.replace('.', '_')}",
                packageName = packageName,
                intent = intent,
                title = title,
                description = "Learned simplified workflow for $title",
                exemplars = listOf(userQuery),
                steps = simplified,
                preferNativeIntent = false,
                successCount = 1,
                updatedAt = System.currentTimeMillis()
            )
        }

        writableDatabase.use { db ->
            insertInternal(db, wf)
        }
    }

    fun recordSuccess(workflowId: String) {
        writableDatabase.execSQL(
            "UPDATE $TABLE_WORKFLOWS SET successCount = successCount + 1, updatedAt = ? WHERE id = ?",
            arrayOf(System.currentTimeMillis(), workflowId)
        )
    }
}

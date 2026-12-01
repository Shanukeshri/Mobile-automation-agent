package com.tva.assistant.core.intent

import android.graphics.Rect
import com.tva.assistant.core.service.AutomationExecutor
import org.junit.Assert.*
import org.junit.Test

class DynamicIntentAndContactTest {

    @Test
    fun `test no hardcoded fallback when parameters are missing`() {
        val missingWa = SemanticIntentParser.parse("send a message on whatsapp")
        assertTrue(missingWa.missingParameters.isNotEmpty())
        assertFalse(missingWa.parameters.values.contains("9510014815"))
        assertFalse(missingWa.parameters.values.contains("hi"))

        val missingShop = SemanticIntentParser.parse("add to cart")
        assertTrue(missingShop.missingParameters.isNotEmpty())
        assertFalse(missingShop.parameters.values.contains("running shoes"))
    }

    @Test
    fun `test whatsapp multi-word contact name extraction`() {
        val parsed = SemanticIntentParser.parse("send hello bro to Rahul Sharma on whatsapp")
        assertEquals("whatsapp.send_message", parsed.intent)
        assertEquals("Rahul Sharma", parsed.parameters["recipient"])
        assertEquals("hello bro", parsed.parameters["message"])
        assertTrue(parsed.missingParameters.isEmpty())
    }

    @Test
    fun `test exact word-count matching picks single-word Alex over Alex Work`() {
        val candidates = listOf(
            Pair("Alex Work", Rect(0, 300, 500, 400)),
            Pair("Alex Kumar Sharma", Rect(0, 410, 500, 510)),
            Pair("Alex", Rect(0, 520, 500, 620))
        )
        val picked = AutomationExecutor.selectContactByWordCount(candidates, listOf("Alex"))
        assertEquals("Alex", picked.first)
    }

    @Test
    fun `test exact word-count matching picks two-word Rahul Sharma over Rahul or three-word name`() {
        val candidates = listOf(
            Pair("Rahul", Rect(0, 300, 500, 400)),
            Pair("Rahul Kumar Sharma", Rect(0, 410, 500, 510)),
            Pair("Rahul Sharma", Rect(0, 520, 500, 620))
        )
        val picked = AutomationExecutor.selectContactByWordCount(candidates, listOf("Rahul", "Sharma"))
        assertEquals("Rahul Sharma", picked.first)
    }

    @Test
    fun `test system native intent parsing for wifi, alarm, dial, url`() {
        val wifi = SemanticIntentParser.parse("turn on wifi")
        assertEquals("system.wifi", wifi.intent)

        val alarm = SemanticIntentParser.parse("set an alarm for 7:30 am")
        assertEquals("system.alarm", alarm.intent)
        assertEquals("7", alarm.parameters["hour"])
        assertEquals("30", alarm.parameters["minute"])

        val dial = SemanticIntentParser.parse("call 9876543210")
        assertEquals("system.dial", dial.intent)
        assertEquals("9876543210", dial.parameters["recipient"])
    }
}

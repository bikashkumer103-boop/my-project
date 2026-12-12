package com.stonic.airemote.nlu

import com.stonic.airemote.model.AssistantAction
import org.junit.Assert.assertEquals
import org.junit.Test

class GeminiClientTest {

    private val client = GeminiClient()

    @Test
    fun parsesStructuredActionJsonWithCodeFence() {
        val raw = """
            ```json
            {"action":"whatsapp","recipient":"Rahim","message":"Ami aschi","reply":"Opening WhatsApp"}
            ```
        """.trimIndent()

        val action = client.parseModelJson(raw)
        assertEquals(AssistantAction.SendWhatsApp("Rahim", "Ami aschi"), action)
    }

    @Test
    fun parsesChatReplyFallback() {
        val raw = """{"action":"chat","reply":"Hello from Stonic AI"}"""
        val action = client.parseModelJson(raw)
        assertEquals(AssistantAction.ChatReply("Hello from Stonic AI"), action)
    }
}

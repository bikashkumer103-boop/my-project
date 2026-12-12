package com.stonic.airemote.nlu

import com.stonic.airemote.model.AssistantAction
import com.stonic.airemote.model.CharacterConfig
import com.stonic.airemote.model.SessionEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight Gemini REST API client that converts natural Bengali, Banglish, or English requests
 * into either structured device actions or natural conversational replies.
 */
class GeminiClient {

    suspend fun interpret(
        userText: String,
        apiKey: String,
        model: String,
        character: CharacterConfig,
        recentSessions: List<SessionEntry>
    ): AssistantAction = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext defaultOfflineReply(userText)
        }

        val systemInstruction = buildSystemPrompt(character)
        val contents = JSONArray()

        recentSessions.take(4).reversed().forEach { entry ->
            contents.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", entry.userText)))
                }
            )
            contents.put(
                JSONObject().apply {
                    put("role", "model")
                    put("parts", JSONArray().put(JSONObject().put("text", entry.assistantReply)))
                }
            )
        }

        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userText)))
            }
        )

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.4)
                    put("maxOutputTokens", 512)
                    put("responseMimeType", "application/json")
                }
            )
        }

        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/${model.trim().ifEmpty { "gemini-2.5-flash" }}:generateContent?key=${apiKey.trim()}"

        return@withContext runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseBody = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use {
                it.readText()
            }
            conn.disconnect()

            if (code !in 200..299) {
                return@runCatching AssistantAction.ChatReply(
                    "Gemini API error ($code). Check your API key in Settings."
                )
            }

            val root = JSONObject(responseBody)
            val text = root
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            parseModelJson(text)
        }.getOrElse { err ->
            AssistantAction.ChatReply("Could not reach Gemini AI: ${err.localizedMessage ?: "network error"}")
        }
    }

    internal fun parseModelJson(rawJson: String): AssistantAction {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        return runCatching {
            val obj = JSONObject(cleaned)
            val action = obj.optString("action", "chat").lowercase()
            val reply = obj.optString("reply", "")
            when (action) {
                "call" -> AssistantAction.MakeCall(obj.optString("target"))
                "sms" -> AssistantAction.SendSms(
                    recipient = obj.optString("recipient"),
                    message = obj.optString("message")
                )
                "whatsapp" -> AssistantAction.SendWhatsApp(
                    recipient = obj.optString("recipient"),
                    message = obj.optString("message")
                )
                "play_music" -> AssistantAction.PlayMusic(obj.optString("query"))
                "open_app" -> AssistantAction.OpenApp(obj.optString("app"))
                "add_todo" -> AssistantAction.AddTodo(obj.optString("task"))
                "add_note" -> AssistantAction.AddNote(
                    title = obj.optString("title", "Quick Note"),
                    content = obj.optString("content")
                )
                "set_alarm" -> AssistantAction.SetAlarm(
                    hour = obj.optInt("hour", 7),
                    minute = obj.optInt("minute", 0),
                    label = obj.optString("label", "Stonic Alarm")
                )
                "set_timer" -> AssistantAction.SetTimer(
                    seconds = obj.optInt("seconds", 60),
                    label = obj.optString("label", "Stonic Timer")
                )
                "flashlight" -> AssistantAction.ToggleFlashlight(
                    if (obj.has("enable")) obj.optBoolean("enable") else null
                )
                "search" -> AssistantAction.SearchWeb(obj.optString("query"))
                "pc_command" -> AssistantAction.PcCommand(obj.optString("command"))
                else -> AssistantAction.ChatReply(reply.ifEmpty { cleaned })
            }
        }.getOrElse {
            AssistantAction.ChatReply(cleaned)
        }
    }

    private fun buildSystemPrompt(character: CharacterConfig): String {
        return """
            ${character.personaPrompt}
            Assistant Name: ${character.name}.
            Preferred Language setting: ${character.language.label}.
            If the user speaks Bengali or Banglish, reply naturally in concise Bengali or English as appropriate.
            Always respond with a single JSON object using one of these schemas:
            1) {"action":"call","target":"<name or phone number>","reply":"<short confirmation>"}
            2) {"action":"sms","recipient":"<name or number>","message":"<text>","reply":"<short confirmation>"}
            3) {"action":"whatsapp","recipient":"<name or number>","message":"<text>","reply":"<short confirmation>"}
            4) {"action":"play_music","query":"<song or artist>","reply":"<short confirmation>"}
            5) {"action":"open_app","app":"<app name>","reply":"<short confirmation>"}
            6) {"action":"add_todo","task":"<task text>","reply":"<short confirmation>"}
            7) {"action":"add_note","title":"<short title>","content":"<note body>","reply":"<short confirmation>"}
            8) {"action":"set_alarm","hour":7,"minute":30,"label":"<label>","reply":"<short confirmation>"}
            9) {"action":"set_timer","seconds":60,"label":"<label>","reply":"<short confirmation>"}
            10) {"action":"flashlight","enable":true,"reply":"<short confirmation>"}
            11) {"action":"search","query":"<search query>","reply":"<short confirmation>"}
            12) {"action":"pc_command","command":"<command for windows pc>","reply":"<short confirmation>"}
            13) {"action":"chat","reply":"<concise helpful spoken response>"}
        """.trimIndent()
    }

    private fun defaultOfflineReply(userText: String): AssistantAction.ChatReply {
        val hasBengali = userText.any { it in '\u0980'..'\u09FF' }
        val msg = if (hasBengali) {
            "আমি অফলাইন মোডে আছি। কল, গান, মেসেজ, নোট বা টুডু কমান্ড দিতে পারেন — অথবা Settings থেকে Gemini API Key যোগ করলে যেকোনো প্রশ্নের উত্তর দিতে পারব।"
        } else {
            "Offline mode active. Try voice commands like 'Call Mom', 'Play music', 'WhatsApp Rahim', 'Add todo...', or add your Gemini API key in Settings for full AI conversation."
        }
        return AssistantAction.ChatReply(msg)
    }
}

package com.stonic.airemote.model

import java.util.UUID

data class TodoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class WorkflowIcon {
    MARKET,
    LETTER_P,
    MUSIC,
    CALL,
    PC_REMOTE,
    CUSTOM
}

data class AgentWorkflow(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val promptCommand: String = "",
    val icon: WorkflowIcon = WorkflowIcon.CUSTOM,
    val isConfigured: Boolean = false
)

enum class AssistantLanguage(val code: String, val label: String) {
    AUTO("auto", "Auto (বাংলা + English)"),
    BENGALI("bn-BD", "বাংলা (Bengali)"),
    ENGLISH("en-US", "English (US)")
}

data class CharacterConfig(
    val name: String = "Stonic AI",
    val callButtonLabel: String = "CALL BABE",
    val personaPrompt: String = "You are Stonic AI, a smart, warm, fast all-in-one mobile voice assistant. Understand Bengali, Banglish, and English naturally, and help the user execute phone and PC tasks.",
    val language: AssistantLanguage = AssistantLanguage.AUTO,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f
)

data class AssistantSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val backgroundServiceEnabled: Boolean = true,
    val continuousHandsFree: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val pcHostUrl: String = "http://192.168.1.100:8765",
    val pcDisplayName: String = "Stonic – Windows"
)

data class SessionEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val userText: String,
    val assistantReply: String,
    val actionSummary: String,
    val isFromVoice: Boolean = true
)

data class PcStatus(
    val isOnline: Boolean = false,
    val hostName: String = "Your PC is offline",
    val osLabel: String = "Stonic – Windows",
    val lastCheckedAt: Long = 0L
)

enum class VoicePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

sealed class AssistantAction {
    data class MakeCall(val target: String) : AssistantAction()
    data class SendSms(val recipient: String, val message: String) : AssistantAction()
    data class SendWhatsApp(val recipient: String, val message: String) : AssistantAction()
    data class PlayMusic(val query: String) : AssistantAction()
    data class OpenApp(val appName: String) : AssistantAction()
    data class AddTodo(val task: String) : AssistantAction()
    data class AddNote(val title: String, val content: String) : AssistantAction()
    data class SetAlarm(val hour: Int, val minute: Int, val label: String = "Stonic Alarm") : AssistantAction()
    data class SetTimer(val seconds: Int, val label: String = "Stonic Timer") : AssistantAction()
    data class ToggleFlashlight(val enable: Boolean? = null) : AssistantAction()
    data class SearchWeb(val query: String) : AssistantAction()
    data class PcCommand(val command: String) : AssistantAction()
    data class ChatReply(val reply: String) : AssistantAction()
}

data class ActionResult(
    val success: Boolean,
    val spokenReply: String,
    val summary: String
)

package com.stonic.airemote.data

import android.content.Context
import android.content.SharedPreferences
import com.stonic.airemote.model.AgentWorkflow
import com.stonic.airemote.model.AssistantLanguage
import com.stonic.airemote.model.AssistantSettings
import com.stonic.airemote.model.CharacterConfig
import com.stonic.airemote.model.NoteItem
import com.stonic.airemote.model.PcStatus
import com.stonic.airemote.model.SessionEntry
import com.stonic.airemote.model.TodoItem
import com.stonic.airemote.model.VoicePhase
import com.stonic.airemote.model.WorkflowIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class StonicRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _todos = MutableStateFlow(loadTodos())
    val todos: StateFlow<List<TodoItem>> = _todos.asStateFlow()

    private val _notes = MutableStateFlow(loadNotes())
    val notes: StateFlow<List<NoteItem>> = _notes.asStateFlow()

    private val _workflows = MutableStateFlow(loadWorkflows())
    val workflows: StateFlow<List<AgentWorkflow>> = _workflows.asStateFlow()

    private val _character = MutableStateFlow(loadCharacter())
    val character: StateFlow<CharacterConfig> = _character.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AssistantSettings> = _settings.asStateFlow()

    private val _sessions = MutableStateFlow(loadSessions())
    val sessions: StateFlow<List<SessionEntry>> = _sessions.asStateFlow()

    private val _pcStatus = MutableStateFlow(
        PcStatus(
            isOnline = false,
            hostName = "Checking PC...",
            osLabel = _settings.value.pcDisplayName
        )
    )
    val pcStatus: StateFlow<PcStatus> = _pcStatus.asStateFlow()

    private val _voicePhase = MutableStateFlow(VoicePhase.IDLE)
    val voicePhase: StateFlow<VoicePhase> = _voicePhase.asStateFlow()

    private val _liveTranscript = MutableStateFlow("")
    val liveTranscript: StateFlow<String> = _liveTranscript.asStateFlow()

    private val _isCallActive = MutableStateFlow(false)
    val isCallActive: StateFlow<Boolean> = _isCallActive.asStateFlow()

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    fun setVoicePhase(phase: VoicePhase) {
        _voicePhase.value = phase
    }

    fun setLiveTranscript(text: String) {
        _liveTranscript.value = text
    }

    fun setCallActive(active: Boolean) {
        _isCallActive.value = active
    }

    fun setServiceRunning(running: Boolean) {
        _serviceRunning.value = running
    }

    fun updatePcStatus(status: PcStatus) {
        _pcStatus.value = status
    }

    fun addTodo(title: String): TodoItem {
        val clean = title.trim()
        val item = TodoItem(title = clean)
        val updated = listOf(item) + _todos.value
        _todos.value = updated
        saveTodos(updated)
        return item
    }

    fun toggleTodo(id: String) {
        val updated = _todos.value.map {
            if (it.id == id) it.copy(isDone = !it.isDone) else it
        }
        _todos.value = updated
        saveTodos(updated)
    }

    fun deleteTodo(id: String) {
        val updated = _todos.value.filterNot { it.id == id }
        _todos.value = updated
        saveTodos(updated)
    }

    fun addNote(title: String, content: String): NoteItem {
        val note = NoteItem(
            title = title.trim().ifEmpty { "Quick Note" },
            content = content.trim()
        )
        val updated = listOf(note) + _notes.value
        _notes.value = updated
        saveNotes(updated)
        return note
    }

    fun updateNote(id: String, title: String, content: String) {
        val updated = _notes.value.map {
            if (it.id == id) {
                it.copy(
                    title = title.trim().ifEmpty { "Quick Note" },
                    content = content.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                it
            }
        }
        _notes.value = updated
        saveNotes(updated)
    }

    fun deleteNote(id: String) {
        val updated = _notes.value.filterNot { it.id == id }
        _notes.value = updated
        saveNotes(updated)
    }

    fun upsertWorkflow(workflow: AgentWorkflow) {
        val exists = _workflows.value.any { it.id == workflow.id }
        val updated = if (exists) {
            _workflows.value.map { if (it.id == workflow.id) workflow else it }
        } else {
            _workflows.value + workflow
        }
        _workflows.value = updated
        saveWorkflows(updated)
    }

    fun deleteWorkflow(id: String) {
        val updated = _workflows.value.filterNot { it.id == id }
        _workflows.value = updated
        saveWorkflows(updated)
    }

    fun updateCharacter(config: CharacterConfig) {
        _character.value = config
        saveCharacter(config)
    }

    fun updateSettings(newSettings: AssistantSettings) {
        _settings.value = newSettings
        saveSettings(newSettings)
        _pcStatus.value = _pcStatus.value.copy(osLabel = newSettings.pcDisplayName)
    }

    fun addSessionEntry(entry: SessionEntry) {
        val updated = (listOf(entry) + _sessions.value).take(MAX_SESSIONS)
        _sessions.value = updated
        saveSessions(updated)
    }

    fun clearSessions() {
        _sessions.value = emptyList()
        prefs.edit().remove(KEY_SESSIONS).apply()
    }

    private fun loadTodos(): List<TodoItem> {
        val raw = prefs.getString(KEY_TODOS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                TodoItem(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    isDone = obj.optBoolean("isDone", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTodos(items: List<TodoItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("isDone", item.isDone)
                    put("createdAt", item.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_TODOS, arr.toString()).apply()
    }

    private fun loadNotes(): List<NoteItem> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                NoteItem(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    content = obj.getString("content"),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveNotes(items: List<NoteItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("content", item.content)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        prefs.edit().putString(KEY_NOTES, arr.toString()).apply()
    }

    private fun loadWorkflows(): List<AgentWorkflow> {
        val raw = prefs.getString(KEY_WORKFLOWS, null)
        if (raw == null) return defaultWorkflows()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                AgentWorkflow(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    subtitle = obj.getString("subtitle"),
                    promptCommand = obj.optString("promptCommand", ""),
                    icon = runCatching {
                        WorkflowIcon.valueOf(obj.optString("icon", "CUSTOM"))
                    }.getOrDefault(WorkflowIcon.CUSTOM),
                    isConfigured = obj.optBoolean("isConfigured", false)
                )
            }
        }.getOrElse { defaultWorkflows() }
    }

    private fun saveWorkflows(items: List<AgentWorkflow>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("promptCommand", item.promptCommand)
                    put("icon", item.icon.name)
                    put("isConfigured", item.isConfigured)
                }
            )
        }
        prefs.edit().putString(KEY_WORKFLOWS, arr.toString()).apply()
    }

    private fun defaultWorkflows(): List<AgentWorkflow> = listOf(
        AgentWorkflow(
            id = "wf_market",
            title = "Market Pulse",
            subtitle = "Tap to set ...",
            promptCommand = "Search latest market news",
            icon = WorkflowIcon.MARKET,
            isConfigured = false
        ),
        AgentWorkflow(
            id = "wf_music",
            title = "Play Favorites",
            subtitle = "Tap to set ...",
            promptCommand = "Play Bengali lofi music",
            icon = WorkflowIcon.MUSIC,
            isConfigured = false
        ),
        AgentWorkflow(
            id = "wf_pc",
            title = "PC Quick Sync",
            subtitle = "Tap to set ...",
            promptCommand = "PC status check",
            icon = WorkflowIcon.PC_REMOTE,
            isConfigured = false
        )
    )

    private fun loadCharacter(): CharacterConfig {
        val raw = prefs.getString(KEY_CHARACTER, null) ?: return CharacterConfig()
        return runCatching {
            val obj = JSONObject(raw)
            CharacterConfig(
                name = obj.optString("name", "Stonic AI"),
                callButtonLabel = obj.optString("callButtonLabel", "CALL BABE"),
                personaPrompt = obj.optString(
                    "personaPrompt",
                    CharacterConfig().personaPrompt
                ),
                language = AssistantLanguage.entries.firstOrNull {
                    it.code == obj.optString("language", "auto")
                } ?: AssistantLanguage.AUTO,
                speechRate = obj.optDouble("speechRate", 1.0).toFloat(),
                pitch = obj.optDouble("pitch", 1.0).toFloat()
            )
        }.getOrDefault(CharacterConfig())
    }

    private fun saveCharacter(config: CharacterConfig) {
        val obj = JSONObject().apply {
            put("name", config.name)
            put("callButtonLabel", config.callButtonLabel)
            put("personaPrompt", config.personaPrompt)
            put("language", config.language.code)
            put("speechRate", config.speechRate.toDouble())
            put("pitch", config.pitch.toDouble())
        }
        prefs.edit().putString(KEY_CHARACTER, obj.toString()).apply()
    }

    private fun loadSettings(): AssistantSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AssistantSettings()
        return runCatching {
            val obj = JSONObject(raw)
            AssistantSettings(
                geminiApiKey = obj.optString("geminiApiKey", ""),
                geminiModel = obj.optString("geminiModel", "gemini-2.5-flash"),
                backgroundServiceEnabled = obj.optBoolean("backgroundServiceEnabled", true),
                continuousHandsFree = obj.optBoolean("continuousHandsFree", true),
                autoStartOnBoot = obj.optBoolean("autoStartOnBoot", false),
                pcHostUrl = obj.optString("pcHostUrl", "http://192.168.1.100:8765"),
                pcDisplayName = obj.optString("pcDisplayName", "Stonic – Windows")
            )
        }.getOrDefault(AssistantSettings())
    }

    private fun saveSettings(settings: AssistantSettings) {
        val obj = JSONObject().apply {
            put("geminiApiKey", settings.geminiApiKey)
            put("geminiModel", settings.geminiModel)
            put("backgroundServiceEnabled", settings.backgroundServiceEnabled)
            put("continuousHandsFree", settings.continuousHandsFree)
            put("autoStartOnBoot", settings.autoStartOnBoot)
            put("pcHostUrl", settings.pcHostUrl)
            put("pcDisplayName", settings.pcDisplayName)
        }
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    private fun loadSessions(): List<SessionEntry> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                SessionEntry(
                    id = obj.getString("id"),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    userText = obj.getString("userText"),
                    assistantReply = obj.getString("assistantReply"),
                    actionSummary = obj.optString("actionSummary", ""),
                    isFromVoice = obj.optBoolean("isFromVoice", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSessions(items: List<SessionEntry>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("timestamp", item.timestamp)
                    put("userText", item.userText)
                    put("assistantReply", item.assistantReply)
                    put("actionSummary", item.actionSummary)
                    put("isFromVoice", item.isFromVoice)
                }
            )
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "stonic_ai_remote_prefs"
        private const val KEY_TODOS = "todos"
        private const val KEY_NOTES = "notes"
        private const val KEY_WORKFLOWS = "workflows"
        private const val KEY_CHARACTER = "character"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_SESSIONS = "sessions"
        private const val MAX_SESSIONS = 100

        @Volatile
        private var instance: StonicRepository? = null

        fun getInstance(context: Context): StonicRepository {
            return instance ?: synchronized(this) {
                instance ?: StonicRepository(context).also { instance = it }
            }
        }
    }
}

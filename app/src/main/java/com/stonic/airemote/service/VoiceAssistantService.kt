package com.stonic.airemote.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.stonic.airemote.MainActivity
import com.stonic.airemote.R
import com.stonic.airemote.action.ActionExecutor
import com.stonic.airemote.data.StonicRepository
import com.stonic.airemote.model.AssistantLanguage
import com.stonic.airemote.model.SessionEntry
import com.stonic.airemote.model.VoicePhase
import com.stonic.airemote.nlu.GeminiClient
import com.stonic.airemote.nlu.VoiceCommandParser
import com.stonic.airemote.remote.PcRemoteClient
import com.stonic.airemote.voice.VoiceSpeaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VoiceAssistantService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var repository: StonicRepository
    private lateinit var actionExecutor: ActionExecutor
    private lateinit var geminiClient: GeminiClient
    private lateinit var pcRemoteClient: PcRemoteClient
    private lateinit var speaker: VoiceSpeaker

    private var speechRecognizer: SpeechRecognizer? = null

    override fun onCreate() {
        super.onCreate()
        repository = StonicRepository.getInstance(this)
        pcRemoteClient = PcRemoteClient()
        actionExecutor = ActionExecutor(this, repository, pcRemoteClient)
        geminiClient = GeminiClient()
        speaker = VoiceSpeaker(this)

        createNotificationChannel()
        promoteToForeground("Background AI Ready • Tap to speak")
        repository.setServiceRunning(true)

        startPcHeartbeatLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_CALL -> {
                repository.setCallActive(true)
                startListeningOnMain()
            }
            ACTION_TOGGLE_CALL -> {
                val next = !repository.isCallActive.value
                repository.setCallActive(next)
                if (next) {
                    startListeningOnMain()
                } else {
                    stopListeningAndSpeech()
                }
            }
            ACTION_END_CALL -> {
                repository.setCallActive(false)
                stopListeningAndSpeech()
            }
            ACTION_SUBMIT_TEXT -> {
                val query = intent.getStringExtra(EXTRA_QUERY).orEmpty()
                if (query.isNotBlank()) {
                    processUtterance(query, isFromVoice = false)
                }
            }
            ACTION_STOP_SERVICE -> {
                repository.setCallActive(false)
                stopListeningAndSpeech()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                updateNotification("Background AI Active • Ready for voice")
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        repository.setServiceRunning(false)
        repository.setCallActive(false)
        repository.setVoicePhase(VoicePhase.IDLE)
        mainHandler.post {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        speaker.shutdown()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startPcHeartbeatLoop() {
        serviceScope.launch {
            while (isActive) {
                val settings = repository.settings.value
                val status = pcRemoteClient.checkStatus(settings.pcHostUrl, settings.pcDisplayName)
                repository.updatePcStatus(status)
                delay(15_000L)
            }
        }
    }

    private fun startListeningOnMain() {
        mainHandler.post {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasMic) {
                repository.setCallActive(false)
                repository.setVoicePhase(VoicePhase.IDLE)
                repository.setLiveTranscript("Microphone permission required")
                updateNotification("Grant Microphone permission in app")
                return@post
            }

            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                repository.setCallActive(false)
                repository.setVoicePhase(VoicePhase.IDLE)
                repository.setLiveTranscript("Speech recognition unavailable on this device")
                return@post
            }

            speaker.stop()
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(createRecognitionListener())
            }

            val languageTag = when (repository.character.value.language) {
                AssistantLanguage.BENGALI -> "bn-BD"
                AssistantLanguage.ENGLISH -> "en-US"
                AssistantLanguage.AUTO -> "bn-BD"
            }

            val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }

            repository.setVoicePhase(VoicePhase.LISTENING)
            repository.setLiveTranscript("Listening...")
            updateNotification("Listening for voice command...")
            speechRecognizer?.startListening(recognizerIntent)
        }
    }

    private fun stopListeningAndSpeech() {
        mainHandler.post {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        speaker.stop()
        repository.setVoicePhase(VoicePhase.IDLE)
        repository.setLiveTranscript("")
        updateNotification("Background AI Active • Ready for voice")
    }

    private fun createRecognitionListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            repository.setVoicePhase(VoicePhase.LISTENING)
        }

        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            val shouldContinue = repository.isCallActive.value &&
                repository.settings.value.continuousHandsFree &&
                (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)

            if (shouldContinue) {
                mainHandler.postDelayed({
                    if (repository.isCallActive.value) startListeningOnMain()
                }, 400L)
            } else {
                repository.setVoicePhase(VoicePhase.IDLE)
                if (error != SpeechRecognizer.ERROR_CLIENT) {
                    repository.setCallActive(false)
                    repository.setLiveTranscript("Tap CALL to speak again")
                }
                updateNotification("Background AI Active • Ready for voice")
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull().orEmpty().trim()
            if (best.isEmpty()) {
                if (repository.isCallActive.value && repository.settings.value.continuousHandsFree) {
                    startListeningOnMain()
                } else {
                    repository.setVoicePhase(VoicePhase.IDLE)
                }
                return
            }
            processUtterance(best, isFromVoice = true)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (partial.isNotBlank()) {
                repository.setLiveTranscript(partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun processUtterance(text: String, isFromVoice: Boolean) {
        repository.setLiveTranscript(text)
        repository.setVoicePhase(VoicePhase.THINKING)
        updateNotification("Processing: $text")

        serviceScope.launch {
            val settings = repository.settings.value
            val character = repository.character.value

            val parsedAction = VoiceCommandParser.parseLocal(text)
                ?: geminiClient.interpret(
                    userText = text,
                    apiKey = settings.geminiApiKey,
                    model = settings.geminiModel,
                    character = character,
                    recentSessions = repository.sessions.value
                )

            val result = actionExecutor.execute(parsedAction)
            repository.addSessionEntry(
                SessionEntry(
                    userText = text,
                    assistantReply = result.spokenReply,
                    actionSummary = result.summary,
                    isFromVoice = isFromVoice
                )
            )

            repository.setLiveTranscript(result.spokenReply)
            repository.setVoicePhase(VoicePhase.SPEAKING)
            updateNotification(result.summary)

            speaker.speak(result.spokenReply, character) {
                mainHandler.post {
                    if (repository.isCallActive.value && settings.continuousHandsFree) {
                        startListeningOnMain()
                    } else {
                        repository.setVoicePhase(VoicePhase.IDLE)
                        updateNotification("Background AI Active • Ready for voice")
                    }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Stonic AI Background Assistant",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps Stonic AI voice assistant active in the background"
        }
        manager.createNotificationChannel(channel)
    }

    private fun promoteToForeground(statusText: String) {
        val notification = buildNotification(statusText)
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasMic) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(statusText: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    private fun buildNotification(statusText: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val speakIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, VoiceAssistantService::class.java).apply { action = ACTION_TOGGLE_CALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, VoiceAssistantService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callLabel = if (repository.isCallActive.value) "End Call" else "Speak Now"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Stonic AI Remote")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_stonic_tile)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, callLabel, speakIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "stonic_voice_channel"
        private const val NOTIFICATION_ID = 7701

        const val ACTION_START_CALL = "com.stonic.airemote.ACTION_START_CALL"
        const val ACTION_TOGGLE_CALL = "com.stonic.airemote.ACTION_TOGGLE_CALL"
        const val ACTION_END_CALL = "com.stonic.airemote.ACTION_END_CALL"
        const val ACTION_SUBMIT_TEXT = "com.stonic.airemote.ACTION_SUBMIT_TEXT"
        const val ACTION_STOP_SERVICE = "com.stonic.airemote.ACTION_STOP_SERVICE"
        const val EXTRA_QUERY = "extra_query"

        fun ensureRunning(context: Context) {
            val intent = Intent(context, VoiceAssistantService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun toggleVoiceCall(context: Context) {
            val intent = Intent(context, VoiceAssistantService::class.java).apply {
                action = ACTION_TOGGLE_CALL
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun submitTextCommand(context: Context, query: String) {
            val intent = Intent(context, VoiceAssistantService::class.java).apply {
                action = ACTION_SUBMIT_TEXT
                putExtra(EXTRA_QUERY, query)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, VoiceAssistantService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }
    }
}

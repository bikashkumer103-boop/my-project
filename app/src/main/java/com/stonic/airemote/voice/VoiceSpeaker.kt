package com.stonic.airemote.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.stonic.airemote.model.CharacterConfig
import java.util.Locale
import java.util.UUID

class VoiceSpeaker(context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private val pendingCallbacks = mutableMapOf<String, () -> Unit>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = (status == TextToSpeech.SUCCESS)
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        utteranceId?.let { id ->
                            pendingCallbacks.remove(id)?.invoke()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        utteranceId?.let { id ->
                            pendingCallbacks.remove(id)?.invoke()
                        }
                    }
                })
            }
        }
    }

    fun speak(
        text: String,
        character: CharacterConfig,
        onDone: (() -> Unit)? = null
    ) {
        val engine = tts
        if (!ready || engine == null || text.isBlank()) {
            onDone?.invoke()
            return
        }

        val containsBengali = text.any { it in '\u0980'..'\u09FF' }
        val targetLocale = when {
            containsBengali -> Locale("bn", "BD")
            character.language.code == "bn-BD" -> Locale("bn", "BD")
            else -> Locale.US
        }

        val langRes = engine.setLanguage(targetLocale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.US
        }

        engine.setSpeechRate(character.speechRate.coerceIn(0.6f, 1.8f))
        engine.setPitch(character.pitch.coerceIn(0.6f, 1.6f))

        val utteranceId = UUID.randomUUID().toString()
        if (onDone != null) {
            pendingCallbacks[utteranceId] = onDone
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        pendingCallbacks.clear()
        tts?.stop()
    }

    fun shutdown() {
        pendingCallbacks.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

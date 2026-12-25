package com.example.core

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "ArabicVoiceManager"

/**
 * Unified Arabic TTS + STT manager.
 * Prefers Egyptian Arabic (ar-EG) voice/recognizer when available on the device.
 * Supports immediate interruption (barge-in), mute toggle, and adjustable speech rate.
 */
class ArabicVoiceManager(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var pendingDoneCallback: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _activeDialectLabel = MutableStateFlow("العربية")
    val activeDialectLabel: StateFlow<String> = _activeDialectLabel.asStateFlow()

    private var speechRate: Float = 1.0f
    private var isMuted: Boolean = false
    private var preferEgyptian: Boolean = true

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyPreferredVoice()
                tts?.setSpeechRate(speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        val cb = pendingDoneCallback
                        pendingDoneCallback = null
                        cb?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        pendingDoneCallback = null
                    }
                })
            } else {
                Log.w(TAG, "TTS initialization failed with status $status")
            }
        }
    }

    private fun applyPreferredVoice() {
        val engine = tts ?: return
        val egLocale = Locale.forLanguageTag("ar-EG")
        val saLocale = Locale.forLanguageTag("ar-SA")
        val arLocale = Locale.forLanguageTag("ar")

        val chosen = if (preferEgyptian) {
            when {
                engine.isLanguageAvailable(egLocale) >= TextToSpeech.LANG_AVAILABLE -> {
                    _activeDialectLabel.value = "لهجة مصرية"
                    egLocale
                }
                engine.isLanguageAvailable(saLocale) >= TextToSpeech.LANG_AVAILABLE -> {
                    _activeDialectLabel.value = "عربية"
                    saLocale
                }
                else -> {
                    _activeDialectLabel.value = "عربية"
                    arLocale
                }
            }
        } else {
            _activeDialectLabel.value = "فصحى"
            if (engine.isLanguageAvailable(saLocale) >= TextToSpeech.LANG_AVAILABLE) saLocale else arLocale
        }
        val res = engine.setLanguage(chosen)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "Arabic TTS voice missing/unsupported on device: $chosen")
        }
    }

    fun updateSettings(rate: Float, muted: Boolean, egyptian: Boolean) {
        speechRate = rate.coerceIn(0.6f, 1.8f)
        isMuted = muted
        val dialectChanged = preferEgyptian != egyptian
        preferEgyptian = egyptian
        if (ttsReady) {
            tts?.setSpeechRate(speechRate)
            if (dialectChanged) applyPreferredVoice()
        }
        if (muted && _isSpeaking.value) {
            stopSpeaking()
        }
    }

    fun speak(text: String, onComplete: (() -> Unit)? = null) {
        val clean = text.trim()
        if (clean.isEmpty() || isMuted || !ttsReady) {
            onComplete?.invoke()
            return
        }
        pendingDoneCallback = onComplete
        val utteranceId = UUID.randomUUID().toString()
        tts?.setSpeechRate(speechRate)
        val result = tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            pendingDoneCallback = null
            onComplete?.invoke()
        } else {
            _isSpeaking.value = true
        }
    }

    fun stopSpeaking() {
        pendingDoneCallback = null
        if (ttsReady) {
            tts?.stop()
        }
        _isSpeaking.value = false
    }

    fun clearError() {
        _voiceError.value = null
    }

    /**
     * Immediately interrupts any active TTS narration and starts listening for Arabic speech.
     */
    fun startListening(onFinalResult: (String) -> Unit) {
        // Barge-in: interrupt tutor immediately when student speaks
        stopSpeaking()
        _voiceError.value = null
        _partialTranscript.value = ""

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _voiceError.value = "التعرف على الصوت غير متاح على هذا الجهاز حالياً — يمكنك كتابة سؤالك."
            return
        }

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        _isListening.value = false
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _voiceError.value = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "مسمعتش الكلام كويس، جرب تتكلم تاني."
                            SpeechRecognizer.ERROR_AUDIO -> "حصلت مشكلة في الميكروفون."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "محتاجين إذن الميكروفون."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "خلص الوقت من غير صوت، اضغط وحاول تاني."
                            else -> "حصل خطأ في التقاط الصوت، ممكن تكتب سؤالك."
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        val best = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        _partialTranscript.value = ""
                        if (best.isNotBlank()) {
                            onFinalResult(best)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        _partialTranscript.value = partial
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (preferEgyptian) "ar-EG" else "ar-SA")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _voiceError.value = "تعذر تشغيل الميكروفون حالياً."
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
    }

    fun release() {
        stopSpeaking()
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        tts?.shutdown()
        tts = null
    }
}

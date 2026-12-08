package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.VerseItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsPlaybackState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeVerseNumber: Int? = null,
    val tamilSupported: Boolean = true
)

class ScriptureTtsManager(context: Context) {

    private val _state = MutableStateFlow(TtsPlaybackState())
    val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var currentQueue: List<VerseItem> = emptyList()
    private var currentIndex: Int = 0
    private var speakTamil: Boolean = true

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val taResult = tts?.isLanguageAvailable(Locale("ta", "IN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                val tamilAvailable = taResult >= TextToSpeech.LANG_AVAILABLE
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val verseNum = utteranceId?.removePrefix("v_")?.toIntOrNull()
                        _state.value = _state.value.copy(
                            isSpeaking = true,
                            activeVerseNumber = verseNum
                        )
                    }

                    override fun onDone(utteranceId: String?) {
                        advanceQueue()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        stop()
                    }
                })
                _state.value = _state.value.copy(
                    isReady = true,
                    tamilSupported = tamilAvailable
                )
            }
        }
    }

    fun speakVerses(verses: List<VerseItem>, startFromVerse: Int, preferTamil: Boolean) {
        val engine = tts ?: return
        if (!_state.value.isReady || verses.isEmpty()) return

        val startIdx = verses.indexOfFirst { it.verse >= startFromVerse }.coerceAtLeast(0)
        currentQueue = verses.subList(startIdx, verses.size)
        currentIndex = 0
        speakTamil = preferTamil && _state.value.tamilSupported

        val locale = if (speakTamil) Locale("ta", "IN") else Locale.US
        engine.language = locale
        engine.setSpeechRate(0.92f)
        speakCurrentIndex()
    }

    private fun speakCurrentIndex() {
        val engine = tts ?: return
        if (currentIndex !in currentQueue.indices) {
            _state.value = _state.value.copy(isSpeaking = false, activeVerseNumber = null)
            return
        }
        val item = currentQueue[currentIndex]
        val textToRead = if (speakTamil && item.tamilText.isNotBlank()) {
            item.tamilText
        } else {
            item.englishText.ifBlank { item.tamilText }
        }
        if (textToRead.isBlank()) {
            advanceQueue()
            return
        }
        engine.speak(textToRead, TextToSpeech.QUEUE_FLUSH, null, "v_${item.verse}")
    }

    private fun advanceQueue() {
        currentIndex++
        if (currentIndex < currentQueue.size) {
            speakCurrentIndex()
        } else {
            _state.value = _state.value.copy(isSpeaking = false, activeVerseNumber = null)
        }
    }

    fun stop() {
        tts?.stop()
        currentQueue = emptyList()
        currentIndex = 0
        _state.value = _state.value.copy(isSpeaking = false, activeVerseNumber = null)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

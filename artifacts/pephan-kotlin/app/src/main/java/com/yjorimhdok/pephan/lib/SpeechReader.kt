package com.yjorimhdok.pephan.lib

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/speech-reader.ts
 * Dùng trực tiếp Android TextToSpeech (vi-VN).
 */
enum class SpeechRateScope(val key: String) {
    Reconcile("pephan_speech_rate"),
    Today("pephan_speech_rate_today"),
}

data class SpeechRateEvent(
    val scope: SpeechRateScope,
    val rate: Double,
)

data class SpeechSequenceItem(
    val text: String,
    val key: String? = null,
    val pauseMs: Long = 150L,
)

const val SPEECH_RATE_MIN = 0.5
const val SPEECH_RATE_MAX = 2.0
const val SPEECH_RATE_STEP = 0.1
const val SPEECH_RATE_DEFAULT = 1.0

fun clampSpeechRate(rate: Double): Double {
    if (!rate.isFinite()) return SPEECH_RATE_DEFAULT
    return (min(SPEECH_RATE_MAX, max(SPEECH_RATE_MIN, rate)) * 10.0).roundToInt() / 10.0
}

fun formatSpeechRate(rate: Double): String =
    String.format(Locale.US, "%.1fx", clampSpeechRate(rate))

fun formatNumberForSpeech(value: Double): String {
    if (!value.isFinite()) return ""
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        ((value * 100.0).roundToLong() / 100.0).toString().replace(".", " phẩy ")
    }
}

object SpeechReader {
    private val _settingsChanged = MutableSharedFlow<SpeechRateEvent>(extraBufferCapacity = 8)
    val settingsChanged: SharedFlow<SpeechRateEvent> = _settingsChanged.asSharedFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var activeRunId = 0
    private var pendingRunnable: Runnable? = null
    private var uttCounter = 0

    private val callbacks = mutableMapOf<String, () -> Unit>()

    fun loadSpeechRate(prefs: SharedPreferences, scope: SpeechRateScope = SpeechRateScope.Reconcile): Double =
        try {
            val raw = prefs.getString(scope.key, null)
            if (raw.isNullOrEmpty()) SPEECH_RATE_DEFAULT else clampSpeechRate(raw.toDouble())
        } catch (_: Throwable) {
            SPEECH_RATE_DEFAULT
        }

    fun saveSpeechRate(prefs: SharedPreferences, rate: Double, scope: SpeechRateScope = SpeechRateScope.Reconcile): Double {
        val next = clampSpeechRate(rate)
        try {
            prefs.edit().putString(scope.key, next.toString()).apply()
            _settingsChanged.tryEmit(SpeechRateEvent(scope = scope, rate = next))
        } catch (_: Throwable) {}
        return next
    }

    private fun ensureTts(context: Context, onReady: () -> Unit) {
        if (tts != null && ttsReady) {
            onReady()
            return
        }
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    val vi = Locale("vi", "VN")
                    val res = tts?.setLanguage(vi)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.getDefault()
                    }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            val cb = utteranceId?.let { callbacks.remove(it) }
                            mainHandler.post { cb?.invoke() }
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            val cb = utteranceId?.let { callbacks.remove(it) }
                            mainHandler.post { cb?.invoke() }
                        }
                    })
                }
                mainHandler.post(onReady)
            }
        } else {
            mainHandler.postDelayed(onReady, 250L)
        }
    }

    private fun clearPending() {
        pendingRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRunnable = null
    }

    fun stopSpeaking() {
        activeRunId += 1
        clearPending()
        callbacks.clear()
        try {
            tts?.stop()
        } catch (_: Throwable) {}
    }

    fun speakSingle(
        context: Context,
        prefs: SharedPreferences,
        text: String,
        rate: Double? = null,
        onEnd: (() -> Unit)? = null,
    ) {
        if (text.isBlank()) {
            onEnd?.invoke()
            return
        }
        stopSpeaking()
        val runId = activeRunId
        val effRate = clampSpeechRate(rate ?: loadSpeechRate(prefs))
        var finished = false
        val finish = {
            if (!finished) {
                finished = true
                if (runId == activeRunId) onEnd?.invoke()
            }
        }

        ensureTts(context) {
            if (runId != activeRunId || !ttsReady) {
                finish()
                return@ensureTts
            }
            val id = "utt_${++uttCounter}"
            callbacks[id] = finish
            tts?.setSpeechRate(effRate.toFloat())
            val res = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
            if (res != TextToSpeech.SUCCESS) {
                callbacks.remove(id)
                finish()
            }
        }
    }

    fun speakSequence(
        context: Context,
        prefs: SharedPreferences,
        items: List<SpeechSequenceItem>,
        rate: Double? = null,
        onItem: ((key: String?, index: Int) -> Unit)? = null,
        onDone: (() -> Unit)? = null,
    ): () -> Unit {
        stopSpeaking()
        val runId = activeRunId
        val validItems = items.filter { it.text.isNotBlank() }
        if (validItems.isEmpty()) {
            onItem?.invoke(null, -1)
            onDone?.invoke()
            return {}
        }

        val effRate = clampSpeechRate(rate ?: loadSpeechRate(prefs))

        fun speakAt(idx: Int) {
            if (runId != activeRunId) return
            if (idx >= validItems.size) {
                onItem?.invoke(null, -1)
                onDone?.invoke()
                return
            }
            val item = validItems[idx]
            onItem?.invoke(item.key, idx)

            var advanced = false
            val advance = {
                if (!advanced && runId == activeRunId) {
                    advanced = true
                    val scaledGap = max(60L, (item.pauseMs / max(0.7, min(1.8, effRate))).roundToLong())
                    val r = Runnable { speakAt(idx + 1) }
                    pendingRunnable = r
                    mainHandler.postDelayed(r, scaledGap)
                }
            }

            ensureTts(context) {
                if (runId != activeRunId || !ttsReady) {
                    advance()
                    return@ensureTts
                }
                val id = "utt_${++uttCounter}"
                callbacks[id] = advance
                tts?.setSpeechRate(effRate.toFloat())
                val res = tts?.speak(item.text, TextToSpeech.QUEUE_FLUSH, null, id)
                if (res != TextToSpeech.SUCCESS) {
                    callbacks.remove(id)
                    advance()
                }
            }
        }

        speakAt(0)

        return {
            if (runId == activeRunId) {
                stopSpeaking()
                onItem?.invoke(null, -1)
            }
        }
    }
}

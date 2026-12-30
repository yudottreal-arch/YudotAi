package com.yudot.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Panggil hanya dari main thread. */
class Voice(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context) { ready = it == TextToSpeech.SUCCESS }

    fun listen(lang: String, partial: (String) -> Unit, result: (String) -> Unit, error: (Int) -> Unit): Boolean {
        cancel()
        tts.stop()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return false
        val r = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = r
        fun first(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) { if (recognizer === r) { cancel(); result(first(results)) } }
            override fun onPartialResults(results: Bundle?) { if (recognizer === r) partial(first(results)) }
            override fun onError(code: Int) { if (recognizer === r) { cancel(); error(code) } }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true))
        return true
    }
    fun speak(text: String, lang: String) {
        if (!ready) return
        tts.language = Locale.forLanguageTag(lang)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "yudot")
    }
    fun cancel() {
        val r = recognizer ?: return
        recognizer = null
        r.cancel()
        r.destroy()
    }
    fun silence() { tts.stop() }
    fun release() { cancel(); tts.shutdown() }
}

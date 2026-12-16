package com.shahrour.reader.data

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.shahrour.reader.ReaderApp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import java.util.UUID

/** Text-to-speech for Persian text, sentence by sentence. */
class TtsController {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var chunks: List<String> = emptyList()
    private var index = 0

    var speaking by mutableStateOf(false)
        private set
    var currentIndex by mutableStateOf(0)
        private set
    var onChunk: ((Int, String) -> Unit)? = null
    var onFinish: (() -> Unit)? = null

    fun init(onReady: (Boolean) -> Unit) {
        if (tts != null) return
        tts = TextToSpeech(ReaderApp.instance) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                val fa = Locale("fa", "IR")
                val res = tts?.setLanguage(fa)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale("ar"))
                }
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        val next = index + 1
                        if (next < chunks.size) {
                            index = next
                            currentIndex = next
                            onChunk?.invoke(next, chunks[next])
                            speakChunk(next)
                        } else {
                            speaking = false
                            onFinish?.invoke()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        speaking = false
                    }
                })
            }
            onReady(ready)
        }
    }

    fun speak(text: String, startAt: Int = 0, speed: Float, pitch: Float) {
        tts ?: return
        chunks = splitSentences(text)
        index = startAt.coerceIn(0, (chunks.size - 1).coerceAtLeast(0))
        currentIndex = index
        tts?.setSpeechRate(speed.coerceIn(0.4f, 2.5f))
        tts?.setPitch(pitch.coerceIn(0.6f, 1.6f))
        if (chunks.isNotEmpty()) {
            speaking = true
            onChunk?.invoke(index, chunks[index])
            speakChunk(index)
        }
    }

    private fun speakChunk(i: Int) {
        val c = chunks.getOrNull(i) ?: return
        tts?.speak(c, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun pause() {
        tts?.stop()
        speaking = false
    }

    fun stop() {
        tts?.stop()
        speaking = false
        index = 0
        currentIndex = 0
    }

    fun next() {
        if (index + 1 < chunks.size) {
            index++
            currentIndex = index
            onChunk?.invoke(index, chunks[index])
            speakChunk(index)
        }
    }

    fun previous() {
        if (index - 1 >= 0) {
            index--
            currentIndex = index
            onChunk?.invoke(index, chunks[index])
            speakChunk(index)
        }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    companion object {
        fun splitSentences(text: String): List<String> {
            val parts = text.split(Regex("(?<=[.!؟?\\n])"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val out = ArrayList<String>()
            val sb = StringBuilder()
            for (p in parts) {
                if (sb.length + p.length > 240) {
                    if (sb.isNotEmpty()) out.add(sb.toString())
                    sb.setLength(0)
                }
                sb.append(p).append(' ')
            }
            if (sb.isNotEmpty()) out.add(sb.toString().trim())
            return out
        }
    }
}

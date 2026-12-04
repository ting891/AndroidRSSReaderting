package com.ting.rssreader.ui.detail

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** 朗读状态 */
enum class SpeechState { IDLE, SPEAKING, PAUSED, UNAVAILABLE }

/**
 * 系统 TTS 封装。
 *
 * 系统 TextToSpeech 没有暂停接口，这里把正文切成若干句，用 "chunk_i" 作为 utteranceId
 * 逐段播报：暂停 = stop() 并记住当前段号，继续 = 从该段重新播。语速调整同理。
 */
class SpeechController(
    context: Context,
    private val onStateChanged: (SpeechState) -> Unit,
    private val onNotice: (String) -> Unit
) {

    private var tts: TextToSpeech? = null
    private var ready = false

    private var chunks: List<String> = emptyList()
    private var currentIndex = 0
    private var rate = 1.0f

    private var state: SpeechState = SpeechState.IDLE
        set(value) {
            field = value
            onStateChanged(value)
        }

    init {
        tts = TextToSpeech(context.applicationContext) { status -> handleInit(status) }
    }

    private fun handleInit(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            state = SpeechState.UNAVAILABLE
            onNotice("系统语音引擎初始化失败，无法朗读")
            return
        }
        val result = runCatching { engine.setLanguage(Locale.SIMPLIFIED_CHINESE) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            // 模拟器常见情况：没有安装中文语音包
            val fallback = runCatching { engine.setLanguage(Locale.CHINA) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (fallback == TextToSpeech.LANG_MISSING_DATA || fallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                state = SpeechState.UNAVAILABLE
                onNotice("未检测到中文语音包，请先在系统设置中安装后再试")
                return
            }
        }
        engine.setSpeechRate(rate)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val index = utteranceId?.substringAfterLast('_')?.toIntOrNull() ?: return
                currentIndex = index
                if (state != SpeechState.SPEAKING) state = SpeechState.SPEAKING
            }

            override fun onDone(utteranceId: String?) {
                val index = utteranceId?.substringAfterLast('_')?.toIntOrNull() ?: return
                if (index >= chunks.lastIndex) {
                    currentIndex = 0
                    state = SpeechState.IDLE
                }
            }

            override fun onError(utteranceId: String?) {
                state = SpeechState.IDLE
            }
        })
        ready = true
    }

    /** 播放 / 暂停 / 继续 三态切换 */
    fun toggle(text: String) {
        if (!ready) {
            onNotice("语音引擎尚未就绪，请稍后再试")
            return
        }
        when (state) {
            SpeechState.SPEAKING -> pause()
            SpeechState.PAUSED -> resume()
            SpeechState.UNAVAILABLE -> onNotice("当前设备不支持中文朗读")
            SpeechState.IDLE -> start(text)
        }
    }

    private fun start(text: String) {
        chunks = splitChunks(text)
        if (chunks.isEmpty()) {
            onNotice("这篇文章没有可朗读的正文")
            return
        }
        currentIndex = 0
        speakFrom(0)
    }

    private fun resume() = speakFrom(currentIndex.coerceIn(0, chunks.lastIndex.coerceAtLeast(0)))

    private fun pause() {
        tts?.stop()
        state = SpeechState.PAUSED
    }

    private fun speakFrom(from: Int) {
        val engine = tts ?: return
        if (chunks.isEmpty()) return
        engine.stop()
        engine.setSpeechRate(rate)
        for (i in from until chunks.size) {
            val mode = if (i == from) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(chunks[i], mode, null, "chunk_$i")
        }
        currentIndex = from
        state = SpeechState.SPEAKING
    }

    /** 语速切换：0.8 / 1.0 / 1.2，朗读中切换会从当前段重新开始 */
    fun setRate(newRate: Float) {
        rate = newRate
        val engine = tts ?: return
        engine.setSpeechRate(rate)
        if (state == SpeechState.SPEAKING) speakFrom(currentIndex)
    }

    fun currentRate(): Float = rate

    fun stop() {
        tts?.stop()
        currentIndex = 0
        if (state != SpeechState.UNAVAILABLE) state = SpeechState.IDLE
    }

    fun shutdown() {
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
        ready = false
    }

    /** 按句切分，避免一次性塞入长文本导致部分引擎截断 */
    private fun splitChunks(text: String): List<String> {
        val clean = text.replace(Regex("[\\r\\n]+"), " ").replace(Regex("\\s{2,}"), " ").trim()
        if (clean.isEmpty()) return emptyList()
        val pieces = ArrayList<String>()
        val buffer = StringBuilder()
        for (ch in clean) {
            buffer.append(ch)
            val boundary = ch in "。！？!?；;"
            if ((boundary && buffer.length >= 30) || buffer.length >= 120) {
                pieces += buffer.toString().trim()
                buffer.clear()
            }
        }
        if (buffer.isNotBlank()) pieces += buffer.toString().trim()
        return pieces.filter { it.isNotBlank() }
    }
}

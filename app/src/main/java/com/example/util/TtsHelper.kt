package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class TtsHelper(
    context: Context,
    private val onUnavailable: ((String) -> Unit)? = null
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = try {
        TextToSpeech(context.applicationContext, this)
    } catch (_: Exception) {
        null
    }
    private var isReady: Boolean = false

    override fun onInit(status: Int) {
        isReady = status == TextToSpeech.SUCCESS
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts
        if (!isReady || engine == null) {
            onUnavailable?.invoke("محرك النطق المحلي غير جاهز على هذا الجهاز بعد")
            return
        }
        val locale = detectLocale(clean)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = engine.setLanguage(Locale.ENGLISH)
            if (fallback == TextToSpeech.LANG_MISSING_DATA || fallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                onUnavailable?.invoke("حزمة النطق لهذه اللغة غير مثبّتة في إعدادات الجهاز")
                return
            }
        }
        engine.stop()
        engine.speak(clean.take(450), TextToSpeech.QUEUE_FLUSH, null, "bataqati_tts_${System.currentTimeMillis()}")
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            isReady = false
        }
    }

    private fun detectLocale(text: String): Locale {
        var arabicCount = 0
        var latinCount = 0
        for (ch in text) {
            when (ch) {
                in '\u0600'..'\u06FF' -> arabicCount++
                in 'a'..'z', in 'A'..'Z' -> latinCount++
            }
        }
        if (arabicCount > 0 && arabicCount >= latinCount / 2) {
            return Locale("ar")
        }
        val lower = text.lowercase()
        val frenchHints = listOf(" le ", " la ", " les ", " des ", " est ", " une ", "é", "è", "ê", "ç")
        return if (frenchHints.any { it in lower }) Locale.FRENCH else Locale.ENGLISH
    }
}

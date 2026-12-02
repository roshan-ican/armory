package com.armory.kiosk.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import com.armory.kiosk.data.Line
import java.util.Locale

private const val VOICE = "en-us-x-iom-local"
private val PENDING = Any()

class Speaker(context: Context) {
    @Volatile
    private var ready = false
    private var tts: TextToSpeech? = null
    private var english: Voice? = null
    private var arabic: Voice? = null
    private val main = Handler(Looper.getMainLooper())

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                val result = engine.setLanguage(Locale.getDefault())
                engine.voices?.firstOrNull { it.name == VOICE && !it.isNetworkConnectionRequired }?.let { engine.voice = it }
                english = engine.voice
                arabic = pickArabic(engine)
                Log.i("SPEAKER", "english=${english?.name} arabic=${arabic?.name ?: "none installed"}")
                ready = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    private fun pickArabic(engine: TextToSpeech): Voice? {
        val offline = engine.voices.orEmpty().filter {
            it.locale.language == "ar" && !it.isNetworkConnectionRequired &&
                !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }
        val chosen = chosenArabic(engine)
        return offline.firstOrNull { it.name == chosen?.name } ?: offline.firstOrNull { it.name.endsWith("-local") } ?: offline.firstOrNull()
    }

    private fun chosenArabic(engine: TextToSpeech): Voice? {
        val english = engine.voice
        val result = engine.setLanguage(Locale("ar"))
        val chosen = if (result >= TextToSpeech.LANG_AVAILABLE) engine.voice else null
        english?.let { engine.voice = it }
        return chosen
    }

    fun speaksArabic(): Boolean = Language.arabic && arabic != null

    fun say(line: Line, queue: Boolean = false) {
        if (speaksArabic() && line.ar.isNotEmpty()) speak(line.ar, arabic, queue) else speak(line.en, english, queue)
    }

    fun say(text: String, queue: Boolean = false) = say(Line(text), queue)

    fun heard(text: String, isArabic: Boolean) {
        main.removeCallbacksAndMessages(PENDING)
        when {
            isArabic -> if (speaksArabic()) speak(text, arabic, false)
            !speaksArabic() -> speak(text, english, false)
            else -> main.postAtTime({ speak(text, english, false) }, PENDING, SystemClock.uptimeMillis() + 600)
        }
    }

    private fun speak(text: String, voice: Voice?, queue: Boolean) {
        val engine = tts ?: return
        if (!ready || text.isEmpty()) return
        voice?.let { if (engine.voice != it) engine.voice = it }
        engine.speak(text, if (queue) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH, null, "armory")
    }

    fun shutdown() {
        main.removeCallbacksAndMessages(PENDING)
        tts?.shutdown()
        tts = null
    }
}

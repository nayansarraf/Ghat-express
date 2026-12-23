package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Zero-permission on-device Indian English voice instructor for the playable tutorial.
 * Actively ranks installed local offline en-IN voices by quality and warmth, with natural pacing
 * and phrasing pauses so guidance sounds like a calm, friendly Indian ustad co-driver.
 */
class TutorialSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingLine: String? = null
    private var lastSpoken: String? = null

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        val engine = tts
                        if (engine != null) {
                            val confirmedMale = selectBestIndianMaleVoice(engine)
                            // Calm, steady Indian ustad baritone cadence (deeper fallback if device only ships one pack)
                            engine.setSpeechRate(0.90f)
                            engine.setPitch(if (confirmedMale) 0.90f else 0.78f)
                            ready = true
                            pendingLine?.let { line ->
                                pendingLine = null
                                speak(line, force = true)
                            }
                        }
                    } catch (_: Throwable) {
                        ready = false
                    }
                }
            }
        } catch (_: Throwable) {
            tts = null
            ready = false
        }
    }

    /**
     * Ranks offline voices preferring natural Indian English (en-IN) MALE voices over female defaults.
     * Returns true when a confirmed male voice pack was selected.
     */
    private fun selectBestIndianMaleVoice(engine: TextToSpeech): Boolean {
        val enInLocale = Locale.forLanguageTag("en-IN")
        val enGbLocale = Locale.UK
        val langResult = engine.setLanguage(enInLocale)
        val hasEnIn = langResult != TextToSpeech.LANG_MISSING_DATA && langResult != TextToSpeech.LANG_NOT_SUPPORTED
        if (!hasEnIn) {
            val engRes = engine.setLanguage(enGbLocale)
            if (engRes == TextToSpeech.LANG_MISSING_DATA || engRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                val stdRes = engine.setLanguage(Locale.ENGLISH)
                if (stdRes == TextToSpeech.LANG_MISSING_DATA || stdRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
            }
        }

        val chosen: Voice? = try {
            val allVoices = engine.voices.orEmpty().filter { !it.isNetworkConnectionRequired }
            allVoices
                .filter { v ->
                    val tag = v.locale.toLanguageTag().lowercase(Locale.ROOT)
                    tag.startsWith("en-in") || (v.locale.language.equals("en", true) && v.locale.country.equals("IN", true))
                }
                .maxByOrNull { scoreVoice(it) }
                ?: allVoices
                    .filter { v -> v.locale.language.equals("en", true) }
                    .maxByOrNull { scoreVoice(it) }
        } catch (_: Throwable) {
            null
        }

        var confirmedMale = false
        if (chosen != null) {
            try {
                engine.voice = chosen
                confirmedMale = isLikelyMaleVoice(chosen.name, chosen.features.orEmpty())
            } catch (_: Throwable) {
            }
        }
        return confirmedMale
    }

    private fun scoreVoice(v: Voice): Int = scoreIndianMaleVoice(
        name = v.name,
        isCountryIn = v.locale.country.equals("IN", ignoreCase = true),
        quality = v.quality,
        features = v.features.orEmpty()
    )

    companion object {
        private val MALE_TOKENS = listOf(
            "male", "man", "baritone", "rishi", "arjun", "dev", "kabir", "rahul", "prabhat",
            "en-in-x-end", "en-in-x-ene", "en-in-x-enu", "en-in-x-iob", "en-in-x-iom",
            "en-gb-x-gbd", "en-gb-x-rjs", "en-us-x-iol", "en-us-x-iom", "en-us-x-tpd"
        )
        private val FEMALE_TOKENS = listOf(
            "female", "woman", "neerja", "aditi", "priya", "kajal", "veena", "lekha", "heera",
            "en-in-x-ena", "en-in-x-enc", "en-in-x-enf", "en-in-x-ahp",
            "en-gb-x-gba", "en-gb-x-gbc", "en-us-x-sfg", "en-us-x-tpc", "en-us-x-iog"
        )

        fun isLikelyMaleVoice(name: String, features: Set<String> = emptySet()): Boolean {
            val lowerName = name.lowercase(Locale.ROOT)
            val lowerFeat = features.joinToString(" ").lowercase(Locale.ROOT)
            if (FEMALE_TOKENS.any { it in lowerName || it in lowerFeat }) return false
            return MALE_TOKENS.any { it in lowerName || it in lowerFeat }
        }

        fun scoreIndianMaleVoice(
            name: String,
            isCountryIn: Boolean,
            quality: Int,
            features: Set<String> = emptySet()
        ): Int {
            var score = 0
            if (isCountryIn) score += 120
            score += when (quality) {
                Voice.QUALITY_VERY_HIGH -> 50
                Voice.QUALITY_HIGH -> 40
                Voice.QUALITY_NORMAL -> 20
                else -> 5
            }
            val lowerName = name.lowercase(Locale.ROOT)
            val lowerFeat = features.joinToString(" ").lowercase(Locale.ROOT)
            if (MALE_TOKENS.any { it in lowerName || it in lowerFeat }) score += 90
            if (FEMALE_TOKENS.any { it in lowerName || it in lowerFeat }) score -= 95
            if ("local" in lowerName) score += 10
            if ("wavenet" in lowerName || "studio" in lowerName || "neural" in lowerName || "enhanced" in lowerName) score += 18
            if ("compact" in lowerName) score -= 12
            return score
        }
    }

    private fun polishForSpeech(raw: String): String {
        return raw
            .replace("₹", "rupees ")
            .replace("•", ", ")
            .replace("—", ", ")
            .replace("...", ", ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun speak(text: String, force: Boolean = false) {
        if (text.isBlank() || _muted.value) return
        if (!force && text == lastSpoken) return
        lastSpoken = text
        if (!ready) {
            pendingLine = text
            return
        }
        try {
            val spoken = polishForSpeech(text)
            tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "tut_${System.nanoTime()}")
        } catch (_: Throwable) {
            // Gracefully ignore if device voice engine is unavailable
        }
    }

    fun repeat() {
        val line = lastSpoken ?: return
        if (_muted.value) return
        speak(line, force = true)
    }

    fun toggleMute() {
        val next = !_muted.value
        _muted.value = next
        if (next) {
            stop()
        } else {
            lastSpoken?.let { speak(it, force = true) }
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        } finally {
            tts = null
            ready = false
            pendingLine = null
        }
    }
}

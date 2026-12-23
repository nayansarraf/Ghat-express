package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure-Kotlin physical 4-stroke inline-6 compression-ignition diesel engine synthesizer
 * modeled after classic Indian heavy lorries (6-cylinder inline turbodiesel).
 *
 * Replaces smooth continuous sine-wave tones (which sound electric/EV) with:
 * - Discrete per-cylinder combustion firing events (firing order 1-5-3-6-2-4)
 * - Slight real-world cylinder-to-cylinder timing & pressure variance (lumpy idle lope!)
 * - Sharp metallic compression-ignition injector knock ("THUK-clak-THUK-clak")
 * - Deep chesty piston thump (58–112 Hz pitch-dropping power stroke)
 * - Gritty exhaust manifold bark (145–265 Hz asymmetrical soft-clipped pulse)
 * - Turbulent exhaust stack chuff & subtle off-throttle engine-brake burble
 * - Filtered air-noise cooling fan & boost whoosh (ZERO electric sine whine!)
 */
class DieselEngineSynthesizer(
    private val sampleRate: Int = 22050
) {
    // 6-cylinder firing variance (mirrors slight wear & fuel-rail difference across 1-5-3-6-2-4)
    private val cylAmp = floatArrayOf(1.06f, 0.92f, 1.00f, 1.12f, 0.89f, 1.01f)
    private val cylPitch = floatArrayOf(1.00f, 0.96f, 1.03f, 0.95f, 1.04f, 0.98f)
    private val cylTiming = floatArrayOf(1.00f, 1.045f, 0.965f, 1.03f, 0.955f, 1.005f)

    private var cylIdx = 0
    private var samplesUntilFire = 0f

    // Individual active combustion oscillators/envelopes
    private var thumpPhase = 0.0
    private var thumpFreq = 78.0
    private var thumpEnv = 0f

    private var barkPhase = 0.0
    private var barkFreq = 185.0
    private var barkEnv = 0f

    private var knockEnv = 0f
    private var knockLp = 0f
    private var knockBp = 0f

    private var chuffEnv = 0f
    private var chuffLp = 0f

    private var fanLp = 0f
    private var turboAirLp = 0f
    private var turboAirBp = 0f
    private var exhaustBody = 0f
    private var prevNoise = 0f

    // Precomputed exponential decay coefficients (avoids 88,000+ exp() calls/sec on audio thread!)
    private val knockDecay = exp((-1.0 / (sampleRate * 0.0044f))).toFloat()
    private val chuffDecay = exp((-1.0 / (sampleRate * 0.016f))).toFloat()
    private var cachedRpm = -1f
    private var cachedThumpDecay = exp((-1.0 / (sampleRate * 0.016f))).toFloat()
    private var cachedBarkDecay = exp((-1.0 / (sampleRate * 0.010f))).toFloat()
    private val twoPiOverSr = (2.0 * PI) / sampleRate

    /**
     * Generates one normalized diesel engine sample (-1..1 range before master gain).
     */
    fun nextSample(
        rpmNorm: Float,
        throttle: Boolean,
        lugging: Boolean,
        loadRatio: Float,
        speedKmh: Float,
        whiteNoise: Float
    ): Float {
        val rpm = rpmNorm.coerceIn(0.12f, 1.0f)
        if (abs(rpm - cachedRpm) > 0.015f) {
            cachedRpm = rpm
            cachedThumpDecay = exp((-1.0 / (sampleRate * (0.017f - rpm * 0.005f).coerceAtLeast(0.008f)))).toFloat()
            cachedBarkDecay = exp((-1.0 / (sampleRate * (0.011f - rpm * 0.003f).coerceAtLeast(0.006f)))).toFloat()
        }
        // Real inline-6 4-stroke diesel firing frequency:
        // Idle ~ 600 RPM => 30 firings/sec (distinct lumpy THUK-THUK-THUK idle!)
        // Cruise ~ 1350 RPM => 67 firings/sec (throaty mechanical chug)
        // Redline ~ 2180 RPM => 109 firings/sec (heavy truck roar)
        val baseFiringHz = 28.0f + rpm * 80.0f + (if (throttle) 5.5f else 0f)
        val throttleLoad = when {
            lugging -> 1.38f
            throttle -> (1.06f + loadRatio.coerceIn(0f, 1.3f) * 0.22f)
            speedKmh > 14f -> 0.56f // hollow engine-brake overrun
            else -> 0.72f // lumpy idle
        }

        // Trigger discrete combustion stroke on each cylinder firing event
        samplesUntilFire -= 1f
        if (samplesUntilFire <= 0f) {
            val idx = cylIdx
            val jitter = cylTiming[idx]
            val periodSamples = (sampleRate / baseFiringHz) * jitter
            samplesUntilFire += periodSamples.coerceAtLeast(sampleRate / 135f)
            cylIdx = (idx + 1) % 6

            val strength = cylAmp[idx] * throttleLoad
            val pMul = cylPitch[idx]

            // 1. Piston power-stroke thump (starts punchier, drops rapidly like real pressure curve)
            thumpFreq = (68.0 + rpm * 42.0 + (if (lugging) -8.0 else 0.0)) * pMul
            thumpEnv = (thumpEnv * 0.28f + 0.92f * strength).coerceAtMost(1.35f)
            if (thumpPhase > 100.0) thumpPhase = 0.0

            // 2. Exhaust manifold bark (mid-low punchy harmonic cuts through phone speakers!)
            barkFreq = (148.0 + rpm * 108.0) * pMul
            barkEnv = (barkEnv * 0.22f + 0.78f * strength).coerceAtMost(1.25f)
            if (barkPhase > 100.0) barkPhase = 0.0

            // 3. Compression-ignition metallic diesel knock ("clak-clak" strongest at idle & lugging!)
            val knockScale = when {
                lugging -> 1.35f
                rpm < 0.34f -> 1.15f // unmistakably diesel at idle!
                throttle -> 0.95f
                else -> 0.52f
            }
            knockEnv = (0.75f * cylAmp[idx] * knockScale).coerceAtMost(1.4f)

            // 4. Exhaust valve blowdown gas chuff
            chuffEnv = (0.48f + (if (throttle) 0.44f else 0.14f) + (if (lugging) 0.25f else 0f)) * cylAmp[idx]
        }

        // Advance & decay cylinder thump (steep downward pitch drop mimics real combustion pressure!)
        thumpFreq = (thumpFreq * 0.9968).coerceAtLeast(46.0)
        thumpPhase += thumpFreq * twoPiOverSr
        thumpEnv *= cachedThumpDecay
        // Asymmetric piston pulse (sharper positive lobe than negative trough)
        val rawThump = sin(thumpPhase).toFloat()
        val thump = (rawThump + 0.38f * rawThump * rawThump - 0.16f) * thumpEnv * 0.62f

        // Advance & decay exhaust manifold bark (saw-ish asymmetrical waveshaped harmonic)
        barkPhase += barkFreq * twoPiOverSr
        barkEnv *= cachedBarkDecay
        val sawish = ((barkPhase / (2.0 * PI)) % 1.0).toFloat() * 2f - 1f
        val barkTone = (sawish * 0.58f + sin(barkPhase).toFloat() * 0.42f)
        val bark = barkTone * barkEnv * 0.48f

        // Compression-ignition metallic diesel knock (bandpass noise burst ~1.0–2.1 kHz, ~4.5ms)
        val knockHp = whiteNoise - prevNoise * 0.72f
        prevNoise = whiteNoise
        knockLp += (knockHp - knockLp) * 0.36f
        knockBp += (knockLp - knockBp) * 0.16f
        knockEnv *= knockDecay
        val knock = (knockLp - knockBp) * knockEnv * 0.92f

        // Turbulent exhaust stack gas chuff (warm low-mid breathy puff per firing)
        chuffLp += (whiteNoise - chuffLp) * (0.14f + rpm * 0.08f)
        chuffEnv *= chuffDecay
        val chuff = chuffLp * chuffEnv * 0.68f

        // Engine-bay radiator cooling fan air rush (replaces sterile silence between pulses)
        fanLp += (whiteNoise - fanLp) * (0.055f + rpm * 0.045f)
        val fan = fanLp * (0.12f + rpm * 0.22f)

        // Realistic subtle turbo AIR whoosh (bandpass filtered noise ONLY — zero electric sine whistle!)
        val turboAir = if (throttle && rpm > 0.56f) {
            val tAmt = ((rpm - 0.56f) / 0.44f).coerceIn(0f, 1f)
            turboAirLp += (whiteNoise - turboAirLp) * (0.42f + tAmt * 0.18f)
            turboAirBp += (turboAirLp - turboAirBp) * 0.28f
            (turboAirLp - turboAirBp) * tAmt * 0.28f
        } else 0f

        // Subtle exhaust pipe resonance (smooths extreme spikes while keeping raw mechanical grit)
        val rawMix = thump + bark + knock + chuff + fan + turboAir
        exhaustBody += (rawMix - exhaustBody) * (0.58f + rpm * 0.18f)
        val shaped = exhaustBody / (1f + abs(exhaustBody) * 0.55f)
        return shaped.coerceIn(-0.98f, 0.98f)
    }
}

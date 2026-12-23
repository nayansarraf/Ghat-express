package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Road surface audio texture key used by the live procedural mixer.
 */
enum class SurfaceAudioKind {
    ASPHALT,
    BROKEN_TAR,
    KACHA_DIRT,
    COBBLE_STONE,
    GRAVEL,
    FLOOD_WATER,
    BAILEY_BRIDGE
}

/**
 * Procedural PCM sound engine for Ghat Express — Bharat Parivahan.
 *
 * Designed specifically for clarity on phone speakers and crash-free stability:
 * - Physical inline-6 compression-ignition diesel engine (discrete cylinder firing, knock, bark & chuff — zero EV whine!).
 * - Dynamic monsoon soundscape (sheet rain, droplet crackle, crosswind rush, hail pings, dust hiss).
 * - Live road surface beds (smooth tarmac, kacha gravel rattle, cobble clatter, water splash, bridge planks).
 * - Strictly bounded concurrent SFX track pool (never exhausts Android native AudioTrack handles).
 */
class GhatSynthAudio {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    private val activeSfxTracks = AtomicInteger(0)
    private val maxConcurrentSfx = 5

    @Volatile private var soundEnabled = true
    @Volatile private var sfxVolume = 0.88f
    @Volatile private var ambientVolume = 0.82f
    @Volatile private var muted = false

    @Volatile private var activeDriving = false
    @Volatile private var targetRpm = 0.16f
    @Volatile private var targetSpeedKmh = 0f
    @Volatile private var targetThrottle = false
    @Volatile private var targetLugging = false
    @Volatile private var targetBraking = false
    @Volatile private var targetRain = 0f
    @Volatile private var targetWindMs = 2f
    @Volatile private var targetHail = 0f
    @Volatile private var targetDust = 0f
    @Volatile private var targetLoadRatio = 0.5f
    @Volatile private var targetSurface = SurfaceAudioKind.ASPHALT
    @Volatile private var targetHaunted = false

    private var ambientJob: Job? = null
    @Volatile private var loopTrack: AudioTrack? = null

    fun configure(enabled: Boolean, sfx: Float, ambient: Float) {
        soundEnabled = enabled
        sfxVolume = sfx.coerceIn(0f, 1f)
        ambientVolume = ambient.coerceIn(0f, 1f)
    }

    /**
     * Full live telemetry feed from the driving loop (backwards-compatible defaults for callers).
     */
    fun setDrivingTelemetry(
        driving: Boolean,
        rpm: Float,
        rainIntensity: Float,
        speedKmh: Float = 0f,
        throttle: Boolean = false,
        lugging: Boolean = false,
        braking: Boolean = false,
        windMs: Float = 2f,
        hailIntensity: Float = 0f,
        dustIntensity: Float = 0f,
        loadRatio: Float = 0.5f,
        surface: SurfaceAudioKind = SurfaceAudioKind.ASPHALT,
        haunted: Boolean = false
    ) {
        activeDriving = driving
        targetRpm = rpm.coerceIn(0.12f, 1.0f)
        targetRain = rainIntensity.coerceIn(0f, 1f)
        targetSpeedKmh = speedKmh.coerceIn(0f, 110f)
        targetThrottle = throttle
        targetLugging = lugging
        targetBraking = braking
        targetWindMs = windMs.coerceIn(0f, 28f)
        targetHail = hailIntensity.coerceIn(0f, 1f)
        targetDust = dustIntensity.coerceIn(0f, 1f)
        targetLoadRatio = loadRatio.coerceIn(0f, 1.4f)
        targetSurface = surface
        targetHaunted = haunted
    }

    fun startAmbientLoop() {
        if (ambientJob?.isActive == true) return
        ambientJob = scope.launch(Dispatchers.IO) {
            val chunk = ShortArray(1024)
            var track: AudioTrack? = null
            val diesel = DieselEngineSynthesizer(sampleRate)
            var crankPhase = 0.0
            var lpRain = 0f
            var hpRainPrev = 0f
            var lpWind = 0f
            var lpSurface = 0f
            var gravelCooldown = 0
            var gravelPulse = 0f
            var hailCooldown = 0
            var hailPhase = 0.0
            var hailEnv = 0f
            var bridgeClock = 0f

            var smoothRpm = 0.16f
            var smoothSpeed = 0f
            var smoothRain = 0f
            var smoothWind = 0f
            var smoothHail = 0f
            var smoothDust = 0f
            var smoothLoad = 0.5f
            var smoothHaunt = 0f
            var hauntPhase = 0.0
            val rng = Random(2026)

            try {
                while (isActive) {
                    val shouldRun = soundEnabled && !muted && (activeDriving || targetRain > 0.04f || targetHail > 0.04f || targetWindMs > 8f)
                    if (!shouldRun) {
                        track?.let { safeReleaseTrack(it) }
                        track = null
                        loopTrack = null
                        delay(90)
                        continue
                    }

                    if (track == null) {
                        track = createStreamTrack()
                        loopTrack = track
                        if (track == null) {
                            delay(250)
                            continue
                        }
                        try {
                            track.play()
                        } catch (_: Throwable) {
                            safeReleaseTrack(track)
                            track = null
                            loopTrack = null
                            delay(250)
                            continue
                        }
                    }

                    // Heavy diesel flywheel inertia (climbs steadily, settles deeper off-throttle)
                    val rpmBlend = if (targetRpm > smoothRpm) 0.14f else 0.09f
                    smoothRpm += (targetRpm - smoothRpm) * rpmBlend
                    smoothSpeed += (targetSpeedKmh - smoothSpeed) * 0.14f
                    smoothRain += (targetRain - smoothRain) * 0.08f
                    smoothWind += (((targetWindMs / 24f).coerceIn(0f, 1f)) - smoothWind) * 0.06f
                    smoothHail += (targetHail - smoothHail) * 0.08f
                    smoothDust += (targetDust - smoothDust) * 0.08f
                    smoothLoad += (targetLoadRatio - smoothLoad) * 0.10f

                    val speedNorm = (smoothSpeed / 65f).coerceIn(0f, 1.25f)
                    val masterAmb = ambientVolume.coerceIn(0f, 1f)
                    val masterSfx = sfxVolume.coerceIn(0f, 1f)
                    val surf = targetSurface

                    val engGain = if (activeDriving) {
                        (0.42f + smoothRpm * 0.16f + smoothLoad * 0.06f) * masterAmb.coerceAtLeast(masterSfx * 0.65f)
                    } else 0f

                    val rainGain = smoothRain * 0.28f * masterAmb
                    val windGain = (smoothWind * 0.10f + speedNorm * 0.07f + smoothDust * 0.14f) * masterAmb
                    val roadBaseGain = if (activeDriving && speedNorm > 0.03f) {
                        speedNorm.coerceAtMost(1f) * 0.18f * masterAmb
                    } else 0f

                    val plankPeriod = if (smoothSpeed > 1f) (sampleRate * 4.2f / (smoothSpeed * 0.28f)).coerceAtLeast(1800f) else 999999f
                    val crankPhaseStep = (2.0 * PI * (14.0 + smoothRpm * 40.0)) / sampleRate
                    var hailPhaseStep = (2.0 * PI * 1900.0) / sampleRate

                    for (i in chunk.indices) {
                        var sample = 0f
                        val white = rng.nextFloat() * 2f - 1f
                        crankPhase += crankPhaseStep

                        // 1. Real 6-cylinder 4-stroke compression-ignition Diesel Engine (zero EV sine hum!)
                        if (engGain > 0.002f) {
                            sample += diesel.nextSample(
                                rpmNorm = smoothRpm,
                                throttle = targetThrottle,
                                lugging = targetLugging,
                                loadRatio = smoothLoad,
                                speedKmh = smoothSpeed,
                                whiteNoise = white
                            ) * engGain
                        }

                        // 3. Monsoon Rain Sheet + High Droplet Patter
                        if (rainGain > 0.002f) {
                            lpRain += (white - lpRain) * 0.18f
                            val dropletHp = white - hpRainPrev * 0.72f
                            hpRainPrev = white
                            val patter = if (rng.nextFloat() < 0.012f * smoothRain) dropletHp * 1.45f else dropletHp * 0.18f
                            sample += (lpRain * 0.85f + patter * 0.55f) * rainGain
                        }

                        // 4. Crosswind Rush & Dust Storm Howl
                        if (windGain > 0.002f) {
                            lpWind += (white - lpWind) * 0.045f
                            sample += lpWind * 1.85f * windGain
                        }

                        // 4b. Subtle Haunted Hollow Drone (single AudioTrack, zero extra memory!)
                        val hauntGoal = if (activeDriving && targetHaunted) 1f else 0f
                        smoothHaunt += (hauntGoal - smoothHaunt) * 0.0004f
                        if (smoothHaunt > 0.01f) {
                            hauntPhase += (2.0 * PI * 54.0) / sampleRate
                            val lfo = 0.55f + 0.45f * sin(hauntPhase * 0.011).toFloat()
                            val drone = (sin(hauntPhase).toFloat() * 0.6f + sin(hauntPhase * 1.498).toFloat() * 0.4f)
                            sample += drone * lfo * 0.085f * smoothHaunt * masterAmb
                        }

                        // 5. Hailstone tin-cab roof pings
                        if (smoothHail > 0.08f) {
                            hailCooldown--
                            if (hailCooldown <= 0) {
                                hailCooldown = ((sampleRate * 0.06f) / smoothHail.coerceAtLeast(0.1f)).toInt() + rng.nextInt(450)
                                hailEnv = 0.22f * smoothHail * masterAmb
                                hailPhase = 0.0
                                hailPhaseStep = (2.0 * PI * (1850.0 + (rng.nextFloat() * 140.0))) / sampleRate
                            }
                            if (hailEnv > 0.001f) {
                                hailPhase += hailPhaseStep
                                sample += sin(hailPhase).toFloat() * hailEnv
                                hailEnv *= 0.965f
                            }
                        }

                        // 6. Road Surface Sound Bed (Kacha dirt rattle, cobble thump, flood splash, bridge planks!)
                        if (roadBaseGain > 0.002f) {
                            lpSurface += (white - lpSurface) * when (surf) {
                                SurfaceAudioKind.ASPHALT -> 0.08f
                                SurfaceAudioKind.FLOOD_WATER -> 0.24f
                                SurfaceAudioKind.GRAVEL, SurfaceAudioKind.KACHA_DIRT -> 0.34f
                                SurfaceAudioKind.BROKEN_TAR, SurfaceAudioKind.COBBLE_STONE -> 0.16f
                                SurfaceAudioKind.BAILEY_BRIDGE -> 0.22f
                            }
                            when (surf) {
                                SurfaceAudioKind.ASPHALT -> {
                                    sample += lpSurface * 0.42f * roadBaseGain
                                }
                                SurfaceAudioKind.KACHA_DIRT, SurfaceAudioKind.GRAVEL -> {
                                    gravelCooldown--
                                    if (gravelCooldown <= 0) {
                                        gravelCooldown = 120 + rng.nextInt((480 / speedNorm.coerceAtLeast(0.35f)).toInt().coerceAtLeast(80))
                                        gravelPulse = (0.35f + rng.nextFloat() * 0.65f) * (if (surf == SurfaceAudioKind.GRAVEL) 1.0f else 0.78f)
                                    }
                                    sample += (lpSurface * 0.55f + white * gravelPulse * 0.38f) * roadBaseGain
                                    gravelPulse *= 0.88f
                                }
                                SurfaceAudioKind.BROKEN_TAR, SurfaceAudioKind.COBBLE_STONE -> {
                                    gravelCooldown--
                                    if (gravelCooldown <= 0) {
                                        gravelCooldown = 480 + rng.nextInt(if (surf == SurfaceAudioKind.COBBLE_STONE) 360 else 950)
                                        gravelPulse = 0.90f
                                    }
                                    sample += (lpSurface * 0.58f + gravelPulse * sin(crankPhase * 1.4).toFloat() * 0.42f) * roadBaseGain
                                    gravelPulse *= 0.94f
                                }
                                SurfaceAudioKind.FLOOD_WATER -> {
                                    val splashMod = 0.75f + 0.25f * sin(crankPhase * 0.7).toFloat()
                                    sample += lpSurface * 1.45f * splashMod * roadBaseGain
                                }
                                SurfaceAudioKind.BAILEY_BRIDGE -> {
                                    bridgeClock += 1f
                                    if (bridgeClock >= plankPeriod) {
                                        bridgeClock = 0f
                                        gravelPulse = 1.0f
                                    }
                                    val plankClank = sin(2.0 * PI * 145.0 * (bridgeClock / sampleRate)).toFloat() * gravelPulse * 0.65f
                                    sample += (lpSurface * 0.45f + plankClank) * roadBaseGain
                                    gravelPulse *= 0.965f
                                }
                            }
                        }

                        // Soft bus limiter keeps mix punchy without harsh clipping
                        val limited = sample / (1f + abs(sample) * 0.35f)
                        chunk[i] = (limited.coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
                    }

                    val written = try {
                        track.write(chunk, 0, chunk.size)
                    } catch (_: Throwable) {
                        -1
                    }
                    if (written < 0) {
                        safeReleaseTrack(track)
                        track = null
                        loopTrack = null
                        delay(160)
                    }
                }
            } catch (_: Throwable) {
                // Exit gracefully on audio teardown / headless environments
            } finally {
                track?.let { safeReleaseTrack(it) }
                if (loopTrack === track) loopTrack = null
            }
        }
    }

    fun pause() {
        muted = true
    }

    fun resume() {
        muted = false
        if (ambientJob?.isActive != true) {
            startAmbientLoop()
        }
    }

    fun playAirHorn(boosted: Boolean = false) {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = (if (boosted) 0.56f else 0.48f) * sfxVolume
        // Authentic Indian mountain truck DUAL-TONE pneumatic roof horns (twin detuned brass trumpets + third harmony on heavy rigs)
        playSamples {
            val durSec = if (boosted) 1.12f else 0.94f
            val totalSamples = (sampleRate * durSec).toInt()
            val out = ShortArray(totalSamples)
            val rng = Random(System.nanoTime())
            var p1a = 0.0
            var p1b = 0.0
            var p2a = 0.0
            var p2b = 0.0
            var p3 = 0.0
            var prevNoise = 0f
            var airLp = 0f

            for (i in 0 until totalSamples) {
                val t = i.toFloat() / sampleRate
                // Classic highway cadence: short alert blast + commanding sustained blast ("PAAMP — PAAMMMMP!")
                val env = if (boosted) {
                    when {
                        t < 0.012f -> t / 0.012f
                        t < 0.14f -> 1f
                        t < 0.175f -> (0.175f - t) / 0.035f
                        t < 0.215f -> 0f
                        t < 0.232f -> (t - 0.215f) / 0.017f
                        t < 0.36f -> 1f
                        t < 0.395f -> (0.395f - t) / 0.035f
                        t < 0.435f -> 0f
                        t < 0.452f -> (t - 0.435f) / 0.017f
                        t < 0.92f -> 1f
                        t < 1.02f -> ((1.02f - t) / 0.10f).coerceAtLeast(0f)
                        else -> 0f
                    }
                } else {
                    when {
                        t < 0.014f -> t / 0.014f
                        t < 0.165f -> 1f
                        t < 0.205f -> (0.205f - t) / 0.04f
                        t < 0.255f -> 0f
                        t < 0.272f -> (t - 0.255f) / 0.017f
                        t < 0.74f -> 1f
                        t < 0.84f -> ((0.84f - t) / 0.10f).coerceAtLeast(0f)
                        else -> 0f
                    }
                }

                // Air-pressure droop on release + natural twin-horn diaphragm vibrato
                val vib = 1.0 + sin(2.0 * PI * 6.2 * t) * 0.0038
                val pitchDip = if ((boosted && t > 0.90f) || (!boosted && t > 0.72f)) 0.968 else 1.0
                // Dual-tone major-third interval (classic Bharat highway truck horns) with subtle 1.8Hz acoustic beating!
                val fLow = (if (boosted) 293.66 else 311.13) * vib * pitchDip
                val fHigh = (if (boosted) 369.99 else 392.00) * vib * pitchDip
                val fFifth = 440.00 * vib * pitchDip

                p1a += 2.0 * PI * fLow / sampleRate
                p1b += 2.0 * PI * (fLow + 1.8) / sampleRate
                p2a += 2.0 * PI * fHigh / sampleRate
                p2b += 2.0 * PI * (fHigh - 1.6) / sampleRate
                p3 += 2.0 * PI * fFifth / sampleRate

                val lowTrumpet = (sin(p1a) + sin(p1b) * 0.45) * 0.42 +
                    sin(p1a * 2.0) * 0.36 +
                    sin(p1a * 3.0) * 0.24 +
                    sin(p1a * 4.0) * 0.12
                val highTrumpet = (sin(p2a) + sin(p2b) * 0.45) * 0.40 +
                    sin(p2a * 2.0) * 0.34 +
                    sin(p2a * 3.0) * 0.22 +
                    sin(p2a * 4.0) * 0.11
                val thirdHarm = if (boosted) {
                    (sin(p3) * 0.40 + sin(p3 * 2.0) * 0.24 + sin(p3 * 3.0) * 0.14) * 0.26
                } else 0.0

                val brassChord = (lowTrumpet * 0.46 + highTrumpet * 0.44 + thirdHarm) * env

                // Compressed air burst on blast attack + trailing pneumatic release puff
                val hissStart = if (boosted) 0.90f else 0.72f
                val attackNoise = if (env > 0.05f && (t < 0.04f || (t in 0.25f..0.29f))) 0.38f else 0f
                val releaseHiss = if (t >= hissStart) {
                    val ht = ((t - hissStart) / (durSec - hissStart)).coerceIn(0f, 1f)
                    (1f - ht) * (1f - ht) * 0.42f
                } else 0f
                val white = rng.nextFloat() * 2f - 1f
                val hp = white - prevNoise * 0.62f
                prevNoise = white
                airLp += (hp - airLp) * 0.44f

                val raw = (brassChord + airLp * (attackNoise + releaseHiss)).toFloat()
                val saturated = raw / (1f + abs(raw) * 0.50f)
                out[i] = (saturated * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            out
        }
    }

    fun playCrashImpact(severity: Float = 0.75f) {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val sev = severity.coerceIn(0.25f, 1f)
        val vol = (0.50f * sev) * sfxVolume
        playSamples {
            val durSec = 0.28f + sev * 0.24f
            val len = (sampleRate * durSec).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var pLow = 0.0
            var bp = 0f
            var prev = 0f
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val lowFreq = (130.0 - t * 280.0).coerceAtLeast(38.0)
                pLow += 2.0 * PI * lowFreq / sampleRate
                val thud = sin(pLow).toFloat() * exp((-t * 11.0)).toFloat() * 0.75f
                val white = rng.nextFloat() * 2f - 1f
                val hp = white - prev * 0.72f
                prev = white
                bp += (hp - bp) * (0.28f + 0.25f * sev)
                val clang = (sin(2.0 * PI * 420.0 * t) * 0.24 + sin(2.0 * PI * 980.0 * t) * 0.16).toFloat() * exp((-t * 16.0)).toFloat()
                val noiseEnv = exp((-t * (7.5 - sev * 2.5))).toFloat()
                val mix = (thud + bp * noiseEnv * 0.78f + clang) * vol
                out[i] = (mix.coerceIn(-0.96f, 0.96f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playAirBrakeHiss(heavy: Boolean = false) {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = (if (heavy) 0.48f else 0.36f) * sfxVolume
        // Realistic high-pressure pneumatic truck air-brake dump:
        // 1) Sharp brass relay-valve snap transient ("TCHK!")
        // 2) Sweeping resonant high-pressure air jet ("PSSSHHHhhh...")
        // 3) Trailing spring-brake chamber bleed & faint closing pop!
        playSamples {
            val dur = if (heavy) 0.68f else 0.44f
            val len = (sampleRate * dur).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var prev = 0f
            var lp = 0f
            var band = 0f
            var res = 0.0
            for (i in 0 until len) {
                val norm = i.toFloat() / len
                val t = i.toFloat() / sampleRate
                // Sharp snap attack into sustained decaying jet
                val snap = if (t < 0.022f) (1f - t / 0.022f) * 0.72f else 0f
                val attack = (t / 0.016f).coerceAtMost(1f)
                val jetEnv = exp((-norm * (if (heavy) 2.2 else 2.8))).toFloat() * (1f - norm * norm * 0.45f)
                val tailPop = if (norm > 0.86f && norm < 0.90f) {
                    sin(2.0 * PI * 780.0 * (norm - 0.86f) * dur).toFloat() * 0.22f
                } else 0f

                val white = rng.nextFloat() * 2f - 1f
                val hp = white - prev * (0.45f + norm * 0.32f)
                prev = white
                // Sweeping filter simulates tank pressure falling (bright 4 kHz -> warm 1.5 kHz)
                val lpCoeff = (if (heavy) 0.62f else 0.72f) - norm * 0.34f
                lp += (hp - lp) * lpCoeff.coerceIn(0.18f, 0.78f)
                band += (lp - band) * (0.28f - norm * 0.14f).coerceIn(0.08f, 0.32f)

                // High-pressure nozzle whistle resonance
                val whistleHz = (if (heavy) 2650.0 else 3200.0) - norm * 1450.0
                res += 2.0 * PI * whistleHz / sampleRate
                val whistle = sin(res).toFloat() * 0.11f * (1f - norm) * (0.65f + 0.35f * white)

                // Metallic relay valve chirp on initial pop
                val valveChirp = if (t < 0.06f) {
                    sin(2.0 * PI * (2450.0 - t * 18000.0).coerceAtLeast(880.0) * t).toFloat() * 0.22f * (1f - t / 0.06f)
                } else 0f

                val raw = ((lp * 0.65f + (lp - band) * 0.55f + whistle) * attack * jetEnv) + (hp * snap) + valveChirp + tailPop
                val sat = raw / (1f + abs(raw) * 0.42f)
                out[i] = (sat.coerceIn(-0.96f, 0.96f) * vol * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playBrakeSqueal(intensity: Float = 0.65f) {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val inten = intensity.coerceIn(0.25f, 1f)
        val vol = (0.22f * inten) * sfxVolume
        playSamples {
            val len = (sampleRate * 0.34f).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var prev = 0f
            var p1 = 0.0
            var p2 = 0.0
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val norm = i.toFloat() / len
                val env = (norm / 0.10f).coerceAtMost(1f) * ((1f - norm) / 0.25f).coerceAtMost(1f)
                val f1 = 1680.0 + sin(2.0 * PI * 7.2 * t) * 48.0 - norm * 160.0
                val f2 = 2590.0 + sin(2.0 * PI * 11.5 * t) * 64.0
                p1 += 2.0 * PI * f1 / sampleRate
                p2 += 2.0 * PI * f2 / sampleRate
                val squeal = (sin(p1) * 0.36 + sin(p2) * 0.20).toFloat()
                val white = rng.nextFloat() * 2f - 1f
                val grit = (white - prev * 0.78f) * 0.32f
                prev = white
                val mix = (squeal * (0.45f + inten * 0.55f) + grit) * env * vol
                out[i] = (mix.coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playPageTurn() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.22f * sfxVolume
        playSamples {
            val len = (sampleRate * 0.24f).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var prev = 0f
            var lp = 0f
            for (i in 0 until len) {
                val t = i.toFloat() / len
                val env = sin(PI * t).toFloat()
                val white = rng.nextFloat() * 2f - 1f
                val hp = white - prev * 0.45f
                prev = white
                lp += (hp - lp) * 0.26f
                out[i] = (lp.coerceIn(-1f, 1f) * env * vol * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playThunder() {
        if (!soundEnabled || muted || ambientVolume <= 0.01f) return
        val vol = 0.36f * ambientVolume
        playSamples {
            val len = (sampleRate * 1.45f).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var lp = 0f
            var crackLp = 0f
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val crackEnv = if (t < 0.22f) exp((-t * 14.0)).toFloat() else 0f
                val rumbleEnv = exp((-t * 1.55)).toFloat() * ((t / 0.14f).coerceAtMost(1f))
                val white = rng.nextFloat() * 2f - 1f
                lp += (white - lp) * 0.065f
                crackLp += (white - crackLp) * 0.30f
                val raw = (lp * 2.8f * rumbleEnv + crackLp * 0.65f * crackEnv) * vol
                out[i] = (raw.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playCourtesyChime() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.30f * sfxVolume
        playSamples {
            val len = (sampleRate * 0.36f).toInt()
            val out = ShortArray(len)
            val notes = doubleArrayOf(587.33, 783.99, 1046.5)
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                var s = 0.0
                notes.forEachIndexed { idx, freq ->
                    val start = idx * 0.06f
                    if (t >= start) {
                        val lt = t - start
                        val env = exp((-lt * 9.0)).toFloat()
                        s += sin(2.0 * PI * freq * lt) * env * 0.35
                    }
                }
                out[i] = (s.toFloat() * vol * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playBumpThud(strength: Float = 0.6f) {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = (0.32f * strength.coerceIn(0.2f, 1f)) * sfxVolume
        playSamples {
            val len = (sampleRate * 0.18f).toInt()
            val out = ShortArray(len)
            var p = 0.0
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val freq = 115.0 - t * 240.0
                p += 2.0 * PI * freq.coerceAtLeast(48.0) / sampleRate
                val env = exp((-t * 17.0)).toFloat()
                val body = sin(p).toFloat() * 0.72f + sin(p * 2.0).toFloat() * 0.28f
                out[i] = (body * env * vol * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playDeliveryFanfare() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.34f * sfxVolume
        playSamples {
            val len = (sampleRate * 1.05f).toInt()
            val out = ShortArray(len)
            val freqs = doubleArrayOf(392.0, 493.88, 587.33, 783.99)
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                var s = 0.0
                freqs.forEachIndexed { idx, freq ->
                    val start = idx * 0.12f
                    if (t >= start) {
                        val lt = t - start
                        val env = exp((-lt * 3.8)).toFloat()
                        s += (sin(2.0 * PI * freq * lt) + 0.3 * sin(4.0 * PI * freq * lt)) * env * 0.25
                    }
                }
                out[i] = (s.toFloat().coerceIn(-0.9f, 0.9f) * vol * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    fun playUpgradeClank() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.28f * sfxVolume
        playSamples {
            val len = (sampleRate * 0.22f).toInt()
            val out = ShortArray(len)
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val env = exp((-t * 14.0)).toFloat()
                val s = sin(2.0 * PI * 320.0 * t) * 0.4 + sin(2.0 * PI * 860.0 * t) * 0.35
                out[i] = (s.toFloat() * env * vol * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    /** Deep bronze temple / ghungroo toll echoing across haunted ghats. */
    fun playHauntedBell() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.32f * sfxVolume
        playSamples {
            val len = (sampleRate * 1.35f).toInt()
            val out = ShortArray(len)
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val env = exp((-t * 2.1)).toFloat()
                val body = sin(2.0 * PI * 293.66 * t) * 0.50 +
                    sin(2.0 * PI * 587.33 * t) * 0.26 +
                    sin(2.0 * PI * 880.0 * t) * 0.14 +
                    sin(2.0 * PI * 1244.5 * t) * 0.10
                out[i] = ((body.toFloat() * env * vol).coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    /** Eerie hollow breeze-whisper cue when crossing shadows appear in fog. */
    fun playGhostWhisper() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.28f * sfxVolume
        playSamples {
            val len = (sampleRate * 0.95f).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var bp = 0f
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val env = sin((t / 0.95f) * PI).toFloat() * exp((-t * 0.9)).toFloat()
                val white = rng.nextFloat() * 2f - 1f
                bp += (white - bp) * (0.14f + 0.08f * sin(t * 7.5).toFloat())
                val eerieTone = sin(2.0 * PI * (310.0 - t * 65.0) * t).toFloat() * 0.22f
                out[i] = (((bp * 1.35f + eerieTone) * env * vol).coerceIn(-0.9f, 0.9f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    /** Vintage CB radio crackle / static burst for haunted transmissions. */
    fun playRadioStatic() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.24f * sfxVolume
        playSamples {
            val len = (sampleRate * 0.55f).toInt()
            val out = ShortArray(len)
            val rng = Random(System.nanoTime())
            var lp = 0f
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val env = if (t < 0.05f) t / 0.05f else exp((-(t - 0.05f) * 3.8)).toFloat()
                val gate = if (sin(t * 68.0) > -0.35) 1f else 0.25f
                val white = rng.nextFloat() * 2f - 1f
                lp += (white - lp) * 0.42f
                val beep = if (t in 0.04f..0.11f) sin(2.0 * PI * 1420.0 * t).toFloat() * 0.22f else 0f
                out[i] = (((lp * gate + beep) * env * vol).coerceIn(-0.88f, 0.88f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    /** Soft two-tone alert chime when dynamic weather shifts mid-route. */
    fun playWeatherShiftChime() {
        if (!soundEnabled || muted || sfxVolume <= 0.01f) return
        val vol = 0.20f * sfxVolume
        playSamples {
            val len = (sampleRate * 0.34f).toInt()
            val out = ShortArray(len)
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val f = if (t < 0.14f) 523.25 else 659.25
                val env = exp((-t * 8.0)).toFloat()
                out[i] = ((sin(2.0 * PI * f * t).toFloat() * env * vol).coerceIn(-0.85f, 0.85f) * Short.MAX_VALUE).toInt().toShort()
            }
            out
        }
    }

    private fun createStreamTrack(): AudioTrack? {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)
        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(buildPcmFormat(sampleRate))
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            null
        }
    }

    private fun playSamples(generator: () -> ShortArray) {
        // Atomic concurrency ceiling prevents exhausting native Android AudioTrack slots
        if (activeSfxTracks.incrementAndGet() > maxConcurrentSfx) {
            activeSfxTracks.decrementAndGet()
            return
        }
        scope.launch {
            var track: AudioTrack? = null
            try {
                val samples = generator()
                if (samples.isEmpty()) return@launch
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(1024)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(buildPcmFormat(sampleRate))
                    .setBufferSizeInBytes((samples.size * 2).coerceAtLeast(minBuf))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                delay((samples.size * 1000L / sampleRate) + 90L)
            } catch (_: Throwable) {
                // Safe fallback if audio device unavailable
            } finally {
                track?.let { safeReleaseTrack(it) }
                activeSfxTracks.decrementAndGet()
            }
        }
    }

    private fun safeReleaseTrack(track: AudioTrack) {
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun buildPcmFormat(rate: Int): AudioFormat = AudioFormat.Builder()
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setSampleRate(rate)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .build()

    fun release() {
        muted = true
        ambientJob?.cancel()
        ambientJob = null
        loopTrack?.let { safeReleaseTrack(it) }
        loopTrack = null
        scope.cancel()
    }
}

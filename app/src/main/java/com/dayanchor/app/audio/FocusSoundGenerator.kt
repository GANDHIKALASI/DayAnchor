package com.dayanchor.app.audio

import com.dayanchor.app.domain.media.FocusSoundId
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin stereo 16-bit PCM synthesizer for original, license-free focus sounds.
 * Maintains phase & filter state across consecutive buffers for click-free looping.
 */
class FocusSoundGenerator(
    private val sampleRate: Int = SAMPLE_RATE,
    private val random: Random = Random(42),
) {
    private var phaseL = 0.0
    private var phaseR = 0.0
    private var phaseSub = 0.0
    private var pinkB0 = 0.0
    private var pinkB1 = 0.0
    private var pinkB2 = 0.0
    private var lpState = 0.0

    fun fillStereoBuffer(
        soundId: FocusSoundId,
        volume: Float,
        buffer: ShortArray,
    ) {
        if (soundId == FocusSoundId.NONE || volume <= 0f) {
            buffer.fill(0)
            return
        }
        val gain = volume.coerceIn(0f, 1f) * 0.35f
        val frames = buffer.size / 2
        val twoPi = 2.0 * PI

        for (i in 0 until frames) {
            val (l, r) = when (soundId) {
                FocusSoundId.NONE -> 0.0 to 0.0
                FocusSoundId.WHITE_NOISE -> {
                    val white = (random.nextDouble() * 2.0 - 1.0) * 0.45
                    lpState = lpState * 0.55 + white * 0.45
                    lpState to lpState
                }
                FocusSoundId.RAIN -> {
                    val white = random.nextDouble() * 2.0 - 1.0
                    pinkB0 = 0.997 * pinkB0 + white * 0.029
                    pinkB1 = 0.985 * pinkB1 + white * 0.032
                    pinkB2 = 0.950 * pinkB2 + white * 0.048
                    val rain = (pinkB0 + pinkB1 + pinkB2 + white * 0.02) * 0.55
                    rain to rain * 0.96
                }
                FocusSoundId.DEEP_AMBIENCE -> {
                    phaseL = (phaseL + twoPi * 110.0 / sampleRate) % twoPi
                    phaseR = (phaseR + twoPi * 164.81 / sampleRate) % twoPi
                    phaseSub = (phaseSub + twoPi * 55.0 / sampleRate) % twoPi
                    val s = (sin(phaseL) * 0.4 + sin(phaseR) * 0.25 + sin(phaseSub) * 0.35)
                    s to s
                }
                FocusSoundId.LOFI_PULSE -> {
                    phaseL = (phaseL + twoPi * 220.0 / sampleRate) % twoPi
                    phaseR = (phaseR + twoPi * 277.18 / sampleRate) % twoPi
                    phaseSub = (phaseSub + twoPi * 1.2 / sampleRate) % twoPi
                    val lfo = 0.65 + 0.35 * sin(phaseSub)
                    val warmNoise = (random.nextDouble() * 2.0 - 1.0) * 0.04
                    val s = (sin(phaseL) * 0.45 + sin(phaseR) * 0.35) * lfo + warmNoise
                    s to s
                }
                FocusSoundId.SPACE_DRIFT -> {
                    phaseL = (phaseL + twoPi * 146.83 / sampleRate) % twoPi
                    phaseR = (phaseR + twoPi * 220.0 / sampleRate) % twoPi
                    phaseSub = (phaseSub + twoPi * 0.18 / sampleRate) % twoPi
                    val shimmer = 0.6 + 0.4 * sin(phaseSub)
                    val left = sin(phaseL) * 0.45 * shimmer + sin(phaseR) * 0.25
                    val right = sin(phaseL) * 0.25 + sin(phaseR) * 0.45 * shimmer
                    left to right
                }
                FocusSoundId.BINAURAL_40HZ -> {
                    // 200 Hz left, 240 Hz right -> 40 Hz perceived binaural beat
                    phaseL = (phaseL + twoPi * 200.0 / sampleRate) % twoPi
                    phaseR = (phaseR + twoPi * 240.0 / sampleRate) % twoPi
                    (sin(phaseL) * 0.5) to (sin(phaseR) * 0.5)
                }
            }

            buffer[i * 2] = (l * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            buffer[i * 2 + 1] = (r * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    companion object {
        const val SAMPLE_RATE = 22_050
    }
}


package com.motionlab.app.physics

import com.motionlab.app.model.SpringParams
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class SpringSample(
    val timeSec: Float,
    val value: Float,
    val velocity: Float,
)

data class SpringAnalysis(
    val samples: List<SpringSample>,
    val sampled20: List<Float>,
    val settleTimeSec: Float,
    val peakOvershootPct: Float,
    val dampingRatio: Float,
    val linearCss: String,
)

data class SpringPreset(
    val name: String,
    val subtitle: String,
    val params: SpringParams,
)

object SpringEngine {

    val PRESETS = listOf(
        SpringPreset("Default (Settle)", "Balanced overshoot, no loop", SpringParams(170f, 16f, 1f, 500)),
        SpringPreset("Press", "Tactile button feedback", SpringParams(500f, 30f, 0.6f, 280)),
        SpringPreset("Swap", "Icon & label slot swaps", SpringParams(460f, 30f, 0.55f, 300)),
        SpringPreset("Panel", "Modals & sheets entrance", SpringParams(420f, 40f, 0.5f, 320)),
        SpringPreset("Layout", "Shared pill & tab glides", SpringParams(360f, 32f, 0.6f, 360)),
        SpringPreset("Mouse", "Cursor & tilt tracking", SpringParams(200f, 15f, 0.3f, 420)),
        SpringPreset("Glide", "Critically damped sliders", SpringParams(700f, 50f, 0.5f, 240)),
    )

    /**
     * Exact implementation of docs/studies/motion-dom-spring.md:
     * m * x'' = -k * (x - 1) - c * x'
     * Semi-implicit Euler at dt = 1/600 s.
     * Stops when |1 - x| < 0.002 and |x'| < 0.002 for 50 ms (30 steps), capped at 8 s.
     * Samples 20 evenly-spaced points across the settle window, forcing the last point to 1.
     */
    fun analyze(params: SpringParams): SpringAnalysis {
        val k = params.stiffness.coerceAtLeast(10f)
        val c = params.damping.coerceAtLeast(1f)
        val m = params.mass.coerceAtLeast(0.1f)

        val dt = 1f / 600f
        val maxSteps = 8 * 600
        val settleWindowSteps = 30 // 50 ms at 600 Hz

        var x = 0f
        var v = 0f
        var stillSteps = 0
        var maxX = 0f

        val raw = ArrayList<SpringSample>(600)
        raw.add(SpringSample(0f, 0f, 0f))

        var step = 1
        while (step <= maxSteps) {
            val acc = (-k * (x - 1f) - c * v) / m
            v += acc * dt
            x += v * dt
            if (x > maxX) maxX = x

            if (step % 3 == 0 || abs(1f - x) < 0.002f) {
                raw.add(SpringSample(step * dt, x, v))
            }

            if (abs(1f - x) < 0.002f && abs(v) < 0.002f) {
                stillSteps++
                if (stillSteps >= settleWindowSteps) {
                    break
                }
            } else {
                stillSteps = 0
            }
            step++
        }

        val settleSteps = (step - stillSteps).coerceAtLeast(1)
        val settleTimeSec = settleSteps * dt

        // Re-integrate cleanly or pick 20 evenly spaced points from [0..settleTimeSec]
        val sampled20 = MutableList(20) { 0f }
        // Build dense array up to settleSteps
        val dense = FloatArray(settleSteps + 1)
        var dx = 0f
        var dv = 0f
        dense[0] = 0f
        for (i in 1..settleSteps) {
            val acc = (-k * (dx - 1f) - c * dv) / m
            dv += acc * dt
            dx += dv * dt
            dense[i] = dx
        }
        for (i in 0 until 20) {
            if (i == 19) {
                sampled20[i] = 1f
            } else {
                val idx = ((i / 19f) * settleSteps).roundToInt().coerceIn(0, settleSteps)
                sampled20[i] = dense[idx]
            }
        }

        // Downsample full curve to ~120 points for crisp UI plotting & scrubbing
        val chartCount = 120
        val chartSamples = List(chartCount) { idx ->
            val tFrac = idx / (chartCount - 1f)
            val sIdx = (tFrac * settleSteps).roundToInt().coerceIn(0, settleSteps)
            val sampleTime = sIdx * dt
            val valAt = dense[sIdx]
            val prevVal = dense[(sIdx - 1).coerceAtLeast(0)]
            SpringSample(sampleTime, valAt, (valAt - prevVal) / dt)
        }

        val dampingRatio = c / (2f * sqrt(k * m))
        val overshootPct = ((maxX - 1f).coerceAtLeast(0f)) * 100f
        val linearCss = sampled20.joinToString(
            prefix = "linear(",
            postfix = ")",
            separator = ", "
        ) { value ->
            val rounded = (value * 1000f).roundToInt() / 1000f
            if (rounded == 0f) "0" else if (rounded == 1f) "1" else rounded.toString()
        }

        return SpringAnalysis(
            samples = chartSamples,
            sampled20 = sampled20,
            settleTimeSec = settleTimeSec,
            peakOvershootPct = overshootPct,
            dampingRatio = dampingRatio,
            linearCss = linearCss,
        )
    }

    /** Interpolates the precomputed spring trajectory at normalized progress t in [0, 1]. */
    fun evaluateAt(analysis: SpringAnalysis, progress: Float): Float {
        val clamped = progress.coerceIn(0f, 1f)
        if (analysis.samples.isEmpty()) return clamped
        val fIdx = clamped * (analysis.samples.size - 1)
        val lo = fIdx.toInt().coerceIn(0, analysis.samples.lastIndex)
        val hi = (lo + 1).coerceIn(0, analysis.samples.lastIndex)
        val frac = fIdx - lo
        return analysis.samples[lo].value * (1f - frac) + analysis.samples[hi].value * frac
    }
}

package com.motionlab.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.motionlab.app.physics.SpringAnalysis
import java.util.Locale

@Composable
fun SpringCurveChart(
    analysis: SpringAnalysis,
    modifier: Modifier = Modifier,
    scrubProgress: Float? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val gridColor = MaterialTheme.colorScheme.outline
    val targetLineColor = MaterialTheme.colorScheme.secondary
    val overshootColor = MaterialTheme.colorScheme.tertiary
    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(surfaceBg)
            .border(1.dp, gridColor, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetricPill(
                label = "SETTLE",
                value = String.format(Locale.US, "%.2fs", analysis.settleTimeSec),
                color = accentColor,
            )
            MetricPill(
                label = "DAMPING ζ",
                value = String.format(Locale.US, "%.2f", analysis.dampingRatio),
                color = targetLineColor,
            )
            MetricPill(
                label = "OVERSHOOT",
                value = String.format(Locale.US, "%.1f%%", analysis.peakOvershootPct),
                color = if (analysis.peakOvershootPct > 0.5f) overshootColor else labelMuted,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            val w = size.width
            val h = size.height
            val samples = analysis.samples
            if (samples.size < 2 || w <= 0f || h <= 0f) return@Canvas

            val maxVal = (samples.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1.15f)
            val minVal = (samples.minOfOrNull { it.value } ?: 0f).coerceAtMost(0f)
            val range = (maxVal - minVal).coerceAtLeast(1f)

            fun yFor(v: Float): Float = h - ((v - minVal) / range) * h

            // Baseline (0.0) & Target (1.0) dashed guides
            val yZero = yFor(0f)
            val yOne = yFor(1f)
            drawLine(
                color = gridColor.copy(alpha = 0.7f),
                start = Offset(0f, yZero),
                end = Offset(w, yZero),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = targetLineColor.copy(alpha = 0.75f),
                start = Offset(0f, yOne),
                end = Offset(w, yOne),
                strokeWidth = 1.3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            )

            // Build curve path + fill under curve to 0
            val curvePath = Path()
            val fillPath = Path()
            samples.forEachIndexed { idx, s ->
                val x = (idx / (samples.size - 1f)) * w
                val y = yFor(s.value)
                if (idx == 0) {
                    curvePath.moveTo(x, y)
                    fillPath.moveTo(x, yZero)
                    fillPath.lineTo(x, y)
                } else {
                    curvePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, yZero)
            fillPath.close()

            drawPath(
                path = fillPath,
                color = accentColor.copy(alpha = 0.14f),
            )
            drawPath(
                path = curvePath,
                color = accentColor,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // 20 sampled linear() nodes
            analysis.sampled20.forEachIndexed { idx, value ->
                val x = (idx / 19f) * w
                val y = yFor(value)
                drawCircle(
                    color = if (value > 1.005f) overshootColor else accentColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(x, y),
                )
            }

            // Optional playhead scrubber
            if (scrubProgress != null) {
                val p = scrubProgress.coerceIn(0f, 1f)
                val sx = p * w
                val fIdx = p * (samples.size - 1)
                val lo = fIdx.toInt().coerceIn(0, samples.lastIndex)
                val hi = (lo + 1).coerceIn(0, samples.lastIndex)
                val frac = fIdx - lo
                val valAt = samples[lo].value * (1f - frac) + samples[hi].value * frac
                val sy = yFor(valAt)

                drawLine(
                    color = overshootColor.copy(alpha = 0.7f),
                    start = Offset(sx, 0f),
                    end = Offset(sx, h),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawCircle(
                    color = overshootColor,
                    radius = 5.dp.toPx(),
                    center = Offset(sx, sy),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "t = 0",
                style = MaterialTheme.typography.labelSmall,
                color = labelMuted,
            )
            Text(
                text = "20-point linear() keyframes",
                style = MaterialTheme.typography.labelSmall,
                color = labelMuted,
            )
            Text(
                text = String.format(Locale.US, "%.2fs", analysis.settleTimeSec),
                style = MaterialTheme.typography.labelSmall,
                color = labelMuted,
            )
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.13f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = color,
            )
        }
    }
}

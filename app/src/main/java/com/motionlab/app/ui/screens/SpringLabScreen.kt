package com.motionlab.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motionlab.app.R
import com.motionlab.app.model.SpringParams
import com.motionlab.app.physics.SpringEngine
import com.motionlab.app.ui.components.SpringCurveChart
import com.motionlab.app.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SpringLabScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var params by remember { mutableStateOf(SpringParams()) }
    val analysis = remember(params) { SpringEngine.analyze(params) }
    var replayTick by remember { mutableIntStateOf(0) }
    var scrubProgress by remember { mutableStateOf<Float?>(null) }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(replayTick, params) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = (analysis.settleTimeSec * 1000f).roundToInt().coerceIn(250, 2600),
                easing = LinearEasing,
            )
        )
    }

    val t = scrubProgress ?: animProgress.value
    val springPos = SpringEngine.evaluateAt(analysis, t)
    val easeOutPos = FastOutSlowInEasing.transform(t)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(stringResource(R.string.spring_lab_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(R.string.spring_lab_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.toggle_theme_cd),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpringEngine.PRESETS.forEach { preset ->
                    FilterChip(
                        selected = params.stiffness == preset.params.stiffness && params.damping == preset.params.damping,
                        onClick = {
                            params = preset.params
                            scrubProgress = null
                            replayTick++
                        },
                        label = { Text(preset.name) },
                        modifier = Modifier.testTag("spring_preset_${preset.name.lowercase().replace(" ", "_")}"),
                    )
                }
            }

            SpringCurveChart(
                analysis = analysis,
                scrubProgress = scrubProgress ?: animProgress.value,
            )

            // Side-by-side Live Spring vs Cubic Ease Comparison Track
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Live Comparison Track", style = MaterialTheme.typography.titleSmall)
                        Button(
                            onClick = {
                                scrubProgress = null
                                replayTick++
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("spring_lab_replay_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Replay")
                        }
                    }

                    ComparisonTrackRow(
                        label = "Damped Spring",
                        normalizedValue = springPos,
                        dotColor = MaterialTheme.colorScheme.primary,
                    )
                    ComparisonTrackRow(
                        label = "FastOutSlowIn",
                        normalizedValue = easeOutPos,
                        dotColor = MaterialTheme.colorScheme.secondary,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Scrub", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = t,
                            onValueChange = { scrubProgress = it },
                            modifier = Modifier.weight(1f).testTag("spring_lab_scrub_slider"),
                        )
                        if (scrubProgress != null) {
                            OutlinedButton(
                                onClick = {
                                    scrubProgress = null
                                    replayTick++
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Live")
                            }
                        }
                    }
                }
            }

            // Parameter Sliders
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpringParamSlider(
                        label = "Stiffness (k)",
                        valueText = "${params.stiffness.roundToInt()}",
                        value = params.stiffness,
                        range = 50f..800f,
                        onValueChange = { params = params.copy(stiffness = it) },
                    )
                    SpringParamSlider(
                        label = "Damping (c)",
                        valueText = "${params.damping.roundToInt()}",
                        value = params.damping,
                        range = 5f..70f,
                        onValueChange = { params = params.copy(damping = it) },
                    )
                    SpringParamSlider(
                        label = "Mass (m)",
                        valueText = String.format(Locale.US, "%.2f", params.mass),
                        value = params.mass,
                        range = 0.2f..2.5f,
                        onValueChange = { params = params.copy(mass = it) },
                    )
                }
            }

            // CSS linear() Output Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Emitted CSS linear()", style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "Motion Lab linear()",
                                        "--ml-spring: ${analysis.linearCss};",
                                    )
                                )
                                Toast.makeText(context, context.getString(R.string.copied_toast), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.height(48.dp).testTag("spring_lab_copy_css"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = "--ml-spring: ${analysis.linearCss};",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ComparisonTrackRow(
    label: String,
    normalizedValue: Float,
    dotColor: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = String.format(Locale.US, "x = %.3f", normalizedValue),
                style = MaterialTheme.typography.labelSmall,
                color = dotColor,
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val dotSize = 26.dp
            // Target marker at x = 1.0 (82% of track width so overshoot past 1.0 is visibly clear)
            val targetOffset = (maxWidth - dotSize) * 0.82f
            Box(
                modifier = Modifier
                    .offset(x = targetOffset + dotSize / 2)
                    .width(2.dp)
                    .height(22.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
            val ballOffset = (maxWidth - dotSize) * (0.82f * normalizedValue).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .offset(x = ballOffset)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

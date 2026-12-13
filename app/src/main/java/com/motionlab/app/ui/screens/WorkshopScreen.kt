package com.motionlab.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.motionlab.app.R
import com.motionlab.app.model.BlockTokens
import com.motionlab.app.model.CatalogItem
import com.motionlab.app.model.SpringParams
import com.motionlab.app.physics.SpringEngine
import com.motionlab.app.ui.components.SpringCurveChart
import com.motionlab.app.ui.components.TrueOneToOneStage
import com.motionlab.app.ui.demos.WorkshopDemoHost
import com.motionlab.app.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private fun copyTextWithToast(context: Context, label: String, text: String, toastMessage: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkshopScreen(
    item: CatalogItem,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onAddToStudio: (CatalogItem) -> Unit,
    loadSource: suspend (CatalogItem) -> String,
    loadThumbnail: suspend (String) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var springParams by remember(item.id) { mutableStateOf(SpringParams()) }
    val analysis = remember(springParams) { SpringEngine.analyze(springParams) }

    var isAutoPlaying by remember(item.id) { mutableStateOf(false) }
    var speedMultiplier by remember(item.id) { mutableFloatStateOf(1f) }
    var autoplayTick by remember(item.id) { mutableIntStateOf(0) }
    var scrubProgress by remember(item.id) { mutableStateOf<Float?>(null) }
    var selectedTab by remember(item.id) { mutableIntStateOf(0) }

    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.thumbnailAssetPath) {
        value = item.thumbnailAssetPath?.let { loadThumbnail(it) }
    }
    val sourceText by produceState(initialValue = "// Loading source…", key1 = item.id) {
        value = loadSource(item)
    }

    LaunchedEffect(isAutoPlaying, speedMultiplier, item.id) {
        while (isAutoPlaying) {
            delay((1200f / speedMultiplier).toLong().coerceAtLeast(320L))
            autoplayTick++
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("workshop_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_cd),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.brand.displayName} · ${item.demoKind.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        onAddToStudio(item)
                        Toast.makeText(context, context.getString(R.string.workshop_added_toast), Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("workshop_add_studio_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Studio")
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
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // True 1:1 Stage
            TrueOneToOneStage(frameWidthDp = item.frameWidthDp) {
                WorkshopDemoHost(
                    item = item,
                    springParams = springParams,
                    tokens = BlockTokens(
                        bgHex = if (isDarkTheme) "#141418" else "#FFFFFF",
                        fgHex = if (isDarkTheme) "#F4F4F5" else "#141418",
                        mutedHex = if (isDarkTheme) "#94949F" else "#636370",
                        accentHex = if (isDarkTheme) "#8B6EFF" else "#5B3DF5",
                    ),
                    scrubProgress = scrubProgress,
                    autoplayTick = autoplayTick,
                    thumbnailBitmap = thumbBitmap,
                )
            }

            // Playback Transport & Scrubber
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    scrubProgress = null
                                    isAutoPlaying = !isAutoPlaying
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("workshop_play_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isAutoPlaying) "Pause autoplay" else "Play demo",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }

                            IconButton(
                                onClick = {
                                    isAutoPlaying = false
                                    scrubProgress = ((scrubProgress ?: 0.5f) - 0.05f).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Step backward")
                            }
                            IconButton(
                                onClick = {
                                    isAutoPlaying = false
                                    scrubProgress = ((scrubProgress ?: 0f) + 0.05f).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Step forward")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0.5f to "0.5x", 1f to "1x", 2f to "2x").forEach { (spd, label) ->
                                FilterChip(
                                    selected = speedMultiplier == spd,
                                    onClick = { speedMultiplier = spd },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (scrubProgress == null) "LIVE" else "${((scrubProgress ?: 0f) * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Slider(
                            value = scrubProgress ?: 0f,
                            onValueChange = {
                                isAutoPlaying = false
                                scrubProgress = it
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workshop_scrub_slider"),
                        )
                        if (scrubProgress != null) {
                            OutlinedButton(
                                onClick = { scrubProgress = null },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Live")
                            }
                        }
                    }
                }
            }

            // Tabs: Physics | Source | Spec
            val tabs = listOf("Physics", "Source", "Spec")
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title) },
                        modifier = Modifier.testTag("workshop_tab_${title.lowercase()}"),
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    SpringCurveChart(
                        analysis = analysis,
                        scrubProgress = scrubProgress,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SpringEngine.PRESETS.forEach { preset ->
                            FilterChip(
                                selected = springParams.stiffness == preset.params.stiffness &&
                                    springParams.damping == preset.params.damping,
                                onClick = { springParams = preset.params },
                                label = { Text(preset.name) },
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpringParamSlider(
                                label = "Stiffness (k)",
                                valueText = "${springParams.stiffness.roundToInt()}",
                                value = springParams.stiffness,
                                range = 50f..800f,
                                onValueChange = { springParams = springParams.copy(stiffness = it) },
                            )
                            SpringParamSlider(
                                label = "Damping (c)",
                                valueText = "${springParams.damping.roundToInt()}",
                                value = springParams.damping,
                                range = 5f..70f,
                                onValueChange = { springParams = springParams.copy(damping = it) },
                            )
                            SpringParamSlider(
                                label = "Mass (m)",
                                valueText = String.format(Locale.US, "%.2f", springParams.mass),
                                value = springParams.mass,
                                range = 0.2f..2.5f,
                                onValueChange = { springParams = springParams.copy(mass = it) },
                            )

                            Button(
                                onClick = {
                                    copyTextWithToast(
                                        context,
                                        "Spring CSS linear()",
                                        "transition-timing-function: ${analysis.linearCss};",
                                        context.getString(R.string.copied_toast),
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("workshop_copy_linear_css"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Copy CSS linear()")
                            }
                        }
                    }
                }

                1 -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        copyTextWithToast(
                                            context,
                                            "${item.name} source",
                                            sourceText,
                                            context.getString(R.string.copied_toast),
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("workshop_copy_source"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Source")
                                }
                                OutlinedButton(
                                    onClick = {
                                        copyTextWithToast(
                                            context,
                                            "Install command",
                                            item.installCommand,
                                            context.getString(R.string.copied_toast),
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text("Copy CLI")
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = sourceText,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(item.description, style = MaterialTheme.typography.bodyMedium)

                            SpecField("CLI Install", item.installCommand)
                            SpecField("Author", item.author)
                            SpecField("Declared 1:1 Width", "${item.frameWidthDp}dp")

                            if (item.dependencies.isNotEmpty()) {
                                Text("Dependencies", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    item.dependencies.forEach { dep ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                text = dep,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (item.registryDependencies.isNotEmpty()) {
                                Text("Registry Dependencies", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    item.registryDependencies.forEach { dep ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = dep,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            val brief = remember(item.id, springParams) {
                                """
                                # ${item.title} (${item.brand.displayName})
                                - Width: ${item.frameWidthDp}dp (True 1:1)
                                - Spring: k=${springParams.stiffness.toInt()}, c=${springParams.damping.toInt()}, m=${springParams.mass}
                                - linear(): ${analysis.linearCss}
                                - Install: `${item.installCommand}`
                                """.trimIndent()
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        copyTextWithToast(
                                            context,
                                            "Rebuild Brief",
                                            brief,
                                            context.getString(R.string.copied_toast),
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Copy Brief")
                                }
                                val docs = item.docsUrl
                                if (!docs.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(docs)))
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Text("Docs")
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun SpringParamSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}

@Composable
private fun SpecField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

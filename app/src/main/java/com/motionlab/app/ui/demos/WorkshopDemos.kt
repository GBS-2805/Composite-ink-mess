package com.motionlab.app.ui.demos

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motionlab.app.model.BlockTokens
import com.motionlab.app.model.CatalogItem
import com.motionlab.app.model.DemoKind
import com.motionlab.app.model.SpringParams
import com.motionlab.app.physics.SpringEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

fun parseHexColor(hex: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)

@Composable
fun WorkshopDemoHost(
    item: CatalogItem,
    springParams: SpringParams,
    tokens: BlockTokens,
    scrubProgress: Float?, // null = interactive live mode; 0..1 = scrubbed frame
    autoplayTick: Int,
    thumbnailBitmap: Bitmap?,
    customTitle: String? = null,
    customDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val accentColor = parseHexColor(tokens.accentHex, MaterialTheme.colorScheme.primary)
    val cardBg = parseHexColor(tokens.bgHex, MaterialTheme.colorScheme.surfaceVariant)
    val cardFg = parseHexColor(tokens.fgHex, MaterialTheme.colorScheme.onSurface)
    val cardMuted = parseHexColor(tokens.mutedHex, MaterialTheme.colorScheme.onSurfaceVariant)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (item.demoKind) {
            DemoKind.LIKE_BURST -> LikeBurstDemo(
                springParams = springParams,
                accentColor = accentColor,
                scrubProgress = scrubProgress,
                autoplayTick = autoplayTick,
            )
            DemoKind.ADAPTIVE_STEPPER -> AdaptiveStepperDemo(
                springParams = springParams,
                accentColor = accentColor,
                scrubProgress = scrubProgress,
                autoplayTick = autoplayTick,
            )
            DemoKind.TABS_GLIDE -> TabsGlideDemo(
                springParams = springParams,
                accentColor = accentColor,
                autoplayTick = autoplayTick,
            )
            DemoKind.SLIDE_CONFIRM -> SlideConfirmDemo(
                springParams = springParams,
                accentColor = accentColor,
                scrubProgress = scrubProgress,
            )
            DemoKind.LIQUID_TOGGLE -> LiquidToggleDemo(
                springParams = springParams,
                accentColor = accentColor,
                autoplayTick = autoplayTick,
            )
            DemoKind.WAKE_SLIDER -> WakeSliderDemo(
                accentColor = accentColor,
                scrubProgress = scrubProgress,
            )
            DemoKind.CHECKLIST_STRIKE -> ChecklistStrikeDemo(
                accentColor = accentColor,
                autoplayTick = autoplayTick,
            )
            DemoKind.BLUR_SPLIT_TEXT -> KineticTextDemo(
                title = customTitle ?: item.title,
                springParams = springParams,
                accentColor = accentColor,
                scrubProgress = scrubProgress,
                autoplayTick = autoplayTick,
            )
            DemoKind.MAGNIFYING_DOCK -> MagnifyingDockDemo(
                accentColor = accentColor,
                scrubProgress = scrubProgress,
            )
            DemoKind.TILT_CARD -> TiltCardDemo(
                title = customTitle ?: item.title,
                accentColor = accentColor,
                scrubProgress = scrubProgress,
            )
            DemoKind.STATS_GRID -> StatsGridDemo()
            DemoKind.LOGIN_FORM -> LoginFormDemo(accentColor = accentColor)
            DemoKind.TIMELINE_SCRUB -> TimelineScrubDemo(accentColor = accentColor, scrubProgress = scrubProgress)
            DemoKind.COMMAND_PALETTE -> CommandPaletteDemo(accentColor = accentColor)
            DemoKind.PULL_REFRESH -> PullRefreshDemo(
                springParams = springParams,
                accentColor = accentColor,
                scrubProgress = scrubProgress,
            )
            DemoKind.THUMB_INSPECTOR -> ThumbnailInspectorDemo(
                item = item,
                thumbnailBitmap = thumbnailBitmap,
                springParams = springParams,
                cardBg = cardBg,
                cardFg = cardFg,
                cardMuted = cardMuted,
                accentColor = accentColor,
                radiusDp = tokens.radiusDp,
                scrubProgress = scrubProgress,
                autoplayTick = autoplayTick,
                customTitle = customTitle,
                customDescription = customDescription,
            )
        }
    }
}

/* 1. Bencho Like Burst + Odometer Roll */
@Composable
private fun LikeBurstDemo(
    springParams: SpringParams,
    accentColor: Color,
    scrubProgress: Float?,
    autoplayTick: Int,
) {
    var liked by remember { mutableStateOf(false) }
    var fireworkMode by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(autoplayTick) {
        if (autoplayTick > 0) {
            liked = !liked
            if (liked) {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(1f, tween(durationMillis = 720))
            } else {
                burstProgress.snapTo(0f)
            }
        }
    }

    val p = scrubProgress ?: if (liked) burstProgress.value else 0f
    val showLiked = if (scrubProgress != null) scrubProgress > 0.1f else liked
    val count = 1299 + (if (showLiked) 1 else 0)
    val confettiColors = listOf(
        Color(0xFFF48EA7), Color(0xFFCC8EF5), Color(0xFF8CE8C3),
        Color(0xFF91D2FA), Color(0xFFF5A524), Color(0xFFE5484D), Color(0xFF9FC7FA)
    )
    val scope = rememberCoroutineScope()
    val heartColor = if (showLiked) Color(0xFFE5484D) else MaterialTheme.colorScheme.onSurface

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 4.dp,
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                    liked = !liked
                    if (liked) {
                        scope.launch {
                            burstProgress.snapTo(0f)
                            burstProgress.animateTo(1f, tween(760))
                        }
                    } else {
                        scope.launch { burstProgress.snapTo(0f) }
                    }
                }
                .testTag("demo_like_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (p > 0f && p < 1f) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            if (!fireworkMode) {
                                // Bloom ring hollowing out
                                val ringRadius = 18.dp.toPx() * (0.2f + 0.9f * p)
                                val strokeW = (14.dp.toPx() * (1f - p)).coerceAtLeast(0.5f)
                                drawCircle(
                                    color = Color(0xFFCC8EF5).copy(alpha = (1f - p).coerceIn(0f, 1f)),
                                    radius = ringRadius,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = strokeW),
                                )
                                // 7 pairs of confetti spokes
                                for (k in 0 until 7) {
                                    val angle = (k * (360f / 7f) - 90f) * (PI / 180.0)
                                    val dist = 12.dp.toPx() + 20.dp.toPx() * p
                                    val px = cx + (cos(angle) * dist).toFloat()
                                    val py = cy + (sin(angle) * dist).toFloat()
                                    val r = (3.5.dp.toPx() * (1f - p * 0.85f)).coerceAtLeast(0.5f)
                                    drawCircle(confettiColors[k], radius = r, center = Offset(px, py))
                                }
                            } else {
                                // Firework arc particles
                                for (k in 0 until 12) {
                                    val angle = -PI / 2.0 + (k / 11.0 - 0.5) * PI * 1.25
                                    val speed = 26.dp.toPx()
                                    val px = cx + (cos(angle) * speed * p).toFloat()
                                    val py = cy + (sin(angle) * speed * p + 22.dp.toPx() * p * p).toFloat()
                                    drawCircle(
                                        color = confettiColors[k % confettiColors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                                        radius = 2.5.dp.toPx(),
                                        center = Offset(px, py),
                                    )
                                }
                            }
                        }
                    }

                    val heartScale = when {
                        !showLiked -> 1f
                        p < 0.28f -> 0.1f + (p / 0.28f) * 0.4f
                        p < 0.62f -> 1.28f
                        else -> 1f
                    }
                    val animScale by animateFloatAsState(
                        targetValue = heartScale,
                        animationSpec = spring(
                            dampingRatio = (springParams.damping / (2f * kotlin.math.sqrt(springParams.stiffness * springParams.mass))).coerceIn(0.2f, 1.2f),
                            stiffness = springParams.stiffness,
                        ),
                        label = "heartScale"
                    )

                    Icon(
                        imageVector = if (showLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = heartColor,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(animScale),
                    )
                }

                // Per-digit odometer roll
                val text = "%,d".format(count)
                Row {
                    text.forEachIndexed { idx, ch ->
                        if (ch == ',') {
                            Text(",", style = MaterialTheme.typography.titleMedium)
                        } else {
                            AnimatedContent(
                                targetState = ch,
                                transitionSpec = {
                                    val delayMs = ((text.length - 1 - idx) * 35).coerceAtLeast(0)
                                    (slideInVertically(tween(340, delayMs)) { if (showLiked) it else -it } + fadeIn(tween(260, delayMs)))
                                        .togetherWith(
                                            slideOutVertically(tween(340, delayMs)) { if (showLiked) -it else it } + fadeOut(tween(200, delayMs))
                                        )
                                },
                                label = "digit_$idx"
                            ) { digit ->
                                Text(
                                    text = digit.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { fireworkMode = !fireworkMode },
                modifier = Modifier.testTag("demo_like_mode"),
            ) {
                Text(if (fireworkMode) "Mode: Firework" else "Mode: Bloom", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/* 2. Adaptive Stepper */
@Composable
private fun AdaptiveStepperDemo(
    springParams: SpringParams,
    accentColor: Color,
    scrubProgress: Float?,
    autoplayTick: Int,
) {
    var value by remember { mutableIntStateOf(2) }
    val min = 0
    val max = 5

    LaunchedEffect(autoplayTick) {
        if (autoplayTick > 0) {
            value = if (value >= max) min else value + 1
        }
    }

    val effective = if (scrubProgress != null) (scrubProgress * max).roundToInt().coerceIn(min, max) else value
    val pillWidth by animateDpAsState(
        targetValue = if (effective == min || effective == max) 136.dp else 164.dp,
        animationSpec = spring(stiffness = springParams.stiffness, dampingRatio = 0.72f),
        label = "stepperWidth"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .width(pillWidth)
            .height(54.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { if (value > min) value-- },
                enabled = effective > min,
                modifier = Modifier.size(48.dp).testTag("demo_stepper_dec"),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrement")
            }

            AnimatedContent(
                targetState = effective,
                transitionSpec = {
                    (slideInVertically { if (targetState > initialState) it else -it } + fadeIn())
                        .togetherWith(slideOutVertically { if (targetState > initialState) -it else it } + fadeOut())
                },
                label = "stepperDigit"
            ) { num ->
                Text(
                    text = "$num",
                    style = MaterialTheme.typography.titleLarge,
                    color = accentColor,
                )
            }

            IconButton(
                onClick = { if (value < max) value++ },
                enabled = effective < max,
                modifier = Modifier.size(48.dp).testTag("demo_stepper_inc"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increment")
            }
        }
    }
}

/* 3. Spring Pill Tabs */
@Composable
private fun TabsGlideDemo(
    springParams: SpringParams,
    accentColor: Color,
    autoplayTick: Int,
) {
    val tabs = listOf("Overview", "Physics", "Code", "Tokens")
    var selected by remember { mutableIntStateOf(0) }
    var underlineVariant by remember { mutableStateOf(false) }

    LaunchedEffect(autoplayTick) {
        if (autoplayTick > 0) {
            selected = (selected + 1) % tabs.size
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(if (underlineVariant) 10.dp else 999.dp))
                .background(if (underlineVariant) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = if (underlineVariant) Color.Transparent else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selected,
                animationSpec = spring(stiffness = springParams.stiffness, dampingRatio = 0.85f),
                label = "tabIndicator"
            )

            if (!underlineVariant) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor)
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(3.dp)
                        .background(accentColor, RoundedCornerShape(2.dp))
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    val active = index == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selected = index }
                            .testTag("demo_tab_$index"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active && !underlineVariant) Color.White
                            else if (active) accentColor
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        OutlinedButton(onClick = { underlineVariant = !underlineVariant }) {
            Text(if (underlineVariant) "Variant: Underline" else "Variant: Pill Glide")
        }
    }
}

/* 4. Slide to Confirm */
@Composable
private fun SlideConfirmDemo(
    springParams: SpringParams,
    accentColor: Color,
    scrubProgress: Float?,
) {
    val trackWidthDp = 280.dp
    val thumbSizeDp = 48.dp
    val maxOffsetPx = with(LocalDensity.current) { (trackWidthDp - thumbSizeDp - 8.dp).toPx() }
    var dragPx by remember { mutableFloatStateOf(0f) }
    var confirmed by remember { mutableStateOf(false) }

    val targetPx = when {
        scrubProgress != null -> scrubProgress * maxOffsetPx
        confirmed -> maxOffsetPx
        else -> dragPx
    }

    val animatedPx by animateFloatAsState(
        targetValue = targetPx,
        animationSpec = spring(stiffness = springParams.stiffness, dampingRatio = 0.78f),
        label = "slideConfirm"
    )

    val isDone = confirmed || (scrubProgress != null && scrubProgress > 0.8f)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .width(trackWidthDp)
                .height(56.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                .padding(4.dp)
                .pointerInput(maxOffsetPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragPx > maxOffsetPx * 0.72f) {
                                confirmed = true
                                dragPx = maxOffsetPx
                            } else {
                                confirmed = false
                                dragPx = 0f
                            }
                        },
                        onHorizontalDrag = { _, delta ->
                            if (!confirmed) {
                                dragPx = (dragPx + delta).coerceIn(0f, maxOffsetPx)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = if (isDone) "Confirmed!" else "Slide to confirm →",
                style = MaterialTheme.typography.labelLarge,
                color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).alpha(if (isDone) 1f else (1f - (animatedPx / maxOffsetPx)).coerceIn(0.25f, 1f)),
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedPx.roundToInt(), 0) }
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(if (isDone) Color.White else accentColor)
                    .clickable {
                        confirmed = !confirmed
                        dragPx = if (confirmed) maxOffsetPx else 0f
                    }
                    .testTag("demo_slide_confirm"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Confirm handle",
                    tint = if (isDone) MaterialTheme.colorScheme.secondary else Color.White,
                )
            }
        }

        if (confirmed) {
            OutlinedButton(onClick = { confirmed = false; dragPx = 0f }) {
                Text("Reset slider")
            }
        }
    }
}

/* 5. Liquid Droplet Toggle */
@Composable
private fun LiquidToggleDemo(
    springParams: SpringParams,
    accentColor: Color,
    autoplayTick: Int,
) {
    var checked by remember { mutableStateOf(false) }

    LaunchedEffect(autoplayTick) {
        if (autoplayTick > 0) checked = !checked
    }

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(stiffness = springParams.stiffness * 1.4f, dampingRatio = 0.65f),
        label = "liqToggle"
    )

    // Mid-flight stretch peaks at progress = 0.5
    val stretch = 1f + 0.55f * sin(progress * PI).toFloat()

    Box(
        modifier = Modifier
            .width(92.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) accentColor else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
            .clickable { checked = !checked }
            .padding(5.dp)
            .testTag("demo_liquid_toggle"),
        contentAlignment = Alignment.CenterStart,
    ) {
        val travelDp = 42.dp * progress
        Box(
            modifier = Modifier
                .offset(x = travelDp)
                .width(40.dp * stretch)
                .height(40.dp / (1f + (stretch - 1f) * 0.28f))
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White)
        )
    }
}

/* 6. Wake Impulse Slider */
@Composable
private fun WakeSliderDemo(
    accentColor: Color,
    scrubProgress: Float?,
) {
    var cursorFrac by remember { mutableFloatStateOf(0.45f) }
    val activeFrac = scrubProgress ?: cursorFrac
    val barCount = 26

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "${(activeFrac * 100).roundToInt()}%",
            style = MaterialTheme.typography.titleLarge,
            color = accentColor,
        )

        Box(
            modifier = Modifier
                .width(300.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        cursorFrac = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("demo_wake_slider"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in 0 until barCount) {
                    val barPos = i / (barCount - 1f)
                    val dist = abs(barPos - activeFrac)
                    val wake = exp(-(dist * dist) / 0.015f)
                    val targetH by animateDpAsState(
                        targetValue = (16f + 36f * wake).dp,
                        animationSpec = spring(stiffness = 480f, dampingRatio = 0.55f),
                        label = "wakeBar_$i"
                    )
                    val filled = barPos <= activeFrac
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(targetH)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (filled || wake > 0.35f) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                }
            }
        }
        Text("Drag horizontally across bars", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* 7. Checklist Strike-Through */
@Composable
private fun ChecklistStrikeDemo(
    accentColor: Color,
    autoplayTick: Int,
) {
    val tasks = remember {
        mutableStateListOf(
            "Sample damped spring at 600 Hz" to true,
            "Verify 1:1 stage scroll reachability" to false,
            "Emit CSS linear() & block.json" to false,
        )
    }

    LaunchedEffect(autoplayTick) {
        if (autoplayTick > 0) {
            val idx = autoplayTick % tasks.size
            tasks[idx] = tasks[idx].first to !tasks[idx].second
        }
    }

    Column(
        modifier = Modifier
            .width(320.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tasks.forEachIndexed { idx, (label, done) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { tasks[idx] = label to !done }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("demo_check_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val fillAlpha by animateFloatAsState(if (done) 1f else 0f, label = "chk_$idx")
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = fillAlpha))
                        .border(1.5.dp, if (done) accentColor else MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/* 8. Kinetic Typography (BlurText / SplitText / ShinyText) */
@Composable
private fun KineticTextDemo(
    title: String,
    springParams: SpringParams,
    accentColor: Color,
    scrubProgress: Float?,
    autoplayTick: Int,
) {
    var cycle by remember { mutableIntStateOf(0) }
    LaunchedEffect(autoplayTick) {
        if (autoplayTick > 0) cycle++
    }

    val words = remember(title) { "$title · Kinetic Motion".split(" ") }
    val prog = remember { Animatable(0f) }

    LaunchedEffect(cycle) {
        prog.snapTo(0f)
        prog.animateTo(1f, tween(durationMillis = 1200))
    }

    val effective = scrubProgress ?: prog.value

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.clickable { cycle++ }.padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            words.forEachIndexed { idx, word ->
                val start = idx * 0.14f
                val localT = ((effective - start) / 0.45f).coerceIn(0f, 1f)
                val eased by animateFloatAsState(
                    targetValue = localT,
                    animationSpec = spring(stiffness = springParams.stiffness, dampingRatio = 0.7f),
                    label = "word_$idx"
                )
                Text(
                    text = word,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (idx == words.lastIndex) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.graphicsLayer {
                        alpha = eased
                        translationY = (1f - eased) * 28f
                        scaleX = 0.85f + 0.15f * eased
                        scaleY = 0.85f + 0.15f * eased
                    },
                )
            }
        }
        Text("Tap headline to replay stagger", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* 9. Magnifying Dock */
@Composable
private fun MagnifyingDockDemo(
    accentColor: Color,
    scrubProgress: Float?,
) {
    val icons = listOf(
        Icons.Rounded.Home to "Home",
        Icons.Rounded.Search to "Search",
        Icons.Rounded.Folder to "Files",
        Icons.Rounded.Terminal to "CLI",
        Icons.Rounded.MusicNote to "Audio",
        Icons.Rounded.Settings to "Prefs",
    )
    var pointerFrac by remember { mutableFloatStateOf(0.4f) }
    var bouncingIndex by remember { mutableIntStateOf(-1) }
    val activeFrac = scrubProgress ?: pointerFrac

    LaunchedEffect(bouncingIndex) {
        if (bouncingIndex >= 0) {
            delay(360)
            bouncingIndex = -1
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .width(340.dp)
                .height(82.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        pointerFrac = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                },
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icons.forEachIndexed { idx, (vec, desc) ->
                    val pos = idx / (icons.size - 1f)
                    val reach = (abs(pos - activeFrac) / 0.38f).coerceIn(0f, 1f)
                    val mag = 1f + 0.45f * cos(reach * PI / 2f).toFloat().let { it * it }
                    val animScale by animateFloatAsState(
                        targetValue = mag,
                        animationSpec = spring(stiffness = 280f, dampingRatio = 0.65f),
                        label = "dock_$idx"
                    )
                    val lift by animateDpAsState(
                        targetValue = if (bouncingIndex == idx) (-12).dp else 0.dp,
                        animationSpec = spring(stiffness = 500f, dampingRatio = 0.4f),
                        label = "dockLift_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .offset(y = lift)
                            .size((38 * animScale).dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (reach < 0.25f) accentColor else MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable {
                                pointerFrac = pos
                                bouncingIndex = idx
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vec,
                            contentDescription = desc,
                            tint = if (reach < 0.25f) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Text("Drag finger or tap dock icons", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* 10. 3D Tilt & Card Swap */
@Composable
private fun TiltCardDemo(
    title: String,
    accentColor: Color,
    scrubProgress: Float?,
) {
    var rotX by remember { mutableFloatStateOf(6f) }
    var rotY by remember { mutableFloatStateOf(-8f) }
    var cardIdx by remember { mutableIntStateOf(0) }
    val cards = listOf("Kinetic Surface", "Spring Layer", "Depth Stack")

    val effX = if (scrubProgress != null) sin(scrubProgress * 2f * PI.toFloat()) * 14f else rotX
    val effY = if (scrubProgress != null) cos(scrubProgress * 2f * PI.toFloat()) * 16f else rotY

    val animX by animateFloatAsState(effX, spring(stiffness = 260f, dampingRatio = 0.7f), label = "tiltX")
    val animY by animateFloatAsState(effY, spring(stiffness = 260f, dampingRatio = 0.7f), label = "tiltY")

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .width(260.dp)
                .height(140.dp)
                .graphicsLayer {
                    rotationX = animX
                    rotationY = animY
                    cameraDistance = 12f * density
                }
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accentColor, accentColor.copy(alpha = 0.55f), Color(0xFF1F1F28))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { rotX = 0f; rotY = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            rotY = (rotY + dragAmount.x * 0.15f).coerceIn(-20f, 20f)
                            rotX = (rotX - dragAmount.y * 0.15f).coerceIn(-20f, 20f)
                        }
                    )
                }
                .padding(18.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cards[cardIdx], style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }
        OutlinedButton(onClick = { cardIdx = (cardIdx + 1) % cards.size }) {
            Text("Swap card (${cardIdx + 1}/${cards.size})")
        }
    }
}

/* 11. blocks.so Stats-01 (Wide 1:1 proof!) */
@Composable
private fun StatsGridDemo() {
    val stats = listOf(
        Triple("Profit", "$287,654.00", "+8.32%" to true),
        Triple("Late payments", "$9,435.00", "-12.64%" to false),
        Triple("Pending orders", "$173,229.00", "+2.87%" to true),
        Triple("Operating costs", "$52,891.00", "-5.73%" to false),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.outline)
            .padding(1.dp),
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        stats.forEach { (name, value, delta) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = delta.first,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (delta.second) Color(0xFF22C55E) else Color(0xFFEF4444),
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/* 12. blocks.so Login-01 */
@Composable
private fun LoginFormDemo(accentColor: Color) {
    var email by remember { mutableStateOf("studio@motionlab.dev") }
    var signedIn by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(360.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Log in or create account", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; signedIn = false },
                label = { Text("Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { signedIn = true },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(if (signedIn) "Welcome back!" else "Sign in")
            }
            HorizontalDivider()
            OutlinedButton(onClick = { signedIn = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Continue with Google")
            }
        }
    }
}

/* 13. Scrubbable Timeline */
@Composable
private fun TimelineScrubDemo(accentColor: Color, scrubProgress: Float?) {
    val events = listOf("01 · Seed", "02 · Spring", "03 · Settle", "04 · Morph", "05 · Export")
    var selected by remember { mutableIntStateOf(1) }
    val active = if (scrubProgress != null) (scrubProgress * (events.size - 1)).roundToInt().coerceIn(0, events.lastIndex) else selected

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            events.forEachIndexed { idx, label ->
                val isFocus = idx == active
                val scale by animateFloatAsState(if (isFocus) 1.08f else 0.92f, label = "tl_$idx")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isFocus) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .scale(scale)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .clickable { selected = idx },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isFocus) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

/* 14. Command Palette */
@Composable
private fun CommandPaletteDemo(accentColor: Color) {
    var query by remember { mutableStateOf("") }
    val commands = listOf("Open Spring Lab", "Export Block ZIP", "Toggle Dark Theme", "Switch Stage to 375dp")
    val filtered = commands.filter { it.contains(query, ignoreCase = true) }
    var lastChosen by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(360.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Type a command…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            filtered.forEach { cmd ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (lastChosen == cmd) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { lastChosen = cmd }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(cmd, style = MaterialTheme.typography.bodyMedium)
                    Text("⌘K", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/* 15. Pull to Refresh / Spring Tether */
@Composable
private fun PullRefreshDemo(
    springParams: SpringParams,
    accentColor: Color,
    scrubProgress: Float?,
) {
    var pullY by remember { mutableFloatStateOf(0f) }
    var refreshedCount by remember { mutableIntStateOf(0) }
    val effectivePull = if (scrubProgress != null) sin(scrubProgress * PI.toFloat()) * 64f else pullY
    val animY by animateFloatAsState(
        targetValue = effectivePull,
        animationSpec = spring(stiffness = springParams.stiffness, dampingRatio = 0.52f),
        label = "pullY"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .width(240.dp)
                .height(140.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (pullY > 45f) refreshedCount++
                            pullY = 0f
                        },
                        onVerticalDrag = { _, dy ->
                            pullY = (pullY + dy * 0.55f).coerceIn(0f, 80f)
                        }
                    )
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, (14 + animY).roundToInt()) }
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Pull spring",
                    tint = Color.White,
                    modifier = Modifier.graphicsLayer { rotationZ = animY * 4f },
                )
            }
            Text(
                text = "Pull down · Refreshed $refreshedCount×",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            )
        }
    }
}

/* 16. Reference Thumbnail + Live Spring Motion Frame */
@Composable
private fun ThumbnailInspectorDemo(
    item: CatalogItem,
    thumbnailBitmap: Bitmap?,
    springParams: SpringParams,
    cardBg: Color,
    cardFg: Color,
    cardMuted: Color,
    accentColor: Color,
    radiusDp: Int,
    scrubProgress: Float?,
    autoplayTick: Int,
    customTitle: String?,
    customDescription: String?,
) {
    val analysis = remember(springParams) { SpringEngine.analyze(springParams) }
    val enterAnim = remember { Animatable(0f) }

    LaunchedEffect(item.id, autoplayTick) {
        enterAnim.snapTo(0f)
        enterAnim.animateTo(1f, tween(durationMillis = springParams.durationMs.coerceIn(200, 1400)))
    }

    val t = scrubProgress ?: enterAnim.value
    val springVal = SpringEngine.evaluateAt(analysis, t)

    Surface(
        shape = RoundedCornerShape(radiusDp.dp),
        color = cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = (0.35f + 0.65f * t).coerceIn(0f, 1f)
                translationY = (1f - springVal) * 20f
                scaleX = 0.94f + 0.06f * springVal
                scaleY = 0.94f + 0.06f * springVal
            }
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(radiusDp.dp)),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "${item.brand.displayName} · ${item.categories.firstOrNull()?.uppercase() ?: "BLOCK"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "k=${springParams.stiffness.toInt()} c=${springParams.damping.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cardMuted,
                )
            }

            if (thumbnailBitmap != null) {
                Image(
                    bitmap = thumbnailBitmap.asImageBitmap(),
                    contentDescription = "${item.title} preview frame",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape((radiusDp - 4).coerceAtLeast(6).dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape((radiusDp - 4).coerceAtLeast(6).dp)),
                )
            }

            Text(
                text = customTitle ?: item.title,
                style = MaterialTheme.typography.titleLarge,
                color = cardFg,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = customDescription ?: item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = cardMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

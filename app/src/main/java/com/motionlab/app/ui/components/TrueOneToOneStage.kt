package com.motionlab.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motionlab.app.R

/**
 * True 1:1 Stage (from docs/superpowers/specs/2026-12-06-true-1-1-catalogue-design.md):
 * Renders every block at its declared design width without shrink-scaling or cropping.
 * When frameWidthDp > viewport width, wraps in a horizontal scroll stage with
 * an overflow right-edge fade and swipe hint that disappear at the end.
 */
@Composable
fun TrueOneToOneStage(
    frameWidthDp: Int,
    modifier: Modifier = Modifier,
    stageBackground: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    val scrollState = rememberScrollState()
    val borderCol = MaterialTheme.colorScheme.outline

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(stageBackground)
                .border(1.dp, borderCol, RoundedCornerShape(18.dp))
                .drawBehind {
                    // Dotted lab canvas backdrop inside stage
                    val spacing = 16.dp.toPx()
                    val dotColor = borderCol.copy(alpha = 0.42f)
                    var x = spacing / 2f
                    while (x < size.width) {
                        var y = spacing / 2f
                        while (y < size.height) {
                            drawCircle(dotColor, radius = 1.dp.toPx(), center = Offset(x, y))
                            y += spacing
                        }
                        x += spacing
                    }
                }
        ) {
            val viewportWidth = maxWidth
            val needsScroll = frameWidthDp.dp > viewportWidth
            val hasMoreRight = needsScroll && scrollState.value < (scrollState.maxValue - 8)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(frameWidthDp.dp)
                        .testTag("preview_frame_1_1"),
                    contentAlignment = Alignment.Center,
                ) {
                    content()
                }
            }

            // Right-edge fade + "Swipe 1:1 stage ->" hint only while more content exists
            androidx.compose.animation.AnimatedVisibility(
                visible = hasMoreRight,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .matchParentSize(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(52.dp)
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, stageBackground.copy(alpha = 0.92f))
                                )
                            )
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(999.dp),
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .border(1.dp, borderCol, RoundedCornerShape(999.dp)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.stage_hint_swipe),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "1:1 FRAME · ${frameWidthDp}dp",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (scrollState.maxValue > 0) {
                val pct = ((scrollState.value.toFloat() / scrollState.maxValue.coerceAtLeast(1)) * 100).toInt()
                Text(
                    text = "SCROLL $pct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text(
                    text = "FITS VIEWPORT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

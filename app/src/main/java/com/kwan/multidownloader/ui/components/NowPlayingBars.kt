package com.kwan.multidownloader.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R

/** The song the player has loaded, by media id; [moving] while it plays, not while paused. */
data class PlayingMedia(val mediaId: String, val moving: Boolean)

/** What the player has loaded, for marking it in lists; null when nothing is. Set at the app root. */
val LocalPlayingMedia = compositionLocalOf<PlayingMedia?> { null }

/**
 * Three bars like a level meter: they bounce, each at its own pace, while [moving], and rest at
 * set heights while paused. Drawn in the draw phase only, so the bouncing doesn't recompose.
 */
@Composable
fun NowPlayingBars(moving: Boolean, color: Color, modifier: Modifier = Modifier) {
    val heights: List<() -> Float> = if (moving) {
        val transition = rememberInfiniteTransition(label = "nowPlaying")
        BarPaces.map { pace ->
            val state: State<Float> = transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(pace, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "bar",
            )
            ({ state.value })
        }
    } else {
        RestingHeights.map { h -> { h } }
    }
    Canvas(modifier) {
        // Bars as wide as the gaps between them: 3 bars + 2 gaps across the width.
        val barWidth = size.width / 5f
        heights.forEachIndexed { i, height ->
            val h = size.height * height()
            drawRoundRect(
                color = color,
                topLeft = Offset(x = i * barWidth * 2f, y = size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

/**
 * Marks the song that's playing on its cover: dimmed, with small white [NowPlayingBars] in the
 * middle, a quarter of the cover (12-24dp). Read out as "Playing".
 */
@Composable
fun BoxScope.NowPlayingCover(moving: Boolean) {
    val label = stringResource(R.string.queue_playing)
    BoxWithConstraints(
        modifier = Modifier
            .matchParentSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val barsSize = (minOf(maxWidth, maxHeight) * 0.25f).coerceIn(12.dp, 24.dp)
        NowPlayingBars(moving, Color.White, Modifier.size(barsSize))
    }
}

/** Milliseconds per bounce, different for each bar so they don't move together. */
private val BarPaces = listOf(430, 610, 370)
private val RestingHeights = listOf(0.45f, 0.8f, 0.6f)

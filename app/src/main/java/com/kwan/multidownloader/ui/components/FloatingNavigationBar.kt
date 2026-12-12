package com.kwan.multidownloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.data.settings.BottomBarStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

/** The bottom bar setting, provided at the app root for the bars that follow it. */
val LocalBottomBarStyle = staticCompositionLocalOf { BottomBarStyle.FULL }

/**
 * Room a scrolling screen leaves after its last item, for whatever floats over its bottom edge (the
 * Floating bar, the mini player, the system navigation bar). 0dp with Compact and Full size, whose
 * bars sit below the content instead.
 */
val LocalBottomContentPadding = staticCompositionLocalOf { 0.dp }

/**
 * A fully rounded bar that floats over the content: icon over label, with a tinted capsule behind
 * the selected item that slides to the new one when the selection changes. The caller places the bar
 * (margins, insets, max width) and gives [selectedIndex] among the [itemCount] items in [content].
 */
@Composable
fun FloatingNavigationBar(
    selectedIndex: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val barColor = NavigationBarDefaults.containerColor
    // softTint is mixed for the plain page background and nearly vanishes on the bar's own grey, so
    // the capsule takes the full tone: about 1.3:1 against the bar in light, 1.7:1 in dark.
    val indicatorColor = MaterialTheme.colorScheme.secondaryContainer
    val backdrop = LocalAppBackdrop.current
    val glass = LocalGlassEnabled.current && backdrop != null
    // With glass, the capsule is a lens over the bar: glass of its own over the same screen content,
    // tinted so the selection still shows.
    val lensStyle = remember(indicatorColor) {
        GlassStyle {
            shape(CircleShape)
            tint(indicatorColor.copy(alpha = 0.6f))
            // No border: the lens is set off by its tint alone, without glass's dark outline or light rim.
            edgeOutline(Color.Transparent, 0.dp)
            rimHighlight(intensity = 0f, width = 0.dp, sides = 0f)
        }
    }
    val bar: @Composable () -> Unit = {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().height(FloatingBarHeight).padding(IndicatorInset),
        ) {
            val itemWidth = maxWidth / itemCount.coerceAtLeast(1)
            val offset by animateDpAsState(
                targetValue = itemWidth * selectedIndex.coerceAtLeast(0),
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "floatingNavIndicator",
            )
            if (selectedIndex in 0 until itemCount) {
                val place = Modifier
                    .offset { IntOffset(offset.roundToPx(), 0) }
                    .size(width = itemWidth, height = maxHeight)
                Box(
                    modifier = if (glass) {
                        place.hazeGlass(input = HazeInput.Sources(backdrop!!), style = lensStyle)
                    } else {
                        place.background(indicatorColor, CircleShape)
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxSize().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
    if (glass) {
        GlassSurface(
            shape = CircleShape,
            fallbackColor = barColor,
            modifier = modifier,
            backdrop = backdrop,
            role = null,
        ) { bar() }
    } else {
        Surface(
            shape = CircleShape,
            color = barColor,
            tonalElevation = NavigationBarDefaults.Elevation,
            shadowElevation = 6.dp,
            modifier = modifier,
            content = bar,
        )
    }
}

@Composable
fun RowScope.FloatingNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(
        if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        label = "floatingNavContent",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp))
        Text(
            label,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Gap between the bar's edge and the selected item's capsule. */
private val IndicatorInset: Dp = 6.dp

val FloatingBarHeight: Dp = 64.dp

/** Space around the Floating bar: from the screen's sides, and above the system navigation area. */
val FloatingBarSideMargin: Dp = 16.dp
val FloatingBarBottomMargin: Dp = 12.dp

/** The Floating bar (and the mini player above it) never get wider than this, centred. */
val FloatingBarMaxWidth: Dp = 480.dp

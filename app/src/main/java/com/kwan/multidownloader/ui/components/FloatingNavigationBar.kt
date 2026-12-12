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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.data.settings.BottomBarStyle

/** The bottom bar setting, provided at the app root for the bars that follow it. */
val LocalBottomBarStyle = staticCompositionLocalOf { BottomBarStyle.FLOATING }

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
    // softTint is mixed for the plain page background and nearly vanishes on the bar's own tinted
    // colour (about 1.1–1.2:1), so the capsule is mixed stronger, over the bar itself: about 1.5:1.
    val indicatorColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f).compositeOver(barColor)
    Surface(
        shape = CircleShape,
        color = barColor,
        tonalElevation = NavigationBarDefaults.Elevation,
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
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
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offset.roundToPx(), 0) }
                        .size(width = itemWidth, height = maxHeight)
                        .background(indicatorColor, CircleShape),
                )
            }
            Row(
                modifier = Modifier.fillMaxSize().selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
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

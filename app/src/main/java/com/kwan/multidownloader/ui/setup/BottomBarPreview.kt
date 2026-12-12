package com.kwan.multidownloader.ui.setup

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.ui.components.BottomEdgeBlur
import com.kwan.multidownloader.ui.components.CompactNavigationBar
import com.kwan.multidownloader.ui.components.CompactNavigationBarItem
import com.kwan.multidownloader.ui.components.FloatingBarBottomMargin
import com.kwan.multidownloader.ui.components.FloatingBarSideMargin
import com.kwan.multidownloader.ui.components.FloatingNavigationBar
import com.kwan.multidownloader.ui.components.FloatingNavigationBarItem
import com.kwan.multidownloader.ui.components.LocalAppBackdrop
import com.kwan.multidownloader.ui.theme.softTint
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** The app's four tabs, as the preview shows them. */
private val PreviewTabs = listOf(
    Icons.Filled.Home to R.string.nav_home,
    Icons.Filled.Download to R.string.nav_download,
    Icons.Filled.VideoLibrary to R.string.nav_library,
    Icons.Filled.Settings to R.string.nav_settings,
)

/**
 * The bottom of a screen with [style]'s bar, the app's own bar over a grid of made-up cards, so
 * Floating's glass has something to blur. The tabs can be tapped; nothing else happens.
 */
@Composable
internal fun BottomBarPreview(style: BottomBarStyle, modifier: Modifier = Modifier) {
    val backdrop = rememberHazeState()
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.setup_bar_preview)
    var selected by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = description },
    ) {
        // A Home-like grid: art squares with two lines of "text" under each, cut off at the bottom.
        Canvas(Modifier.fillMaxSize().hazeSource(backdrop)) {
            drawRect(colors.surface)
            val gap = 12.dp.toPx()
            val columns = 3
            val cell = (size.width - gap * (columns + 1)) / columns
            val corner = CornerRadius(12.dp.toPx())
            val line = 8.dp.toPx()
            val art = listOf(colors.primary, colors.secondary, colors.tertiary, colors.primaryContainer, colors.secondaryContainer)
            var y = gap
            var n = 0
            while (y < size.height) {
                for (c in 0 until columns) {
                    val x = gap + c * (cell + gap)
                    drawRoundRect(art[n++ % art.size].copy(alpha = 0.85f), Offset(x, y), Size(cell, cell), corner)
                    val text = colors.onSurface.copy(alpha = 0.25f)
                    drawRoundRect(text, Offset(x, y + cell + 6.dp.toPx()), Size(cell * 0.8f, line), CornerRadius(line / 2))
                    drawRoundRect(text, Offset(x, y + cell + 18.dp.toPx()), Size(cell * 0.5f, line), CornerRadius(line / 2))
                }
                y += cell + 36.dp.toPx()
            }
        }
        // The Floating bar's glass reads the app backdrop; here that's the made-up grid.
        CompositionLocalProvider(LocalAppBackdrop provides backdrop) {
            Crossfade(targetState = style, label = "barPreview", modifier = Modifier.align(Alignment.BottomCenter)) { shown ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    when (shown) {
                        BottomBarStyle.FLOATING -> {
                            // As in the app: the edge blur fills the margin below the bar.
                            Box(Modifier.fillMaxWidth().height(FloatingBarBottomMargin)) { BottomEdgeBlur(backdrop) }
                            FloatingNavigationBar(
                                selectedIndex = selected,
                                itemCount = PreviewTabs.size,
                                modifier = Modifier.padding(
                                    start = FloatingBarSideMargin,
                                    end = FloatingBarSideMargin,
                                    bottom = FloatingBarBottomMargin,
                                ),
                            ) {
                                PreviewTabs.forEachIndexed { i, (icon, label) ->
                                    FloatingNavigationBarItem(
                                        selected = i == selected,
                                        onClick = { selected = i },
                                        icon = icon,
                                        label = stringResource(label),
                                    )
                                }
                            }
                        }
                        BottomBarStyle.COMPACT -> CompactNavigationBar(windowInsets = WindowInsets(0)) {
                            PreviewTabs.forEachIndexed { i, (icon, label) ->
                                CompactNavigationBarItem(
                                    selected = i == selected,
                                    onClick = { selected = i },
                                    icon = icon,
                                    label = stringResource(label),
                                )
                            }
                        }
                        BottomBarStyle.FULL -> NavigationBar(windowInsets = WindowInsets(0)) {
                            PreviewTabs.forEachIndexed { i, (icon, label) ->
                                NavigationBarItem(
                                    selected = i == selected,
                                    onClick = { selected = i },
                                    icon = { Icon(icon, contentDescription = null) },
                                    label = { Text(stringResource(label)) },
                                    colors = NavigationBarItemDefaults.colors(indicatorColor = colors.softTint),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

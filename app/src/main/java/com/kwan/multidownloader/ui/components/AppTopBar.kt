package com.kwan.multidownloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.data.settings.GlassLook
import com.kwan.multidownloader.ui.theme.softTint
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Material 2 app bar height; Material 3's top app bar is 64dp. */
val CompactBarHeight: Dp = 56.dp

/** Top bar height: Material 3's 64dp with the Full size bottom bar, 56dp with Compact or Floating. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun topBarHeight(): Dp =
    if (LocalBottomBarStyle.current == BottomBarStyle.FULL) TopAppBarDefaults.TopAppBarExpandedHeight else CompactBarHeight

/**
 * Screen title bar: a fixed, non-collapsing single row, 56dp compact or 64dp standard. [onBack] adds
 * an up arrow. With [scrollBehavior] connected to the content (`Modifier.nestedScroll`), the bar
 * turns [appTopBarColors]' scrolled colour while content is under it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, scrollBehavior: TopAppBarScrollBehavior? = null) {
    // Glass on: a see-through bar over a blur of the screen, which runs under it ([LocalTopContentPadding]).
    val backdrop = LocalAppBackdrop.current
    val glass = LocalGlassEnabled.current && backdrop != null
    Box {
        if (glass) BarBlur(backdrop!!)
        GlassBarContent {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { if (onBack != null) BackButton(onBack) },
                expandedHeight = topBarHeight(),
                colors = if (glass) glassTopBarColors() else appTopBarColors(),
                scrollBehavior = scrollBehavior,
            )
        }
    }
}

/**
 * How far a screen's content runs under a glass top bar: its scrolling content starts this much
 * lower, so it can scroll up under the bar. 0 with glass off, where content starts below the bar.
 */
val LocalTopContentPadding = staticCompositionLocalOf { 0.dp }

/** A see-through top bar's colours: no container, at rest or scrolled; the glass under it shows instead. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassTopBarColors(): TopAppBarColors =
    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent)

/** How far a bar's blur reaches past its bottom edge, fading out, so content blurs into view rather than meeting a line. */
private val BarBlurFade = 24.dp

/** A bar's blur radius at Blur 100%: Frosted, or the lighter Clear. */
private val BarBlurFrosted = 24.dp
private val BarBlurClear = 8.dp

/**
 * Bar titles sit on the blur, so it's tinted at least this much whatever the Tint setting; more with
 * Reduce transparency, which applies to glass and so is matched here.
 */
private const val BarMinTint = 0.5f
private const val BarReducedTransparencyTint = 0.8f

/**
 * The blur behind a top bar, drawn over its whole box ([backdrop] blurred and tinted with the page
 * colour) and on past its bottom edge for [BarBlurFade], fading out there. Not glass: glass's rim and
 * highlight would draw a hard line along the bar. Blur and Style follow the glass settings.
 */
@Composable
fun BoxScope.BarBlur(backdrop: HazeState) = Blur(backdrop, fadeUpWithin = false)

/**
 * The blur along the screen's bottom edge, under the Floating bar: fills its box, solid at the
 * bottom and fading out upwards within it, so it stops where the bar starts rather than going behind it.
 */
@Composable
fun BoxScope.BottomEdgeBlur(backdrop: HazeState) = Blur(backdrop, fadeUpWithin = true)

@Composable
private fun BoxScope.Blur(backdrop: HazeState, fadeUpWithin: Boolean) {
    val settings = LocalGlassSettings.current.clamped()
    val surface = glassTintBase()
    val fadePx = with(LocalDensity.current) { BarBlurFade.toPx() }
    var barHeightPx by remember { mutableIntStateOf(0) }
    val radius = (if (settings.look == GlassLook.CLEAR) BarBlurClear else BarBlurFrosted) * settings.blur
    val tint = surface.copy(
        alpha = maxOf(settings.tint, if (settings.reduceTransparency) BarReducedTransparencyTint else BarMinTint),
    )
    val style = remember(radius, tint, fadePx, fadeUpWithin) {
        HazeBlurStyle {
            blurRadius(radius)
            colorEffects(listOf(HazeColorEffect.tint(tint)))
            // Without blur (before Android 12), a near-solid bar instead.
            fallbackColorEffect(HazeColorEffect.tint(surface.copy(alpha = 0.92f)))
            if (fadeUpWithin) {
                mask(Brush.verticalGradient(0f to Color.Transparent, 0.6f to Color.Black, 1f to Color.Black))
            } else {
                // Solid over the bar, fading to nothing over the extra strip below it. Reads the bar's
                // height, so it follows the bar as it's measured.
                val bar = barHeightPx.toFloat()
                if (bar > 0f) {
                    mask(Brush.verticalGradient(0f to Color.Black, bar / (bar + fadePx) to Color.Black, 1f to Color.Transparent))
                }
            }
        }
    }
    Box(
        Modifier
            .matchParentSize()
            .onSizeChanged { barHeightPx = it.height }
            .then(if (fadeUpWithin) Modifier else Modifier.extendDown(BarBlurFade))
            .hazeBlur(input = HazeInput.Sources(backdrop), style = style),
    )
}

/** Lays this out [by] taller than it's given, reporting the given size, so it draws past its parent's bottom. */
private fun Modifier.extendDown(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minHeight = constraints.minHeight + extra, maxHeight = constraints.maxHeight + extra),
    )
    layout(placeable.width, (placeable.height - extra).coerceAtLeast(0)) { placeable.place(0, 0) }
}

/** Glass controls in a glass bar sit on its glass: their own backdrop is see-through. */
@Composable
fun GlassBarContent(content: @Composable () -> Unit) {
    if (LocalGlassEnabled.current) {
        CompositionLocalProvider(LocalGlassPageColor provides Color.Transparent, content = content)
    } else {
        content()
    }
}

/**
 * A screen with its own top bar ([top]) over [content]. With glass on, the content runs under the bar,
 * which blurs it, and [LocalTopContentPadding] tells the content how far to start lower; with
 * glass off, the bar sits above the content as usual.
 */
@Composable
fun TopBarOverContent(top: @Composable () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (!LocalGlassEnabled.current) {
        Column(modifier = modifier) {
            top()
            Box(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalTopContentPadding provides 0.dp, content = content)
            }
        }
        return
    }
    val backdrop = rememberHazeState()
    val density = LocalDensity.current
    var topHeightPx by remember { mutableIntStateOf(0) }
    Box(modifier = modifier) {
        Box(modifier = Modifier.fillMaxSize().hazeSource(backdrop).background(MaterialTheme.colorScheme.surface)) {
            CompositionLocalProvider(
                LocalTopContentPadding provides with(density) { topHeightPx.toDp() },
                content = content,
            )
        }
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { topHeightPx = it.height }) {
            BarBlur(backdrop)
            GlassBarContent(top)
        }
    }
}

/** Every top bar: the page colour at rest, [ColorScheme.surfaceContainerHigh] while content scrolls under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun appTopBarColors(): TopAppBarColors =
    TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh)

/** The same two colours for a top area that isn't a [TopAppBar] (Library's search bar and tabs), animated alike. */
@Composable
fun animatedTopBarColor(scrolled: Boolean): Color {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(if (scrolled) colors.surfaceContainerHigh else colors.surface, label = "topBarColor")
    return color
}

/** Every top bar's back button: a "<" on a glass circle, or a softly tinted one with glass off. */
@Composable
fun BackButton(onClick: () -> Unit) {
    // ArrowBackIosNew is centred, unlike ArrowBackIos, but has no RTL variant: flip it by hand.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Glass on: a glass circle with the page colour behind it, like Play all and the other buttons on
    // the page (the bar's own backdrop is see-through, which left only the glass's edge showing).
    // Off: the soft-tinted circle.
    CompositionLocalProvider(LocalGlassPageColor provides MaterialTheme.colorScheme.surface) {
        GlassIconButton(
            onClick = onClick,
            offColor = MaterialTheme.colorScheme.softTint,
            offContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Icon(
                Icons.Filled.ArrowBackIosNew,
                contentDescription = stringResource(R.string.navigate_up),
                modifier = Modifier.size(20.dp).graphicsLayer { if (rtl) scaleX = -1f },
            )
        }
    }
}

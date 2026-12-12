package com.kwan.multidownloader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.kwan.multidownloader.data.settings.GlassLook
import com.kwan.multidownloader.data.settings.GlassSettings
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassAccessibilitySettings
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import dev.chrisbanes.haze.glass.LocalGlassStyle
import dev.chrisbanes.haze.glass.OpticalSizePoint
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/*
 * Glass (Haze's `haze-glass`) on controls only: the Floating bar and its indicator, the mini player,
 * buttons, chips, slider thumbs and the Home cards. Content is never blurred.
 *
 * Glass bends what's drawn behind it, so each surface needs a backdrop. Haze won't let a surface
 * sample a source it sits inside, so:
 * - surfaces floating over the screen (Floating bar, mini player) use [LocalAppBackdrop], the
 *   NavHost's content;
 * - Home cards use their own cover art;
 * - buttons inside a screen use a local backdrop of the page colour: tint and rim, with
 *   nothing behind them to bend.
 */

/** Glass is on (Settings → Appearance → Glass). Off, every glass surface draws as a plain one. */
val LocalGlassEnabled = staticCompositionLocalOf { false }

/** The screen content under the floating controls, recorded by the NavHost; null outside the app's root. */
val LocalAppBackdrop = staticCompositionLocalOf<HazeState?> { null }

/** The saved glass settings, for surfaces that adjust them (a sheet keeps a minimum tint). */
val LocalGlassSettings = staticCompositionLocalOf { GlassSettings() }

/**
 * The colour glass is tinted toward: the page colour in dark, white in light (the page is grey with
 * glass on, see the theme), so panels read as lighter panes. Unspecified outside [ProvideGlass].
 */
val LocalGlassTint = staticCompositionLocalOf<Color> { Color.Unspecified }

/** [LocalGlassTint], or the surface outside [ProvideGlass]. */
@Composable
internal fun glassTintBase(): Color = LocalGlassTint.current.takeOrElse { MaterialTheme.colorScheme.surface }

/** The page colour behind in-screen glass, for its local backdrop: the surface, or a sheet's colour. */
val LocalGlassPageColor = staticCompositionLocalOf<Color> { Color.Unspecified }

/**
 * Applies [settings] to every glass surface below: one shared [GlassStyle], provided through Haze's
 * [LocalGlassStyle], so no surface carries its own copy of the look.
 */
@Composable
fun ProvideGlass(settings: GlassSettings, backdrop: HazeState?, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Text on glass stays readable over a tint toward the page colour in dark (near-black) and
    // toward white in light, where the page is grey.
    val tintBase = if (colors.surface.luminance() > 0.5f) colors.surfaceContainerLowest else colors.surface
    val style = remember(settings, tintBase) { appGlassStyle(settings, tintBase) }
    // Reduce transparency's opaque base is the app's page colour, not the phone's light or dark.
    // Increase contrast isn't passed on: Haze's version also forces the shine back on, so
    // [appGlassStyle] applies the rest of it itself.
    val accessibility = remember(settings.reduceTransparency, tintBase) {
        GlassAccessibilitySettings(
            reduceTransparency = settings.reduceTransparency,
            reducedTransparencyFallbackColor = tintBase.copy(alpha = 1f),
        )
    }
    CompositionLocalProvider(
        LocalGlassAccessibilitySettings provides accessibility,
        LocalGlassEnabled provides settings.enabled,
        LocalGlassSettings provides settings,
        LocalAppBackdrop provides backdrop,
        LocalGlassStyle provides style,
        LocalGlassTint provides tintBase,
        content = content,
    )
}

internal fun appGlassStyle(settings: GlassSettings, tintBase: Color): GlassStyle {
    val glass = settings.clamped()
    val base = when (glass.look) {
        GlassLook.FROSTED -> GlassStyle.regular
        GlassLook.CLEAR -> GlassStyle.clear
    }
    return base.then {
        tint(tintBase.copy(alpha = glass.tint))
        optics {
            copy(
                blurRadius = blurRadius.scaled(glass.blur),
                refractionStrength = (refractionStrength * glass.refraction).coerceIn(0f, 1f),
            )
        }
        // No shine: Haze centres it on each surface, where it shows as a spot rather than a gloss.
        specularIntensity(0f)
        // Increase contrast as Haze does it (tone contrast and a darker edge), minus its shine.
        if (glass.increaseContrast) {
            contrast(IncreasedContrast)
            edgeShadow(Color.Black.copy(alpha = IncreasedContrastEdgeShadow))
        }
        alpha(glass.strength)
    }
}

/** Haze's minimum tone contrast and edge shadow for Increase contrast, above both looks' own. */
private const val IncreasedContrast = 0.16f
private const val IncreasedContrastEdgeShadow = 0.32f

private fun OpticalSizeValue<Dp>.scaled(by: Float): OpticalSizeValue<Dp> = when (this) {
    is OpticalSizeValue.Fixed -> OpticalSizeValue.Fixed(value * by)
    is OpticalSizeValue.Responsive -> OpticalSizeValue.Responsive(points.map { OpticalSizePoint(it.shortestDimension, it.value * by) })
}

/**
 * A glass surface: [content] over glass of [shape], or over [fallbackColor] when glass is off.
 *
 * @param backdrop what the glass bends: [LocalAppBackdrop] for surfaces over the screen, a card's
 *   art, or null for a local backdrop of [LocalGlassPageColor].
 * @param emphasis a primary control: smoked glass in the theme's primary colour, so it still reads
 *   as the main action, with [onEmphasisColor] content.
 */
@Composable
fun GlassSurface(
    shape: RoundedCornerShape,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
    backdrop: HazeState? = null,
    emphasis: Boolean = false,
    contentColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val glassOn = LocalGlassEnabled.current
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val resolvedContent = when {
        contentColor.isSpecified -> contentColor
        emphasis -> colors.onPrimary
        glassOn -> colors.onSurface
        else -> LocalContentColor.current
    }
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = source,
                        indication = ripple(),
                        enabled = enabled,
                        onClickLabel = onClickLabel,
                        role = role,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        propagateMinConstraints = true,
    ) {
        if (glassOn) {
            val input = backdrop ?: run {
                // Nothing behind to bend: give the glass the page colour, so it still draws its tint and rim.
                val local = rememberHazeState()
                val page = LocalGlassPageColor.current.takeOrElse { colors.surface }
                Box(Modifier.matchParentSize().hazeSource(local).background(page))
                local
            }
            val nodeStyle = remember(shape, emphasis, colors.primary) {
                GlassStyle {
                    shape(shape)
                    if (emphasis) tint(colors.primary.copy(alpha = 0.85f))
                }
            }
            Box(
                Modifier
                    .matchParentSize()
                    .hazeGlass(input = HazeInput.Sources(input), style = nodeStyle, interactionSource = source),
            )
        } else {
            Box(Modifier.matchParentSize().background(fallbackColor))
        }
        CompositionLocalProvider(LocalContentColor provides resolvedContent) { content() }
    }
}

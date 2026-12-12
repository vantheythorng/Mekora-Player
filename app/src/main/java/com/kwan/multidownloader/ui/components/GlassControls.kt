package com.kwan.multidownloader.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/** Which Material button an [AppButton] stands for when glass is off, and how much it stands out when on. */
enum class ButtonKind { FILLED, TONAL, OUTLINED }

private const val DisabledAlpha = 0.38f

/**
 * The app's button: a glass pill, or with glass off the Material [Button], [FilledTonalButton] or
 * [OutlinedButton] that [kind] names. A filled one is smoked glass in the primary colour, so the
 * main action still stands out.
 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: ButtonKind = ButtonKind.FILLED,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    if (!LocalGlassEnabled.current) {
        when (kind) {
            ButtonKind.FILLED -> Button(onClick, modifier, enabled, contentPadding = contentPadding, content = content)
            ButtonKind.TONAL -> FilledTonalButton(onClick, modifier, enabled, contentPadding = contentPadding, content = content)
            ButtonKind.OUTLINED -> OutlinedButton(onClick, modifier, enabled, contentPadding = contentPadding, content = content)
        }
        return
    }
    GlassSurface(
        shape = CircleShape,
        fallbackColor = Color.Transparent,
        modifier = modifier
            .defaultMinSize(minWidth = ButtonDefaults.MinWidth, minHeight = ButtonDefaults.MinHeight)
            .alpha(if (enabled) 1f else DisabledAlpha),
        emphasis = kind == ButtonKind.FILLED,
        onClick = onClick,
        enabled = enabled,
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * A round icon button on glass, [size] across inside a 48dp touch target. With glass off it's a
 * circle of [offColor] (transparent for a plain icon button) with [offContentColor] content.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasis: Boolean = false,
    size: Dp = 40.dp,
    offColor: Color = Color.Transparent,
    offContentColor: Color = Color.Unspecified,
    backdrop: HazeState? = null,
    content: @Composable () -> Unit,
) {
    val glassOn = LocalGlassEnabled.current
    GlassSurface(
        shape = CircleShape,
        fallbackColor = offColor,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .alpha(if (enabled) 1f else DisabledAlpha),
        backdrop = backdrop,
        emphasis = emphasis,
        contentColor = if (glassOn) Color.Unspecified else offContentColor,
        onClick = onClick,
        enabled = enabled,
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * A chip on glass. [selected] null is an action chip (Material's [AssistChip] with glass off),
 * otherwise a filter chip ([FilterChip]); a selected one is smoked glass like a filled button.
 */
@Composable
fun GlassChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    if (!LocalGlassEnabled.current) {
        if (selected == null) {
            AssistChip(onClick = onClick, label = label, modifier = modifier, leadingIcon = leadingIcon)
        } else {
            FilterChip(selected = selected, onClick = onClick, label = label, modifier = modifier, leadingIcon = leadingIcon)
        }
        return
    }
    GlassSurface(
        shape = RoundedCornerShape(8.dp),
        fallbackColor = Color.Transparent,
        modifier = modifier
            .height(32.dp)
            .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier),
        emphasis = selected == true,
        onClick = onClick,
        role = if (selected != null) Role.Checkbox else Role.Button,
    ) {
        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
            Row(
                modifier = Modifier.padding(start = if (leadingIcon != null) 8.dp else 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                label()
            }
        }
    }
}

/**
 * A round slider thumb, with glass on or off: a glass bubble bending the track under it ([backdrop],
 * the track's `hazeSource`), or a solid circle in the primary colour. It grows while held.
 */
@Composable
fun RoundSliderThumb(
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    backdrop: HazeState?,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    val dragged by interactionSource.collectIsDraggedAsState()
    val size by animateDpAsState(if (pressed || dragged) 26.dp else 20.dp, label = "thumbSize")
    val colors = MaterialTheme.colorScheme
    val solid = if (enabled) colors.primary else colors.onSurface.copy(alpha = DisabledAlpha)
    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
        if (LocalGlassEnabled.current && enabled) {
            GlassSurface(
                shape = CircleShape,
                fallbackColor = solid,
                modifier = Modifier.size(size),
                backdrop = backdrop,
                role = null,
                interactionSource = interactionSource,
            ) {}
        } else {
            Box(Modifier.size(size).background(solid, CircleShape))
        }
    }
}

/** Track height for sliders with a [RoundSliderThumb]: thinner than Material 3's, so the thumb sits over it. */
val RoundThumbTrackHeight: Dp = 6.dp

/** A [HazeState] for one slider's track, which its glass thumb bends. */
@Composable
fun rememberTrackBackdrop(): HazeState = remember { HazeState() }

/**
 * The app's slider: a [RoundSliderThumb] over a thin track, glass when glass is on. Takes a value
 * like Material's value-based [Slider], which has no thumb or track slots.
 */
@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val backdrop = rememberTrackBackdrop()
    val state = remember(valueRange) { SliderState(value = value.coerceIn(valueRange), trackRange = valueRange) }
    state.value = value.coerceIn(valueRange)
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interaction,
        thumb = { RoundSliderThumb(interaction, enabled, backdrop) },
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                enabled = enabled,
                modifier = Modifier.height(RoundThumbTrackHeight).hazeSource(backdrop),
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp,
            )
        },
    )
}

/**
 * A one-of-several switch (Video / Audio, MP3 / MP4): a glass capsule with a smoked lens behind the
 * chosen option that slides to the new one, all options as wide as the widest. With glass off,
 * Material's segmented buttons.
 */
@Composable
fun SegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!LocalGlassEnabled.current) {
        SingleChoiceSegmentedButtonRow(modifier = modifier) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                ) { Text(label) }
            }
        }
        return
    }
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val itemWidth = with(density) { (rowWidthPx / options.size.coerceAtLeast(1)).toDp() }
    val offset by animateDpAsState(
        targetValue = itemWidth * selectedIndex.coerceAtLeast(0),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "segmentedLens",
    )
    GlassSurface(shape = CircleShape, fallbackColor = Color.Transparent, modifier = modifier.height(40.dp), role = null) {
        Box(modifier = Modifier.padding(SegmentInset)) {
            if (selectedIndex in options.indices && rowWidthPx > 0) {
                Box(Modifier.matchParentSize()) {
                    GlassSurface(
                        shape = CircleShape,
                        fallbackColor = colors.primary,
                        emphasis = true,
                        role = null,
                        modifier = Modifier.offset { IntOffset(offset.roundToPx(), 0) }.width(itemWidth).fillMaxHeight(),
                    ) {}
                }
            }
            Row(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .fillMaxHeight()
                    .onSizeChanged { rowWidthPx = it.width }
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(index) })
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.onPrimary else colors.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private val SegmentInset = 3.dp

/**
 * An on/off switch: a glass track, smoked in the primary colour when on, with a glass thumb that
 * slides across and grows when on (Material's sizes). The thumb is the opposite tone to the track
 * so it always shows. With glass off, Material's [Switch]. [onCheckedChange] null leaves the tap to
 * the caller, e.g. a toggleable row.
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (!LocalGlassEnabled.current) {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
        return
    }
    val thumbSize by animateDpAsState(if (checked) 24.dp else 16.dp, label = "switchThumbSize")
    // The thumb's centre: 16dp in from whichever end, as in Material.
    val thumbCentre by animateDpAsState(
        targetValue = if (checked) SwitchWidth - SwitchHeight / 2 else SwitchHeight / 2,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "switchThumbOffset",
    )
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(toggle)
            .alpha(if (enabled) 1f else DisabledAlpha),
        contentAlignment = Alignment.CenterStart,
    ) {
        GlassSurface(
            shape = CircleShape,
            fallbackColor = Color.Transparent,
            emphasis = checked,
            role = null,
            modifier = Modifier.size(width = SwitchWidth, height = SwitchHeight),
        ) {
            Box(contentAlignment = Alignment.CenterStart) {
                GlassSurface(
                    shape = CircleShape,
                    fallbackColor = Color.Transparent,
                    emphasis = !checked,
                    role = null,
                    modifier = Modifier
                        .offset { IntOffset((thumbCentre - thumbSize / 2).roundToPx(), 0) }
                        .size(thumbSize),
                ) {}
            }
        }
    }
}

private val SwitchWidth = 52.dp
private val SwitchHeight = 32.dp

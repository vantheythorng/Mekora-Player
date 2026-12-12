package com.kwan.multidownloader.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBoxScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

private val DialogShape = RoundedCornerShape(28.dp)

/**
 * Sheets and dialogs hold a lot of text over a big area, so their glass is tinted at least this much
 * whatever the Tint setting.
 */
private const val OverlayMinTint = 0.6f

/*
 * Glass sheets and dialogs. Each opens in its own window, and Haze reads the app's backdrop
 * ([LocalAppBackdrop]: the screen, and the full-screen player above it) across windows, so they bend
 * the app behind them, undimmed by the scrim. Glass controls on them sit on their glass: their own
 * backdrop is see-through ([LocalGlassPageColor] transparent).
 */

/** The glass style for a sheet or dialog of [shape], remembered. */
@Composable
private fun rememberOverlayStyle(shape: RoundedCornerShape): GlassStyle {
    val surface = MaterialTheme.colorScheme.surface
    val tint = maxOf(LocalGlassSettings.current.tint, OverlayMinTint)
    return remember(shape, surface, tint) {
        GlassStyle {
            shape(shape)
            tint(surface.copy(alpha = tint))
        }
    }
}

/**
 * A modal bottom sheet that's glass when glass is on. With glass off, Material's [ModalBottomSheet]
 * as it was.
 *
 * The glass is drawn inside the sheet's content, since anything on the sheet's own modifier would be
 * placed before the sheet's drag offset; so the drag handle and the system-bar padding are drawn here too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalAppBackdrop.current
    if (!LocalGlassEnabled.current || backdrop == null) {
        ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState, content = content)
        return
    }
    val colors = MaterialTheme.colorScheme
    val style = rememberOverlayStyle(SheetShape)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = SheetShape,
        containerColor = Color.Transparent,
        contentColor = colors.onSurface,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.matchParentSize().hazeGlass(input = HazeInput.Sources(backdrop), style = style))
            CompositionLocalProvider(
                LocalContentColor provides colors.onSurface,
                LocalGlassPageColor provides Color.Transparent,
            ) {
                Column(modifier = Modifier.fillMaxWidth().windowInsetsPadding(BottomSheetDefaults.modalWindowInsets)) {
                    BottomSheetDefaults.DragHandle(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable(onClick = close)
                            .semantics { dismiss { close(); true } },
                    )
                    content()
                }
            }
        }
    }
}

/** One action in a dialog's footer: [destructive] ones are red. */
@Immutable
data class DialogAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
)

/**
 * The app's alert dialog: Material's icon, title and text, over an iOS-style footer, a thin line
 * across the dialog and the actions side by side as text, [dismiss] then [confirm] (either may be
 * absent), split by thin lines. [confirm] is the bold one. Glass when glass is on, bending the app
 * behind it; with glass off, Material's dialog colour.
 */
@Composable
fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirm: DialogAction?,
    modifier: Modifier = Modifier,
    dismiss: DialogAction? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    val backdrop = LocalAppBackdrop.current
    val glass = LocalGlassEnabled.current && backdrop != null
    val style = rememberOverlayStyle(DialogShape)
    val colors = MaterialTheme.colorScheme
    val line = colors.onSurface.copy(alpha = 0.15f)
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        // The glass goes on the dialog's own box, which is exactly the card's size and place.
        modifier = if (glass) modifier.hazeGlass(input = HazeInput.Sources(backdrop!!), style = style) else modifier,
        properties = properties,
    ) {
        CompositionLocalProvider(LocalGlassPageColor provides if (glass) Color.Transparent else AlertDialogDefaults.containerColor) {
            Surface(
                shape = DialogShape,
                color = if (glass) Color.Transparent else AlertDialogDefaults.containerColor,
                contentColor = colors.onSurface,
            ) {
                Column {
                    Column(modifier = Modifier.weight(1f, fill = false).padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 20.dp)) {
                        icon?.let {
                            CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.iconContentColor) {
                                Box(Modifier.padding(bottom = 16.dp).align(Alignment.CenterHorizontally)) { it() }
                            }
                        }
                        title?.let {
                            ProvideTextStyle(MaterialTheme.typography.headlineSmall) {
                                Box(
                                    Modifier
                                        .padding(bottom = if (text != null) 16.dp else 0.dp)
                                        // Centred under an icon, as in Material.
                                        .align(if (icon == null) Alignment.Start else Alignment.CenterHorizontally),
                                ) { it() }
                            }
                        }
                        text?.let {
                            CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.textContentColor) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                                    Box(Modifier.weight(1f, fill = false).align(Alignment.Start)) { it() }
                                }
                            }
                        }
                    }
                    val actions = listOfNotNull(dismiss, confirm)
                    if (actions.isNotEmpty()) {
                        HorizontalDivider(color = line)
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            actions.forEachIndexed { index, action ->
                                if (index > 0) VerticalDivider(color = line)
                                FooterAction(action, bold = action === confirm, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One footer action: centred text filling its share of the footer, the whole share tappable. */
@Composable
private fun FooterAction(action: DialogAction, bold: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val color = when {
        !action.enabled -> colors.onSurface.copy(alpha = 0.38f)
        action.destructive -> colors.error
        bold -> colors.primary
        else -> colors.onSurface
    }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 52.dp)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            action.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

/** Menus are rounder with glass, like the sheets and dialogs; Material's stay as they are. */
private val MenuGlassShape = RoundedCornerShape(16.dp)

/** What a menu's container is: glass over the app's backdrop, or Material's own. */
private class MenuLook(
    val shape: Shape,
    val containerColor: Color,
    val tonalElevation: Dp,
    val shadowElevation: Dp,
    val glass: Modifier,
)

/**
 * With glass on, a see-through container with no shadow (it would show through), and the glass
 * drawn behind the items: Material puts the modifier on the items' column, which fills the clipped
 * container. The menu opens in its own window, so the glass reads the app's backdrop like a dialog.
 */
@Composable
private fun rememberMenuLook(): MenuLook {
    val backdrop = LocalAppBackdrop.current
    if (!LocalGlassEnabled.current || backdrop == null) {
        return MenuLook(MenuDefaults.shape, MenuDefaults.containerColor, MenuDefaults.TonalElevation, MenuDefaults.ShadowElevation, Modifier)
    }
    val style = rememberOverlayStyle(MenuGlassShape)
    return MenuLook(MenuGlassShape, Color.Transparent, 0.dp, 0.dp, Modifier.hazeGlass(input = HazeInput.Sources(backdrop), style = style))
}

/** Material's [DropdownMenu], in glass when glass is on. */
@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val look = rememberMenuLook()
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = look.glass.then(modifier),
        offset = offset,
        shape = look.shape,
        containerColor = look.containerColor,
        tonalElevation = look.tonalElevation,
        shadowElevation = look.shadowElevation,
        content = content,
    )
}

/** Material's [ExposedDropdownMenu] (a field's list of choices), in glass when glass is on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExposedDropdownMenuBoxScope.AppExposedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val look = rememberMenuLook()
    ExposedDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = look.glass.then(modifier),
        shape = look.shape,
        containerColor = look.containerColor,
        tonalElevation = look.tonalElevation,
        shadowElevation = look.shadowElevation,
        content = content,
    )
}

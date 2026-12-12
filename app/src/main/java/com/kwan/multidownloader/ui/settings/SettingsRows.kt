package com.kwan.multidownloader.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.ui.components.AppAlertDialog
import com.kwan.multidownloader.ui.components.AppSwitch
import com.kwan.multidownloader.ui.components.DialogAction
import com.kwan.multidownloader.ui.components.GlassSurface
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.theme.softTint

/** A Settings screen's scrolling body, starting under the shared top bar and ending above the bottom bar. */
@Composable
internal fun SettingsColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = LocalTopContentPadding.current, bottom = 16.dp + LocalBottomContentPadding.current),
        content = content,
    )
}

/**
 * Rows on the Settings list, in a rounded card: glass when glass is on, a slightly darker fill
 * than the page when it's off.
 */
@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    GlassSurface(
        shape = SettingsGroupShape,
        fallbackColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        role = null,
    ) {
        Column(content = content)
    }
}

private val SettingsGroupShape = RoundedCornerShape(20.dp)

/**
 * A row on the Settings list: [icon] in a tinted circle, [title], the current values in [summary],
 * and a › when it opens a page ([opensPage]); otherwise it opens a picker in place.
 */
@Composable
internal fun SettingsLinkRow(icon: ImageVector, title: String, summary: String?, onClick: () -> Unit, opensPage: Boolean = true) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = summary?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        leadingContent = {
            Box(
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.softTint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
        },
        trailingContent = if (opensPage) {
            { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/** A thin line between rows in a [SettingsGroup], from where the text starts. */
@Composable
internal fun SettingsGroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp),
        color = if (LocalGlassEnabled.current) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
    )
}

/** A heading inside a page, over the rows that follow it; [divider] draws a line above it. */
@Composable
internal fun SectionHeader(titleRes: Int, divider: Boolean = true) {
    if (divider) HorizontalDivider(modifier = Modifier.padding(top = 16.dp))
    Text(
        stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
internal fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
internal fun SwitchRow(title: String, summary: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = summary?.let { { Text(it) } },
        trailingContent = { AppSwitch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    )
}

/** Shows the current choice; tapping opens a dialog with all [options] and an optional [description] above them. */
@Composable
internal fun <T> ChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    description: String? = null,
    enabled: Boolean = true,
    /** Said under the current choice while the row is disabled: why it can't be changed. */
    disabledNote: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    val dim = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    ListItem(
        headlineContent = { Text(title, color = if (enabled) Color.Unspecified else dim) },
        supportingContent = {
            Column {
                Text(options.firstOrNull { it.first == selected }?.second.orEmpty(), color = if (enabled) Color.Unspecified else dim)
                if (!enabled && disabledNote != null) Text(disabledNote)
            }
        },
        modifier = Modifier.clickable(enabled = enabled) { open = true },
    )
    if (open) {
        ChoiceDialog(title, options, selected, onSelect, onDismiss = { open = false }, description = description)
    }
}

/** Every option as a radio button; picking one calls [onSelect] and closes. */
@Composable
internal fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    description: String? = null,
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                description?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = value == selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(value)
                                    onDismiss()
                                },
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Text(label)
                    }
                }
            }
        },
        confirm = null,
        dismiss = DialogAction(stringResource(R.string.share_close), onDismiss),
    )
}

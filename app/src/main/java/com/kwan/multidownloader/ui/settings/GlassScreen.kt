package com.kwan.multidownloader.ui.settings

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.GlassLook
import com.kwan.multidownloader.data.settings.GlassSettings
import com.kwan.multidownloader.ui.components.AppButton
import com.kwan.multidownloader.ui.components.AppSlider
import com.kwan.multidownloader.ui.components.GlassSurface
import com.kwan.multidownloader.ui.components.LocalAppBackdrop
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.ProvideGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt
import org.koin.androidx.compose.koinViewModel

/**
 * Settings → Appearance → Glass: glass on or off, its style, and how strong each part of it is.
 * A preview stays pinned at the top; sliders preview their value on this screen while held and save
 * when let go.
 */
@Composable
fun GlassScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val saved = settings.glass
    // A slider's value while it's held; saved when let go, and dropped once the save comes back.
    var draft by remember { mutableStateOf<GlassSettings?>(null) }
    LaunchedEffect(saved) { if (draft == saved) draft = null }
    val glass = draft ?: saved
    val defaults = GlassSettings()
    fun preview(change: GlassSettings.() -> GlassSettings) { draft = glass.change() }
    fun save(value: GlassSettings) = viewModel.update { it.copy(glass = value) }
    fun saveDraft() = draft?.let(::save)

    // This screen shows the unsaved look, so the preview and the thumbs follow the sliders.
    // The preview stays at the top while the settings below it scroll, so every change shows.
    ProvideGlass(glass, LocalAppBackdrop.current) {
        // The preview is pinned, so it starts below a glass top bar rather than under it.
        Column(modifier = modifier.fillMaxSize().padding(top = LocalTopContentPadding.current)) {
            GlassPreview(enabled = glass.enabled)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp + LocalBottomContentPadding.current),
            ) {
                SwitchRow(
                    title = stringResource(R.string.glass_enabled),
                    summary = stringResource(R.string.glass_enabled_hint),
                    checked = glass.enabled,
                    onCheckedChange = { on -> viewModel.update { it.withGlass(on) } },
                )
                ChoiceRow(
                    title = stringResource(R.string.glass_look),
                    options = listOf(
                        GlassLook.FROSTED to stringResource(R.string.glass_look_frosted),
                        GlassLook.CLEAR to stringResource(R.string.glass_look_clear),
                    ),
                    selected = glass.look,
                    onSelect = { look -> save(glass.copy(look = look)) },
                )
                SwitchRow(
                    title = stringResource(R.string.glass_reduce_transparency),
                    summary = stringResource(R.string.glass_reduce_transparency_hint),
                    checked = glass.reduceTransparency,
                    onCheckedChange = { on -> save(glass.copy(reduceTransparency = on)) },
                )
                SwitchRow(
                    title = stringResource(R.string.glass_increase_contrast),
                    summary = stringResource(R.string.glass_increase_contrast_hint),
                    checked = glass.increaseContrast,
                    onCheckedChange = { on -> save(glass.copy(increaseContrast = on)) },
                )
                val on = glass.enabled
                GlassSliderRow(
                    title = stringResource(R.string.glass_tint),
                    value = glass.tint,
                    default = defaults.tint,
                    range = GlassSettings.TINT_RANGE,
                    enabled = on,
                    onChange = { v -> preview { copy(tint = v) } },
                    onDone = ::saveDraft,
                    onReset = { save(glass.copy(tint = defaults.tint)) },
                )
                // Haze blurs only on Android 12+, and bends light only on 13+.
                GlassSliderRow(
                    title = stringResource(R.string.glass_blur),
                    value = glass.blur,
                    default = defaults.blur,
                    range = GlassSettings.SCALE_RANGE,
                    enabled = on,
                    available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    onChange = { v -> preview { copy(blur = v) } },
                    onDone = ::saveDraft,
                    onReset = { save(glass.copy(blur = defaults.blur)) },
                )
                GlassSliderRow(
                    title = stringResource(R.string.glass_refraction),
                    value = glass.refraction,
                    default = defaults.refraction,
                    range = GlassSettings.SCALE_RANGE,
                    enabled = on,
                    available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    onChange = { v -> preview { copy(refraction = v) } },
                    onDone = ::saveDraft,
                    onReset = { save(glass.copy(refraction = defaults.refraction)) },
                )
                GlassSliderRow(
                    title = stringResource(R.string.glass_strength),
                    value = glass.strength,
                    default = defaults.strength,
                    range = GlassSettings.STRENGTH_RANGE,
                    enabled = on,
                    onChange = { v -> preview { copy(strength = v) } },
                    onDone = ::saveDraft,
                    onReset = { save(glass.copy(strength = defaults.strength)) },
                )
                TextButton(
                    onClick = { save(defaults.copy(enabled = glass.enabled)) },
                    enabled = on && glass.copy(enabled = true) != defaults,
                    modifier = Modifier.align(Alignment.End).padding(horizontal = 8.dp),
                ) {
                    Text(stringResource(R.string.glass_reset_all))
                }
            }
        }
    }
}

/** Stripes and dots under a glass tile with a button and a slider on it, to see what the settings do. */
@Composable
internal fun GlassPreview(enabled: Boolean) {
    val backdrop = rememberHazeState()
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.glass_preview)
    Box(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize().hazeSource(backdrop)) {
            drawRect(colors.surfaceContainerHigh)
            val stripe = 18.dp.toPx()
            var x = -size.height
            while (x < size.width) {
                drawLine(colors.primary.copy(alpha = 0.35f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = stripe / 2)
                x += stripe * 2
            }
            drawCircle(colors.primary, radius = 34.dp.toPx(), center = Offset(size.width * 0.25f, size.height * 0.3f))
            drawCircle(colors.secondary.copy(alpha = 0.7f), radius = 24.dp.toPx(), center = Offset(size.width * 0.8f, size.height * 0.75f))
        }
        GlassSurface(
            shape = RoundedCornerShape(20.dp),
            fallbackColor = colors.surface,
            backdrop = backdrop,
            role = null,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppButton(onClick = {}, enabled = enabled) { Text(stringResource(R.string.settings_glass)) }
                var value by remember { mutableStateOf(0.4f) }
                AppSlider(value = value, onValueChange = { value = it }, enabled = enabled)
            }
        }
    }
}

/** A glass setting: its name, value in percent and a reset, over a slider. */
@Composable
private fun GlassSliderRow(
    title: String,
    value: Float,
    default: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    onReset: () -> Unit,
    available: Boolean = true,
) {
    val usable = enabled && available
    val dim = if (usable) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = dim)
                Text(
                    if (available) stringResource(R.string.glass_percent, (value * 100).roundToInt())
                    else stringResource(R.string.glass_not_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (usable) MaterialTheme.colorScheme.onSurfaceVariant else dim,
                )
            }
            IconButton(onClick = onReset, enabled = usable && value != default) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.glass_reset, title),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        AppSlider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onDone,
            valueRange = range,
            enabled = usable,
            modifier = Modifier.padding(end = 8.dp),
        )
    }
}

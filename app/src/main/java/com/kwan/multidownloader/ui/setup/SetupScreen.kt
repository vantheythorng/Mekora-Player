package com.kwan.multidownloader.ui.setup

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CallToAction
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kwan.multidownloader.MultiDownloaderApp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.data.settings.Settings
import com.kwan.multidownloader.data.settings.ThemeMode
import com.kwan.multidownloader.ui.components.AppButton
import com.kwan.multidownloader.ui.components.ButtonKind
import com.kwan.multidownloader.ui.components.GlassSurface
import com.kwan.multidownloader.ui.components.LocalGlassEnabled
import com.kwan.multidownloader.ui.language.AppLanguage
import com.kwan.multidownloader.ui.settings.AppIcon
import com.kwan.multidownloader.ui.settings.BatteryMode
import com.kwan.multidownloader.ui.settings.BatteryUsage
import com.kwan.multidownloader.ui.settings.GlassPreview
import com.kwan.multidownloader.ui.settings.SettingsViewModel
import org.koin.androidx.compose.koinViewModel

/** The setup's steps, in order, for everyone. The notice is last: accepting it finishes setup. */
private enum class SetupStep { LANGUAGE, THEME, GLASS, BOTTOM_BAR, ICON, BATTERY, NOTICE }

/**
 * Setup, shown instead of the app until it's finished, on a new install and once after updating from
 * a version without it: the app's language, theme, glass, bottom bar and home screen icon,
 * background battery use, then the personal-use notice, all of them every time (even if the notice
 * was accepted before). Each choice is saved as it's made, so the theme and glass change at once.
 * Skip goes straight to the notice, which must still be accepted. Everything here is in Settings too.
 *
 * [settings] are the loaded ones, so an updating user's own choices show from the first frame.
 */
@Composable
fun SetupScreen(settings: Settings, modifier: Modifier = Modifier, viewModel: SettingsViewModel = koinViewModel()) {
    val steps = SetupStep.entries
    // Saveable: picking a language recreates the activity, and setup carries on from the same step.
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[index]
    BackHandler(enabled = index > 0) { index-- }

    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                StepDots(count = steps.size, current = index, modifier = Modifier.weight(1f))
                if (step != SetupStep.NOTICE) {
                    TextButton(onClick = { index = steps.lastIndex }) { Text(stringResource(R.string.setup_skip)) }
                }
            }
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally { if (forward) it else -it } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it else it } + fadeOut())
                },
                label = "setupStep",
                modifier = Modifier.weight(1f),
            ) { shown ->
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StepContent(steps[shown], settings, viewModel)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (index > 0) {
                    AppButton(kind = ButtonKind.TONAL, onClick = { index-- }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text(stringResource(R.string.setup_back))
                    }
                }
                AppButton(
                    onClick = {
                        if (step == SetupStep.NOTICE) {
                            viewModel.update { it.copy(noticeAccepted = true, setupDone = true) }
                        } else {
                            index++
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    // One line: "Accept and start" (longer in Khmer) shrinks to fit the half-width button.
                    Text(
                        stringResource(if (step == SetupStep.NOTICE) R.string.setup_start else R.string.setup_next),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = LocalTextStyle.current.fontSize),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepContent(step: SetupStep, settings: Settings, viewModel: SettingsViewModel) {
    when (step) {
        SetupStep.LANGUAGE -> LanguageStep()
        SetupStep.THEME -> {
            StepHeader(Icons.Filled.DarkMode, stringResource(R.string.setup_theme_title), stringResource(R.string.setup_theme_text))
            Options {
                listOf(
                    Triple(ThemeMode.DARK, Icons.Filled.DarkMode, R.string.settings_theme_dark),
                    Triple(ThemeMode.LIGHT, Icons.Filled.LightMode, R.string.settings_theme_light),
                    Triple(ThemeMode.SYSTEM, Icons.Filled.BrightnessAuto, R.string.settings_theme_system),
                ).forEach { (theme, icon, label) ->
                    OptionCard(
                        selected = settings.theme == theme,
                        title = stringResource(label),
                        onClick = { viewModel.update { it.copy(theme = theme) } },
                        leading = { Icon(icon, contentDescription = null) },
                    )
                }
            }
        }
        SetupStep.GLASS -> {
            StepHeader(Icons.Filled.BlurOn, stringResource(R.string.setup_glass_title), stringResource(R.string.setup_glass_text))
            GlassPreview(enabled = settings.glass.enabled)
            Options {
                OptionCard(
                    selected = !settings.glass.enabled,
                    title = stringResource(R.string.setup_glass_off),
                    subtitle = stringResource(R.string.setup_glass_off_hint),
                    onClick = { viewModel.update { it.withGlass(false) } },
                )
                OptionCard(
                    selected = settings.glass.enabled,
                    title = stringResource(R.string.setup_glass_on),
                    subtitle = stringResource(R.string.setup_glass_on_hint),
                    onClick = { viewModel.update { it.withGlass(true) } },
                )
            }
            Note(stringResource(R.string.setup_glass_more))
        }
        SetupStep.BOTTOM_BAR -> {
            StepHeader(Icons.Filled.CallToAction, stringResource(R.string.setup_bar_title), stringResource(R.string.setup_bar_text))
            val glass = settings.glass.enabled
            BottomBarPreview(settings.shownBottomBar)
            Options {
                listOf(
                    Triple(BottomBarStyle.COMPACT, R.string.settings_bottom_bar_compact, R.string.setup_bar_compact_hint),
                    Triple(BottomBarStyle.FULL, R.string.settings_bottom_bar_full, R.string.setup_bar_full_hint),
                    Triple(BottomBarStyle.FLOATING, R.string.settings_bottom_bar_floating, R.string.setup_bar_floating_hint),
                ).forEach { (style, label, hint) ->
                    OptionCard(
                        selected = settings.shownBottomBar == style,
                        title = stringResource(label),
                        subtitle = stringResource(hint),
                        // Glass only has the Floating bar, as in Settings.
                        enabled = !glass || style == BottomBarStyle.FLOATING,
                        onClick = { viewModel.update { it.copy(bottomBarStyle = style) } },
                    )
                }
            }
            if (glass) Note(stringResource(R.string.settings_bottom_bar_glass_locked))
        }
        SetupStep.ICON -> IconStep()
        SetupStep.BATTERY -> BatteryStep()
        SetupStep.NOTICE -> {
            StepHeader(Icons.Filled.Info, stringResource(R.string.notice_title), null)
            listOf(R.string.notice_personal_use, R.string.notice_copyright, R.string.notice_privacy).forEach {
                Text(stringResource(it), style = MaterialTheme.typography.bodyLarge)
            }
            Note(stringResource(R.string.setup_later))
        }
    }
}

/** English or Khmer; picking one saves it and redraws the app in it, staying on this step. */
@Composable
private fun LanguageStep() {
    val activity = LocalActivity.current
    val context = LocalContext.current
    val current = remember { AppLanguage.current(context) }
    StepHeader(
        Icons.Filled.Language,
        stringResource(R.string.setup_welcome, stringResource(R.string.app_name)),
        stringResource(R.string.setup_language_text),
    )
    Options {
        AppLanguage.entries.forEach { language ->
            OptionCard(
                selected = language == current,
                title = language.nativeName,
                onClick = {
                    if (language != current) {
                        AppLanguage.save(context, language)
                        (context.applicationContext as MultiDownloaderApp).applyLanguage()
                        activity?.recreate()
                    }
                },
                leading = { Text(language.flag, fontSize = 28.sp) },
            )
        }
    }
}

/** The home screen icon, each drawn as a launcher shows it; it changes once the app is in the background. */
@Composable
private fun IconStep() {
    val context = LocalContext.current
    var current by remember { mutableStateOf(AppIcon.current(context)) }
    StepHeader(Icons.Filled.Apps, stringResource(R.string.app_icon), stringResource(R.string.setup_icon_text))
    Options {
        AppIcon.entries.forEach { icon ->
            OptionCard(
                selected = icon == current,
                title = stringResource(icon.labelRes),
                subtitle = stringResource(icon.hintRes),
                onClick = {
                    AppIcon.choose(context, icon)
                    current = icon
                },
                leading = { AppIconImage(icon, Modifier.size(52.dp)) },
            )
        }
    }
    Note(stringResource(R.string.app_icon_when))
}

/**
 * [icon] as a round launcher icon: its adaptive layers, cropped to the middle 72 of their 108dp as
 * launchers do.
 */
@Composable
private fun AppIconImage(icon: AppIcon, modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape), contentAlignment = Alignment.Center) {
        val layer = Modifier.fillMaxSize().scale(108f / 72f)
        Image(painterResource(icon.background), contentDescription = null, modifier = layer)
        Image(painterResource(icon.foreground), contentDescription = null, modifier = layer)
    }
}

/** Background battery use: its state, and the system dialog or page that allows it. Optional. */
@Composable
private fun BatteryStep() {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(BatteryUsage.mode(context)) }
    // The user changes it in a system dialog or page; re-read it when they come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { mode = BatteryUsage.mode(context) }
    val allowed = mode == BatteryMode.UNRESTRICTED
    StepHeader(
        if (allowed) Icons.Filled.BatteryFull else Icons.Filled.BatteryAlert,
        stringResource(R.string.setup_battery_title),
        stringResource(R.string.setup_battery_text),
    )
    if (allowed) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.setup_battery_allowed), style = MaterialTheme.typography.titleMedium)
        }
    } else {
        Text(
            stringResource(
                if (mode == BatteryMode.RESTRICTED) R.string.settings_battery_restricted else R.string.settings_battery_optimized,
            ),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.titleMedium,
        )
        AppButton(
            onClick = {
                try {
                    context.startActivity(BatteryUsage.intentFor(context, mode))
                } catch (e: ActivityNotFoundException) {
                    // Some OEM builds drop the request dialog; the app info page always exists.
                    context.startActivity(BatteryUsage.appDetails(context))
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            // Restricted can't be lifted by the dialog: that one opens the battery page instead.
            Text(stringResource(if (mode == BatteryMode.RESTRICTED) R.string.setup_battery_open else R.string.setup_battery_allow))
        }
        Note(stringResource(R.string.setup_battery_optional))
    }
}

@Composable
private fun StepHeader(icon: ImageVector, title: String, text: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (text != null) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** One-of-several options, read out as a group. */
@Composable
private fun Options(content: @Composable () -> Unit) {
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}

/**
 * A choice: a card with an optional [leading] icon or flag, [title] and [subtitle], and a radio mark.
 * The chosen one is smoked glass with glass on, the soft tint with it off.
 */
@Composable
private fun OptionCard(
    selected: Boolean,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalGlassEnabled.current
    GlassSurface(
        shape = RoundedCornerShape(16.dp),
        fallbackColor = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
        emphasis = selected,
        contentColor = when {
            glass -> Color.Unspecified
            selected -> colors.onSecondaryContainer
            else -> colors.onSurface
        },
        onClick = onClick,
        enabled = enabled,
        role = Role.RadioButton,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .semantics { this.selected = selected },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            leading?.invoke()
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(alpha = 0.75f))
                }
            }
            Icon(if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked, contentDescription = null)
        }
    }
}

/** Where setup is: a dot per step, the current one a wider pill. */
@Composable
private fun StepDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.setup_step, current + 1, count)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 24.dp else 8.dp, label = "stepDot")
            val color = if (i <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.width(width).height(8.dp).background(color, CircleShape))
        }
    }
}

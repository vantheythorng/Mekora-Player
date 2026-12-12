package com.kwan.multidownloader.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.text.format.DateUtils
import android.widget.Toast
import androidx.annotation.Keep
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kwan.multidownloader.BuildConfig
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.data.settings.FileNameStyle
import com.kwan.multidownloader.data.settings.SaveLocation
import com.kwan.multidownloader.data.settings.Settings
import com.kwan.multidownloader.data.settings.ThemeMode
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.domain.Quality
import com.kwan.multidownloader.ui.components.dropUnlessResumed
import com.kwan.multidownloader.ui.components.qualityLabel
import org.koin.androidx.compose.koinViewModel

/**
 * The pages the Settings list opens, each with its title and its row's icon. Kept whole by R8:
 * it's a navigation argument ([com.kwan.multidownloader.SettingsPageRoute]), and Navigation
 * finds an enum by its full class name, so a renamed one crashes the app as it starts.
 */
@Keep
enum class SettingsPage(val titleRes: Int, val icon: ImageVector) {
    DOWNLOADS(R.string.settings_downloads, Icons.Filled.Download),
    SHARING(R.string.settings_sharing, Icons.Filled.Share),
    APPEARANCE(R.string.settings_appearance, Icons.Filled.Palette),
    DOWNLOADER(R.string.settings_ytdlp, Icons.Filled.SystemUpdate),
    PRIVACY(R.string.settings_privacy, Icons.Filled.PrivacyTip),
    ABOUT(R.string.settings_about, Icons.Filled.Info),
}

/**
 * One Settings page, under the shared top bar with [page]'s title and a back button. Each has its
 * own [SettingsViewModel]; they all read and save the same settings.
 */
@Composable
fun SettingsPageScreen(
    page: SettingsPage,
    onOpenGlass: () -> Unit,
    onOpenLicences: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsColumn(modifier) {
        when (page) {
            SettingsPage.DOWNLOADS -> DownloadsPage(settings, viewModel)
            SettingsPage.SHARING -> SharingPage(settings, viewModel)
            SettingsPage.APPEARANCE -> AppearancePage(settings, viewModel, onOpenGlass)
            SettingsPage.DOWNLOADER -> DownloaderPage(settings, viewModel)
            SettingsPage.PRIVACY -> PrivacyPage()
            SettingsPage.ABOUT -> AboutPage(onOpenLicences)
        }
    }
}

@Composable
private fun DownloadsPage(settings: Settings, viewModel: SettingsViewModel) {
    ChoiceRow(
        title = stringResource(R.string.settings_default_format),
        options = listOf(
            MediaType.AUDIO_MP3 to stringResource(R.string.format_audio),
            MediaType.VIDEO_MP4 to stringResource(R.string.format_video),
        ),
        selected = settings.defaultType,
        onSelect = { type -> viewModel.update { it.copy(defaultType = type) } },
    )
    ChoiceRow(
        title = stringResource(R.string.settings_video_quality),
        options = Quality.options(MediaType.VIDEO_MP4).map { it to qualityLabel(it) },
        selected = settings.defaultVideoQuality,
        onSelect = { quality -> viewModel.update { it.copy(defaultVideoQuality = quality) } },
    )
    ChoiceRow(
        title = stringResource(R.string.settings_mp3_bitrate),
        options = Quality.AUDIO_BITRATES.map { it to qualityLabel(Quality.audio(it)) },
        selected = settings.mp3Bitrate,
        onSelect = { kbps -> viewModel.update { it.copy(mp3Bitrate = kbps) } },
    )
    ChoiceRow(
        title = stringResource(R.string.settings_save_location),
        options = listOf(
            SaveLocation.MUSIC_MOVIES to stringResource(R.string.settings_save_music_movies),
            SaveLocation.DOWNLOADS to stringResource(R.string.settings_save_downloads),
        ),
        selected = settings.saveLocation,
        onSelect = { location -> viewModel.update { it.copy(saveLocation = location) } },
    )
    ChoiceRow(
        title = stringResource(R.string.settings_file_name),
        options = listOf(
            FileNameStyle.TITLE to stringResource(R.string.settings_file_name_title),
            FileNameStyle.ID to stringResource(R.string.settings_file_name_id),
        ),
        selected = settings.fileNameStyle,
        onSelect = { style -> viewModel.update { it.copy(fileNameStyle = style) } },
        description = stringResource(R.string.settings_file_name_hint),
    )
    ChoiceRow(
        title = stringResource(R.string.settings_concurrent),
        options = (Settings.MIN_CONCURRENT..Settings.MAX_CONCURRENT).map { it to it.toString() },
        selected = settings.maxConcurrent,
        onSelect = { count -> viewModel.update { it.copy(maxConcurrent = count) } },
    )
    SwitchRow(
        title = stringResource(R.string.settings_wifi_only),
        summary = stringResource(R.string.settings_wifi_only_hint),
        checked = settings.wifiOnly,
        onCheckedChange = viewModel::setWifiOnly,
    )
    SwitchRow(
        title = stringResource(R.string.settings_embed_thumbnail),
        summary = stringResource(R.string.settings_embed_thumbnail_hint),
        checked = settings.embedThumbnail,
        onCheckedChange = { on -> viewModel.update { it.copy(embedThumbnail = on) } },
    )
    SwitchRow(
        title = stringResource(R.string.settings_embed_metadata),
        summary = stringResource(R.string.settings_embed_metadata_hint),
        checked = settings.embedMetadata,
        onCheckedChange = { on -> viewModel.update { it.copy(embedMetadata = on) } },
    )
    SwitchRow(
        title = stringResource(R.string.settings_aria2c),
        summary = stringResource(R.string.settings_aria2c_hint),
        checked = settings.useAria2c,
        onCheckedChange = { on -> viewModel.update { it.copy(useAria2c = on) } },
    )
    SectionHeader(R.string.settings_background)
    BatteryUsageRow()
}

@Composable
private fun SharingPage(settings: Settings, viewModel: SettingsViewModel) {
    ChoiceRow(
        title = stringResource(R.string.settings_quick_download),
        options = listOf(
            null to stringResource(R.string.settings_quick_ask),
            MediaType.AUDIO_MP3 to stringResource(R.string.settings_quick_mp3),
            MediaType.VIDEO_MP4 to stringResource(R.string.settings_quick_video),
        ),
        selected = settings.quickDownload,
        onSelect = { type -> viewModel.update { it.copy(quickDownload = type) } },
    )
    Hint(stringResource(R.string.settings_quick_hint))
    SwitchRow(
        title = stringResource(R.string.settings_suggest_copied_links),
        summary = stringResource(R.string.settings_suggest_copied_links_summary),
        checked = settings.suggestCopiedLinks,
        onCheckedChange = { on -> viewModel.update { it.copy(suggestCopiedLinks = on) } },
    )
}

@Composable
private fun DownloaderPage(settings: Settings, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val resources = LocalResources.current
    // Update now's result.
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val text = when (message) {
                is SettingsMessage.Text -> resources.getString(message.res, *message.args.toTypedArray())
            }
            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        }
    }
    val version by viewModel.extractorVersion.collectAsStateWithLifecycle()
    val lastCheck by viewModel.lastExtractorCheck.collectAsStateWithLifecycle()
    val updating by viewModel.updating.collectAsStateWithLifecycle()

    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_ytdlp_update_now)) },
        supportingContent = {
            Column {
                Text(stringResource(R.string.settings_ytdlp_version, version ?: stringResource(R.string.settings_ytdlp_bundled)))
                Text(
                    if (lastCheck == 0L) stringResource(R.string.settings_ytdlp_never_checked)
                    else stringResource(
                        R.string.settings_ytdlp_last_checked,
                        DateUtils.getRelativeTimeSpanString(lastCheck, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                    )
                )
            }
        },
        leadingContent = { Icon(Icons.Filled.SystemUpdate, contentDescription = null) },
        trailingContent = {
            if (updating) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
        },
        modifier = Modifier.clickable(enabled = !updating, onClick = viewModel::updateExtractorNow),
    )
    SwitchRow(
        title = stringResource(R.string.settings_ytdlp_auto),
        summary = stringResource(R.string.settings_ytdlp_auto_hint),
        checked = settings.autoUpdateExtractor,
        onCheckedChange = { on -> viewModel.update { it.copy(autoUpdateExtractor = on) } },
    )
}

@Composable
private fun AppearancePage(settings: Settings, viewModel: SettingsViewModel, onOpenGlass: () -> Unit) {
    ChoiceRow(
        title = stringResource(R.string.settings_theme),
        options = listOf(
            ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
            ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
            ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
        ),
        selected = settings.theme,
        onSelect = { theme -> viewModel.update { it.copy(theme = theme) } },
    )
    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_glass)) },
        supportingContent = {
            Text(stringResource(if (settings.glass.enabled) R.string.settings_glass_on else R.string.settings_glass_off))
        },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onOpenGlass.dropUnlessResumed()),
    )
    // Glass only has the Floating bar, so the choice is locked while glass is on.
    ChoiceRow(
        title = stringResource(R.string.settings_bottom_bar),
        options = listOf(
            BottomBarStyle.COMPACT to stringResource(R.string.settings_bottom_bar_compact),
            BottomBarStyle.FULL to stringResource(R.string.settings_bottom_bar_full),
            BottomBarStyle.FLOATING to stringResource(R.string.settings_bottom_bar_floating),
        ),
        selected = settings.shownBottomBar,
        onSelect = { style -> viewModel.update { it.copy(bottomBarStyle = style) } },
        enabled = !settings.glass.enabled,
        disabledNote = stringResource(R.string.settings_bottom_bar_glass_locked),
    )
    AppIconRow()
    // Wallpaper colours only exist on Android 12+.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SwitchRow(
            title = stringResource(R.string.settings_dynamic_color),
            summary = stringResource(R.string.settings_dynamic_color_hint),
            checked = settings.dynamicColor,
            onCheckedChange = { on -> viewModel.update { it.copy(dynamicColor = on) } },
        )
    }
}

/** The home screen icon; it changes once the app is in the background. */
@Composable
private fun AppIconRow() {
    val context = LocalContext.current
    var current by remember { mutableStateOf(AppIcon.current(context)) }
    ChoiceRow(
        title = stringResource(R.string.app_icon),
        options = AppIcon.entries.map { it to stringResource(it.labelRes) },
        selected = current,
        onSelect = { icon ->
            AppIcon.choose(context, icon)
            current = icon
        },
        description = stringResource(R.string.app_icon_when),
    )
}

/** Plain-language summary of what the app does with data; keep it in line with the backup rules and network use. */
@Composable
private fun PrivacyPage() {
    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_privacy_title)) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                listOf(
                    R.string.settings_privacy_no_collection,
                    R.string.settings_privacy_local,
                    R.string.settings_privacy_network,
                ).forEach { Text("• " + stringResource(it)) }
            }
        },
        leadingContent = { Icon(Icons.Filled.PrivacyTip, contentDescription = null) },
    )
}

@Composable
private fun AboutPage(onOpenLicences: () -> Unit) {
    val context = LocalContext.current
    ListItem(
        headlineContent = { Text(stringResource(R.string.app_name)) },
        supportingContent = {
            Column {
                Text(stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME))
                Text(stringResource(R.string.settings_about_notice))
            }
        },
    )
    ListItem(
        headlineContent = { Text(stringResource(R.string.licences_title)) },
        supportingContent = { Text(stringResource(R.string.licences_summary)) },
        leadingContent = { Icon(Icons.Filled.Gavel, contentDescription = null) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onOpenLicences.dropUnlessResumed()),
    )
    val sourceUrl = stringResource(R.string.settings_about_source_url)
    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_about_source)) },
        supportingContent = { Text(stringResource(R.string.settings_about_source_label)) },
        leadingContent = { Icon(Icons.Filled.Code, contentDescription = null) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
        modifier = Modifier.clickable(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, sourceUrl.toUri()))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
                }
            }.dropUnlessResumed(),
        ),
    )
}

@Composable
private fun BatteryUsageRow() {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(BatteryUsage.mode(context)) }
    // The user changes this in a system dialog or settings page; re-read it when they come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { mode = BatteryUsage.mode(context) }

    val (statusRes, hintRes) = when (mode) {
        BatteryMode.UNRESTRICTED -> R.string.settings_battery_unrestricted to R.string.settings_battery_hint_unrestricted
        BatteryMode.OPTIMIZED -> R.string.settings_battery_optimized to R.string.settings_battery_hint_optimized
        BatteryMode.RESTRICTED -> R.string.settings_battery_restricted to R.string.settings_battery_hint_restricted
    }
    val icon: ImageVector = if (mode == BatteryMode.UNRESTRICTED) Icons.Filled.BatteryFull else Icons.Filled.BatteryAlert
    ListItem(
        headlineContent = { Text(stringResource(R.string.settings_battery)) },
        supportingContent = {
            Column {
                Text(
                    stringResource(statusRes),
                    color = if (mode == BatteryMode.UNRESTRICTED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Text(stringResource(hintRes))
            }
        },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        modifier = Modifier.clickable(
            onClick = {
                try {
                    context.startActivity(BatteryUsage.intentFor(context, mode))
                } catch (e: ActivityNotFoundException) {
                    // Some OEM builds drop the request dialog; the app info page always exists.
                    context.startActivity(BatteryUsage.appDetails(context))
                }
            }.dropUnlessResumed(),
        ),
    )
}

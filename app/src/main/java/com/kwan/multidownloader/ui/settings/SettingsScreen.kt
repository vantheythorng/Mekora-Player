package com.kwan.multidownloader.ui.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kwan.multidownloader.BuildConfig
import com.kwan.multidownloader.MultiDownloaderApp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.SaveLocation
import com.kwan.multidownloader.data.settings.Settings
import com.kwan.multidownloader.data.settings.ThemeMode
import com.kwan.multidownloader.domain.MediaType
import com.kwan.multidownloader.ui.components.dropUnlessResumed
import com.kwan.multidownloader.ui.language.AppLanguage
import org.koin.androidx.compose.koinViewModel

/**
 * The Settings tab: a short list in rounded groups. Each row shows its current values and opens
 * its page ([SettingsPage]); Language opens its picker in place.
 */
@Composable
fun SettingsScreen(
    onOpenPage: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val version by viewModel.extractorVersion.collectAsStateWithLifecycle()

    @Composable
    fun PageRow(page: SettingsPage, summary: String?) {
        SettingsLinkRow(page.icon, stringResource(page.titleRes), summary, onClick = { onOpenPage(page) }.dropUnlessResumed())
    }

    SettingsColumn(modifier) {
        SettingsGroup {
            PageRow(SettingsPage.DOWNLOADS, downloadsSummary(settings))
            SettingsGroupDivider()
            PageRow(SettingsPage.SHARING, sharingSummary(settings))
        }
        SettingsGroup {
            PageRow(SettingsPage.APPEARANCE, appearanceSummary(settings))
            SettingsGroupDivider()
            LanguageRow()
        }
        SettingsGroup {
            PageRow(
                SettingsPage.DOWNLOADER,
                stringResource(R.string.settings_ytdlp_version, version ?: stringResource(R.string.settings_ytdlp_bundled)),
            )
        }
        SettingsGroup {
            PageRow(SettingsPage.PRIVACY, stringResource(R.string.settings_privacy_title))
            SettingsGroupDivider()
            PageRow(SettingsPage.ABOUT, stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME))
        }
    }
}

/** "Audio (MP3) · Music and Movies folders". */
@Composable
private fun downloadsSummary(settings: Settings): String = listOf(
    stringResource(if (settings.defaultType == MediaType.VIDEO_MP4) R.string.format_video else R.string.format_audio),
    stringResource(
        when (settings.saveLocation) {
            SaveLocation.MUSIC_MOVIES -> R.string.settings_save_music_movies
            SaveLocation.DOWNLOADS -> R.string.settings_save_downloads
        },
    ),
).joinToString(" · ")

/** What sharing a link does: ask, or always MP3 or video. */
@Composable
private fun sharingSummary(settings: Settings): String = stringResource(
    when (settings.quickDownload) {
        null -> R.string.settings_quick_ask
        MediaType.AUDIO_MP3 -> R.string.settings_quick_mp3
        MediaType.VIDEO_MP4 -> R.string.settings_quick_video
    },
)

/** "Dark · Glass: On". */
@Composable
private fun appearanceSummary(settings: Settings): String {
    val theme = stringResource(
        when (settings.theme) {
            ThemeMode.SYSTEM -> R.string.settings_theme_system
            ThemeMode.LIGHT -> R.string.settings_theme_light
            ThemeMode.DARK -> R.string.settings_theme_dark
        },
    )
    val glass = stringResource(if (settings.glass.enabled) R.string.settings_glass_on else R.string.settings_glass_off)
    return "$theme · ${stringResource(R.string.settings_glass)}: $glass"
}

/** English or Khmer, each with its flag and its own name; picking one redraws the app in it. */
@Composable
private fun LanguageRow() {
    val activity = LocalActivity.current
    val context = LocalContext.current
    val current = remember { AppLanguage.current(context) }
    var open by remember { mutableStateOf(false) }
    val title = stringResource(R.string.settings_language)
    SettingsLinkRow(Icons.Filled.Language, title, current.label, onClick = { open = true }, opensPage = false)
    if (open) {
        ChoiceDialog(
            title = title,
            options = AppLanguage.entries.map { it to it.label },
            selected = current,
            onSelect = { language ->
                if (language != current) {
                    AppLanguage.save(context, language)
                    (context.applicationContext as MultiDownloaderApp).applyLanguage()
                    activity?.recreate()
                }
            },
            onDismiss = { open = false },
        )
    }
}

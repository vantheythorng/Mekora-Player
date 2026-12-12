package com.kwan.multidownloader.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.kwan.multidownloader.R
import com.kwan.multidownloader.ui.components.LocalBottomContentPadding
import com.kwan.multidownloader.ui.components.LocalTopContentPadding
import com.kwan.multidownloader.ui.components.dropUnlessResumed

/** One bundled component: [licence] is the SPDX-style name, [url] its project or licence page. */
private data class Component(val name: String, val licence: String, val usedForRes: Int, val url: String)

// Only the main projects the app is built on; supporting libraries aren't listed.
private val components = listOf(
    Component("yt-dlp", "Unlicense", R.string.licence_use_ytdlp, "https://github.com/yt-dlp/yt-dlp"),
    Component("youtubedl-android", "GPL-3.0", R.string.licence_use_youtubedl, "https://github.com/yausername/youtubedl-android"),
    Component("FFmpeg", "LGPL-2.1 / GPL-2.0", R.string.licence_use_ffmpeg, "https://ffmpeg.org/legal.html"),
    Component("Python", "PSF License", R.string.licence_use_python, "https://docs.python.org/3/license.html"),
    Component("aria2", "GPL-2.0", R.string.licence_use_aria2, "https://github.com/aria2/aria2"),
    Component("QuickJS", "MIT", R.string.licence_use_quickjs, "https://bellard.org/quickjs/"),
    Component("Simple Icons", "CC0-1.0", R.string.licence_use_simpleicons, "https://simpleicons.org"),
    Component("Geist", "OFL-1.1", R.string.licence_use_geist, "https://github.com/vercel/geist-font"),
)

@Composable
fun LicencesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(top = LocalTopContentPadding.current, bottom = LocalBottomContentPadding.current)) {
        item {
            Text(
                stringResource(R.string.licences_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        items(components, key = { it.name }) { component ->
            ListItem(
                headlineContent = { Text(component.name) },
                supportingContent = { Text("${component.licence} · ${stringResource(component.usedForRes)}") },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                modifier = Modifier.clickable(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, component.url.toUri()))
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(context, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
                        }
                    }.dropUnlessResumed(),
                ),
            )
            HorizontalDivider()
        }
    }
}

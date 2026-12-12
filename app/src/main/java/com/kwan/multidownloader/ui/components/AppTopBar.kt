package com.kwan.multidownloader.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.ui.theme.softTint

/** The "Compact top and bottom bars" setting, provided at the app root for every screen's bars. */
val LocalCompactBars = staticCompositionLocalOf { true }

/** Material 2 app bar height; Material 3's top app bar is 64dp. */
val CompactBarHeight: Dp = 56.dp

/** Top bar height for the current mode: the only thing the compact setting changes about top bars. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun topBarHeight(): Dp = if (LocalCompactBars.current) CompactBarHeight else TopAppBarDefaults.TopAppBarExpandedHeight

/** Screen title bar: a fixed, non-collapsing single row with the title centred, 56dp compact or 64dp standard. [onBack] adds an up arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null) {
    CenterAlignedTopAppBar(
        title = { Text(title) },
        navigationIcon = { if (onBack != null) BackButton(onBack) },
        expandedHeight = topBarHeight(),
    )
}

/** Every top bar's back button: a "<" on a softly tinted circle. */
@Composable
fun BackButton(onClick: () -> Unit) {
    // ArrowBackIosNew is centred, unlike ArrowBackIos, but has no RTL variant: flip it by hand.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.softTint),
    ) {
        Icon(
            Icons.Filled.ArrowBackIosNew,
            contentDescription = stringResource(R.string.navigate_up),
            modifier = Modifier.size(20.dp).graphicsLayer { if (rtl) scaleX = -1f },
        )
    }
}

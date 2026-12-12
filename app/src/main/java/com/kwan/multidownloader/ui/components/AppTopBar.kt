package com.kwan.multidownloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kwan.multidownloader.R
import com.kwan.multidownloader.data.settings.BottomBarStyle
import com.kwan.multidownloader.ui.theme.softTint

/** Material 2 app bar height; Material 3's top app bar is 64dp. */
val CompactBarHeight: Dp = 56.dp

/** Top bar height: Material 3's 64dp with the Full size bottom bar, 56dp with Compact or Floating. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun topBarHeight(): Dp =
    if (LocalBottomBarStyle.current == BottomBarStyle.FULL) TopAppBarDefaults.TopAppBarExpandedHeight else CompactBarHeight

/**
 * Screen title bar: a fixed, non-collapsing single row, 56dp compact or 64dp standard. [onBack] adds
 * an up arrow. With [scrollBehavior] connected to the content (`Modifier.nestedScroll`), the bar
 * turns [appTopBarColors]' scrolled colour while content is under it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, scrollBehavior: TopAppBarScrollBehavior? = null) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { if (onBack != null) BackButton(onBack) },
        expandedHeight = topBarHeight(),
        colors = appTopBarColors(),
        scrollBehavior = scrollBehavior,
    )
}

/** Every top bar: the page colour at rest, [ColorScheme.surfaceContainerHigh] while content scrolls under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun appTopBarColors(): TopAppBarColors =
    TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh)

/** The same two colours for a top area that isn't a [TopAppBar] (Library's search bar and tabs), animated alike. */
@Composable
fun animatedTopBarColor(scrolled: Boolean): Color {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(if (scrolled) colors.surfaceContainerHigh else colors.surface, label = "topBarColor")
    return color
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

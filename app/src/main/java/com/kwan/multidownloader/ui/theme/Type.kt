package com.kwan.multidownloader.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import com.kwan.multidownloader.R

/**
 * Geist (Vercel, SIL Open Font License 1.1), the four weights the app uses. It has no Khmer letters:
 * Khmer text falls back to the phone's own Khmer font.
 */
val Geist = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
    Font(R.font.geist_bold, FontWeight.Bold),
)

private val Material = Typography()

/**
 * No font padding: the text box is the line height, with nothing added above the first line or below
 * the last (`Trim.Both`), and the glyphs centred in it. Rows, chips and bars then centre their text
 * on what's visible rather than on the font's extra room.
 */
private fun TextStyle.geist() = copy(
    fontFamily = Geist,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both),
)

/** Material 3's sizes and weights, every style in Geist with no font padding. */
val Typography = Typography(
    displayLarge = Material.displayLarge.geist(),
    displayMedium = Material.displayMedium.geist(),
    displaySmall = Material.displaySmall.geist(),
    headlineLarge = Material.headlineLarge.geist(),
    headlineMedium = Material.headlineMedium.geist(),
    headlineSmall = Material.headlineSmall.geist(),
    titleLarge = Material.titleLarge.geist(),
    titleMedium = Material.titleMedium.geist(),
    titleSmall = Material.titleSmall.geist(),
    bodyLarge = Material.bodyLarge.geist(),
    bodyMedium = Material.bodyMedium.geist(),
    bodySmall = Material.bodySmall.geist(),
    labelLarge = Material.labelLarge.geist(),
    labelMedium = Material.labelMedium.geist(),
    labelSmall = Material.labelSmall.geist(),
)

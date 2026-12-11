package com.kwan.multidownloader.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** The play position from [position], read four times a second while on screen. */
@Composable
fun rememberPlaybackPosition(position: () -> Long): Long {
    val read by rememberUpdatedState(position)
    var positionMs by remember { mutableLongStateOf(position()) }
    LaunchedEffect(Unit) {
        while (true) {
            positionMs = read()
            delay(250)
        }
    }
    return positionMs
}

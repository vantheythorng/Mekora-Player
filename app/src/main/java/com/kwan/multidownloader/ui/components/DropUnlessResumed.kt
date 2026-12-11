package com.kwan.multidownloader.ui.components

import androidx.annotation.CheckResult
import androidx.compose.runtime.Composable
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.dropUnlessResumed as lifecycleDropUnlessResumed

/**
 * This click handler, but run only while [lifecycleOwner] is RESUMED, so a quick second tap is dropped.
 *
 * Navigating takes the screen's back stack entry out of RESUMED, and opening another app pauses the
 * activity, so a double tap navigates or opens once:
 *
 *     onClick = { navController.navigate(LicencesRoute) }.dropUnlessResumed()
 *
 * Inside a NavHost destination the default owner is that destination's back stack entry. Outside it,
 * as in the app bars, the default is the activity, which stays RESUMED while navigating: pass the back
 * stack entry instead.
 */
@CheckResult
@Composable
fun (() -> Unit).dropUnlessResumed(lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current): () -> Unit =
    lifecycleDropUnlessResumed(lifecycleOwner, this)

package com.kwan.multidownloader.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.kwan.multidownloader.domain.Platform

/**
 * Opens a site's own app, to find something to download; without it, its Play Store page.
 * The packages are also listed under <queries> in the manifest, or Android 11+ hides them.
 */
object PlatformApps {

    /** Each site's app ids, the usual one first (that's the one the Play Store opens). */
    fun packagesFor(platform: Platform): List<String> = when (platform) {
        Platform.YOUTUBE -> listOf("com.google.android.youtube")
        Platform.YT_MUSIC -> listOf("com.google.android.apps.youtube.music")
        Platform.FACEBOOK -> listOf("com.facebook.katana", "com.facebook.lite")
        // TikTok has a different app id in some regions.
        Platform.TIKTOK -> listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        Platform.X -> listOf("com.twitter.android")
        Platform.INSTAGRAM -> listOf("com.instagram.android")
        Platform.PINTEREST -> listOf("com.pinterest")
        Platform.OTHER -> emptyList()
    }

    fun open(context: Context, platform: Platform) {
        val packages = packagesFor(platform)
        val launch = packages.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
        if (launch != null && start(context, launch)) return
        val id = packages.firstOrNull() ?: return
        // The Play Store app, or its web page when there's no store on the phone.
        if (start(context, Intent(Intent.ACTION_VIEW, "market://details?id=$id".toUri()))) return
        start(context, Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$id".toUri()))
    }

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}

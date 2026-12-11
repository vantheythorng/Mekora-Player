package com.kwan.multidownloader

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.kwan.multidownloader.data.AudioClipper
import com.kwan.multidownloader.di.allModules
import com.kwan.multidownloader.share.ShareShortcuts
import com.kwan.multidownloader.ui.components.AudioArtFetcher
import com.kwan.multidownloader.work.DownloadNotifications
import com.kwan.multidownloader.work.ExtractorUpdateWorker
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

class MultiDownloaderApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MultiDownloaderApp)
            // Initialises WorkManager with Koin's factory; the default initializer is removed in the manifest.
            workManagerFactory()
            modules(allModules)
        }
        get<DownloadNotifications>().createChannels()
        ExtractorUpdateWorker.schedule(this)
        ShareShortcuts.publish(this)
        val clipper = get<AudioClipper>()
        Thread(clipper::deleteOldClips, "clip-cleanup").start()
    }

    /** Coil's loader, which can also read the cover art inside audio files on the phone. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(AudioArtFetcher.Factory())
                add(AudioArtFetcher.Key())
            }
            .build()
}

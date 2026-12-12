package com.kwan.multidownloader.di

import androidx.room.Room
import com.kwan.multidownloader.data.AudioClipper
import com.kwan.multidownloader.data.DownloadPaths
import com.kwan.multidownloader.data.DownloadRepository
import com.kwan.multidownloader.data.MediaStoreSaver
import com.kwan.multidownloader.data.PlaylistRepository
import com.kwan.multidownloader.data.RecentPlayRepository
import com.kwan.multidownloader.data.db.AppDatabase
import com.kwan.multidownloader.data.device.DeviceMediaRepository
import com.kwan.multidownloader.data.settings.SettingsRepository
import com.kwan.multidownloader.engine.DownloadEngine
import com.kwan.multidownloader.engine.ExtractorUpdater
import com.kwan.multidownloader.engine.MediaInfoFetcher
import com.kwan.multidownloader.engine.YtDlpEngine
import com.kwan.multidownloader.playback.PlayerConnection
import com.kwan.multidownloader.share.ShareViewModel
import com.kwan.multidownloader.ui.downloads.DownloadsViewModel
import com.kwan.multidownloader.ui.home.DownloadedTracksViewModel
import com.kwan.multidownloader.ui.home.FolderViewModel
import com.kwan.multidownloader.ui.home.HomeTabViewModel
import com.kwan.multidownloader.ui.home.HomeViewModel
import com.kwan.multidownloader.ui.home.PlaylistViewModel
import com.kwan.multidownloader.ui.player.PlayerViewModel
import com.kwan.multidownloader.ui.settings.SettingsViewModel
import com.kwan.multidownloader.work.ConcurrencyGate
import com.kwan.multidownloader.work.DownloadNotifications
import com.kwan.multidownloader.work.DownloadScheduler
import com.kwan.multidownloader.work.DownloadWorker
import com.kwan.multidownloader.work.ExtractorUpdateWorker
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

val appModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::DownloadsViewModel)
    viewModelOf(::ShareViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::PlayerViewModel)
    viewModelOf(::HomeTabViewModel)
    viewModelOf(::DownloadedTracksViewModel)
    viewModel { params -> FolderViewModel(params.get(), get(), get()) }
    viewModel { params -> PlaylistViewModel(params.get(), get()) }
}

val dataModule = module {
    single {
        Room.databaseBuilder(androidContext(), AppDatabase::class.java, AppDatabase.NAME).build()
    }
    single { get<AppDatabase>().downloadDao() }
    single { get<AppDatabase>().playlistDao() }
    single { get<AppDatabase>().recentPlayDao() }
    singleOf(::SettingsRepository)
    singleOf(::MediaStoreSaver)
    singleOf(::DownloadPaths)
    singleOf(::DownloadRepository)
    singleOf(::AudioClipper)
    singleOf(::PlayerConnection)
    singleOf(::DeviceMediaRepository)
    singleOf(::PlaylistRepository)
    singleOf(::RecentPlayRepository)
}

val engineModule = module {
    singleOf(::YtDlpEngine) bind DownloadEngine::class
    single { ExtractorUpdater(get(), get()) }
    singleOf(::MediaInfoFetcher)
}

val workModule = module {
    singleOf(::DownloadNotifications)
    singleOf(::DownloadScheduler)
    singleOf(::ConcurrencyGate)
    workerOf(::DownloadWorker)
    workerOf(::ExtractorUpdateWorker)
}

val allModules = listOf(appModule, dataModule, engineModule, workModule)

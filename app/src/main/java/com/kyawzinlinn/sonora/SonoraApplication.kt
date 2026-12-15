package com.kyawzinlinn.sonora

import com.kyawzinlinn.sonora.common.installAndroidSharedTexts
import android.app.Application
import com.kyawzinlinn.sonora.di.startSonoraKoin
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import okio.Path.Companion.toOkioPath
import javax.inject.Inject
import com.kyawzinlinn.sonora.data.download.LikedSongsAutoDownloader
import com.kyawzinlinn.sonora.common.AppLocale
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltAndroidApp
class SonoraApplication : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var likedSongsAutoDownloader: LikedSongsAutoDownloader

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var widgetSyncer: com.kyawzinlinn.sonora.widget.WidgetSyncer

    @Inject
    lateinit var lyricsOverlayController: com.kyawzinlinn.sonora.feature.player.LyricsOverlayController

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        AppText.init(this)
        installAndroidSharedTexts()
        startSonoraKoin()
        com.kyawzinlinn.sonora.common.CrashLog.install(this)
        // Keep the app language in step with Settings → Language (e.g. a value restored from a
        // backup, or chosen before the app had translations).
        appScope.launch {
            val language = runCatching { preferencesRepository.preferences.first().contentLanguage }.getOrNull()
            if (language != AppLocale.savedTag(this@SonoraApplication)) {
                withContext(Dispatchers.Main) { AppLocale.apply(this@SonoraApplication, language) }
            }
        }
        // Watches liked songs and downloads them when "Auto-download liked songs" is on.
        likedSongsAutoDownloader.start()
        lyricsOverlayController.start(this)
        widgetSyncer.start()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    /**
     * One image loader for the whole app: artwork fades in instead of popping, and covers are
     * kept in memory and on disk so scrolling back and reopening pages is instant.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .crossfade(220)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("artwork_cache").toOkioPath())
                    .maxSizeBytes(256L * 1024 * 1024)
                    .build()
            }
            .build()
}

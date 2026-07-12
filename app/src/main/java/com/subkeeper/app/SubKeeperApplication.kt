package com.subkeeper.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.android.gms.ads.MobileAds
import com.subkeeper.app.notification.NotificationHelper
import com.subkeeper.app.notification.ReconciliationScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@HiltAndroidApp
class SubKeeperApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        ReconciliationScheduler.schedule(this)

        if (BuildConfig.ADS_ENABLED) {
            // MobileAds.initialize()自体は非同期だが、初回のディスクI/O等でアプリ起動を
            // わずかにでも遅らせないよう、あえてバックグラウンドディスパッチャ上で呼び出す。
            CoroutineScope(Dispatchers.Default).launch {
                MobileAds.initialize(this@SubKeeperApplication)
            }
        }
    }
}

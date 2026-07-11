package com.subkeeper.app.notification

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** アプリ起動時に一度だけ呼び出し、日次リコンサイルを登録する。 */
object ReconciliationScheduler {

    private const val WORK_NAME = "daily_reconciliation"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReconciliationWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

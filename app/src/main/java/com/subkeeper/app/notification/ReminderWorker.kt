package com.subkeeper.app.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.repository.SubscriptionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * 1件のリマインド通知を表示する Worker。
 * 更新日当日の通知は行わない（[ReminderOffset] に当日は含まれない）ため、
 * 次回更新日の再計算はここでは行わない。次回更新日の再計算・再スケジュールは
 * 日次の [ReconciliationWorker] が一括して担う。
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: SubscriptionRepository,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val subscriptionId = inputData.getLong(KEY_SUBSCRIPTION_ID, -1L)
        val offset = inputData.getString(KEY_OFFSET)?.let {
            runCatching { ReminderOffset.valueOf(it) }.getOrNull()
        }
        if (subscriptionId < 0 || offset == null) return Result.failure()

        val subscription = repository.getById(subscriptionId) ?: return Result.success()
        NotificationHelper.notifyReminder(applicationContext, subscription, offset)

        return Result.success()
    }

    companion object {
        const val KEY_SUBSCRIPTION_ID = "subscription_id"
        const val KEY_OFFSET = "offset"
    }
}

package com.subkeeper.app.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.subkeeper.app.data.repository.SubscriptionRepository
import com.subkeeper.app.domain.date.RenewalDateCalculator
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * 1件のリマインド通知を表示する Worker。
 * 更新日当日(daysBefore=0)の通知の場合は、次回更新日を計算して
 * サブスクリプションを更新し、次サイクル分のリマインドを再スケジュールする。
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: SubscriptionRepository,
    private val notificationScheduler: NotificationScheduler,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val subscriptionId = inputData.getLong(KEY_SUBSCRIPTION_ID, -1L)
        val daysBefore = inputData.getInt(KEY_DAYS_BEFORE, -1)
        if (subscriptionId < 0 || daysBefore < 0) return Result.failure()

        val subscription = repository.getById(subscriptionId) ?: return Result.success()

        NotificationHelper.notifyReminder(applicationContext, subscription, daysBefore)

        if (daysBefore == 0) {
            val next = RenewalDateCalculator.nextRenewalDate(subscription.nextRenewalDate, subscription.frequency)
            val updated = subscription.copy(nextRenewalDate = next)
            repository.update(updated)
            notificationScheduler.scheduleReminders(updated)
        }

        return Result.success()
    }

    companion object {
        const val KEY_SUBSCRIPTION_ID = "subscription_id"
        const val KEY_DAYS_BEFORE = "days_before"
    }
}

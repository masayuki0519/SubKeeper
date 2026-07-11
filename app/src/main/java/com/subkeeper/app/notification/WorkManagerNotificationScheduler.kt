package com.subkeeper.app.notification

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.domain.date.ReminderPlanner
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * WorkManager を用いた [NotificationScheduler] の実装。
 *
 * 通知精度は「更新日の何日前か」という日単位で十分なため、Doze等の影響で数分〜数時間の
 * 遅延が起きても許容できる WorkManager を採用している（詳細は docs/DECISIONS.md）。
 * WorkManager 自身のスケジュールは端末再起動やアプリ更新をまたいでも永続化される。
 */
class WorkManagerNotificationScheduler @Inject constructor(
    private val workManager: WorkManager,
) : NotificationScheduler {

    override fun scheduleReminders(subscription: Subscription) {
        cancelReminders(subscription.id)

        val today = LocalDate.now()
        ReminderPlanner.upcomingReminders(subscription.nextRenewalDate, subscription.reminderOffsets, today).forEach { plan ->
            val delay = delayUntil(plan.notifyDate)
            val inputData = workDataOf(
                ReminderWorker.KEY_SUBSCRIPTION_ID to subscription.id,
                ReminderWorker.KEY_OFFSET to plan.offset.name,
            )
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .addTag(tagFor(subscription.id))
                .build()

            workManager.enqueueUniqueWork(
                workNameFor(subscription.id, plan.offset),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    override fun cancelReminders(subscriptionId: Long) {
        workManager.cancelAllWorkByTag(tagFor(subscriptionId))
    }

    private fun delayUntil(notifyDate: LocalDate): Duration {
        val target = notifyDate.atTime(NOTIFY_HOUR, NOTIFY_MINUTE)
        val duration = Duration.between(LocalDateTime.now(), target)
        return if (duration.isNegative) Duration.ZERO else duration
    }

    private fun tagFor(subscriptionId: Long) = "subscription_$subscriptionId"

    private fun workNameFor(subscriptionId: Long, offset: ReminderOffset) = "reminder_${subscriptionId}_${offset.name}"

    companion object {
        /** 通知を送る時刻（端末のローカル時刻）。日単位の精度で十分なため固定時刻とする。 */
        private const val NOTIFY_HOUR = 9
        private const val NOTIFY_MINUTE = 0
        val NOTIFY_TIME: LocalTime = LocalTime.of(NOTIFY_HOUR, NOTIFY_MINUTE)
    }
}

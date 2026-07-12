package com.subkeeper.app.notification

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.subkeeper.app.data.repository.SubscriptionRepository
import com.subkeeper.app.domain.date.RenewalDateCalculator
import com.subkeeper.app.domain.date.renewalInterval
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/**
 * 端末の日付・タイムゾーン変更や、個々のリマインドが何らかの理由で発火しなかった場合に備え、
 * 日次で全サブスクリプションの次回更新日とリマインドを再計算・再スケジュールする。
 * WorkManager の Work 自体は再起動・アプリ更新をまたいでも永続化されるが、
 * 経過時間ベースのスケジュールは時計の変更を追従できないため、このワーカーで補正する。
 */
@HiltWorker
class ReconciliationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: SubscriptionRepository,
    private val notificationScheduler: NotificationScheduler,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val today = LocalDate.now()
        val subscriptions = repository.observeAll().first()

        subscriptions.forEach { subscription ->
            val upcoming = RenewalDateCalculator.nextRenewalDate(
                subscription.contractStartDate,
                subscription.renewalInterval,
                today,
            )
            val reconciled = if (upcoming != subscription.nextRenewalDate) {
                val updated = subscription.copy(nextRenewalDate = upcoming)
                repository.update(updated)
                updated
            } else {
                subscription
            }
            notificationScheduler.scheduleReminders(reconciled)
        }

        return Result.success()
    }
}

package com.subkeeper.app.notification

import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.testutil.FakeNotificationScheduler
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReminderWorkerTest {

    private fun buildWorker(
        repository: FakeSubscriptionRepository,
        scheduler: FakeNotificationScheduler,
        subscriptionId: Long,
        daysBefore: Int,
    ): ReminderWorker {
        val inputData = workDataOf(
            ReminderWorker.KEY_SUBSCRIPTION_ID to subscriptionId,
            ReminderWorker.KEY_DAYS_BEFORE to daysBefore,
        )
        return TestListenableWorkerBuilder<ReminderWorker>(ApplicationProvider.getApplicationContext())
            .setInputData(inputData)
            .setWorkerFactory(object : androidx.work.WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ) = ReminderWorker(appContext, workerParameters, repository, scheduler)
            })
            .build()
    }

    @Test
    fun `更新日当日の通知後は次回更新日が計算され通知が再設定される`() = runTest {
        val subscription = Subscription(
            id = 1,
            serviceName = "Netflix",
            price = 1_000,
            nextRenewalDate = LocalDate.of(2026, 8, 1),
            frequency = RenewalFrequency.MONTHLY,
            memo = "",
        )
        val repository = FakeSubscriptionRepository(listOf(subscription))
        val scheduler = FakeNotificationScheduler()
        val worker = buildWorker(repository, scheduler, subscriptionId = 1, daysBefore = 0)

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Success)
        assertEquals(LocalDate.of(2026, 9, 1), repository.current.first { it.id == 1L }.nextRenewalDate)
        assertEquals(1, scheduler.scheduledSubscriptions.size)
        assertEquals(LocalDate.of(2026, 9, 1), scheduler.scheduledSubscriptions.first().nextRenewalDate)
    }

    @Test
    fun `更新日より前の通知では次回更新日を変更しない`() = runTest {
        val subscription = Subscription(
            id = 2,
            serviceName = "Spotify",
            price = 980,
            nextRenewalDate = LocalDate.of(2026, 8, 1),
            frequency = RenewalFrequency.MONTHLY,
            memo = "",
        )
        val repository = FakeSubscriptionRepository(listOf(subscription))
        val scheduler = FakeNotificationScheduler()
        val worker = buildWorker(repository, scheduler, subscriptionId = 2, daysBefore = 3)

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Success)
        assertEquals(LocalDate.of(2026, 8, 1), repository.current.first { it.id == 2L }.nextRenewalDate)
        assertTrue(scheduler.scheduledSubscriptions.isEmpty())
    }

    @Test
    fun `対象のサブスクリプションが既に削除されていても異常終了しない`() = runTest {
        val repository = FakeSubscriptionRepository()
        val scheduler = FakeNotificationScheduler()
        val worker = buildWorker(repository, scheduler, subscriptionId = 999, daysBefore = 0)

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Success)
    }
}

package com.subkeeper.app.notification

import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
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
        subscriptionId: Long,
        offset: ReminderOffset?,
    ): ReminderWorker {
        val inputData = if (offset != null) {
            workDataOf(
                ReminderWorker.KEY_SUBSCRIPTION_ID to subscriptionId,
                ReminderWorker.KEY_OFFSET to offset.name,
            )
        } else {
            workDataOf(ReminderWorker.KEY_SUBSCRIPTION_ID to subscriptionId)
        }
        return TestListenableWorkerBuilder<ReminderWorker>(ApplicationProvider.getApplicationContext())
            .setInputData(inputData)
            .setWorkerFactory(object : androidx.work.WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ) = ReminderWorker(appContext, workerParameters, repository)
            })
            .build()
    }

    @Test
    fun `通知対象のサブスクリプションが存在すれば成功を返す`() = runTest {
        val subscription = Subscription(
            id = 1,
            serviceName = "Netflix",
            price = 1_000,
            contractStartDate = LocalDate.of(2026, 7, 1),
            nextRenewalDate = LocalDate.of(2026, 8, 1),
            frequency = RenewalFrequency.MONTHLY,
            memo = "",
        )
        val repository = FakeSubscriptionRepository(listOf(subscription))
        val worker = buildWorker(repository, subscriptionId = 1, offset = ReminderOffset.ONE_DAY_BEFORE)

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Success)
    }

    @Test
    fun `オフセットが不正な場合は失敗を返す`() = runTest {
        val repository = FakeSubscriptionRepository()
        val worker = buildWorker(repository, subscriptionId = 1, offset = null)

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Failure)
    }

    @Test
    fun `対象のサブスクリプションが既に削除されていても異常終了しない`() = runTest {
        val repository = FakeSubscriptionRepository()
        val worker = buildWorker(repository, subscriptionId = 999, offset = ReminderOffset.ONE_DAY_BEFORE)

        val result = worker.doWork()

        assertTrue(result is ListenableWorker.Result.Success)
    }
}

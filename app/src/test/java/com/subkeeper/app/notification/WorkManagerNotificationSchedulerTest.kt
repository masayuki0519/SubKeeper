package com.subkeeper.app.notification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class WorkManagerNotificationSchedulerTest {

    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerNotificationScheduler

    private fun subscription(id: Long = 1, date: LocalDate) = Subscription(
        id = id,
        serviceName = "Netflix",
        price = 1_000,
        nextRenewalDate = date,
        frequency = RenewalFrequency.MONTHLY,
        memo = "",
    )

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerNotificationScheduler(workManager)
    }

    private fun enqueuedCount(subscriptionId: Long): Int =
        workManager.getWorkInfosByTag("subscription_$subscriptionId").get()
            .count { it.state == WorkInfo.State.ENQUEUED }

    @Test
    fun `登録すると更新日までのリマインド件数分のWorkが設定される`() {
        val subscription = subscription(date = LocalDate.now().plusDays(10))

        scheduler.scheduleReminders(subscription)

        assertEquals(4, enqueuedCount(subscription.id))
    }

    @Test
    fun `更新日が今日の場合は当日分のみ設定される`() {
        val subscription = subscription(date = LocalDate.now())

        scheduler.scheduleReminders(subscription)

        assertEquals(1, enqueuedCount(subscription.id))
    }

    @Test
    fun `編集で日付が変わると古いWorkが解除され新しい内容で再設定される`() {
        val subscription = subscription(date = LocalDate.now().plusDays(10))
        scheduler.scheduleReminders(subscription)
        assertEquals(4, enqueuedCount(subscription.id))

        val updated = subscription.copy(nextRenewalDate = LocalDate.now())
        scheduler.scheduleReminders(updated)

        assertEquals(1, enqueuedCount(subscription.id))
    }

    @Test
    fun `削除すると全てのリマインドが解除される`() {
        val subscription = subscription(date = LocalDate.now().plusDays(10))
        scheduler.scheduleReminders(subscription)

        scheduler.cancelReminders(subscription.id)

        assertEquals(0, enqueuedCount(subscription.id))
    }
}

package com.subkeeper.app.notification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.DEFAULT_REMINDER_OFFSETS
import com.subkeeper.app.data.model.ReminderOffset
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

    private fun subscription(
        id: Long = 1,
        date: LocalDate,
        reminderOffsets: Set<ReminderOffset> = DEFAULT_REMINDER_OFFSETS,
    ) = Subscription(
        id = id,
        serviceName = "Netflix",
        price = 1_000,
        contractStartDate = date.minusMonths(1),
        nextRenewalDate = date,
        frequency = RenewalFrequency.MONTHLY,
        memo = "",
        reminderOffsets = reminderOffsets,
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

    /**
     * テストの実行時刻によっては通知時刻(9:00)を過ぎているため、
     * SynchronousExecutor が遅延0のWorkを即時実行しSUCCEEDEDへ遷移させることがある。
     * そのため「スケジュールされたか」は ENQUEUED に限定せず、CANCELLED（解除済み）
     * ではない件数で判定し、実行時刻に依存しないテストにする。
     */
    private fun enqueuedCount(subscriptionId: Long): Int =
        workManager.getWorkInfosByTag("subscription_$subscriptionId").get()
            .count { it.state != WorkInfo.State.CANCELLED }

    @Test
    fun `初期値の前日のみ選択した場合は1件のWorkが設定される`() {
        val subscription = subscription(date = LocalDate.now().plusDays(10))

        scheduler.scheduleReminders(subscription)

        assertEquals(1, enqueuedCount(subscription.id))
    }

    @Test
    fun `1週間前3日前前日をすべて選択すると3件のWorkが設定される`() {
        val subscription = subscription(
            date = LocalDate.now().plusDays(10),
            reminderOffsets = setOf(
                ReminderOffset.ONE_WEEK_BEFORE,
                ReminderOffset.THREE_DAYS_BEFORE,
                ReminderOffset.ONE_DAY_BEFORE,
            ),
        )

        scheduler.scheduleReminders(subscription)

        assertEquals(3, enqueuedCount(subscription.id))
    }

    @Test
    fun `更新日まで1日の場合は前日分のみ設定される（1週間前と3日前は既に過ぎている）`() {
        val subscription = subscription(
            date = LocalDate.now().plusDays(1),
            reminderOffsets = setOf(
                ReminderOffset.ONE_WEEK_BEFORE,
                ReminderOffset.THREE_DAYS_BEFORE,
                ReminderOffset.ONE_DAY_BEFORE,
            ),
        )

        scheduler.scheduleReminders(subscription)

        assertEquals(1, enqueuedCount(subscription.id))
    }

    @Test
    fun `通知タイミングを変更すると古いWorkが解除され新しい選択で再設定される`() {
        val subscription = subscription(date = LocalDate.now().plusDays(10))
        scheduler.scheduleReminders(subscription)
        assertEquals(1, enqueuedCount(subscription.id))

        val updated = subscription.copy(
            reminderOffsets = setOf(ReminderOffset.ONE_WEEK_BEFORE, ReminderOffset.THREE_DAYS_BEFORE),
        )
        scheduler.scheduleReminders(updated)

        assertEquals(2, enqueuedCount(subscription.id))
    }

    @Test
    fun `通知をすべて解除すると何も設定されない`() {
        val subscription = subscription(date = LocalDate.now().plusDays(10))
        scheduler.scheduleReminders(subscription)

        val updated = subscription.copy(reminderOffsets = emptySet())
        scheduler.scheduleReminders(updated)

        assertEquals(0, enqueuedCount(subscription.id))
    }

    @Test
    fun `削除すると全てのリマインドが解除される`() {
        val subscription = subscription(
            date = LocalDate.now().plusDays(10),
            reminderOffsets = setOf(
                ReminderOffset.ONE_WEEK_BEFORE,
                ReminderOffset.THREE_DAYS_BEFORE,
                ReminderOffset.ONE_DAY_BEFORE,
            ),
        )
        scheduler.scheduleReminders(subscription)

        scheduler.cancelReminders(subscription.id)

        assertEquals(0, enqueuedCount(subscription.id))
    }

    // --- カスタム周期での通知設定 ---

    @Test
    fun `カスタム周期のサブスクリプションでも選択したリマインドが設定される`() {
        val subscription = Subscription(
            id = 2,
            serviceName = "カスタムサービス",
            price = 500,
            contractStartDate = LocalDate.now(),
            nextRenewalDate = LocalDate.now().plusDays(14),
            frequency = RenewalFrequency.CUSTOM,
            customIntervalValue = 14,
            customIntervalUnit = CustomIntervalUnit.DAY,
            memo = "",
            reminderOffsets = setOf(
                ReminderOffset.ONE_WEEK_BEFORE,
                ReminderOffset.THREE_DAYS_BEFORE,
                ReminderOffset.ONE_DAY_BEFORE,
            ),
        )

        scheduler.scheduleReminders(subscription)

        assertEquals(3, enqueuedCount(subscription.id))
    }

    @Test
    fun `2日ごとの短周期カスタムでは過去になる1週間前3日前通知はスキップされ前日のみ設定される`() {
        val subscription = Subscription(
            id = 3,
            serviceName = "短周期サービス",
            price = 500,
            contractStartDate = LocalDate.now(),
            nextRenewalDate = LocalDate.now().plusDays(2),
            frequency = RenewalFrequency.CUSTOM,
            customIntervalValue = 2,
            customIntervalUnit = CustomIntervalUnit.DAY,
            memo = "",
            reminderOffsets = setOf(
                ReminderOffset.ONE_WEEK_BEFORE,
                ReminderOffset.THREE_DAYS_BEFORE,
                ReminderOffset.ONE_DAY_BEFORE,
            ),
        )

        scheduler.scheduleReminders(subscription)

        assertEquals(1, enqueuedCount(subscription.id))
    }

    @Test
    fun `カスタム周期でも再スケジュールで重複通知が発生しない`() {
        val subscription = Subscription(
            id = 4,
            serviceName = "カスタムサービス",
            price = 500,
            contractStartDate = LocalDate.now(),
            nextRenewalDate = LocalDate.now().plusDays(14),
            frequency = RenewalFrequency.CUSTOM,
            customIntervalValue = 14,
            customIntervalUnit = CustomIntervalUnit.DAY,
            memo = "",
            reminderOffsets = setOf(ReminderOffset.ONE_DAY_BEFORE),
        )

        scheduler.scheduleReminders(subscription)
        scheduler.scheduleReminders(subscription)
        scheduler.scheduleReminders(subscription)

        assertEquals(1, enqueuedCount(subscription.id))
    }
}

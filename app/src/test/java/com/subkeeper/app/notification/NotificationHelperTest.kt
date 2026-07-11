package com.subkeeper.app.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NotificationHelperTest {

    private val subscription = Subscription(
        id = 1,
        serviceName = "Netflix",
        price = 1_000,
        contractStartDate = LocalDate.of(2026, 7, 1),
        nextRenewalDate = LocalDate.of(2026, 8, 1),
        frequency = RenewalFrequency.MONTHLY,
        memo = "",
    )

    @Test
    fun `通知権限がない場合でも例外を投げずスキップされる`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        NotificationHelper.notifyReminder(context, subscription, ReminderOffset.ONE_DAY_BEFORE)

        val manager = context.getSystemService(NotificationManager::class.java)
        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `通知権限がある場合は通知が表示される`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        NotificationHelper.notifyReminder(context, subscription, ReminderOffset.THREE_DAYS_BEFORE)

        val manager = context.getSystemService(NotificationManager::class.java)
        assertEquals(1, manager.activeNotifications.size)
    }
}

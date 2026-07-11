package com.subkeeper.app.notification

import com.subkeeper.app.data.model.Subscription

/**
 * UI/ViewModel はこのインターフェースのみに依存し、WorkManager を直接扱わない。
 */
interface NotificationScheduler {
    /** 既存のリマインドを解除したうえで、[subscription] の次回更新日に基づき再スケジュールする。 */
    fun scheduleReminders(subscription: Subscription)

    /** [subscriptionId] に紐づく全てのリマインドを解除する。 */
    fun cancelReminders(subscriptionId: Long)
}

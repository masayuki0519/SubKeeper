package com.subkeeper.app.testutil

import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.notification.NotificationScheduler

/** テスト用の NotificationScheduler フェイク。呼び出し履歴を記録する。 */
class FakeNotificationScheduler : NotificationScheduler {

    val scheduledSubscriptions = mutableListOf<Subscription>()
    val cancelledSubscriptionIds = mutableListOf<Long>()

    override fun scheduleReminders(subscription: Subscription) {
        scheduledSubscriptions.add(subscription)
    }

    override fun cancelReminders(subscriptionId: Long) {
        cancelledSubscriptionIds.add(subscriptionId)
    }
}

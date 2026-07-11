package com.subkeeper.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.subkeeper.app.MainActivity
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.ui.common.toDisplayString
import com.subkeeper.app.ui.common.toYenLabel
import com.subkeeper.app.ui.navigation.Screen

/**
 * リマインド通知の作成・表示を担う。通知権限が無い場合はクラッシュさせず、
 * 呼び出し元に何もしないで戻る（アプリ内バナーでの案内は別途 UI 層が担当する）。
 */
object NotificationHelper {

    const val CHANNEL_ID = "subscription_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "サブスクリプション更新リマインド",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "更新日が近いサブスクリプションをお知らせします"
        }
        manager.createNotificationChannel(channel)
    }

    fun notifyReminder(context: Context, subscription: Subscription, offset: ReminderOffset) {
        if (!hasNotificationPermission(context)) return

        ensureChannel(context)

        val title = subscription.serviceName
        val body = buildBody(subscription, offset)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(buildContentIntent(context, subscription.id))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId(subscription.id, offset), notification)
        } catch (_: SecurityException) {
            // 権限が実行時に取り消された場合など。通知をスキップするだけでクラッシュさせない。
        }
    }

    private fun buildBody(subscription: Subscription, offset: ReminderOffset): String {
        val remaining = "更新まで残り${offset.daysBefore}日です"
        return "更新日: ${subscription.nextRenewalDate.toDisplayString()} / ${subscription.price.toYenLabel()} / $remaining"
    }

    private fun buildContentIntent(context: Context, subscriptionId: Long): PendingIntent {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(Screen.editDeepLinkUri(subscriptionId)),
            context,
            MainActivity::class.java,
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            subscriptionId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun notificationId(subscriptionId: Long, offset: ReminderOffset): Int =
        (subscriptionId * 10 + offset.daysBefore).toInt()
}

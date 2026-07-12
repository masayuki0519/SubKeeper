package com.subkeeper.app.ui.common

import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.JAPAN)

fun LocalDate.toDisplayString(): String = format(dateFormatter)

/** Compose の DatePicker は UTC 起点のミリ秒で日付を扱うため、その変換を行う。 */
fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toLocalDateFromUtcMillis(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

fun Long.toYenLabel(): String = "¥" + String.format(Locale.JAPAN, "%,d", this)

fun RenewalFrequency.displayLabel(): String = when (this) {
    RenewalFrequency.MONTHLY -> "1か月ごと"
    RenewalFrequency.QUARTERLY -> "3か月ごと"
    RenewalFrequency.YEARLY -> "1年ごと"
    RenewalFrequency.CUSTOM -> "カスタム"
}

fun CustomIntervalUnit.displayLabel(): String = when (this) {
    CustomIntervalUnit.DAY -> "日"
    CustomIntervalUnit.WEEK -> "週間"
    CustomIntervalUnit.MONTH -> "か月"
    CustomIntervalUnit.YEAR -> "年"
}

/**
 * 更新頻度の完全な説明ラベル（例: 「14日ごと」「2週間ごと」）。
 * カスタム周期の値・単位を含む具体的な間隔を表示する用途で使う
 * （選択肢チップには [RenewalFrequency.displayLabel] を使う）。
 */
fun Subscription.renewalScheduleLabel(): String = when (frequency) {
    RenewalFrequency.MONTHLY -> "1か月ごと"
    RenewalFrequency.QUARTERLY -> "3か月ごと"
    RenewalFrequency.YEARLY -> "1年ごと"
    RenewalFrequency.CUSTOM -> {
        val value = customIntervalValue
        val unit = customIntervalUnit
        if (value == null || unit == null) "カスタム" else "${value}${unit.displayLabel()}ごと"
    }
}

fun SubscriptionCategory.displayLabel(): String = when (this) {
    SubscriptionCategory.VIDEO -> "動画"
    SubscriptionCategory.MUSIC -> "音楽"
    SubscriptionCategory.GAME -> "ゲーム"
    SubscriptionCategory.AI -> "AI"
    SubscriptionCategory.BOOKS -> "書籍・マンガ"
    SubscriptionCategory.WORK -> "仕事・クリエイティブ"
    SubscriptionCategory.OTHER -> "その他"
}

fun ReminderOffset.displayLabel(): String = when (this) {
    ReminderOffset.ONE_WEEK_BEFORE -> "1週間前"
    ReminderOffset.THREE_DAYS_BEFORE -> "3日前"
    ReminderOffset.ONE_DAY_BEFORE -> "前日"
}

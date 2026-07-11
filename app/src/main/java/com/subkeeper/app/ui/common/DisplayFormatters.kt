package com.subkeeper.app.ui.common

import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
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
}

fun SubscriptionCategory.displayLabel(): String = when (this) {
    SubscriptionCategory.VIDEO -> "動画"
    SubscriptionCategory.MUSIC -> "音楽"
    SubscriptionCategory.GAME -> "ゲーム"
    SubscriptionCategory.OTHER -> "その他"
}

fun ReminderOffset.displayLabel(): String = when (this) {
    ReminderOffset.ONE_WEEK_BEFORE -> "1週間前"
    ReminderOffset.THREE_DAYS_BEFORE -> "3日前"
    ReminderOffset.ONE_DAY_BEFORE -> "前日"
}

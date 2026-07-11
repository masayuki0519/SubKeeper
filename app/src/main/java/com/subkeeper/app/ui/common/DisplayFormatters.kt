package com.subkeeper.app.ui.common

import com.subkeeper.app.data.model.RenewalFrequency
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

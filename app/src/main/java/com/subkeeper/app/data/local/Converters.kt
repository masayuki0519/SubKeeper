package com.subkeeper.app.data.local

import androidx.room.TypeConverter
import com.subkeeper.app.data.model.DEFAULT_REMINDER_OFFSETS
import com.subkeeper.app.data.model.ReminderOffset
import java.time.LocalDate

/**
 * Room は java.time.LocalDate や Set<ReminderOffset> を直接扱えないため相互変換する。
 * LocalDate はタイムゾーンを持たないカレンダー上の日付のため、端末のタイムゾーンが
 * 変更されても更新日の意味がずれない。
 */
class Converters {
    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    /** カンマ区切りのenum名として保存する。将来リマインド種類が増えても列追加なしで拡張できる。 */
    @TypeConverter
    fun fromReminderOffsets(offsets: Set<ReminderOffset>): String =
        offsets.joinToString(",") { it.name }

    @TypeConverter
    fun toReminderOffsets(value: String?): Set<ReminderOffset> {
        if (value.isNullOrBlank()) return DEFAULT_REMINDER_OFFSETS
        return value.split(",")
            .mapNotNull { name -> runCatching { ReminderOffset.valueOf(name) }.getOrNull() }
            .toSet()
    }
}

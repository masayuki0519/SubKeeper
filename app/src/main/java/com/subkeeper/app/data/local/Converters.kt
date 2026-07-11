package com.subkeeper.app.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Room は java.time.LocalDate を直接扱えないため、エポック日数(Long)と相互変換する。
 * LocalDate はタイムゾーンを持たないカレンダー上の日付のため、端末のタイムゾーンが
 * 変更されても更新日の意味がずれない。
 */
class Converters {
    @TypeConverter
    fun fromEpochDay(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()
}

package com.subkeeper.app.domain.date

import java.time.LocalDate

/**
 * 更新日1回分に対して発火すべきリマインド通知の日付を計算する純粋ロジック。
 * Android/UI に依存しないため通常の JUnit だけでテストできる。
 */
object ReminderPlanner {

    /** 更新日の何日前に通知するか（当日を含む）。 */
    val DAYS_BEFORE_OFFSETS = listOf(3, 2, 1, 0)

    /**
     * [today] 以降（当日含む）に発火すべきリマインドのみを返す。
     * 例えば登録時点で更新日まで1日しかない場合、3日前・2日前分は返さない。
     */
    fun upcomingReminders(nextRenewalDate: LocalDate, today: LocalDate = LocalDate.now()): List<ReminderPlan> =
        DAYS_BEFORE_OFFSETS.mapNotNull { daysBefore ->
            val notifyDate = nextRenewalDate.minusDays(daysBefore.toLong())
            if (notifyDate.isBefore(today)) null else ReminderPlan(notifyDate, daysBefore)
        }
}

data class ReminderPlan(val notifyDate: LocalDate, val daysBefore: Int)

package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.ReminderOffset
import java.time.LocalDate

/**
 * 更新日1回分に対して発火すべきリマインド通知の日付を計算する純粋ロジック。
 * Android/UI に依存しないため通常の JUnit だけでテストできる。
 */
object ReminderPlanner {

    /**
     * [reminderOffsets] のうち、[today] 以降（当日含む）に発火すべきリマインドのみを
     * 通知日の昇順で返す。例えば登録時点で更新日まで1日しかない場合、
     * 1週間前・3日前分は返さない。
     */
    fun upcomingReminders(
        nextRenewalDate: LocalDate,
        reminderOffsets: Set<ReminderOffset>,
        today: LocalDate = LocalDate.now(),
    ): List<ReminderPlan> = reminderOffsets
        .map { offset -> ReminderPlan(nextRenewalDate.minusDays(offset.daysBefore.toLong()), offset) }
        .filter { !it.notifyDate.isBefore(today) }
        .sortedBy { it.notifyDate }
}

data class ReminderPlan(val notifyDate: LocalDate, val offset: ReminderOffset)

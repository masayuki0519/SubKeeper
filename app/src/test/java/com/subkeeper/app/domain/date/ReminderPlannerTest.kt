package com.subkeeper.app.domain.date

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPlannerTest {

    @Test
    fun `更新日が十分先の場合は4件のリマインドが計画される`() {
        val today = LocalDate.of(2026, 7, 1)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(nextRenewalDate, today)
        assertEquals(
            listOf(
                ReminderPlan(LocalDate.of(2026, 7, 17), 3),
                ReminderPlan(LocalDate.of(2026, 7, 18), 2),
                ReminderPlan(LocalDate.of(2026, 7, 19), 1),
                ReminderPlan(LocalDate.of(2026, 7, 20), 0),
            ),
            result,
        )
    }

    @Test
    fun `更新日まで1日しかない場合は1日前と当日の2件のみ計画される`() {
        val today = LocalDate.of(2026, 7, 19)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(nextRenewalDate, today)
        assertEquals(
            listOf(
                ReminderPlan(LocalDate.of(2026, 7, 19), 1),
                ReminderPlan(LocalDate.of(2026, 7, 20), 0),
            ),
            result,
        )
    }

    @Test
    fun `更新日が今日の場合は当日分のみ計画される`() {
        val today = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(today, today)
        assertEquals(listOf(ReminderPlan(today, 0)), result)
    }

    @Test
    fun `更新日が既に過去の場合は何も計画されない`() {
        val today = LocalDate.of(2026, 7, 25)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(nextRenewalDate, today)
        assertEquals(emptyList<ReminderPlan>(), result)
    }
}

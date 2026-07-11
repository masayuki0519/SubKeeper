package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.ReminderOffset
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPlannerTest {

    @Test
    fun `1週間前3日前前日をすべて選択した場合は3件が計画される`() {
        val today = LocalDate.of(2026, 7, 1)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(
            nextRenewalDate,
            setOf(ReminderOffset.ONE_WEEK_BEFORE, ReminderOffset.THREE_DAYS_BEFORE, ReminderOffset.ONE_DAY_BEFORE),
            today,
        )
        assertEquals(
            listOf(
                ReminderPlan(LocalDate.of(2026, 7, 13), ReminderOffset.ONE_WEEK_BEFORE),
                ReminderPlan(LocalDate.of(2026, 7, 17), ReminderOffset.THREE_DAYS_BEFORE),
                ReminderPlan(LocalDate.of(2026, 7, 19), ReminderOffset.ONE_DAY_BEFORE),
            ),
            result,
        )
    }

    @Test
    fun `初期値は前日のみが計画される`() {
        val today = LocalDate.of(2026, 7, 1)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(nextRenewalDate, setOf(ReminderOffset.ONE_DAY_BEFORE), today)
        assertEquals(listOf(ReminderPlan(LocalDate.of(2026, 7, 19), ReminderOffset.ONE_DAY_BEFORE)), result)
    }

    @Test
    fun `更新日当日は通知しない`() {
        val today = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(
            today,
            setOf(ReminderOffset.ONE_WEEK_BEFORE, ReminderOffset.THREE_DAYS_BEFORE, ReminderOffset.ONE_DAY_BEFORE),
            today,
        )
        assertEquals(emptyList<ReminderPlan>(), result)
    }

    @Test
    fun `更新日まで1日しかない場合は前日分のみ計画される`() {
        val today = LocalDate.of(2026, 7, 19)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(
            nextRenewalDate,
            setOf(ReminderOffset.ONE_WEEK_BEFORE, ReminderOffset.THREE_DAYS_BEFORE, ReminderOffset.ONE_DAY_BEFORE),
            today,
        )
        assertEquals(listOf(ReminderPlan(LocalDate.of(2026, 7, 19), ReminderOffset.ONE_DAY_BEFORE)), result)
    }

    @Test
    fun `更新日が既に過去の場合は何も計画されない`() {
        val today = LocalDate.of(2026, 7, 25)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(
            nextRenewalDate,
            setOf(ReminderOffset.ONE_WEEK_BEFORE, ReminderOffset.THREE_DAYS_BEFORE, ReminderOffset.ONE_DAY_BEFORE),
            today,
        )
        assertEquals(emptyList<ReminderPlan>(), result)
    }

    @Test
    fun `選択を解除すると何も計画されない`() {
        val today = LocalDate.of(2026, 7, 1)
        val nextRenewalDate = LocalDate.of(2026, 7, 20)
        val result = ReminderPlanner.upcomingReminders(nextRenewalDate, emptySet(), today)
        assertEquals(emptyList<ReminderPlan>(), result)
    }
}

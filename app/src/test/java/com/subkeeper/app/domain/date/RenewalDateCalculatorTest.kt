package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.RenewalFrequency
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RenewalDateCalculatorTest {

    // --- renewalDateForCycle: 通常ケース ---

    @Test
    fun `1か月ごとの更新日を正しく計算できる`() {
        val start = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 1)
        assertEquals(LocalDate.of(2026, 2, 15), result)
    }

    @Test
    fun `3か月ごとの更新日を正しく計算できる`() {
        val start = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.QUARTERLY, 1)
        assertEquals(LocalDate.of(2026, 4, 15), result)
    }

    @Test
    fun `1年ごとの更新日を正しく計算できる`() {
        val start = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.YEARLY, 1)
        assertEquals(LocalDate.of(2027, 1, 15), result)
    }

    @Test
    fun `cycle0は契約開始日そのものになる`() {
        val start = LocalDate.of(2026, 1, 15)
        assertEquals(start, RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 0))
    }

    // --- 毎月更新：月末契約は以後も月末を維持する ---

    @Test
    fun `1月31日起点の毎月更新は月末を維持する（2月28日→3月31日→4月30日）`() {
        val start = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 1))
        assertEquals(LocalDate.of(2026, 3, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 2))
        assertEquals(LocalDate.of(2026, 4, 30), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 3))
    }

    @Test
    fun `うるう年1月31日起点の毎月更新（2月29日→3月31日）`() {
        val start = LocalDate.of(2024, 1, 31)
        assertEquals(LocalDate.of(2024, 2, 29), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 1))
        assertEquals(LocalDate.of(2024, 3, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 2))
    }

    @Test
    fun `4月30日起点の毎月更新も月末契約として扱われる（5月31日→6月30日）`() {
        val start = LocalDate.of(2026, 4, 30)
        assertEquals(LocalDate.of(2026, 5, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 1))
        assertEquals(LocalDate.of(2026, 6, 30), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 2))
    }

    @Test
    fun `1月30日起点（月末ではない）は2月に28日へ補正され3月に30日へ戻る`() {
        val start = LocalDate.of(2026, 1, 30)
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 1))
        assertEquals(LocalDate.of(2026, 3, 30), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.MONTHLY, 2))
    }

    // --- 3か月更新 ---

    @Test
    fun `11月30日起点の3か月更新（2月28日→5月31日）`() {
        val start = LocalDate.of(2026, 11, 30)
        assertEquals(LocalDate.of(2027, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.QUARTERLY, 1))
        assertEquals(LocalDate.of(2027, 5, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.QUARTERLY, 2))
    }

    @Test
    fun `うるう年11月30日起点の3か月更新（2月28日→5月31日）`() {
        val start = LocalDate.of(2024, 11, 30)
        assertEquals(LocalDate.of(2025, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.QUARTERLY, 1))
        assertEquals(LocalDate.of(2025, 5, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.QUARTERLY, 2))
    }

    // --- 1年更新 ---

    @Test
    fun `2月29日起点の1年更新（2025年2月28日→2026年2月28日）`() {
        val start = LocalDate.of(2024, 2, 29)
        assertEquals(LocalDate.of(2025, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.YEARLY, 1))
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.YEARLY, 2))
    }

    @Test
    fun `2月29日起点の1年更新は次のうるう年に29日へ戻る`() {
        val start = LocalDate.of(2024, 2, 29)
        assertEquals(LocalDate.of(2028, 2, 29), RenewalDateCalculator.renewalDateForCycle(start, RenewalFrequency.YEARLY, 4))
    }

    // --- nextRenewalDate: 今日以降で最初に迎える更新日 ---

    @Test
    fun `契約開始日が未来なら契約開始日そのものを返す`() {
        val start = LocalDate.of(2026, 8, 1)
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(start, RenewalDateCalculator.nextRenewalDate(start, RenewalFrequency.MONTHLY, today))
    }

    @Test
    fun `契約開始日がちょうど今日ならそのまま返す`() {
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(today, RenewalDateCalculator.nextRenewalDate(today, RenewalFrequency.MONTHLY, today))
    }

    @Test
    fun `複数周期を経過した契約開始日から今日以降で最初の更新日を求められる（毎月）`() {
        val start = LocalDate.of(2025, 1, 15)
        val today = LocalDate.of(2026, 7, 11)
        // 2025/1/15 起点で毎月更新: ... 2026/7/15 は today より後なので、直近は2026/7/15
        assertEquals(LocalDate.of(2026, 7, 15), RenewalDateCalculator.nextRenewalDate(start, RenewalFrequency.MONTHLY, today))
    }

    @Test
    fun `複数周期を経過した契約開始日から今日以降で最初の更新日を求められる（3か月）`() {
        val start = LocalDate.of(2025, 1, 10)
        val today = LocalDate.of(2026, 7, 11)
        // 2025/1/10 -> 4/10 -> 7/10 -> 10/10 -> 2026/1/10 -> 4/10 -> 7/10（todayより前）-> 10/10
        assertEquals(LocalDate.of(2026, 10, 10), RenewalDateCalculator.nextRenewalDate(start, RenewalFrequency.QUARTERLY, today))
    }

    @Test
    fun `複数周期を経過した契約開始日から今日以降で最初の更新日を求められる（1年）`() {
        val start = LocalDate.of(2020, 3, 1)
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(LocalDate.of(2027, 3, 1), RenewalDateCalculator.nextRenewalDate(start, RenewalFrequency.YEARLY, today))
    }

    @Test
    fun `月末契約が複数周期を経過しても月末維持のまま今日以降の更新日を求められる`() {
        // 2025/11/30(月末契約) -> 2026/2/28 -> 2026/5/31 -> 2026/8/31。today=2026/6/1 の直近未来は 2026/8/31。
        val start = LocalDate.of(2025, 11, 30)
        val today = LocalDate.of(2026, 6, 1)
        assertEquals(LocalDate.of(2026, 8, 31), RenewalDateCalculator.nextRenewalDate(start, RenewalFrequency.QUARTERLY, today))
    }

    // --- daysUntil ---

    @Test
    fun `残り日数を正しく計算できる`() {
        val today = LocalDate.of(2026, 7, 11)
        val target = LocalDate.of(2026, 7, 14)
        assertEquals(3L, RenewalDateCalculator.daysUntil(target, today))
    }

    @Test
    fun `更新日当日は残り0日になる`() {
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(0L, RenewalDateCalculator.daysUntil(today, today))
    }

    @Test
    fun `過去日は負数の残り日数になる`() {
        val today = LocalDate.of(2026, 7, 11)
        val target = LocalDate.of(2026, 7, 1)
        assertEquals(-10L, RenewalDateCalculator.daysUntil(target, today))
    }
}

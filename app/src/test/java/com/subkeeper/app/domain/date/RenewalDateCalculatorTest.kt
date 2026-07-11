package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.RenewalFrequency
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RenewalDateCalculatorTest {

    // --- nextRenewalDate: 通常ケース ---

    @Test
    fun `1か月ごとの更新日を正しく計算できる`() {
        val current = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.MONTHLY)
        assertEquals(LocalDate.of(2026, 2, 15), result)
    }

    @Test
    fun `3か月ごとの更新日を正しく計算できる`() {
        val current = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.QUARTERLY)
        assertEquals(LocalDate.of(2026, 4, 15), result)
    }

    @Test
    fun `1年ごとの更新日を正しく計算できる`() {
        val current = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.YEARLY)
        assertEquals(LocalDate.of(2027, 1, 15), result)
    }

    // --- 月末補正 ---

    @Test
    fun `1月31日の1か月後は2月28日に補正される（平年）`() {
        val current = LocalDate.of(2026, 1, 31)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.MONTHLY)
        assertEquals(LocalDate.of(2026, 2, 28), result)
    }

    @Test
    fun `1月31日の1か月後は2月29日に補正される（うるう年）`() {
        val current = LocalDate.of(2024, 1, 31)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.MONTHLY)
        assertEquals(LocalDate.of(2024, 2, 29), result)
    }

    @Test
    fun `11月30日の3か月後は2月28日に補正される（平年）`() {
        val current = LocalDate.of(2025, 11, 30)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.QUARTERLY)
        assertEquals(LocalDate.of(2026, 2, 28), result)
    }

    // --- うるう年 ---

    @Test
    fun `2月29日の1年後は2月28日に補正される（翌年が平年）`() {
        val current = LocalDate.of(2024, 2, 29)
        val result = RenewalDateCalculator.nextRenewalDate(current, RenewalFrequency.YEARLY)
        assertEquals(LocalDate.of(2025, 2, 28), result)
    }

    @Test
    fun `2月29日から複数回更新すると補正後の2月28日が以後も維持される`() {
        // 2024/2/29 -> 2025/2/28（補正）-> 2026/2/28 -> 2027/2/28 -> 2028/2/28
        // 各回の更新は直前の更新日を基準に計算するため、うるう年が巡ってきても
        // 元々の29日には戻らず、一度補正された28日が引き継がれる。
        val current = LocalDate.of(2024, 2, 29)
        var result = current
        repeat(4) {
            result = RenewalDateCalculator.nextRenewalDate(result, RenewalFrequency.YEARLY)
        }
        assertEquals(LocalDate.of(2028, 2, 28), result)
    }

    // --- 複数回更新日をまたいだ場合（upcomingRenewalDate） ---

    @Test
    fun `過去の日付を1か月更新で今日以降まで進められる`() {
        val anchor = LocalDate.of(2025, 1, 15)
        val today = LocalDate.of(2026, 7, 11)
        val result = RenewalDateCalculator.upcomingRenewalDate(anchor, RenewalFrequency.MONTHLY, today)
        assertEquals(LocalDate.of(2026, 7, 15), result)
    }

    @Test
    fun `過去の日付を3か月更新で今日以降まで進められる`() {
        val anchor = LocalDate.of(2025, 1, 10)
        val today = LocalDate.of(2026, 7, 11)
        val result = RenewalDateCalculator.upcomingRenewalDate(anchor, RenewalFrequency.QUARTERLY, today)
        // 2025/1/10 -> 4/10 -> 7/10 -> 10/10 -> 2026/1/10 -> 4/10 -> 7/10 は today(7/11) より前のため
        // さらに1サイクル進み 2026/10/10 になる
        assertEquals(LocalDate.of(2026, 10, 10), result)
    }

    @Test
    fun `過去の日付を1年更新で今日以降まで進められる`() {
        val anchor = LocalDate.of(2020, 3, 1)
        val today = LocalDate.of(2026, 7, 11)
        val result = RenewalDateCalculator.upcomingRenewalDate(anchor, RenewalFrequency.YEARLY, today)
        assertEquals(LocalDate.of(2027, 3, 1), result)
    }

    @Test
    fun `更新日が今日より後なら変更されない`() {
        val anchor = LocalDate.of(2026, 8, 1)
        val today = LocalDate.of(2026, 7, 11)
        val result = RenewalDateCalculator.upcomingRenewalDate(anchor, RenewalFrequency.MONTHLY, today)
        assertEquals(anchor, result)
    }

    @Test
    fun `更新日がちょうど今日ならそのまま返す`() {
        val today = LocalDate.of(2026, 7, 11)
        val result = RenewalDateCalculator.upcomingRenewalDate(today, RenewalFrequency.MONTHLY, today)
        assertEquals(today, result)
    }

    @Test
    fun `月末をまたぐ起点日から過去分をまとめて進めても不正な日付にならない`() {
        // 2025/11/30 起点、3か月ごと、today=2026/6/1。
        // 6か月分をまとめて進めると 2025/11/30 + 6か月 = 2026/5/30（Jan/Feb を経由しないため補正なし）。
        // これはまだ today より前なのでさらに3か月進め、2026/8/30 になる。
        val anchor = LocalDate.of(2025, 11, 30)
        val today = LocalDate.of(2026, 6, 1)
        val result = RenewalDateCalculator.upcomingRenewalDate(anchor, RenewalFrequency.QUARTERLY, today)
        assertEquals(LocalDate.of(2026, 8, 30), result)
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

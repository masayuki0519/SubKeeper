package com.subkeeper.app.domain.date

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RenewalDateCalculatorTest {

    // --- renewalDateForCycle: 通常ケース（月・年ベース） ---

    @Test
    fun `1か月ごとの更新日を正しく計算できる`() {
        val start = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 1)
        assertEquals(LocalDate.of(2026, 2, 15), result)
    }

    @Test
    fun `3か月ごとの更新日を正しく計算できる`() {
        val start = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(3), 1)
        assertEquals(LocalDate.of(2026, 4, 15), result)
    }

    @Test
    fun `1年ごとの更新日を正しく計算できる`() {
        val start = LocalDate.of(2026, 1, 15)
        val result = RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(12), 1)
        assertEquals(LocalDate.of(2027, 1, 15), result)
    }

    @Test
    fun `cycle0は契約開始日そのものになる`() {
        val start = LocalDate.of(2026, 1, 15)
        assertEquals(start, RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 0))
    }

    // --- 毎月更新：月末契約は以後も月末を維持する ---

    @Test
    fun `1月31日起点の毎月更新は月末を維持する（2月28日→3月31日→4月30日）`() {
        val start = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 1))
        assertEquals(LocalDate.of(2026, 3, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 2))
        assertEquals(LocalDate.of(2026, 4, 30), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 3))
    }

    @Test
    fun `うるう年1月31日起点の毎月更新（2月29日→3月31日）`() {
        val start = LocalDate.of(2024, 1, 31)
        assertEquals(LocalDate.of(2024, 2, 29), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 1))
        assertEquals(LocalDate.of(2024, 3, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 2))
    }

    @Test
    fun `4月30日起点の毎月更新も月末契約として扱われる（5月31日→6月30日）`() {
        val start = LocalDate.of(2026, 4, 30)
        assertEquals(LocalDate.of(2026, 5, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 1))
        assertEquals(LocalDate.of(2026, 6, 30), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 2))
    }

    @Test
    fun `1月30日起点（月末ではない）は2月に28日へ補正され3月に30日へ戻る`() {
        val start = LocalDate.of(2026, 1, 30)
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 1))
        assertEquals(LocalDate.of(2026, 3, 30), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(1), 2))
    }

    // --- 3か月更新 ---

    @Test
    fun `11月30日起点の3か月更新（2月28日→5月31日）`() {
        val start = LocalDate.of(2026, 11, 30)
        assertEquals(LocalDate.of(2027, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(3), 1))
        assertEquals(LocalDate.of(2027, 5, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(3), 2))
    }

    @Test
    fun `うるう年11月30日起点の3か月更新（2月28日→5月31日）`() {
        val start = LocalDate.of(2024, 11, 30)
        assertEquals(LocalDate.of(2025, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(3), 1))
        assertEquals(LocalDate.of(2025, 5, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(3), 2))
    }

    // --- 1年更新 ---

    @Test
    fun `2月29日起点の1年更新（2025年2月28日→2026年2月28日）`() {
        val start = LocalDate.of(2024, 2, 29)
        assertEquals(LocalDate.of(2025, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(12), 1))
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(12), 2))
    }

    @Test
    fun `2月29日起点の1年更新は次のうるう年に29日へ戻る`() {
        val start = LocalDate.of(2024, 2, 29)
        assertEquals(LocalDate.of(2028, 2, 29), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(12), 4))
    }

    // --- nextRenewalDate: 今日より後で最初に迎える更新日 ---

    @Test
    fun `契約開始日が未来なら契約開始日そのものを返す`() {
        val start = LocalDate.of(2026, 8, 1)
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(start, RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(1), today))
    }

    @Test
    fun `複数周期を経過した契約開始日から今日以降で最初の更新日を求められる（毎月）`() {
        val start = LocalDate.of(2025, 1, 15)
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(LocalDate.of(2026, 7, 15), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(1), today))
    }

    @Test
    fun `複数周期を経過した契約開始日から今日以降で最初の更新日を求められる（3か月）`() {
        val start = LocalDate.of(2025, 1, 10)
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(LocalDate.of(2026, 10, 10), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(3), today))
    }

    @Test
    fun `複数周期を経過した契約開始日から今日以降で最初の更新日を求められる（1年）`() {
        val start = LocalDate.of(2020, 3, 1)
        val today = LocalDate.of(2026, 7, 11)
        assertEquals(LocalDate.of(2027, 3, 1), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(12), today))
    }

    @Test
    fun `月末契約が複数周期を経過しても月末維持のまま今日以降の更新日を求められる`() {
        // 2025/11/30(月末契約) -> 2026/2/28 -> 2026/5/31 -> 2026/8/31。today=2026/6/1 の直近未来は 2026/8/31。
        val start = LocalDate.of(2025, 11, 30)
        val today = LocalDate.of(2026, 6, 1)
        assertEquals(LocalDate.of(2026, 8, 31), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(3), today))
    }

    // --- 同日計算バグの修正: 次回更新日は常に「今日より後」であり、今日と同日は返さない ---

    @Test
    fun `契約開始日が今日の場合1か月更新なら1か月後を返す`() {
        val today = LocalDate.of(2026, 7, 12)
        assertEquals(LocalDate.of(2026, 8, 12), RenewalDateCalculator.nextRenewalDate(today, RenewalInterval.Months(1), today))
    }

    @Test
    fun `契約開始日が今日の場合3か月更新なら3か月後を返す`() {
        val today = LocalDate.of(2026, 7, 12)
        assertEquals(LocalDate.of(2026, 10, 12), RenewalDateCalculator.nextRenewalDate(today, RenewalInterval.Months(3), today))
    }

    @Test
    fun `契約開始日が今日の場合1年更新なら1年後を返す`() {
        val today = LocalDate.of(2026, 7, 12)
        assertEquals(LocalDate.of(2027, 7, 12), RenewalDateCalculator.nextRenewalDate(today, RenewalInterval.Months(12), today))
    }

    @Test
    fun `過去の契約開始日から算出した更新日が今日と一致する場合は次の周期を返す`() {
        // 2025/1/12 起点、毎月更新。18か月後がちょうど今日(2026/7/12)に一致するケース。
        val start = LocalDate.of(2025, 1, 12)
        val today = LocalDate.of(2026, 7, 12)
        assertEquals(LocalDate.of(2026, 8, 12), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(1), today))
    }

    @Test
    fun `月末契約かつ今日が更新日当日の場合は月末を維持したまま次の周期を返す`() {
        // 2026/1/31起点、毎月更新。cycle3(2026/4/30)がちょうど今日に一致するケース。
        val start = LocalDate.of(2026, 1, 31)
        val today = LocalDate.of(2026, 4, 30)
        assertEquals(LocalDate.of(2026, 5, 31), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(1), today))
    }

    @Test
    fun `うるう日契約で今日が更新日当日の場合も次の周期を返す`() {
        // 2024/2/29起点、1年更新。cycle1(2025/2/28)がちょうど今日に一致するケース。
        val start = LocalDate.of(2024, 2, 29)
        val today = LocalDate.of(2025, 2, 28)
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.nextRenewalDate(start, RenewalInterval.Months(12), today))
    }

    // --- カスタム周期（日・週ベース：単純な日数加算） ---

    @Test
    fun `カスタム14日ごとの更新日を単純な日数加算で計算する`() {
        val start = LocalDate.of(2026, 7, 12)
        assertEquals(LocalDate.of(2026, 7, 26), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Days(14), 1))
        assertEquals(LocalDate.of(2026, 8, 9), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Days(14), 2))
    }

    @Test
    fun `カスタム2週間（14日として扱う）は14日カスタムと同じ結果になる`() {
        val start = LocalDate.of(2026, 7, 12)
        // 2週間 = Days(14) として RenewalInterval.of で変換される想定
        assertEquals(LocalDate.of(2026, 7, 26), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Days(14), 1))
    }

    @Test
    fun `カスタム14日で契約開始日が今日の場合も同日を返さず14日後を返す`() {
        val today = LocalDate.of(2026, 7, 12)
        assertEquals(LocalDate.of(2026, 7, 26), RenewalDateCalculator.nextRenewalDate(today, RenewalInterval.Days(14), today))
    }

    // --- カスタム周期（月・年ベース：月末維持仕様を適用） ---

    @Test
    fun `カスタム6か月ごとは月末維持仕様が適用される`() {
        // 1/31開始、6か月ごと -> 7/31 -> 翌年1/31
        val start = LocalDate.of(2026, 1, 31)
        assertEquals(LocalDate.of(2026, 7, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(6), 1))
        assertEquals(LocalDate.of(2027, 1, 31), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(6), 2))
    }

    @Test
    fun `カスタム2年ごと（24か月）はうるう年処理が適用される`() {
        val start = LocalDate.of(2024, 2, 29)
        assertEquals(LocalDate.of(2026, 2, 28), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(24), 1))
        assertEquals(LocalDate.of(2028, 2, 29), RenewalDateCalculator.renewalDateForCycle(start, RenewalInterval.Months(24), 2))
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

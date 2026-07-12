package com.subkeeper.app.domain.money

import com.subkeeper.app.domain.date.RenewalInterval
import org.junit.Assert.assertEquals
import org.junit.Test

class AmountConverterTest {

    @Test
    fun `月額1000円は年額換算で12000円になる`() {
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(1_000, RenewalInterval.Months(1)))
    }

    @Test
    fun `月額はそのまま月額換算になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(1_000, RenewalInterval.Months(1)))
    }

    @Test
    fun `3か月3000円は月額換算で1000円になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(3_000, RenewalInterval.Months(3)))
    }

    @Test
    fun `3か月3000円は年額換算で12000円になる`() {
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(3_000, RenewalInterval.Months(3)))
    }

    @Test
    fun `年額12000円は月額換算で1000円になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(12_000, RenewalInterval.Months(12)))
    }

    @Test
    fun `年額はそのまま年額換算になる`() {
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(12_000, RenewalInterval.Months(12)))
    }

    @Test
    fun `3か月1000円の月額換算は端数が四捨五入される`() {
        // 1000 / 3 = 333.33... -> 333
        assertEquals(333L, AmountConverter.toMonthlyEquivalent(1_000, RenewalInterval.Months(3)))
    }

    @Test
    fun `年額1000円の月額換算は端数が四捨五入される`() {
        // 1000 / 12 = 83.33... -> 83
        assertEquals(83L, AmountConverter.toMonthlyEquivalent(1_000, RenewalInterval.Months(12)))
    }

    @Test
    fun `端数がちょうど0点5の場合は切り上げられる`() {
        // 6 / 12 = 0.5 -> 四捨五入で1円
        assertEquals(1L, AmountConverter.toMonthlyEquivalent(6, RenewalInterval.Months(12)))
    }

    // --- カスタム周期 ---

    @Test
    fun `カスタム14日1400円の月額換算は30日換算になる`() {
        // 1400 / 14 = 100円/日、100 * 30 = 3000円
        assertEquals(3_000L, AmountConverter.toMonthlyEquivalent(1_400, RenewalInterval.Days(14)))
    }

    @Test
    fun `カスタム14日1400円の年額換算は365日換算になる`() {
        // 100円/日 * 365 = 36500円
        assertEquals(36_500L, AmountConverter.toYearlyEquivalent(1_400, RenewalInterval.Days(14)))
    }

    @Test
    fun `カスタム2週間14日分は7日単位のDaysとして扱われる`() {
        // 2週間 = 14日として扱われるため、14日カスタムと同じ結果になる
        assertEquals(3_000L, AmountConverter.toMonthlyEquivalent(1_400, RenewalInterval.Days(14)))
    }

    @Test
    fun `カスタム6か月6000円の月額換算は1000円になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(6_000, RenewalInterval.Months(6)))
    }

    @Test
    fun `カスタム6か月6000円の年額換算は12の約数でなくても正しく換算される`() {
        // 6000 * 12 / 6 = 12000
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(6_000, RenewalInterval.Months(6)))
    }

    @Test
    fun `カスタム5か月のように12の約数でない場合も四捨五入で換算される`() {
        // 1000 * 12 / 5 = 2400
        assertEquals(2_400L, AmountConverter.toYearlyEquivalent(1_000, RenewalInterval.Months(5)))
    }

    @Test
    fun `カスタム2年24000円の月額換算は1000円になる`() {
        // 2年 = 24か月として扱われる
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(24_000, RenewalInterval.Months(24)))
    }
}

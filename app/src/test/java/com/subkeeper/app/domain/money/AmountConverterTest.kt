package com.subkeeper.app.domain.money

import com.subkeeper.app.data.model.RenewalFrequency
import org.junit.Assert.assertEquals
import org.junit.Test

class AmountConverterTest {

    @Test
    fun `月額1000円は年額換算で12000円になる`() {
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(1_000, RenewalFrequency.MONTHLY))
    }

    @Test
    fun `月額はそのまま月額換算になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(1_000, RenewalFrequency.MONTHLY))
    }

    @Test
    fun `3か月3000円は月額換算で1000円になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(3_000, RenewalFrequency.QUARTERLY))
    }

    @Test
    fun `3か月3000円は年額換算で12000円になる`() {
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(3_000, RenewalFrequency.QUARTERLY))
    }

    @Test
    fun `年額12000円は月額換算で1000円になる`() {
        assertEquals(1_000L, AmountConverter.toMonthlyEquivalent(12_000, RenewalFrequency.YEARLY))
    }

    @Test
    fun `年額はそのまま年額換算になる`() {
        assertEquals(12_000L, AmountConverter.toYearlyEquivalent(12_000, RenewalFrequency.YEARLY))
    }

    @Test
    fun `3か月1000円の月額換算は端数が四捨五入される`() {
        // 1000 / 3 = 333.33... -> 333
        assertEquals(333L, AmountConverter.toMonthlyEquivalent(1_000, RenewalFrequency.QUARTERLY))
    }

    @Test
    fun `年額1000円の月額換算は端数が四捨五入される`() {
        // 1000 / 12 = 83.33... -> 83
        assertEquals(83L, AmountConverter.toMonthlyEquivalent(1_000, RenewalFrequency.YEARLY))
    }

    @Test
    fun `端数がちょうど0点5の場合は切り上げられる`() {
        // 5 / 2 相当のケースを年額換算(12分割)で確認: 6円 -> 0.5円になるケースを作る
        // 6 / 12 = 0.5 -> 四捨五入で1円
        assertEquals(1L, AmountConverter.toMonthlyEquivalent(6, RenewalFrequency.YEARLY))
    }
}

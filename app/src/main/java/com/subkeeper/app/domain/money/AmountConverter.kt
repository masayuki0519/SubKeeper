package com.subkeeper.app.domain.money

import com.subkeeper.app.data.model.RenewalFrequency
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * サブスクリプションの支払金額を月額・年額に換算する純粋ロジック。
 * 端数は四捨五入（HALF_UP）で1円単位に丸める。
 */
object AmountConverter {

    fun toMonthlyEquivalent(price: Long, frequency: RenewalFrequency): Long =
        when (frequency) {
            RenewalFrequency.MONTHLY -> price
            RenewalFrequency.QUARTERLY -> roundHalfUp(price, frequency.months)
            RenewalFrequency.YEARLY -> roundHalfUp(price, frequency.months)
        }

    fun toYearlyEquivalent(price: Long, frequency: RenewalFrequency): Long =
        when (frequency) {
            RenewalFrequency.MONTHLY -> price * 12
            RenewalFrequency.QUARTERLY -> price * (12 / frequency.months)
            RenewalFrequency.YEARLY -> price
        }

    private fun roundHalfUp(amount: Long, divisor: Int): Long =
        BigDecimal(amount).divide(BigDecimal(divisor), 0, RoundingMode.HALF_UP).toLong()
}

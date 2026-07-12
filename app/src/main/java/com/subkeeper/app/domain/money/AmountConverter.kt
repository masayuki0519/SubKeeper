package com.subkeeper.app.domain.money

import com.subkeeper.app.domain.date.RenewalInterval
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * サブスクリプションの支払金額を月額・年額に換算する純粋ロジック。
 * 端数は四捨五入（HALF_UP）で1円単位に丸める。
 *
 * 月・年単位（[RenewalInterval.Months]）は実際のカレンダー月数で換算するため、
 * 1/3/12か月のような「12の約数」でなくても年額・月額の関係が保たれる
 * （例: 5か月ごとの場合、年額は price*12/5 を四捨五入した値）。
 * 日・週単位（[RenewalInterval.Days]）は1か月=30日・1年=365日とみなして概算する。
 */
object AmountConverter {

    private const val DAYS_PER_MONTH = 30
    private const val DAYS_PER_YEAR = 365

    fun toMonthlyEquivalent(price: Long, interval: RenewalInterval): Long = when (interval) {
        is RenewalInterval.Months -> roundHalfUp(price, interval.count)
        is RenewalInterval.Days -> roundHalfUp(price * DAYS_PER_MONTH, interval.count)
    }

    fun toYearlyEquivalent(price: Long, interval: RenewalInterval): Long = when (interval) {
        is RenewalInterval.Months -> roundHalfUp(price * 12, interval.count)
        is RenewalInterval.Days -> roundHalfUp(price * DAYS_PER_YEAR, interval.count)
    }

    private fun roundHalfUp(amount: Long, divisor: Int): Long =
        BigDecimal(amount).divide(BigDecimal(divisor), 0, RoundingMode.HALF_UP).toLong()
}

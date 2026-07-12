package com.subkeeper.app.domain.date

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * サブスクリプションの更新日計算を担う純粋ロジック。
 * Android/UI に依存しないため、通常の JUnit だけでテストできる。
 *
 * 更新日は毎回「契約開始日」を基準に、そのサイクル数分だけ独立して計算する
 * （直前の計算結果を基準に [LocalDate.plusMonths] を繰り返し適用しない）。
 * これは、月末補正が一度発生した日付を基準に計算を続けると、以後の周期が
 * 本来の日付（例：30日）に戻らず、不必要に小さい日（28日など）に
 * 固定されてしまう問題を避けるため。
 *
 * 契約開始日がその月の最終日である場合（例：1/31, 4/30, 11/30）は「月末契約」とみなし、
 * 以後のすべての周期でも対象月の最終日を採用する。そうでない場合は契約開始日の
 * 日付（例：30日）を維持し、日数が足りない月だけその月の最終日に補正する
 * （[RenewalInterval.Months] の場合のみ）。日・週単位のカスタム周期
 * （[RenewalInterval.Days]）は単純な日数加算で計算する。
 *
 * [nextRenewalDate] が返す日付は常に基準日（[LocalDate.now] 等の `today`）より
 * 「後」の日付であり、`today` と同日にはならない。契約開始日がちょうど今日の場合や、
 * 過去の契約開始日から計算した更新日がちょうど今日に一致する場合も、次の周期まで進める。
 */
object RenewalDateCalculator {

    /**
     * 契約開始日から [cycle] 回分（0 = 契約開始日そのもの）経過した時点の更新日を計算する。
     */
    fun renewalDateForCycle(contractStartDate: LocalDate, interval: RenewalInterval, cycle: Int): LocalDate {
        require(cycle >= 0) { "cycle must not be negative" }
        return when (interval) {
            is RenewalInterval.Months -> {
                val isEndOfMonthContract = contractStartDate.dayOfMonth == contractStartDate.lengthOfMonth()
                val targetMonth = YearMonth.from(contractStartDate).plusMonths(cycle.toLong() * interval.count)
                val day = if (isEndOfMonthContract) {
                    targetMonth.lengthOfMonth()
                } else {
                    minOf(contractStartDate.dayOfMonth, targetMonth.lengthOfMonth())
                }
                targetMonth.atDay(day)
            }
            is RenewalInterval.Days -> contractStartDate.plusDays(cycle.toLong() * interval.count)
        }
    }

    /**
     * 契約開始日と更新間隔から、[today] より後で最初に迎える更新日を計算する。
     * 戻り値は常に `today` より後の日付になる（`today` と同日は返さない）。
     */
    fun nextRenewalDate(
        contractStartDate: LocalDate,
        interval: RenewalInterval,
        today: LocalDate = LocalDate.now(),
    ): LocalDate {
        var candidate = renewalDateForCycle(contractStartDate, interval, 0)
        if (candidate.isAfter(today)) return candidate

        var cycle = estimateCycle(contractStartDate, interval, today)
        candidate = renewalDateForCycle(contractStartDate, interval, cycle)

        while (!candidate.isAfter(today)) {
            cycle++
            candidate = renewalDateForCycle(contractStartDate, interval, cycle)
        }
        return candidate
    }

    /**
     * [today] から [targetDate] までの残り日数。過去日なら負数を返す。
     */
    fun daysUntil(targetDate: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, targetDate)

    /** 大きく飛び越えた周期数を概算し、以後のループ回数を抑える。過小評価はしても過大評価はしない。 */
    private fun estimateCycle(contractStartDate: LocalDate, interval: RenewalInterval, today: LocalDate): Int {
        if (!contractStartDate.isBefore(today)) return 0
        return when (interval) {
            is RenewalInterval.Months -> {
                val monthsElapsed = ChronoUnit.MONTHS.between(contractStartDate, today)
                (monthsElapsed / interval.count).toInt().coerceAtLeast(0)
            }
            is RenewalInterval.Days -> {
                val daysElapsed = ChronoUnit.DAYS.between(contractStartDate, today)
                (daysElapsed / interval.count).toInt().coerceAtLeast(0)
            }
        }
    }
}

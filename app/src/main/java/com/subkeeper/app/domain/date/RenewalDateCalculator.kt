package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.RenewalFrequency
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
 * 日付（例：30日）を維持し、日数が足りない月だけその月の最終日に補正する。
 */
object RenewalDateCalculator {

    /**
     * 契約開始日から [cycle] 回分（0 = 契約開始日そのもの）経過した時点の更新日を計算する。
     */
    fun renewalDateForCycle(contractStartDate: LocalDate, frequency: RenewalFrequency, cycle: Int): LocalDate {
        require(cycle >= 0) { "cycle must not be negative" }

        val isEndOfMonthContract = contractStartDate.dayOfMonth == contractStartDate.lengthOfMonth()
        val targetMonth = YearMonth.from(contractStartDate).plusMonths(cycle.toLong() * frequency.months)
        val day = if (isEndOfMonthContract) {
            targetMonth.lengthOfMonth()
        } else {
            minOf(contractStartDate.dayOfMonth, targetMonth.lengthOfMonth())
        }
        return targetMonth.atDay(day)
    }

    /**
     * 契約開始日と更新頻度から、[today] 以降（当日含む）で最初に迎える更新日を計算する。
     * 契約開始日が未来の場合はそのまま契約開始日を返す。
     */
    fun nextRenewalDate(
        contractStartDate: LocalDate,
        frequency: RenewalFrequency,
        today: LocalDate = LocalDate.now(),
    ): LocalDate {
        var candidate = renewalDateForCycle(contractStartDate, frequency, 0)
        if (!candidate.isBefore(today)) return candidate

        val monthsElapsed = ChronoUnit.MONTHS.between(contractStartDate, today)
        var cycle = (monthsElapsed / frequency.months).toInt().coerceAtLeast(0)
        candidate = renewalDateForCycle(contractStartDate, frequency, cycle)

        while (candidate.isBefore(today)) {
            cycle++
            candidate = renewalDateForCycle(contractStartDate, frequency, cycle)
        }
        return candidate
    }

    /**
     * [today] から [targetDate] までの残り日数。過去日なら負数を返す。
     */
    fun daysUntil(targetDate: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, targetDate)
}

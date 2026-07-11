package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.RenewalFrequency
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * サブスクリプションの更新日計算を担う純粋ロジック。
 * Android/UI に依存しないため、通常の JUnit だけでテストできる。
 *
 * 月末補正は [LocalDate.plusMonths] の仕様（存在しない日付はその月の最終日に自動調整される）
 * にそのまま従う。例：1/31 + 1か月 -> 2/28（or 2/29）、11/30 + 3か月 -> 2/28（or 2/29）。
 */
object RenewalDateCalculator {

    /**
     * 現在の更新日を基準に、次の1回分の更新日を計算する。
     */
    fun nextRenewalDate(currentRenewalDate: LocalDate, frequency: RenewalFrequency): LocalDate =
        currentRenewalDate.plusMonths(frequency.months.toLong())

    /**
     * 基準となる更新日が過去の場合でも、[today] 以降で最初に迎える更新日を返す。
     * 端末の日付変更や、長期間アプリを起動しなかった場合の再計算に使う。
     */
    fun upcomingRenewalDate(
        anchorRenewalDate: LocalDate,
        frequency: RenewalFrequency,
        today: LocalDate = LocalDate.now(),
    ): LocalDate {
        if (!anchorRenewalDate.isBefore(today)) return anchorRenewalDate

        val monthsElapsed = ChronoUnit.MONTHS.between(anchorRenewalDate, today)
        val cycles = (monthsElapsed / frequency.months).coerceAtLeast(0)
        var candidate = anchorRenewalDate.plusMonths(cycles * frequency.months.toLong())

        while (candidate.isBefore(today)) {
            candidate = candidate.plusMonths(frequency.months.toLong())
        }
        return candidate
    }

    /**
     * [today] から [targetDate] までの残り日数。過去日なら負数を返す。
     */
    fun daysUntil(targetDate: LocalDate, today: LocalDate = LocalDate.now()): Long =
        ChronoUnit.DAYS.between(today, targetDate)
}

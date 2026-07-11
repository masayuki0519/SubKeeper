package com.subkeeper.app.data.model

/**
 * サブスクリプションの更新頻度。
 * [months] は次回更新日を計算する際に加算する月数。
 */
enum class RenewalFrequency(val months: Int) {
    MONTHLY(1),
    QUARTERLY(3),
    YEARLY(12),
}

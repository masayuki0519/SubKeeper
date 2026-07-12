package com.subkeeper.app.domain.date

import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription

/**
 * 更新周期の計算単位。月・年ベース（月末補正の対象）と、日・週ベース
 * （単純な日数加算）で計算方法が異なるため、[RenewalDateCalculator] が
 * どちらのロジックを使うかをこの型で切り替える。
 */
sealed class RenewalInterval {
    data class Months(val count: Int) : RenewalInterval() {
        init {
            require(count > 0) { "count must be positive" }
        }
    }

    data class Days(val count: Int) : RenewalInterval() {
        init {
            require(count > 0) { "count must be positive" }
        }
    }

    companion object {
        /**
         * [RenewalFrequency] とカスタム間隔（[RenewalFrequency.CUSTOM] の場合のみ使用）から
         * 実際の計算用インターバルを求める。
         */
        fun of(
            frequency: RenewalFrequency,
            customIntervalValue: Int?,
            customIntervalUnit: CustomIntervalUnit?,
        ): RenewalInterval = when (frequency) {
            RenewalFrequency.MONTHLY -> Months(1)
            RenewalFrequency.QUARTERLY -> Months(3)
            RenewalFrequency.YEARLY -> Months(12)
            RenewalFrequency.CUSTOM -> {
                val value = requireNotNull(customIntervalValue) {
                    "customIntervalValue is required when frequency is CUSTOM"
                }
                val unit = requireNotNull(customIntervalUnit) {
                    "customIntervalUnit is required when frequency is CUSTOM"
                }
                require(value > 0) { "customIntervalValue must be positive" }
                when (unit) {
                    CustomIntervalUnit.DAY -> Days(value)
                    CustomIntervalUnit.WEEK -> Days(value * 7)
                    CustomIntervalUnit.MONTH -> Months(value)
                    CustomIntervalUnit.YEAR -> Months(value * 12)
                }
            }
        }
    }
}

val Subscription.renewalInterval: RenewalInterval
    get() = RenewalInterval.of(frequency, customIntervalValue, customIntervalUnit)

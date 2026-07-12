package com.subkeeper.app.data.model

/**
 * サブスクリプションの更新頻度。
 * [CUSTOM] を選択した場合は [Subscription.customIntervalValue] /
 * [Subscription.customIntervalUnit] に具体的な間隔を保持する
 * （enum自体は肥大化させず、実際の周期計算は [com.subkeeper.app.domain.date.RenewalInterval] が担う）。
 */
enum class RenewalFrequency {
    MONTHLY,
    QUARTERLY,
    YEARLY,
    CUSTOM,
}

package com.subkeeper.app.data.model

import java.time.LocalDate

/**
 * サブスクリプションのドメインモデル。Room の Entity とは独立させ、
 * UI/ドメイン層が永続化の詳細に依存しないようにする。
 */
data class Subscription(
    val id: Long = 0,
    val serviceName: String,
    val price: Long,
    val nextRenewalDate: LocalDate,
    val frequency: RenewalFrequency,
    val memo: String = "",
)

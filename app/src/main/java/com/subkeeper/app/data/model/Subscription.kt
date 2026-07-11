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
    /** プリセットカタログから選択した場合の [com.subkeeper.app.catalog.PresetService.id]。手入力の場合は null。 */
    val serviceId: String? = null,
    /** 公式サイトなどのURL。プリセット選択時は自動入力、手入力サービスでも任意設定できる。 */
    val websiteUrl: String? = null,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
)

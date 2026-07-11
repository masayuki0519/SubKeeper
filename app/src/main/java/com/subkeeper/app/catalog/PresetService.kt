package com.subkeeper.app.catalog

import com.subkeeper.app.data.model.SubscriptionCategory

/**
 * あらかじめ用意された有名サブスクリプションサービスの候補。
 * 料金・更新日・更新頻度は契約内容によって異なるため含めない。
 */
data class PresetService(
    val id: String,
    val displayName: String,
    val websiteUrl: String,
    val category: SubscriptionCategory,
)

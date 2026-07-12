package com.subkeeper.app.ui.select

import com.subkeeper.app.catalog.PresetService
import com.subkeeper.app.data.model.SubscriptionCategory

data class ServiceSelectionUiState(
    val query: String = "",
    val categoryFilter: SubscriptionCategory? = null,
    /** お気に入り登録済みで、現在の検索・カテゴリ条件にも一致するサービス。上位表示用。 */
    val favoriteServices: List<PresetService> = emptyList(),
    /** お気に入り以外で、現在の検索・カテゴリ条件に一致するサービス。favoriteServicesとは重複しない。 */
    val otherServices: List<PresetService> = emptyList(),
) {
    val hasResults: Boolean get() = favoriteServices.isNotEmpty() || otherServices.isNotEmpty()
}

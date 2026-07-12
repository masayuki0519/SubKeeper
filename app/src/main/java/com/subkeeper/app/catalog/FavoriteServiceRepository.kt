package com.subkeeper.app.catalog

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * サービス選択画面で「よく使う候補」として上位表示するお気に入りの永続化を担う。
 * ユーザーが実際に契約登録したサブスクリプション（Room管理）とは無関係の別概念であり、
 * 件数が少なく構造も単純（serviceIdの集合のみ）なため、Room ではなく
 * DataStore Preferences で十分と判断した（詳細は docs/DECISIONS.md）。
 *
 * 保存するのは表示名やURLではなく [PresetService.id]。カタログからサービスが削除・変更
 * されても、無効なIDが残るだけで実害はなく、[SubscriptionCatalog.findById] 側で
 * 存在しないIDは自然に無視される。
 */
@Singleton
class FavoriteServiceRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val favoriteIdsKey = stringSetPreferencesKey("favorite_service_ids")

    val favoriteIds: Flow<Set<String>> = dataStore.data.map { preferences ->
        preferences[favoriteIdsKey] ?: emptySet()
    }

    suspend fun toggleFavorite(serviceId: String) {
        dataStore.edit { preferences ->
            val current = preferences[favoriteIdsKey] ?: emptySet()
            preferences[favoriteIdsKey] = if (serviceId in current) current - serviceId else current + serviceId
        }
    }
}

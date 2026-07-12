package com.subkeeper.app.catalog

import android.content.Context
import android.util.Log
import com.subkeeper.app.data.model.SubscriptionCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val ASSET_FILE_NAME = "subscription_services.json"
private const val TAG = "SubscriptionCatalog"

/**
 * プリセットサービスの唯一の管理場所（Single Source of Truth）。
 * サービス名・URLはコードへ直書きせず、`assets/subscription_services.json` の
 * 単一ファイルで管理する（規模が70件を超え、Kotlinコードへの直書きは見通しが
 * 悪くなるため。詳細は docs/DECISIONS.md）。
 *
 * URLは各サービスの公式トップページ／公式アカウント管理ページを指す。
 * 特定プランの申込ページやキャンペーンページは避けている。
 * 確認日・確認方法は docs/DECISIONS.md に記録している。
 *
 * アプリ起動のたびにassetsから読み込むが、内容は不変かつ数百件規模までは軽量なため
 * Hiltの [Singleton] として一度だけ読み込み、以後はメモリ上のリストを使い回す。
 */
@Singleton
class SubscriptionCatalog @Inject constructor(
    @ApplicationContext context: Context,
) {
    val services: List<PresetService> = runCatching {
        context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
    }.mapCatching { json -> SubscriptionCatalogLoader.parse(json) }
        .getOrElse { error ->
            Log.w(TAG, "サービスカタログの読み込みに失敗しました", error)
            emptyList()
        }

    fun findById(id: String): PresetService? = services.find { it.id == id }

    fun search(query: String, category: SubscriptionCategory?): List<PresetService> = services.filter { service ->
        val matchesQuery = query.isBlank() || service.displayName.contains(query, ignoreCase = true)
        val matchesCategory = category == null || service.category == category
        matchesQuery && matchesCategory
    }
}

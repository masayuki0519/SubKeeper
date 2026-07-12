package com.subkeeper.app.catalog

import android.util.Log
import com.subkeeper.app.data.model.SubscriptionCategory
import org.json.JSONArray

private const val TAG = "SubscriptionCatalog"

/**
 * `subscription_services.json`（assets）のパースだけを担う純粋なロジック。
 * カタログ全体が70件を超える規模になったため、Kotlinコードへの直書きではなく
 * JSONへ分離した（詳細は docs/DECISIONS.md）。
 *
 * 個々のエントリが不正（必須フィールド欠落・不明なカテゴリ・https以外のURL）でも
 * そのエントリだけを読み飛ばし、JSON全体が壊れている場合も例外を投げずに
 * 空リストを返す。カタログの読み込み失敗がアプリ全体のクラッシュに繋がらないようにするため。
 */
object SubscriptionCatalogLoader {

    fun parse(json: String): List<PresetService> {
        val array = runCatching { JSONArray(json) }.getOrElse {
            Log.w(TAG, "サービスカタログJSONの解析に失敗しました", it)
            return emptyList()
        }

        val services = mutableListOf<PresetService>()
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index)
            if (entry == null) {
                Log.w(TAG, "カタログの$index 番目の要素がオブジェクトではないため読み飛ばします")
                continue
            }

            val id = entry.optString("id").trim()
            val displayName = entry.optString("displayName").trim()
            val url = entry.optString("url").trim()
            val categoryName = entry.optString("category").trim()
            val category = runCatching { SubscriptionCategory.valueOf(categoryName) }.getOrNull()

            if (id.isBlank() || displayName.isBlank() || !url.startsWith("https://") || category == null) {
                Log.w(TAG, "カタログのエントリ（id=$id）が不正なため読み飛ばします")
                continue
            }

            services += PresetService(id = id, displayName = displayName, websiteUrl = url, category = category)
        }
        return services
    }
}

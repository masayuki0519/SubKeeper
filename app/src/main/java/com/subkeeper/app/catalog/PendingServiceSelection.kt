package com.subkeeper.app.catalog

import javax.inject.Inject
import javax.inject.Singleton

/**
 * サービス選択画面から登録画面へ、選択結果（またはnull=手入力）を橋渡しする。
 * Navigation Composeの引数にJIS/URLエンコードが必要な日本語文字列を載せずに済むよう、
 * 単発の受け渡し用に [Singleton] スコープの保持クラスとして実装している。
 * [consume] は一度読み取ると値をクリアするため、値の使い回しは起きない。
 */
@Singleton
class PendingServiceSelection @Inject constructor() {

    private var pending: PresetService? = null
    private var manualEntryRequested: Boolean = false

    fun setPreset(service: PresetService) {
        pending = service
        manualEntryRequested = false
    }

    fun setManualEntry() {
        pending = null
        manualEntryRequested = true
    }

    /** 直近の選択結果を取得し、状態をクリアする。何も選択されていなければ null。 */
    fun consume(): PresetService? {
        val value = pending
        pending = null
        manualEntryRequested = false
        return value
    }
}

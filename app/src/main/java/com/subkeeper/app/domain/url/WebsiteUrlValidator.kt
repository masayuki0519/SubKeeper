package com.subkeeper.app.domain.url

import java.net.URI

/**
 * ユーザーが入力した公式サイトURLを安全に扱うための正規化・検証ロジック。
 * Androidに依存しない純粋なKotlinのため、通常のJUnitだけでテストできる。
 */
object WebsiteUrlValidator {

    /**
     * 入力文字列を https URL に正規化する。
     * - 空文字/空白のみは null を返す（未設定として扱う）
     * - スキームが省略されている場合は https:// を補う
     * - http:// が指定された場合も https:// に読み替える（原則httpsを使用するため）
     * - ホスト名を持たない、パースできないなど不正な入力は null を返す
     */
    fun normalize(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
        if (withoutScheme.isBlank()) return null

        val candidate = "https://$withoutScheme"

        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val host = uri.host
        if (host.isNullOrBlank() || !host.contains('.')) return null

        return candidate
    }
}

package com.subkeeper.app.catalog

import com.subkeeper.app.data.model.SubscriptionCategory

/**
 * プリセットサービスの唯一の管理場所（Single Source of Truth）。
 * サービス名・URLをここ以外のコードに重複して書かないこと。
 *
 * URLは各サービスの公式トップページ／公式アカウント管理ページを指す。
 * 特定プランの申込ページやキャンペーンページは避けている。
 */
object SubscriptionCatalog {

    val services: List<PresetService> = listOf(
        // 動画
        PresetService("netflix", "Netflix", "https://www.netflix.com", SubscriptionCategory.VIDEO),
        PresetService("amazon_prime", "Amazon Prime", "https://www.amazon.co.jp/prime", SubscriptionCategory.VIDEO),
        PresetService("disney_plus", "Disney+", "https://www.disneyplus.com", SubscriptionCategory.VIDEO),
        PresetService("hulu", "Hulu", "https://www.hulu.jp", SubscriptionCategory.VIDEO),
        PresetService("u_next", "U-NEXT", "https://video.unext.jp", SubscriptionCategory.VIDEO),
        PresetService("abema_premium", "ABEMAプレミアム", "https://abema.tv", SubscriptionCategory.VIDEO),
        PresetService("youtube_premium", "YouTube Premium", "https://www.youtube.com/premium", SubscriptionCategory.VIDEO),
        PresetService("apple_tv_plus", "Apple TV+", "https://tv.apple.com", SubscriptionCategory.VIDEO),

        // 音楽
        PresetService("spotify", "Spotify", "https://www.spotify.com", SubscriptionCategory.MUSIC),
        PresetService("apple_music", "Apple Music", "https://music.apple.com", SubscriptionCategory.MUSIC),
        PresetService("amazon_music_unlimited", "Amazon Music Unlimited", "https://music.amazon.co.jp", SubscriptionCategory.MUSIC),
        PresetService("line_music", "LINE MUSIC", "https://music.line.me", SubscriptionCategory.MUSIC),
        PresetService("youtube_music_premium", "YouTube Music Premium", "https://music.youtube.com", SubscriptionCategory.MUSIC),

        // ゲーム
        PresetService("nintendo_switch_online", "Nintendo Switch Online", "https://www.nintendo.com/jp/nintendo-switch-online/index.html", SubscriptionCategory.GAME),
        PresetService("playstation_plus", "PlayStation Plus", "https://store.playstation.com/ja-jp/pages/psplus", SubscriptionCategory.GAME),
        PresetService("xbox_game_pass", "Xbox Game Pass", "https://www.xbox.com/ja-JP/xbox-game-pass", SubscriptionCategory.GAME),

        // その他（クラウド・ソフトウェア系サービスもここに含める）
        PresetService("kindle_unlimited", "Kindle Unlimited", "https://www.amazon.co.jp/kindle-unlimited", SubscriptionCategory.OTHER),
        PresetService("audible", "Audible", "https://www.audible.co.jp", SubscriptionCategory.OTHER),
        PresetService("chatgpt", "ChatGPT", "https://chatgpt.com", SubscriptionCategory.OTHER),
        PresetService("claude", "Claude", "https://claude.ai", SubscriptionCategory.OTHER),
        PresetService("icloud_plus", "iCloud+", "https://www.icloud.com", SubscriptionCategory.OTHER),
        PresetService("google_one", "Google One", "https://one.google.com", SubscriptionCategory.OTHER),
        PresetService("microsoft_365", "Microsoft 365", "https://www.microsoft.com/ja-jp/microsoft-365", SubscriptionCategory.OTHER),
        PresetService("adobe_creative_cloud", "Adobe Creative Cloud", "https://www.adobe.com/jp/creativecloud.html", SubscriptionCategory.OTHER),
        PresetService("dropbox", "Dropbox", "https://www.dropbox.com", SubscriptionCategory.OTHER),
    )

    fun findById(id: String): PresetService? = services.find { it.id == id }

    fun search(query: String, category: SubscriptionCategory?): List<PresetService> = services.filter { service ->
        val matchesQuery = query.isBlank() || service.displayName.contains(query, ignoreCase = true)
        val matchesCategory = category == null || service.category == category
        matchesQuery && matchesCategory
    }
}

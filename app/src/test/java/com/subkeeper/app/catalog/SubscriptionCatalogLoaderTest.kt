package com.subkeeper.app.catalog

import com.subkeeper.app.data.model.SubscriptionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * org.json はAndroidランタイムに依存する（プレーンJVMではshadow無しに動作しないため）Robolectricで実行する。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SubscriptionCatalogLoaderTest {

    @Test
    fun `正常なJSONを解析できる`() {
        val json = """
            [
              { "id": "netflix", "displayName": "Netflix", "url": "https://www.netflix.com", "category": "VIDEO" }
            ]
        """.trimIndent()

        val result = SubscriptionCatalogLoader.parse(json)

        assertEquals(1, result.size)
        assertEquals(PresetService("netflix", "Netflix", "https://www.netflix.com", SubscriptionCategory.VIDEO), result[0])
    }

    @Test
    fun `不正なJSON全体は空リストになりクラッシュしない`() {
        val result = SubscriptionCatalogLoader.parse("{ this is not valid json ")

        assertTrue(result.isEmpty())
    }

    @Test
    fun `空文字列は空リストになる`() {
        assertTrue(SubscriptionCatalogLoader.parse("").isEmpty())
    }

    @Test
    fun `idが空のエントリは読み飛ばされる`() {
        val json = """[{ "id": "", "displayName": "X", "url": "https://example.com", "category": "OTHER" }]"""

        assertTrue(SubscriptionCatalogLoader.parse(json).isEmpty())
    }

    @Test
    fun `表示名が空のエントリは読み飛ばされる`() {
        val json = """[{ "id": "x", "displayName": "", "url": "https://example.com", "category": "OTHER" }]"""

        assertTrue(SubscriptionCatalogLoader.parse(json).isEmpty())
    }

    @Test
    fun `httpsでないURLのエントリは読み飛ばされる`() {
        val json = """[{ "id": "x", "displayName": "X", "url": "http://example.com", "category": "OTHER" }]"""

        assertTrue(SubscriptionCatalogLoader.parse(json).isEmpty())
    }

    @Test
    fun `存在しないカテゴリのエントリは読み飛ばされる`() {
        val json = """[{ "id": "x", "displayName": "X", "url": "https://example.com", "category": "UNKNOWN" }]"""

        assertTrue(SubscriptionCatalogLoader.parse(json).isEmpty())
    }

    @Test
    fun `オブジェクトでない要素が混ざっていても他の要素は読み込まれる`() {
        val json = """
            [
              "文字列だけの不正な要素",
              { "id": "netflix", "displayName": "Netflix", "url": "https://www.netflix.com", "category": "VIDEO" }
            ]
        """.trimIndent()

        val result = SubscriptionCatalogLoader.parse(json)

        assertEquals(1, result.size)
        assertEquals("netflix", result[0].id)
    }

    @Test
    fun `一部のエントリのみ不正な場合は正常なものだけ読み込まれる`() {
        val json = """
            [
              { "id": "netflix", "displayName": "Netflix", "url": "https://www.netflix.com", "category": "VIDEO" },
              { "id": "", "displayName": "Broken", "url": "https://example.com", "category": "OTHER" },
              { "id": "spotify", "displayName": "Spotify", "url": "https://www.spotify.com", "category": "MUSIC" }
            ]
        """.trimIndent()

        val result = SubscriptionCatalogLoader.parse(json)

        assertEquals(listOf("netflix", "spotify"), result.map { it.id })
    }
}

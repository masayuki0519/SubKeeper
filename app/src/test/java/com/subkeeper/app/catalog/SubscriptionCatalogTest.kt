package com.subkeeper.app.catalog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.subkeeper.app.data.model.SubscriptionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** assets/subscription_services.json を実際に読み込み、カタログ全体の品質を検証する。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SubscriptionCatalogTest {

    private lateinit var catalog: SubscriptionCatalog

    @Before
    fun setUp() {
        catalog = SubscriptionCatalog(ApplicationProvider.getApplicationContext<Context>())
    }

    @Test
    fun `70件以上のサービスを読み込める`() {
        assertTrue("実際の件数: ${catalog.services.size}", catalog.services.size >= 70)
    }

    @Test
    fun `サービス一覧は重複するidを持たない`() {
        val ids = catalog.services.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `サービス一覧は重複する表示名を持たない`() {
        val names = catalog.services.map { it.displayName }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun `全サービスがhttpsのURLを持つ`() {
        assertTrue(catalog.services.all { it.websiteUrl.startsWith("https://") })
    }

    @Test
    fun `全サービスが定義済みのカテゴリを持つ`() {
        assertTrue(catalog.services.all { it.category in SubscriptionCategory.entries })
    }

    @Test
    fun `主要サービスが存在する`() {
        val ids = catalog.services.map { it.id }.toSet()
        listOf(
            "netflix", "spotify", "playstation_plus", "nintendo_switch_online",
            "chatgpt", "claude", "kindle_unlimited", "microsoft_365",
            "youtube_premium", "adobe_creative_cloud",
        ).forEach { expectedId ->
            assertTrue("$expectedId が見つかりません", expectedId in ids)
        }
    }

    @Test
    fun `カテゴリで絞り込める`() {
        val videoServices = catalog.search("", SubscriptionCategory.VIDEO)
        assertTrue(videoServices.isNotEmpty())
        assertTrue(videoServices.all { it.category == SubscriptionCategory.VIDEO })
    }

    @Test
    fun `名前の一部で大小文字を区別せず検索できる`() {
        val result = catalog.search("net", null)
        assertTrue(result.any { it.id == "netflix" })
    }

    @Test
    fun `該当なしの検索では空リストになる`() {
        assertEquals(emptyList<PresetService>(), catalog.search("該当しないサービス名12345", null))
    }

    @Test
    fun `idで検索できる`() {
        assertEquals("Netflix", catalog.findById("netflix")?.displayName)
        assertNull(catalog.findById("unknown_service"))
    }
}

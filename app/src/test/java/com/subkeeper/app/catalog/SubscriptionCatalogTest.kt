package com.subkeeper.app.catalog

import com.subkeeper.app.data.model.SubscriptionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionCatalogTest {

    @Test
    fun `サービス一覧は重複するidを持たない`() {
        val ids = SubscriptionCatalog.services.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `全サービスがhttpsのURLを持つ`() {
        assertTrue(SubscriptionCatalog.services.all { it.websiteUrl.startsWith("https://") })
    }

    @Test
    fun `カテゴリで絞り込める`() {
        val videoServices = SubscriptionCatalog.search("", SubscriptionCategory.VIDEO)
        assertTrue(videoServices.isNotEmpty())
        assertTrue(videoServices.all { it.category == SubscriptionCategory.VIDEO })
    }

    @Test
    fun `名前の一部で大小文字を区別せず検索できる`() {
        val result = SubscriptionCatalog.search("net", null)
        assertTrue(result.any { it.id == "netflix" })
    }

    @Test
    fun `該当なしの検索では空リストになる`() {
        assertEquals(emptyList<PresetService>(), SubscriptionCatalog.search("該当しないサービス名12345", null))
    }

    @Test
    fun `idで検索できる`() {
        assertEquals("Netflix", SubscriptionCatalog.findById("netflix")?.displayName)
        assertNull(SubscriptionCatalog.findById("unknown_service"))
    }
}

package com.subkeeper.app.catalog

import com.subkeeper.app.data.model.SubscriptionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PendingServiceSelectionTest {

    private val sample = PresetService("netflix", "Netflix", "https://www.netflix.com", SubscriptionCategory.VIDEO)

    @Test
    fun `setPresetした内容をconsumeで取得できる`() {
        val pending = PendingServiceSelection()
        pending.setPreset(sample)

        assertEquals(sample, pending.consume())
    }

    @Test
    fun `consumeすると状態がクリアされる`() {
        val pending = PendingServiceSelection()
        pending.setPreset(sample)
        pending.consume()

        assertNull(pending.consume())
    }

    @Test
    fun `何も設定していない場合はnullを返す`() {
        val pending = PendingServiceSelection()
        assertNull(pending.consume())
    }

    @Test
    fun `手入力を選択するとnullを返す`() {
        val pending = PendingServiceSelection()
        pending.setPreset(sample)
        pending.setManualEntry()

        assertNull(pending.consume())
    }
}

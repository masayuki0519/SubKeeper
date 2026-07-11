package com.subkeeper.app.ui.select

import app.cash.turbine.test
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.catalog.SubscriptionCatalog
import com.subkeeper.app.data.model.SubscriptionCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ServiceSelectionViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `検索クエリでサービスを絞り込める`() = runTest(dispatcher) {
        val viewModel = ServiceSelectionViewModel(PendingServiceSelection())

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.services.isEmpty()) state = awaitItem()

            viewModel.onQueryChange("spotify")
            state = awaitItem()
            assertEquals(listOf("Spotify"), state.services.map { it.displayName })
        }
    }

    @Test
    fun `カテゴリで絞り込める`() = runTest(dispatcher) {
        val viewModel = ServiceSelectionViewModel(PendingServiceSelection())

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.services.isEmpty()) state = awaitItem()

            viewModel.onCategoryFilterChange(SubscriptionCategory.GAME)
            state = awaitItem()
            assertTrue(state.services.isNotEmpty())
            assertTrue(state.services.all { it.category == SubscriptionCategory.GAME })
        }
    }

    @Test
    fun `プリセットを選択するとPendingServiceSelectionに設定される`() {
        val pending = PendingServiceSelection()
        val viewModel = ServiceSelectionViewModel(pending)
        val service = SubscriptionCatalog.findById("netflix")!!

        viewModel.selectPreset(service)

        assertEquals(service, pending.consume())
    }

    @Test
    fun `手入力を選択するとPendingServiceSelectionがnull扱いになる`() {
        val pending = PendingServiceSelection()
        pending.setPreset(SubscriptionCatalog.findById("netflix")!!)
        val viewModel = ServiceSelectionViewModel(pending)

        viewModel.selectManualEntry()

        assertNull(pending.consume())
    }
}

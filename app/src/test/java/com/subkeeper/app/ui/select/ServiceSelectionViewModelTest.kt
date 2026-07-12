package com.subkeeper.app.ui.select

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.subkeeper.app.catalog.FavoriteServiceRepository
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.catalog.SubscriptionCatalog
import com.subkeeper.app.data.model.SubscriptionCategory
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ServiceSelectionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var catalog: SubscriptionCatalog
    private lateinit var favoriteRepository: FavoriteServiceRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        catalog = SubscriptionCatalog(context)
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("test_favorites_${UUID.randomUUID()}") },
        )
        favoriteRepository = FavoriteServiceRepository(dataStore)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(pending: PendingServiceSelection = PendingServiceSelection()) =
        ServiceSelectionViewModel(pending, catalog, favoriteRepository)

    @Test
    fun `検索クエリでサービスを絞り込める`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (!state.hasResults) state = awaitItem()

            viewModel.onQueryChange("spotify")
            state = awaitItem()
            assertEquals(listOf("Spotify"), (state.favoriteServices + state.otherServices).map { it.displayName })
        }
    }

    @Test
    fun `カテゴリで絞り込める`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (!state.hasResults) state = awaitItem()

            viewModel.onCategoryFilterChange(SubscriptionCategory.GAME)
            state = awaitItem()
            val results = state.favoriteServices + state.otherServices
            assertTrue(results.isNotEmpty())
            assertTrue(results.all { it.category == SubscriptionCategory.GAME })
        }
    }

    @Test
    fun `プリセットを選択するとPendingServiceSelectionに設定される`() {
        val pending = PendingServiceSelection()
        val viewModel = newViewModel(pending)
        val service = catalog.findById("netflix")!!

        viewModel.selectPreset(service)

        assertEquals(service, pending.consume())
    }

    @Test
    fun `手入力を選択するとPendingServiceSelectionがnull扱いになる`() {
        val pending = PendingServiceSelection()
        pending.setPreset(catalog.findById("netflix")!!)
        val viewModel = newViewModel(pending)

        viewModel.selectManualEntry()

        assertNull(pending.consume())
    }

    @Test
    fun `お気に入りに登録したサービスは上位セクションへ表示されその他には重複しない`() = runTest(dispatcher) {
        favoriteRepository.toggleFavorite("netflix")
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.favoriteServices.isEmpty()) state = awaitItem()

            assertEquals(listOf("netflix"), state.favoriteServices.map { it.id })
            assertFalse(state.otherServices.any { it.id == "netflix" })
        }
    }

    @Test
    fun `お気に入りが0件の場合はfavoriteServicesが空になる`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (!state.hasResults) state = awaitItem()
            assertTrue(state.favoriteServices.isEmpty())
        }
    }

    @Test
    fun `お気に入りを切り替えるとすぐにUIへ反映される`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (!state.hasResults) state = awaitItem()
            assertTrue(state.favoriteServices.isEmpty())

            viewModel.toggleFavorite("spotify")
            state = awaitItem()
            while (state.favoriteServices.none { it.id == "spotify" }) state = awaitItem()
            assertTrue(state.favoriteServices.any { it.id == "spotify" })
        }
    }

    @Test
    fun `検索中はお気に入りも検索条件に一致するものだけ表示される`() = runTest(dispatcher) {
        favoriteRepository.toggleFavorite("netflix")
        favoriteRepository.toggleFavorite("spotify")
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.favoriteServices.size < 2) state = awaitItem()

            viewModel.onQueryChange("spotify")
            state = awaitItem()
            assertEquals(listOf("spotify"), state.favoriteServices.map { it.id })
            assertTrue(state.otherServices.isEmpty())
        }
    }

    @Test
    fun `カテゴリ絞り込み中はそのカテゴリ内のお気に入りのみ上位表示される`() = runTest(dispatcher) {
        favoriteRepository.toggleFavorite("netflix") // VIDEO
        favoriteRepository.toggleFavorite("spotify") // MUSIC
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (state.favoriteServices.size < 2) state = awaitItem()

            viewModel.onCategoryFilterChange(SubscriptionCategory.VIDEO)
            state = awaitItem()
            assertEquals(listOf("netflix"), state.favoriteServices.map { it.id })
        }
    }

    @Test
    fun `カタログに存在しないお気に入りIDが残っていてもクラッシュせず無視される`() = runTest(dispatcher) {
        favoriteRepository.toggleFavorite("no_longer_exists_service")
        val viewModel = newViewModel()

        viewModel.uiState.test {
            var state = awaitItem()
            while (!state.hasResults) state = awaitItem()
            assertTrue(state.favoriteServices.isEmpty())
            assertTrue(state.otherServices.isNotEmpty())
        }
    }
}

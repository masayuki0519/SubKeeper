package com.subkeeper.app.ui.list

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.testutil.FakeNotificationScheduler
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun subscription(
        id: Long,
        name: String,
        price: Long = 1_000,
        date: LocalDate = LocalDate.now().plusDays(10),
        frequency: RenewalFrequency = RenewalFrequency.MONTHLY,
        category: SubscriptionCategory = SubscriptionCategory.OTHER,
    ) = Subscription(
        id = id,
        serviceName = name,
        price = price,
        contractStartDate = date.minusMonths(1),
        nextRenewalDate = date,
        frequency = frequency,
        memo = "",
        category = category,
    )

    private suspend fun <T> ReceiveTurbine<T>.awaitUntil(predicate: (T) -> Boolean): T {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }

    @Test
    fun `削除するとRepositoryとNotificationSchedulerの両方が呼ばれる`() = runTest(dispatcher) {
        val target = subscription(1, "Netflix")
        val repository = FakeSubscriptionRepository(listOf(target))
        val scheduler = FakeNotificationScheduler()
        val viewModel = SubscriptionListViewModel(repository, scheduler)

        viewModel.deleteSubscription(target)
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repository.current.none { it.id == 1L })
        assertEquals(listOf(1L), scheduler.cancelledSubscriptionIds)
    }

    @Test
    fun `検索クエリでサービス名を絞り込める`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(subscription(1, "Netflix"), subscription(2, "Spotify")),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            awaitUntil { it.items.size == 2 }

            viewModel.onSearchQueryChange("spo")
            val filtered = awaitUntil { it.searchQuery == "spo" }
            assertEquals(listOf("Spotify"), filtered.items.map { it.subscription.serviceName })
        }
    }

    @Test
    fun `更新頻度で絞り込める`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(
                subscription(1, "Netflix", frequency = RenewalFrequency.MONTHLY),
                subscription(2, "Adobe", frequency = RenewalFrequency.YEARLY),
            ),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            awaitUntil { it.items.size == 2 }

            viewModel.onFrequencyFilterChange(RenewalFrequency.YEARLY)
            val filtered = awaitUntil { it.frequencyFilter == RenewalFrequency.YEARLY }
            assertEquals(listOf("Adobe"), filtered.items.map { it.subscription.serviceName })
        }
    }

    @Test
    fun `カテゴリで絞り込める`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(
                subscription(1, "Netflix", category = SubscriptionCategory.VIDEO),
                subscription(2, "Spotify", category = SubscriptionCategory.MUSIC),
            ),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            awaitUntil { it.items.size == 2 }

            viewModel.onCategoryFilterChange(SubscriptionCategory.MUSIC)
            val filtered = awaitUntil { it.categoryFilter == SubscriptionCategory.MUSIC }
            assertEquals(listOf("Spotify"), filtered.items.map { it.subscription.serviceName })
        }
    }

    @Test
    fun `サービス名検索と更新頻度カテゴリの絞り込みを同時に使用できる`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(
                subscription(1, "Netflix", frequency = RenewalFrequency.MONTHLY, category = SubscriptionCategory.VIDEO),
                subscription(2, "Netflix Kids", frequency = RenewalFrequency.YEARLY, category = SubscriptionCategory.VIDEO),
                subscription(3, "Spotify", frequency = RenewalFrequency.MONTHLY, category = SubscriptionCategory.MUSIC),
            ),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            awaitUntil { it.items.size == 3 }

            viewModel.onSearchQueryChange("net")
            viewModel.onFrequencyFilterChange(RenewalFrequency.MONTHLY)
            viewModel.onCategoryFilterChange(SubscriptionCategory.VIDEO)
            val filtered = awaitUntil {
                it.searchQuery == "net" && it.frequencyFilter == RenewalFrequency.MONTHLY && it.categoryFilter == SubscriptionCategory.VIDEO
            }
            assertEquals(listOf("Netflix"), filtered.items.map { it.subscription.serviceName })
        }
    }

    @Test
    fun `絞り込みを解除すると全件表示に戻る`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(
                subscription(1, "Netflix", category = SubscriptionCategory.VIDEO),
                subscription(2, "Spotify", category = SubscriptionCategory.MUSIC),
            ),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            awaitUntil { it.items.size == 2 }

            viewModel.onCategoryFilterChange(SubscriptionCategory.MUSIC)
            awaitUntil { it.categoryFilter == SubscriptionCategory.MUSIC }

            viewModel.onCategoryFilterChange(null)
            val restored = awaitUntil { it.categoryFilter == null }
            assertEquals(2, restored.items.size)
        }
    }

    @Test
    fun `絞り込み結果が0件になる場合はitemsが空になる`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(subscription(1, "Netflix", category = SubscriptionCategory.VIDEO)),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            awaitUntil { it.items.size == 1 }

            viewModel.onCategoryFilterChange(SubscriptionCategory.GAME)
            val filtered = awaitUntil { it.categoryFilter == SubscriptionCategory.GAME }
            assertTrue(filtered.items.isEmpty())
            assertTrue(filtered.hasAnySubscription)
        }
    }

    @Test
    fun `サマリーに登録件数と月額年額換算が反映される`() = runTest(dispatcher) {
        val repository = FakeSubscriptionRepository(
            listOf(
                subscription(1, "Netflix", price = 1_000, frequency = RenewalFrequency.MONTHLY),
                subscription(2, "Adobe", price = 12_000, frequency = RenewalFrequency.YEARLY),
            ),
        )
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        viewModel.uiState.test {
            val state = awaitUntil { it.summary.count == 2 }
            assertEquals(2, state.summary.count)
            assertEquals(2_000L, state.summary.monthlyTotal)
            assertEquals(24_000L, state.summary.yearlyTotal)
        }
    }

    @Test
    fun `登録が0件の場合hasAnySubscriptionはfalseになる`() = runTest(dispatcher) {
        val viewModel = SubscriptionListViewModel(FakeSubscriptionRepository(), FakeNotificationScheduler())

        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.hasAnySubscription)
        }
    }
}

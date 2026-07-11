package com.subkeeper.app.ui.list

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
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
    ) = Subscription(id = id, serviceName = name, price = price, nextRenewalDate = date, frequency = frequency, memo = "")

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

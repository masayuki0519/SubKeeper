package com.subkeeper.app.ui.edit

import androidx.lifecycle.SavedStateHandle
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.testutil.FakeNotificationScheduler
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import com.subkeeper.app.ui.navigation.Screen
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
class SubscriptionEditViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(
        repository: FakeSubscriptionRepository = FakeSubscriptionRepository(),
        scheduler: FakeNotificationScheduler = FakeNotificationScheduler(),
        subscriptionId: Long = Screen.NEW_SUBSCRIPTION_ID,
    ): Triple<SubscriptionEditViewModel, FakeSubscriptionRepository, FakeNotificationScheduler> {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.EDIT_ARG_ID to subscriptionId))
        val viewModel = SubscriptionEditViewModel(repository, scheduler, savedStateHandle)
        return Triple(viewModel, repository, scheduler)
    }

    @Test
    fun `新規登録に成功するとRepositoryとNotificationSchedulerが呼ばれる`() = runTest(dispatcher) {
        val (viewModel, repository, scheduler) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onDateChange(LocalDate.of(2026, 8, 1))
        viewModel.onFrequencyChange(RenewalFrequency.MONTHLY)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertEquals(1, repository.current.size)
        assertEquals("Netflix", repository.current.first().serviceName)
        assertEquals(1, scheduler.scheduledSubscriptions.size)
        assertEquals("Netflix", scheduler.scheduledSubscriptions.first().serviceName)
    }

    @Test
    fun `サービス名が空の場合は保存されずエラーになる`() = runTest(dispatcher) {
        val (viewModel, repository, scheduler) = newViewModel()
        var saved = false

        viewModel.onPriceChange("1000")
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(saved)
        assertTrue(repository.current.isEmpty())
        assertTrue(scheduler.scheduledSubscriptions.isEmpty())
        assertTrue(viewModel.uiState.value.serviceNameError)
    }

    @Test
    fun `金額が未入力の場合は保存されずエラーになる`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(saved)
        assertTrue(viewModel.uiState.value.priceError)
    }

    @Test
    fun `既存の登録を編集すると更新され通知が再設定される`() = runTest(dispatcher) {
        val existing = Subscription(
            id = 5,
            serviceName = "Spotify",
            price = 980,
            nextRenewalDate = LocalDate.of(2026, 8, 1),
            frequency = RenewalFrequency.MONTHLY,
            memo = "",
        )
        val (viewModel, repository, scheduler) = newViewModel(
            repository = FakeSubscriptionRepository(listOf(existing)),
            subscriptionId = 5,
        )
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.onPriceChange("1280")
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertEquals(1280L, repository.current.first { it.id == 5L }.price)
        assertEquals(1, scheduler.scheduledSubscriptions.size)
        assertEquals(1280L, scheduler.scheduledSubscriptions.first().price)
    }
}

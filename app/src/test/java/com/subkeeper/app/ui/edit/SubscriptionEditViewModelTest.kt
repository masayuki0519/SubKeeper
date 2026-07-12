package com.subkeeper.app.ui.edit

import androidx.lifecycle.SavedStateHandle
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.catalog.PresetService
import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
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
import org.junit.Assert.assertNull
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
        pendingServiceSelection: PendingServiceSelection = PendingServiceSelection(),
        subscriptionId: Long = Screen.NEW_SUBSCRIPTION_ID,
    ): Triple<SubscriptionEditViewModel, FakeSubscriptionRepository, FakeNotificationScheduler> {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.EDIT_ARG_ID to subscriptionId))
        val viewModel = SubscriptionEditViewModel(repository, scheduler, pendingServiceSelection, savedStateHandle)
        return Triple(viewModel, repository, scheduler)
    }

    @Test
    fun `新規登録に成功するとRepositoryとNotificationSchedulerが呼ばれる`() = runTest(dispatcher) {
        val (viewModel, repository, scheduler) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.now().minusMonths(1))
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
    fun `契約開始日が未来日の場合は保存されずエラーになる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.now().plusDays(1))
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(saved)
        assertTrue(repository.current.isEmpty())
        assertTrue(viewModel.uiState.value.contractStartDateError)
    }

    @Test
    fun `契約開始日が今日ちょうどの場合は保存できる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.now())
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertEquals(LocalDate.now(), repository.current.first().contractStartDate)
    }

    @Test
    fun `契約開始日を変更するとエラーがクリアされる`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()
        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.now().plusDays(1))
        viewModel.save {}
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.contractStartDateError)

        viewModel.onContractStartDateChange(LocalDate.now())
        assertFalse(viewModel.uiState.value.contractStartDateError)
    }

    @Test
    fun `契約開始日と更新頻度から次回更新日が自動計算されて保存される`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        // 月末契約：1月31日起点、毎月更新
        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.of(2026, 1, 31))
        viewModel.onFrequencyChange(RenewalFrequency.MONTHLY)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        val stored = repository.current.first()
        assertEquals(LocalDate.of(2026, 1, 31), stored.contractStartDate)
        // 保存時点の「今日」以降で最初の更新日が計算される（今日がいつであっても契約開始日自体を下回らない）
        assertTrue(!stored.nextRenewalDate.isBefore(stored.contractStartDate))
    }

    @Test
    fun `既存の登録を編集すると更新され通知が再設定される`() = runTest(dispatcher) {
        val existing = Subscription(
            id = 5,
            serviceName = "Spotify",
            price = 980,
            contractStartDate = LocalDate.of(2026, 7, 1),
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

    @Test
    fun `プリセット選択時にサービス名とURLが画面状態へ反映される`() = runTest(dispatcher) {
        val pending = PendingServiceSelection()
        pending.setPreset(
            PresetService("netflix", "Netflix", "https://www.netflix.com", SubscriptionCategory.VIDEO),
        )
        val (viewModel, _, _) = newViewModel(pendingServiceSelection = pending)

        val state = viewModel.uiState.value
        assertEquals("Netflix", state.serviceName)
        assertEquals("https://www.netflix.com", state.websiteUrl)
        assertEquals("netflix", state.serviceId)
        assertEquals(SubscriptionCategory.VIDEO, state.category)
    }

    @Test
    fun `サービス選択後も金額更新日更新頻度が正常に保存される`() = runTest(dispatcher) {
        val pending = PendingServiceSelection()
        pending.setPreset(
            PresetService("netflix", "Netflix", "https://www.netflix.com", SubscriptionCategory.VIDEO),
        )
        val (viewModel, repository, _) = newViewModel(pendingServiceSelection = pending)

        viewModel.onPriceChange("1980")
        viewModel.onContractStartDateChange(LocalDate.of(2026, 3, 1))
        viewModel.onFrequencyChange(RenewalFrequency.YEARLY)
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        val stored = repository.current.first()
        assertEquals("netflix", stored.serviceId)
        assertEquals(1_980L, stored.price)
        assertEquals(LocalDate.of(2026, 3, 1), stored.contractStartDate)
        assertEquals(RenewalFrequency.YEARLY, stored.frequency)
    }

    @Test
    fun `手入力サービスも金額と契約開始日を入力して登録できる`() = runTest(dispatcher) {
        val pending = PendingServiceSelection()
        pending.setManualEntry()
        val (viewModel, repository, _) = newViewModel(pendingServiceSelection = pending)

        viewModel.onServiceNameChange("自宅ジム")
        viewModel.onPriceChange("8000")
        viewModel.onContractStartDateChange(LocalDate.of(2026, 6, 1))
        viewModel.onFrequencyChange(RenewalFrequency.MONTHLY)
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        val stored = repository.current.first()
        assertEquals("自宅ジム", stored.serviceName)
        assertNull(stored.serviceId)
        assertNull(stored.websiteUrl)
        assertEquals(8_000L, stored.price)
        assertEquals(LocalDate.of(2026, 6, 1), stored.contractStartDate)
        assertEquals(RenewalFrequency.MONTHLY, stored.frequency)
    }

    @Test
    fun `URLが未入力でも保存できる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertNull(repository.current.first().websiteUrl)
    }

    @Test
    fun `不正なURLを入力すると保存されずエラーになる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onWebsiteUrlChange("not a url")
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(saved)
        assertTrue(repository.current.isEmpty())
        assertTrue(viewModel.uiState.value.websiteUrlError)
    }

    @Test
    fun `スキーム省略のURLはhttpsに正規化されて保存される`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onWebsiteUrlChange("www.netflix.com")
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertEquals("https://www.netflix.com", repository.current.first().websiteUrl)
    }

    // --- リマインド通知の選択 ---

    @Test
    fun `初期状態では前日のみが選択されている`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()
        assertEquals(setOf(ReminderOffset.ONE_DAY_BEFORE), viewModel.uiState.value.reminderOffsets)
    }

    @Test
    fun `リマインドを複数選択できる`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()

        viewModel.onReminderOffsetToggle(ReminderOffset.ONE_WEEK_BEFORE, true)
        viewModel.onReminderOffsetToggle(ReminderOffset.THREE_DAYS_BEFORE, true)

        assertEquals(
            setOf(ReminderOffset.ONE_WEEK_BEFORE, ReminderOffset.THREE_DAYS_BEFORE, ReminderOffset.ONE_DAY_BEFORE),
            viewModel.uiState.value.reminderOffsets,
        )
    }

    @Test
    fun `選択を解除すると通知一覧から取り除かれる`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()

        viewModel.onReminderOffsetToggle(ReminderOffset.ONE_DAY_BEFORE, false)

        assertEquals(emptySet<ReminderOffset>(), viewModel.uiState.value.reminderOffsets)
    }

    @Test
    fun `選択したリマインド設定が保存内容に反映される`() = runTest(dispatcher) {
        val (viewModel, repository, scheduler) = newViewModel()
        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onReminderOffsetToggle(ReminderOffset.ONE_WEEK_BEFORE, true)
        viewModel.onReminderOffsetToggle(ReminderOffset.ONE_DAY_BEFORE, false)

        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertEquals(setOf(ReminderOffset.ONE_WEEK_BEFORE), repository.current.first().reminderOffsets)
        assertEquals(setOf(ReminderOffset.ONE_WEEK_BEFORE), scheduler.scheduledSubscriptions.first().reminderOffsets)
    }

    @Test
    fun `既存登録の編集時に通知選択を変更すると再設定される`() = runTest(dispatcher) {
        val existing = Subscription(
            id = 7,
            serviceName = "Spotify",
            price = 980,
            contractStartDate = LocalDate.of(2026, 7, 1),
            nextRenewalDate = LocalDate.of(2026, 8, 1),
            frequency = RenewalFrequency.MONTHLY,
            memo = "",
            reminderOffsets = setOf(ReminderOffset.ONE_DAY_BEFORE),
        )
        val (viewModel, repository, scheduler) = newViewModel(
            repository = FakeSubscriptionRepository(listOf(existing)),
            subscriptionId = 7,
        )
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf(ReminderOffset.ONE_DAY_BEFORE), viewModel.uiState.value.reminderOffsets)

        viewModel.onReminderOffsetToggle(ReminderOffset.THREE_DAYS_BEFORE, true)
        var saved = false
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        val stored = repository.current.first { it.id == 7L }
        assertEquals(setOf(ReminderOffset.ONE_DAY_BEFORE, ReminderOffset.THREE_DAYS_BEFORE), stored.reminderOffsets)
        assertEquals(1, scheduler.scheduledSubscriptions.size)
        assertEquals(
            setOf(ReminderOffset.ONE_DAY_BEFORE, ReminderOffset.THREE_DAYS_BEFORE),
            scheduler.scheduledSubscriptions.first().reminderOffsets,
        )
    }

    // --- カスタム更新頻度 ---

    @Test
    fun `カスタム14日を選択して保存すると正しく保存される`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.of(2026, 7, 12))
        viewModel.onFrequencyChange(RenewalFrequency.CUSTOM)
        viewModel.onCustomIntervalValueChange("14")
        viewModel.onCustomIntervalUnitChange(CustomIntervalUnit.DAY)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        val stored = repository.current.first()
        assertEquals(RenewalFrequency.CUSTOM, stored.frequency)
        assertEquals(14, stored.customIntervalValue)
        assertEquals(CustomIntervalUnit.DAY, stored.customIntervalUnit)
        assertEquals(LocalDate.of(2026, 7, 26), stored.nextRenewalDate)
    }

    @Test
    fun `カスタム2週間を選択して保存すると14日ごとと同じ次回更新日になる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.of(2026, 7, 12))
        viewModel.onFrequencyChange(RenewalFrequency.CUSTOM)
        viewModel.onCustomIntervalValueChange("2")
        viewModel.onCustomIntervalUnitChange(CustomIntervalUnit.WEEK)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        val stored = repository.current.first()
        assertEquals(2, stored.customIntervalValue)
        assertEquals(CustomIntervalUnit.WEEK, stored.customIntervalUnit)
        assertEquals(LocalDate.of(2026, 7, 26), stored.nextRenewalDate)
    }

    @Test
    fun `カスタム6か月を選択すると月末維持仕様が適用される`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.of(2025, 1, 31))
        viewModel.onFrequencyChange(RenewalFrequency.CUSTOM)
        viewModel.onCustomIntervalValueChange("6")
        viewModel.onCustomIntervalUnitChange(CustomIntervalUnit.MONTH)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        // 2025/1/31起点、6か月ごと: 7/31 -> 2026/1/31 -> 7/31 -> ...（月末維持）
        val stored = repository.current.first()
        assertTrue(stored.nextRenewalDate.dayOfMonth == 31 || stored.nextRenewalDate.dayOfMonth == stored.nextRenewalDate.lengthOfMonth())
    }

    @Test
    fun `カスタム選択時に間隔が未入力だと保存されずエラーになる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onFrequencyChange(RenewalFrequency.CUSTOM)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(saved)
        assertTrue(repository.current.isEmpty())
        assertTrue(viewModel.uiState.value.customIntervalError)
    }

    @Test
    fun `カスタム選択時に0を入力すると保存されずエラーになる`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onFrequencyChange(RenewalFrequency.CUSTOM)
        viewModel.onCustomIntervalValueChange("0")
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(saved)
        assertTrue(repository.current.isEmpty())
        assertTrue(viewModel.uiState.value.customIntervalError)
    }

    @Test
    fun `カスタム間隔の入力欄は数字以外を入力できない`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()

        viewModel.onCustomIntervalValueChange("-5")

        // 数字以外の文字（符号含む）はフィルタで除去される
        assertEquals("5", viewModel.uiState.value.customIntervalValueText)
    }

    @Test
    fun `カスタム間隔は3桁を超えて入力できない`() = runTest(dispatcher) {
        val (viewModel, _, _) = newViewModel()

        viewModel.onCustomIntervalValueChange("12345")

        assertEquals("123", viewModel.uiState.value.customIntervalValueText)
    }

    @Test
    fun `カスタム選択以外に戻すとカスタムのバリデーションは無視される`() = runTest(dispatcher) {
        val (viewModel, repository, _) = newViewModel()
        var saved = false

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onFrequencyChange(RenewalFrequency.CUSTOM)
        viewModel.onFrequencyChange(RenewalFrequency.MONTHLY)
        viewModel.save { saved = true }
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(saved)
        assertEquals(1, repository.current.size)
    }

    @Test
    fun `既存のカスタム周期の登録を編集画面で開くと入力欄に反映される`() = runTest(dispatcher) {
        val existing = Subscription(
            id = 9,
            serviceName = "自宅ジム",
            price = 3_000,
            contractStartDate = LocalDate.of(2026, 7, 12),
            nextRenewalDate = LocalDate.of(2026, 7, 26),
            frequency = RenewalFrequency.CUSTOM,
            customIntervalValue = 14,
            customIntervalUnit = CustomIntervalUnit.DAY,
            memo = "",
        )
        val (viewModel, _, _) = newViewModel(
            repository = FakeSubscriptionRepository(listOf(existing)),
            subscriptionId = 9,
        )
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(RenewalFrequency.CUSTOM, state.frequency)
        assertEquals("14", state.customIntervalValueText)
        assertEquals(CustomIntervalUnit.DAY, state.customIntervalUnit)
    }
}

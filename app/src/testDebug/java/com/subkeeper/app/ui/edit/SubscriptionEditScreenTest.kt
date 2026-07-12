package com.subkeeper.app.ui.edit

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.testutil.FakeNotificationScheduler
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import com.subkeeper.app.ui.navigation.Screen
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h1200dp")
class SubscriptionEditScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun newViewModel(
        repository: FakeSubscriptionRepository = FakeSubscriptionRepository(),
        subscriptionId: Long = Screen.NEW_SUBSCRIPTION_ID,
    ): SubscriptionEditViewModel {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.EDIT_ARG_ID to subscriptionId))
        return SubscriptionEditViewModel(
            repository,
            FakeNotificationScheduler(),
            PendingServiceSelection(),
            savedStateHandle,
        )
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    @Test
    fun `サービス名を空のまま保存するとエラーメッセージが表示される`() {
        val viewModel = newViewModel()

        composeRule.setContent {
            SubscriptionEditScreen(onBackClick = {}, onSaved = {}, viewModel = viewModel)
        }
        idle()

        composeRule.onNodeWithText("保存").performClick()
        idle()

        composeRule.onNodeWithText("サービス名を入力してください").assertExists()
    }

    @Test
    fun `リマインドの初期状態は前日のみでチェックボックスをタップすると選択が切り替わる`() {
        val viewModel = newViewModel()

        composeRule.setContent {
            SubscriptionEditScreen(onBackClick = {}, onSaved = {}, viewModel = viewModel)
        }
        idle()

        assert(viewModel.uiState.value.reminderOffsets.size == 1)

        composeRule.onNodeWithText("1週間前").performClick()
        idle()

        assert(viewModel.uiState.value.reminderOffsets.size == 2)
    }

    @Test
    fun `保存に成功するとonSavedが呼ばれる`() {
        var saved = false
        val viewModel = newViewModel()

        composeRule.setContent {
            SubscriptionEditScreen(onBackClick = {}, onSaved = { saved = true }, viewModel = viewModel)
        }
        idle()

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        idle()

        composeRule.onNodeWithText("保存").performClick()
        idle()

        assert(saved)
    }

    // --- 縦スクロール（実機で保存ボタンに到達できなかった不具合の再発防止） ---
    // クラスレベルの @Config は h1200dp と十分に高いため、ここでは実機の狭い画面を
    // 想定した低い高さ（h500dp）を個別に指定し、スクロールが実際に必要な状況を再現する。

    @Config(sdk = [33], qualifiers = "w360dp-h500dp")
    @Test
    fun `狭い画面でも登録画面を縦スクロールして保存ボタンに到達し保存できる`() {
        val repository = FakeSubscriptionRepository()
        val viewModel = newViewModel(repository = repository)
        var saved = false

        composeRule.setContent {
            SubscriptionEditScreen(onBackClick = {}, onSaved = { saved = true }, viewModel = viewModel)
        }
        idle()

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        idle()

        composeRule.onNodeWithText("保存").performScrollTo()
        composeRule.onNodeWithText("保存").performClick()
        idle()

        assert(saved)
        assertEquals(1, repository.current.size)
    }

    @Config(sdk = [33], qualifiers = "w360dp-h500dp")
    @Test
    fun `狭い画面でも編集画面を縦スクロールして保存ボタンに到達できる`() {
        val existing = Subscription(
            id = 1,
            serviceName = "Spotify",
            price = 980,
            contractStartDate = LocalDate.now().minusMonths(3),
            nextRenewalDate = LocalDate.now().plusDays(10),
            frequency = RenewalFrequency.MONTHLY,
            memo = "",
        )
        val repository = FakeSubscriptionRepository(listOf(existing))
        val viewModel = newViewModel(repository = repository, subscriptionId = 1)
        var saved = false

        composeRule.setContent {
            SubscriptionEditScreen(onBackClick = {}, onSaved = { saved = true }, viewModel = viewModel)
        }
        idle()

        composeRule.onNodeWithText("保存").performScrollTo()
        composeRule.onNodeWithText("保存").performClick()
        idle()

        assert(saved)
    }

    @Config(sdk = [33], qualifiers = "w360dp-h500dp")
    @Test
    fun `狭い画面で日付リマインドカテゴリURLメモを操作した後もスクロールして保存できる`() {
        val repository = FakeSubscriptionRepository()
        val viewModel = newViewModel(repository = repository)
        var saved = false

        composeRule.setContent {
            SubscriptionEditScreen(onBackClick = {}, onSaved = { saved = true }, viewModel = viewModel)
        }
        idle()

        viewModel.onServiceNameChange("Netflix")
        viewModel.onPriceChange("1500")
        viewModel.onContractStartDateChange(LocalDate.now().minusMonths(2))
        viewModel.onFrequencyChange(RenewalFrequency.YEARLY)
        viewModel.onReminderOffsetToggle(ReminderOffset.ONE_WEEK_BEFORE, true)
        viewModel.onCategoryChange(SubscriptionCategory.OTHER)
        viewModel.onWebsiteUrlChange("example.com")
        viewModel.onMemoChange("テストメモ")
        idle()

        composeRule.onNodeWithText("保存").performScrollTo()
        composeRule.onNodeWithText("保存").performClick()
        idle()

        assert(saved)
        val stored = repository.current.first()
        assertEquals(RenewalFrequency.YEARLY, stored.frequency)
        assertEquals(SubscriptionCategory.OTHER, stored.category)
        assertEquals("https://example.com", stored.websiteUrl)
        assertEquals("テストメモ", stored.memo)
        assert(ReminderOffset.ONE_WEEK_BEFORE in stored.reminderOffsets)
    }
}

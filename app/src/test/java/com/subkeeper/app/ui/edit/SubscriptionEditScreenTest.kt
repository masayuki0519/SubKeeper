package com.subkeeper.app.ui.edit

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.testutil.FakeNotificationScheduler
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import com.subkeeper.app.ui.navigation.Screen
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

    private fun newViewModel(): SubscriptionEditViewModel {
        val savedStateHandle = SavedStateHandle(mapOf(Screen.EDIT_ARG_ID to Screen.NEW_SUBSCRIPTION_ID))
        return SubscriptionEditViewModel(
            FakeSubscriptionRepository(),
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
}

package com.subkeeper.app.ui.list

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.testutil.FakeNotificationScheduler
import com.subkeeper.app.testutil.FakeSubscriptionRepository
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * ViewModelはHiltを経由せず直接コンストラクタで生成し、Robolectric上でComposeの
 * 描画・操作を検証する（実機/エミュレータ不要のローカルユニットテストとして実行）。
 *
 * `SubscriptionCard` はMaterial3の `Card(onClick = ...)` でラップされており、
 * clickableな親は子要素のセマンティクスをデフォルトでマージするため、
 * カード内部の要素を検索する際は `useUnmergedTree = true` を指定している。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h1200dp")
class SubscriptionListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    // 「今月の更新予定」セクションにも同名のTextが表示され曖昧になるのを避けるため、
    // 更新日は十分先（翌月以降）に設定する。
    private fun subscription(id: Long = 1, name: String = "Netflix") = Subscription(
        id = id,
        serviceName = name,
        price = 1_500,
        contractStartDate = LocalDate.now().minusMonths(1),
        nextRenewalDate = LocalDate.now().plusDays(45),
        frequency = RenewalFrequency.MONTHLY,
        memo = "",
    )

    @Test
    fun `登録が0件の場合は空状態メッセージが表示される`() {
        val viewModel = SubscriptionListViewModel(FakeSubscriptionRepository(), FakeNotificationScheduler())

        composeRule.setContent {
            SubscriptionListScreen(onAddClick = {}, onItemClick = {}, viewModel = viewModel)
        }

        composeRule.onNodeWithText("登録済みのサブスクリプションはありません").assertExists()
    }

    @Test
    fun `登録があると空状態メッセージは表示されずサービス名が表示される`() {
        val repository = FakeSubscriptionRepository(listOf(subscription()))
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        composeRule.setContent {
            SubscriptionListScreen(onAddClick = {}, onItemClick = {}, viewModel = viewModel)
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Netflix", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("登録済みのサブスクリプションはありません").assertDoesNotExist()
    }

    @Test
    fun `削除アイコンをタップすると確認ダイアログが表示され削除できる`() {
        val repository = FakeSubscriptionRepository(listOf(subscription()))
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        composeRule.setContent {
            SubscriptionListScreen(onAddClick = {}, onItemClick = {}, viewModel = viewModel)
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Netflixを削除", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("削除しますか？").assertExists()

        composeRule.onNodeWithText("削除").performClick()
        composeRule.onNodeWithText("登録済みのサブスクリプションはありません").assertExists()
    }

    @Test
    fun `削除確認ダイアログでキャンセルすると削除されない`() {
        val repository = FakeSubscriptionRepository(listOf(subscription()))
        val viewModel = SubscriptionListViewModel(repository, FakeNotificationScheduler())

        composeRule.setContent {
            SubscriptionListScreen(onAddClick = {}, onItemClick = {}, viewModel = viewModel)
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Netflixを削除", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("キャンセル").performClick()

        composeRule.onNodeWithText("Netflix", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `追加ボタンをタップするとonAddClickが呼ばれる`() {
        var addClicked = false
        val viewModel = SubscriptionListViewModel(FakeSubscriptionRepository(), FakeNotificationScheduler())

        composeRule.setContent {
            SubscriptionListScreen(
                onAddClick = { addClicked = true },
                onItemClick = {},
                viewModel = viewModel,
            )
        }

        composeRule.onNodeWithContentDescription("サブスクリプションを追加").performClick()

        assert(addClicked)
    }
}

package com.subkeeper.app.ui.select

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import com.subkeeper.app.catalog.FavoriteServiceRepository
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.catalog.SubscriptionCatalog
import java.util.UUID
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * ViewModelはHiltを経由せず直接コンストラクタで生成し、Robolectric上でComposeの
 * 描画・操作を検証する（実機/エミュレータ不要のローカルユニットテストとして実行）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h1200dp")
class ServiceSelectionScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun newViewModel(): ServiceSelectionViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val catalog = SubscriptionCatalog(context)
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("test_favorites_${UUID.randomUUID()}") },
        )
        return ServiceSelectionViewModel(PendingServiceSelection(), catalog, FavoriteServiceRepository(dataStore))
    }

    @Test
    fun `行本体をタップするとサービス選択が発生する`() {
        var chosen = false
        val viewModel = newViewModel()

        composeRule.setContent {
            ServiceSelectionScreen(onBackClick = {}, onServiceChosen = { chosen = true }, viewModel = viewModel)
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Netflix", useUnmergedTree = true).performClick()

        assert(chosen)
    }

    @Test
    fun `お気に入り星をタップしてもサービス選択は発生しない`() {
        var chosen = false
        val viewModel = newViewModel()

        composeRule.setContent {
            ServiceSelectionScreen(onBackClick = {}, onServiceChosen = { chosen = true }, viewModel = viewModel)
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Netflixをお気に入りに追加", useUnmergedTree = true).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        assert(!chosen)
    }

    @Test
    fun `お気に入り星をタップすると塗りつぶし表示に切り替わりお気に入りセクションへ移動する`() {
        val viewModel = newViewModel()

        composeRule.setContent {
            ServiceSelectionScreen(onBackClick = {}, onServiceChosen = {}, viewModel = viewModel)
        }
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("お気に入り").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Netflixをお気に入りに追加", useUnmergedTree = true).performClick()

        // お気に入りの永続化はDataStoreの実ディスクI/Oを伴い、Robolectricのmain looperの
        // idle()だけでは書き込み完了・Flow再emitの反映を待ちきれないことがあるため、
        // 反映されるまでポーリングする。
        composeRule.waitUntil(timeoutMillis = 5_000) {
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithText("お気に入り").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("お気に入り").assertExists()
        composeRule.onNodeWithContentDescription("Netflixをお気に入りから外す", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `その他のサービスを手入力をタップするとサービス選択が発生する`() {
        var chosen = false
        val viewModel = newViewModel()

        composeRule.setContent {
            ServiceSelectionScreen(onBackClick = {}, onServiceChosen = { chosen = true }, viewModel = viewModel)
        }

        composeRule.onNodeWithText("その他のサービスを手入力").performClick()

        assert(chosen)
    }
}

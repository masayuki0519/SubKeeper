package com.subkeeper.app.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 実機で「その他」チップが2段表示になっていた不具合の再発防止テスト。
 *
 * 注意: Robolectricのテキストレイアウトは実機のICUベースの改行処理と完全には一致せず、
 * このテスト環境では極端に幅を狭めても実際には2行折り返しが再現しなかった
 * （ホストのフォント計測が実機と異なるための既知の制約）。そのため以下のテストは
 * 「1行の高さを維持していること」を回帰防止の目安として確認するものであり、
 * 実機での2行折り返しそのものの再現・保証はしない。最終確認は実機で行うこと
 * （docs/TEST_PLAN.md の実機確認チェックリストを参照）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SingleLineFilterChipRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private enum class Sample { VIDEO, OTHER }

    private fun labelFor(sample: Sample) = when (sample) {
        Sample.VIDEO -> "動画"
        Sample.OTHER -> "その他"
    }

    @Test
    fun `狭い幅でも各ラベルの表示高さは1行分のままである`() {
        composeRule.setContent {
            Box(modifier = Modifier.width(120.dp)) {
                SingleLineFilterChipRow(
                    options = Sample.entries,
                    selectedOption = null,
                    onOptionSelected = {},
                    optionLabel = ::labelFor,
                    allOptionLabel = null,
                )
            }
        }

        val videoHeight = composeRule.onNodeWithText("動画").fetchSemanticsNode().size.height
        val otherHeight = composeRule.onNodeWithText("その他").fetchSemanticsNode().size.height

        assertTrue(
            "「その他」の表示高さが1行分から想定以上に増えています（動画=$videoHeight, その他=$otherHeight）",
            otherHeight <= videoHeight * 1.3,
        )
    }

    @Test
    fun `選択するとonOptionSelectedが呼ばれる`() {
        var selected: Sample? = null
        composeRule.setContent {
            SingleLineFilterChipRow(
                options = Sample.entries,
                selectedOption = null,
                onOptionSelected = { selected = it },
                optionLabel = ::labelFor,
                allOptionLabel = null,
            )
        }

        composeRule.onNodeWithText("その他").performClick()

        assertEquals(Sample.OTHER, selected)
    }

    @Test
    fun `allOptionLabelを指定すると すべて チップが表示される`() {
        composeRule.setContent {
            SingleLineFilterChipRow(
                options = Sample.entries,
                selectedOption = Sample.OTHER,
                onOptionSelected = {},
                optionLabel = ::labelFor,
            )
        }

        composeRule.onNodeWithText("すべて").assertExists()
    }

    @Test
    fun `allOptionLabelをnullにすると すべて チップは表示されない`() {
        composeRule.setContent {
            SingleLineFilterChipRow(
                options = Sample.entries,
                selectedOption = Sample.OTHER,
                onOptionSelected = {},
                optionLabel = ::labelFor,
                allOptionLabel = null,
            )
        }

        composeRule.onNodeWithText("すべて").assertDoesNotExist()
    }
}

package com.subkeeper.app.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * カテゴリ・更新頻度などの選択肢を横一列のFilterChipで表示する共通コンポーネント。
 *
 * 日本語ラベルはスペースを含まないため、単語区切りでの折り返しができず、
 * わずかな幅制約でもラベル文字の途中で2行に折り返されてしまう
 * （英語のような単語単位の折り返しと異なり不自然に見える）。
 * これを避けるため、常に横スクロール可能にしたうえでラベルを1行固定にしている。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SingleLineFilterChipRow(
    options: List<T>,
    selectedOption: T?,
    onOptionSelected: (T?) -> Unit,
    optionLabel: (T) -> String,
    modifier: Modifier = Modifier,
    allOptionLabel: String? = "すべて",
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (allOptionLabel != null) {
            FilterChip(
                selected = selectedOption == null,
                onClick = { onOptionSelected(null) },
                label = { Text(allOptionLabel, maxLines = 1, softWrap = false) },
            )
        }
        options.forEach { option ->
            FilterChip(
                selected = selectedOption == option,
                onClick = { onOptionSelected(option) },
                label = { Text(optionLabel(option), maxLines = 1, softWrap = false) },
            )
        }
    }
}

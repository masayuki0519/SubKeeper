package com.subkeeper.app.ui.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.domain.url.WebsiteUrlValidator
import com.subkeeper.app.ui.common.SingleLineFilterChipRow
import com.subkeeper.app.ui.common.displayLabel
import com.subkeeper.app.ui.common.openWebsite
import com.subkeeper.app.ui.common.toDisplayString
import com.subkeeper.app.ui.common.toLocalDateFromUtcMillis
import com.subkeeper.app.ui.common.toUtcMillis
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionEditScreen(
    onBackClick: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SubscriptionEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isEditingExisting) "サブスクリプションを編集" else "サブスクリプションを登録") },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.semantics { contentDescription = "戻る" },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
        ) {
            OutlinedTextField(
                value = uiState.serviceName,
                onValueChange = viewModel::onServiceNameChange,
                label = { Text("サービス名") },
                isError = uiState.serviceNameError,
                supportingText = {
                    if (uiState.serviceNameError) Text("サービス名を入力してください")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.priceText,
                onValueChange = viewModel::onPriceChange,
                label = { Text("支払金額（円）") },
                isError = uiState.priceError,
                supportingText = {
                    if (uiState.priceError) Text("金額を正しく入力してください")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.contractStartDate.toDisplayString(),
                onValueChange = {},
                readOnly = true,
                label = { Text("契約開始日") },
                isError = uiState.contractStartDateError,
                supportingText = {
                    if (uiState.contractStartDateError) Text("契約開始日は今日以前の日付を選択してください")
                },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = "日付を選択")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("更新頻度")
            SingleLineFilterChipRow(
                options = RenewalFrequency.entries,
                selectedOption = uiState.frequency,
                onOptionSelected = { it?.let(viewModel::onFrequencyChange) },
                optionLabel = { it.displayLabel() },
                allOptionLabel = null,
            )

            if (uiState.frequency == RenewalFrequency.CUSTOM) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    OutlinedTextField(
                        value = uiState.customIntervalValueText,
                        onValueChange = viewModel::onCustomIntervalValueChange,
                        label = { Text("間隔") },
                        isError = uiState.customIntervalError,
                        supportingText = {
                            if (uiState.customIntervalError) Text("1〜$MAX_CUSTOM_INTERVAL_VALUE の数値を入力してください")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1.4f)) {
                        SingleLineFilterChipRow(
                            options = CustomIntervalUnit.entries,
                            selectedOption = uiState.customIntervalUnit,
                            onOptionSelected = { it?.let(viewModel::onCustomIntervalUnitChange) },
                            optionLabel = { it.displayLabel() },
                            allOptionLabel = null,
                        )
                    }
                }
            }

            val previewDate = uiState.previewNextRenewalDate
            if (!uiState.contractStartDateError && previewDate != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "次回更新日: ${previewDate.toDisplayString()}（自動計算）",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("リマインド通知")
            Column(modifier = Modifier.fillMaxWidth()) {
                ReminderOffset.entries.forEach { offset ->
                    val checked = offset in uiState.reminderOffsets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = { isChecked -> viewModel.onReminderOffsetToggle(offset, isChecked) },
                            )
                            .semantics {
                                contentDescription = "${offset.displayLabel()}に通知する"
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(offset.displayLabel())
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("カテゴリ")
            SingleLineFilterChipRow(
                options = SubscriptionCategory.entries,
                selectedOption = uiState.category,
                onOptionSelected = { it?.let(viewModel::onCategoryChange) },
                optionLabel = { it.displayLabel() },
                allOptionLabel = null,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.websiteUrl,
                onValueChange = viewModel::onWebsiteUrlChange,
                label = { Text("公式サイトURL（任意）") },
                isError = uiState.websiteUrlError,
                supportingText = {
                    if (uiState.websiteUrlError) Text("URLを正しく入力してください")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            val normalizedUrl = remember(uiState.websiteUrl) { WebsiteUrlValidator.normalize(uiState.websiteUrl) }
            if (normalizedUrl != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { openWebsite(context, normalizedUrl) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("公式サイトを開く")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.memo,
                onValueChange = viewModel::onMemoChange,
                label = { Text("メモ（任意）") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { viewModel.save(onSaved) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存")
            }

            // IME非表示時やナビゲーションバーとの間に余裕を持たせ、スクロール後も
            // 保存ボタンが画面端に張り付かないようにする。
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val todayMillis = remember { LocalDate.now().toUtcMillis() }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.contractStartDate.toUtcMillis(),
            selectableDates = remember(todayMillis) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        viewModel.onContractStartDateChange(millis.toLocalDateFromUtcMillis())
                    }
                    showDatePicker = false
                }) {
                    Text("決定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("キャンセル")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

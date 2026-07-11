package com.subkeeper.app.ui.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.domain.url.WebsiteUrlValidator
import com.subkeeper.app.ui.common.NotificationPermissionState
import com.subkeeper.app.ui.common.displayLabel
import com.subkeeper.app.ui.common.openWebsite
import com.subkeeper.app.ui.common.rememberNotificationPermissionState
import com.subkeeper.app.ui.common.toDisplayString
import com.subkeeper.app.ui.common.toYenLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionListScreen(
    onAddClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    viewModel: SubscriptionListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val permissionState = rememberNotificationPermissionState()
    var pendingDelete by remember { mutableStateOf<Subscription?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("SubKeeper") })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                modifier = Modifier.semantics { contentDescription = "サブスクリプションを追加" },
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
            }
        },
    ) { innerPadding ->
        if (!uiState.hasAnySubscription) {
            EmptyState(modifier = Modifier.padding(innerPadding), onAddClick = onAddClick)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (permissionState.requiresRuntimePermission && !permissionState.isGranted) {
                    item(key = "notification_banner") {
                        NotificationPermissionBanner(permissionState)
                    }
                }

                item(key = "summary") {
                    SummaryCard(uiState.summary)
                }

                if (uiState.thisMonthItems.isNotEmpty()) {
                    item(key = "this_month_header") {
                        Text("今月の更新予定", style = MaterialTheme.typography.titleLarge)
                    }
                    items(uiState.thisMonthItems, key = { "this_month_${it.subscription.id}" }) { item ->
                        ThisMonthRow(item)
                    }
                }

                item(key = "search_and_filter") {
                    SearchAndFilterSection(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChange,
                        selectedFrequency = uiState.frequencyFilter,
                        onFrequencyChange = viewModel::onFrequencyFilterChange,
                        selectedCategory = uiState.categoryFilter,
                        onCategoryChange = viewModel::onCategoryFilterChange,
                    )
                }

                if (uiState.items.isEmpty()) {
                    item(key = "no_results") {
                        Text(
                            "条件に一致するサブスクリプションはありません",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    items(uiState.items, key = { it.subscription.id }) { item ->
                        SubscriptionCard(
                            item = item,
                            onClick = { onItemClick(item.subscription.id) },
                            onDeleteClick = { pendingDelete = item.subscription },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { subscription ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("削除しますか？") },
            text = { Text("「${subscription.serviceName}」を削除します。この操作は取り消せません。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSubscription(subscription)
                    pendingDelete = null
                }) {
                    Text("削除")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("キャンセル")
                }
            },
        )
    }
}

@Composable
private fun NotificationPermissionBanner(state: NotificationPermissionState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.NotificationsOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "通知が無効です",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    "更新日のリマインドを受け取るには通知を有効にしてください",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = state.requestPermission) {
                    Text("通知を有効にする")
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: SubscriptionSummaryUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("支出サマリー", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            SummaryRow("登録件数", "${summary.count}件")
            SummaryRow("月額換算合計", summary.monthlyTotal.toYenLabel())
            SummaryRow("年額換算合計", summary.yearlyTotal.toYenLabel())
            SummaryRow("今月の更新予定額", summary.thisMonthTotal.toYenLabel())
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ThisMonthRow(item: SubscriptionListItemUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(item.subscription.serviceName, style = MaterialTheme.typography.bodyLarge)
        Text(
            "${item.subscription.nextRenewalDate.toDisplayString()} ・ ${item.subscription.price.toYenLabel()}",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun SearchAndFilterSection(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFrequency: RenewalFrequency?,
    onFrequencyChange: (RenewalFrequency?) -> Unit,
    selectedCategory: SubscriptionCategory?,
    onCategoryChange: (SubscriptionCategory?) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("サービス名で検索") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("更新頻度で絞り込み", style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(
                selected = selectedFrequency == null,
                onClick = { onFrequencyChange(null) },
                label = { Text("すべて") },
                modifier = Modifier.padding(end = 8.dp),
            )
            RenewalFrequency.entries.forEach { frequency ->
                FilterChip(
                    selected = selectedFrequency == frequency,
                    onClick = { onFrequencyChange(frequency) },
                    label = { Text(frequency.displayLabel()) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("カテゴリで絞り込み", style = MaterialTheme.typography.labelMedium)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategoryChange(null) },
                label = { Text("すべて") },
                modifier = Modifier.padding(end = 8.dp),
            )
            SubscriptionCategory.entries.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onCategoryChange(category) },
                    label = { Text(category.displayLabel()) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SubscriptionCard(
    item: SubscriptionListItemUiState,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val urgencyColor = when (item.urgency) {
        RenewalUrgency.URGENT -> MaterialTheme.colorScheme.error
        RenewalUrgency.WARNING -> MaterialTheme.colorScheme.tertiary
        RenewalUrgency.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val urgencyIcon = when (item.urgency) {
        RenewalUrgency.URGENT -> Icons.Filled.NotificationsActive
        RenewalUrgency.WARNING -> Icons.Filled.Schedule
        RenewalUrgency.NORMAL -> Icons.Filled.CalendarMonth
    }
    val daysLabel = when {
        item.daysUntil < 0 -> "更新日超過"
        item.daysUntil == 0L -> "本日更新"
        else -> "残り${item.daysUntil}日"
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = urgencyIcon,
                contentDescription = daysLabel,
                tint = urgencyColor,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.subscription.serviceName, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${item.subscription.price.toYenLabel()} ・ ${item.subscription.frequency.displayLabel()}",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "次回更新日: ${item.subscription.nextRenewalDate.toDisplayString()}",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = daysLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = urgencyColor,
                )
            }
            val context = LocalContext.current
            val normalizedUrl = remember(item.subscription.websiteUrl) {
                item.subscription.websiteUrl?.let { WebsiteUrlValidator.normalize(it) }
            }
            if (normalizedUrl != null) {
                IconButton(
                    onClick = { openWebsite(context, normalizedUrl) },
                    modifier = Modifier.semantics {
                        contentDescription = "${item.subscription.serviceName}の公式サイトを開く"
                    },
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                }
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.semantics {
                    contentDescription = "${item.subscription.serviceName}を削除"
                },
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null)
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, onAddClick: () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Subscriptions,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("登録済みのサブスクリプションはありません", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "最初のサブスクリプションを登録して、更新日を管理しましょう",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(modifier = Modifier.height(24.dp))
            TextButton(onClick = onAddClick) {
                Text("＋ サブスクリプションを登録")
            }
        }
    }
}

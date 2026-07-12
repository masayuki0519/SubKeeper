package com.subkeeper.app.ui.select

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.subkeeper.app.catalog.PresetService
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.ui.common.SingleLineFilterChipRow
import com.subkeeper.app.ui.common.displayLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceSelectionScreen(
    onBackClick: () -> Unit,
    onServiceChosen: () -> Unit,
    viewModel: ServiceSelectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("サービスを選択") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    label = { Text("サービス名で検索") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "category_filter") {
                SingleLineFilterChipRow(
                    options = SubscriptionCategory.entries,
                    selectedOption = uiState.categoryFilter,
                    onOptionSelected = viewModel::onCategoryFilterChange,
                    optionLabel = { it.displayLabel() },
                )
            }

            item(key = "manual_entry") {
                Card(
                    onClick = {
                        viewModel.selectManualEntry()
                        onServiceChosen()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "その他のサービスを手入力する" },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("その他のサービスを手入力", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            if (!uiState.hasResults) {
                item(key = "no_results") {
                    Text(
                        "該当するサービスが見つかりませんでした",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
                return@LazyColumn
            }

            if (uiState.favoriteServices.isNotEmpty()) {
                item(key = "favorites_header") {
                    Text(
                        "お気に入り",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(uiState.favoriteServices, key = { "favorite_${it.id}" }) { service ->
                    ServiceRow(
                        service = service,
                        isFavorite = true,
                        onClick = {
                            viewModel.selectPreset(service)
                            onServiceChosen()
                        },
                        onFavoriteToggle = { viewModel.toggleFavorite(service.id) },
                    )
                }
            }

            if (uiState.otherServices.isNotEmpty()) {
                if (uiState.favoriteServices.isNotEmpty()) {
                    item(key = "other_header") {
                        Text(
                            "すべてのサービス",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                items(uiState.otherServices, key = { "other_${it.id}" }) { service ->
                    ServiceRow(
                        service = service,
                        isFavorite = false,
                        onClick = {
                            viewModel.selectPreset(service)
                            onServiceChosen()
                        },
                        onFavoriteToggle = { viewModel.toggleFavorite(service.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceRow(
    service: PresetService,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(service.displayName, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(service.category.displayLabel(), style = MaterialTheme.typography.bodyLarge)
            }
            val favoriteDescription = if (isFavorite) {
                "${service.displayName}をお気に入りから外す"
            } else {
                "${service.displayName}をお気に入りに追加"
            }
            IconButton(
                onClick = onFavoriteToggle,
                modifier = Modifier.semantics { contentDescription = favoriteDescription },
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                    contentDescription = null,
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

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
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.subkeeper.app.catalog.PresetService
import com.subkeeper.app.data.model.SubscriptionCategory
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
                Row(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = uiState.categoryFilter == null,
                        onClick = { viewModel.onCategoryFilterChange(null) },
                        label = { Text("すべて") },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    SubscriptionCategory.entries.forEach { category ->
                        FilterChip(
                            selected = uiState.categoryFilter == category,
                            onClick = { viewModel.onCategoryFilterChange(category) },
                            label = { Text(category.displayLabel()) },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }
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

            if (uiState.services.isEmpty()) {
                item(key = "no_results") {
                    Text(
                        "該当するサービスが見つかりませんでした",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            } else {
                items(uiState.services, key = { it.id }) { service ->
                    ServiceRow(
                        service = service,
                        onClick = {
                            viewModel.selectPreset(service)
                            onServiceChosen()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceRow(service: PresetService, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(service.displayName, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(service.category.displayLabel(), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

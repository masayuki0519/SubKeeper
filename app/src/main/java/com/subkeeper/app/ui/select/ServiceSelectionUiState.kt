package com.subkeeper.app.ui.select

import com.subkeeper.app.catalog.PresetService
import com.subkeeper.app.data.model.SubscriptionCategory

data class ServiceSelectionUiState(
    val query: String = "",
    val categoryFilter: SubscriptionCategory? = null,
    val services: List<PresetService> = emptyList(),
)

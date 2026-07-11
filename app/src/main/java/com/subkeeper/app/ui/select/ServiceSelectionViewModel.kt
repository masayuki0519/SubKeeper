package com.subkeeper.app.ui.select

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.catalog.PresetService
import com.subkeeper.app.catalog.SubscriptionCatalog
import com.subkeeper.app.data.model.SubscriptionCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ServiceSelectionViewModel @Inject constructor(
    private val pendingServiceSelection: PendingServiceSelection,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<SubscriptionCategory?>(null)

    val uiState: StateFlow<ServiceSelectionUiState> = combine(query, categoryFilter) { q, category ->
        ServiceSelectionUiState(
            query = q,
            categoryFilter = category,
            services = SubscriptionCatalog.search(q, category),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ServiceSelectionUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onCategoryFilterChange(category: SubscriptionCategory?) {
        categoryFilter.value = category
    }

    fun selectPreset(service: PresetService) {
        pendingServiceSelection.setPreset(service)
    }

    fun selectManualEntry() {
        pendingServiceSelection.setManualEntry()
    }
}

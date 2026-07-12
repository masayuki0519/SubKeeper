package com.subkeeper.app.ui.select

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.subkeeper.app.catalog.FavoriteServiceRepository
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
import kotlinx.coroutines.launch

@HiltViewModel
class ServiceSelectionViewModel @Inject constructor(
    private val pendingServiceSelection: PendingServiceSelection,
    private val catalog: SubscriptionCatalog,
    private val favoriteRepository: FavoriteServiceRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<SubscriptionCategory?>(null)

    val uiState: StateFlow<ServiceSelectionUiState> = combine(
        query,
        categoryFilter,
        favoriteRepository.favoriteIds,
    ) { q, category, favoriteIds ->
        // partition は元のリストの並び順を両方の結果内で維持するため、
        // カタログの定義順のままお気に入り／その他へ安定して振り分けられる。
        val (favorites, others) = catalog.search(q, category).partition { it.id in favoriteIds }
        ServiceSelectionUiState(
            query = q,
            categoryFilter = category,
            favoriteServices = favorites,
            otherServices = others,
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

    fun toggleFavorite(serviceId: String) {
        viewModelScope.launch {
            favoriteRepository.toggleFavorite(serviceId)
        }
    }
}

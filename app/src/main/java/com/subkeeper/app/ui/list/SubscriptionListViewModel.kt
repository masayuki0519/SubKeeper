package com.subkeeper.app.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.data.repository.SubscriptionRepository
import com.subkeeper.app.domain.date.RenewalDateCalculator
import com.subkeeper.app.domain.date.renewalInterval
import com.subkeeper.app.domain.money.AmountConverter
import com.subkeeper.app.notification.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SubscriptionListViewModel @Inject constructor(
    private val repository: SubscriptionRepository,
    private val notificationScheduler: NotificationScheduler,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val frequencyFilter = MutableStateFlow<RenewalFrequency?>(null)
    private val categoryFilter = MutableStateFlow<SubscriptionCategory?>(null)

    val uiState: StateFlow<SubscriptionListUiState> = combine(
        repository.observeAll(),
        searchQuery,
        frequencyFilter,
        categoryFilter,
    ) { subscriptions, query, freqFilter, catFilter ->
        buildUiState(subscriptions, query, freqFilter, catFilter)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubscriptionListUiState(),
    )

    fun deleteSubscription(subscription: Subscription) {
        viewModelScope.launch {
            repository.delete(subscription)
            notificationScheduler.cancelReminders(subscription.id)
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFrequencyFilterChange(filter: RenewalFrequency?) {
        frequencyFilter.value = filter
    }

    fun onCategoryFilterChange(filter: SubscriptionCategory?) {
        categoryFilter.value = filter
    }

    private fun buildUiState(
        subscriptions: List<Subscription>,
        query: String,
        freqFilter: RenewalFrequency?,
        catFilter: SubscriptionCategory?,
    ): SubscriptionListUiState {
        val today = LocalDate.now()
        val allItems = subscriptions.map { it.toListItem(today) }

        val filteredItems = allItems.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.subscription.serviceName.contains(query, ignoreCase = true)
            val matchesFrequency = freqFilter == null || item.subscription.frequency == freqFilter
            val matchesCategory = catFilter == null || item.subscription.category == catFilter
            matchesQuery && matchesFrequency && matchesCategory
        }

        val thisMonthItems = allItems.filter { item ->
            val date = item.subscription.nextRenewalDate
            date.year == today.year && date.month == today.month
        }

        val summary = SubscriptionSummaryUiState(
            count = subscriptions.size,
            monthlyTotal = subscriptions.sumOf { AmountConverter.toMonthlyEquivalent(it.price, it.renewalInterval) },
            yearlyTotal = subscriptions.sumOf { AmountConverter.toYearlyEquivalent(it.price, it.renewalInterval) },
            thisMonthTotal = thisMonthItems.sumOf { it.subscription.price },
        )

        return SubscriptionListUiState(
            items = filteredItems,
            thisMonthItems = thisMonthItems,
            summary = summary,
            searchQuery = query,
            frequencyFilter = freqFilter,
            categoryFilter = catFilter,
            hasAnySubscription = subscriptions.isNotEmpty(),
        )
    }

    private fun Subscription.toListItem(today: LocalDate): SubscriptionListItemUiState {
        val daysUntil = RenewalDateCalculator.daysUntil(nextRenewalDate, today)
        val urgency = when {
            daysUntil <= 3 -> RenewalUrgency.URGENT
            daysUntil <= 7 -> RenewalUrgency.WARNING
            else -> RenewalUrgency.NORMAL
        }
        return SubscriptionListItemUiState(subscription = this, daysUntil = daysUntil, urgency = urgency)
    }
}

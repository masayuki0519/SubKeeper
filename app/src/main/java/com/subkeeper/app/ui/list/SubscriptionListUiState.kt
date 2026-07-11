package com.subkeeper.app.ui.list

import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory

enum class RenewalUrgency {
    URGENT,
    WARNING,
    NORMAL,
}

data class SubscriptionListItemUiState(
    val subscription: Subscription,
    val daysUntil: Long,
    val urgency: RenewalUrgency,
)

data class SubscriptionSummaryUiState(
    val count: Int = 0,
    val monthlyTotal: Long = 0,
    val yearlyTotal: Long = 0,
    val thisMonthTotal: Long = 0,
)

data class SubscriptionListUiState(
    val items: List<SubscriptionListItemUiState> = emptyList(),
    val thisMonthItems: List<SubscriptionListItemUiState> = emptyList(),
    val summary: SubscriptionSummaryUiState = SubscriptionSummaryUiState(),
    val searchQuery: String = "",
    val frequencyFilter: RenewalFrequency? = null,
    val categoryFilter: SubscriptionCategory? = null,
    val hasAnySubscription: Boolean = false,
)

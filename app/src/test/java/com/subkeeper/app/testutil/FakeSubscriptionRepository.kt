package com.subkeeper.app.testutil

import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** テスト用のインメモリ Repository フェイク。 */
class FakeSubscriptionRepository(initial: List<Subscription> = emptyList()) : SubscriptionRepository {

    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1
    private val state = MutableStateFlow(initial)

    val current: List<Subscription> get() = state.value

    override fun observeAll(): StateFlow<List<Subscription>> = state

    override suspend fun getById(id: Long): Subscription? = state.value.find { it.id == id }

    override suspend fun add(subscription: Subscription): Long {
        val id = nextId++
        state.value = (state.value + subscription.copy(id = id)).sortedBy { it.nextRenewalDate }
        return id
    }

    override suspend fun update(subscription: Subscription) {
        state.value = state.value.map { if (it.id == subscription.id) subscription else it }
            .sortedBy { it.nextRenewalDate }
    }

    override suspend fun delete(subscription: Subscription) {
        state.value = state.value.filterNot { it.id == subscription.id }
    }
}

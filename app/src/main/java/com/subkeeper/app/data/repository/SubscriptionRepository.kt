package com.subkeeper.app.data.repository

import com.subkeeper.app.data.model.Subscription
import kotlinx.coroutines.flow.Flow

/**
 * UI/ViewModel はこのインターフェースのみに依存し、Room を直接扱わない。
 */
interface SubscriptionRepository {
    fun observeAll(): Flow<List<Subscription>>
    suspend fun getById(id: Long): Subscription?
    suspend fun add(subscription: Subscription): Long
    suspend fun update(subscription: Subscription)
    suspend fun delete(subscription: Subscription)
}

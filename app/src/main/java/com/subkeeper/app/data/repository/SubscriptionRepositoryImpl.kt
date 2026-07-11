package com.subkeeper.app.data.repository

import com.subkeeper.app.data.local.SubscriptionDao
import com.subkeeper.app.data.local.toDomain
import com.subkeeper.app.data.local.toEntity
import com.subkeeper.app.data.model.Subscription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SubscriptionRepositoryImpl @Inject constructor(
    private val dao: SubscriptionDao,
) : SubscriptionRepository {

    override fun observeAll(): Flow<List<Subscription>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getById(id: Long): Subscription? = dao.getById(id)?.toDomain()

    override suspend fun add(subscription: Subscription): Long = dao.insert(subscription.toEntity())

    override suspend fun update(subscription: Subscription) = dao.update(subscription.toEntity())

    override suspend fun delete(subscription: Subscription) = dao.delete(subscription.toEntity())
}

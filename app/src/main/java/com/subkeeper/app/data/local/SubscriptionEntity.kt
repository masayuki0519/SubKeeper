package com.subkeeper.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import java.time.LocalDate

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val serviceName: String,
    val price: Long,
    val nextRenewalDate: LocalDate,
    val frequency: RenewalFrequency,
    val memo: String,
    val serviceId: String? = null,
    val websiteUrl: String? = null,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
)

fun SubscriptionEntity.toDomain(): Subscription = Subscription(
    id = id,
    serviceName = serviceName,
    price = price,
    nextRenewalDate = nextRenewalDate,
    frequency = frequency,
    memo = memo,
    serviceId = serviceId,
    websiteUrl = websiteUrl,
    category = category,
)

fun Subscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
    id = id,
    serviceName = serviceName,
    price = price,
    nextRenewalDate = nextRenewalDate,
    frequency = frequency,
    memo = memo,
    serviceId = serviceId,
    websiteUrl = websiteUrl,
    category = category,
)

package com.subkeeper.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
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
)

fun SubscriptionEntity.toDomain(): Subscription = Subscription(
    id = id,
    serviceName = serviceName,
    price = price,
    nextRenewalDate = nextRenewalDate,
    frequency = frequency,
    memo = memo,
)

fun Subscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
    id = id,
    serviceName = serviceName,
    price = price,
    nextRenewalDate = nextRenewalDate,
    frequency = frequency,
    memo = memo,
)

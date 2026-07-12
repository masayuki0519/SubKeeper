package com.subkeeper.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.DEFAULT_REMINDER_OFFSETS
import com.subkeeper.app.data.model.ReminderOffset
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
    val contractStartDate: LocalDate,
    val nextRenewalDate: LocalDate,
    val frequency: RenewalFrequency,
    val customIntervalValue: Int? = null,
    val customIntervalUnit: CustomIntervalUnit? = null,
    val memo: String,
    val serviceId: String? = null,
    val websiteUrl: String? = null,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val reminderOffsets: Set<ReminderOffset> = DEFAULT_REMINDER_OFFSETS,
)

fun SubscriptionEntity.toDomain(): Subscription = Subscription(
    id = id,
    serviceName = serviceName,
    price = price,
    contractStartDate = contractStartDate,
    nextRenewalDate = nextRenewalDate,
    frequency = frequency,
    customIntervalValue = customIntervalValue,
    customIntervalUnit = customIntervalUnit,
    memo = memo,
    serviceId = serviceId,
    websiteUrl = websiteUrl,
    category = category,
    reminderOffsets = reminderOffsets,
)

fun Subscription.toEntity(): SubscriptionEntity = SubscriptionEntity(
    id = id,
    serviceName = serviceName,
    price = price,
    contractStartDate = contractStartDate,
    nextRenewalDate = nextRenewalDate,
    frequency = frequency,
    customIntervalValue = customIntervalValue,
    customIntervalUnit = customIntervalUnit,
    memo = memo,
    serviceId = serviceId,
    websiteUrl = websiteUrl,
    category = category,
    reminderOffsets = reminderOffsets,
)

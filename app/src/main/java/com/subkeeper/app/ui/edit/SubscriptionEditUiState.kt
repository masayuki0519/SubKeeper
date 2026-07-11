package com.subkeeper.app.ui.edit

import com.subkeeper.app.data.model.DEFAULT_REMINDER_OFFSETS
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.domain.date.RenewalDateCalculator
import java.time.LocalDate

data class SubscriptionEditUiState(
    val id: Long? = null,
    val serviceName: String = "",
    val priceText: String = "",
    val contractStartDate: LocalDate = LocalDate.now(),
    val frequency: RenewalFrequency = RenewalFrequency.MONTHLY,
    val memo: String = "",
    val serviceId: String? = null,
    val websiteUrl: String = "",
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val reminderOffsets: Set<ReminderOffset> = DEFAULT_REMINDER_OFFSETS,
    val serviceNameError: Boolean = false,
    val priceError: Boolean = false,
    val websiteUrlError: Boolean = false,
    val contractStartDateError: Boolean = false,
    val isSaved: Boolean = false,
) {
    val isEditingExisting: Boolean get() = id != null

    /** 契約開始日と更新頻度から計算される、次回更新日のプレビュー。 */
    val previewNextRenewalDate: LocalDate
        get() = RenewalDateCalculator.nextRenewalDate(contractStartDate, frequency)
}

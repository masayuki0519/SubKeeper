package com.subkeeper.app.ui.edit

import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.SubscriptionCategory
import java.time.LocalDate

data class SubscriptionEditUiState(
    val id: Long? = null,
    val serviceName: String = "",
    val priceText: String = "",
    val nextRenewalDate: LocalDate = LocalDate.now(),
    val frequency: RenewalFrequency = RenewalFrequency.MONTHLY,
    val memo: String = "",
    val serviceId: String? = null,
    val websiteUrl: String = "",
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val serviceNameError: Boolean = false,
    val priceError: Boolean = false,
    val websiteUrlError: Boolean = false,
    val isSaved: Boolean = false,
) {
    val isEditingExisting: Boolean get() = id != null
}

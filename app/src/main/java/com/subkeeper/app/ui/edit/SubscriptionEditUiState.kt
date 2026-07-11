package com.subkeeper.app.ui.edit

import com.subkeeper.app.data.model.RenewalFrequency
import java.time.LocalDate

data class SubscriptionEditUiState(
    val id: Long? = null,
    val serviceName: String = "",
    val priceText: String = "",
    val nextRenewalDate: LocalDate = LocalDate.now(),
    val frequency: RenewalFrequency = RenewalFrequency.MONTHLY,
    val memo: String = "",
    val serviceNameError: Boolean = false,
    val priceError: Boolean = false,
    val isSaved: Boolean = false,
) {
    val isEditingExisting: Boolean get() = id != null
}

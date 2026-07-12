package com.subkeeper.app.ui.edit

import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.DEFAULT_REMINDER_OFFSETS
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.domain.date.RenewalDateCalculator
import com.subkeeper.app.domain.date.RenewalInterval
import java.time.LocalDate

/** カスタム更新間隔の数値として許容する最大値（極端に大きな値の入力を防ぐ）。 */
const val MAX_CUSTOM_INTERVAL_VALUE = 999

data class SubscriptionEditUiState(
    val id: Long? = null,
    val serviceName: String = "",
    val priceText: String = "",
    val contractStartDate: LocalDate = LocalDate.now(),
    val frequency: RenewalFrequency = RenewalFrequency.MONTHLY,
    val customIntervalValueText: String = "",
    val customIntervalUnit: CustomIntervalUnit = CustomIntervalUnit.MONTH,
    val memo: String = "",
    val serviceId: String? = null,
    val websiteUrl: String = "",
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val reminderOffsets: Set<ReminderOffset> = DEFAULT_REMINDER_OFFSETS,
    val serviceNameError: Boolean = false,
    val priceError: Boolean = false,
    val websiteUrlError: Boolean = false,
    val contractStartDateError: Boolean = false,
    val customIntervalError: Boolean = false,
    val isSaved: Boolean = false,
) {
    val isEditingExisting: Boolean get() = id != null

    /** 「カスタム」を選択中の場合に、現在の入力値から求まる有効な間隔。入力が不正なら null。 */
    val resolvedCustomInterval: RenewalInterval?
        get() {
            val value = customIntervalValueText.toIntOrNull() ?: return null
            if (value !in 1..MAX_CUSTOM_INTERVAL_VALUE) return null
            return RenewalInterval.of(RenewalFrequency.CUSTOM, value, customIntervalUnit)
        }

    /** 契約開始日と更新頻度から計算される、次回更新日のプレビュー。入力が不正な場合は null。 */
    val previewNextRenewalDate: LocalDate?
        get() {
            val interval = if (frequency == RenewalFrequency.CUSTOM) {
                resolvedCustomInterval ?: return null
            } else {
                RenewalInterval.of(frequency, null, null)
            }
            return RenewalDateCalculator.nextRenewalDate(contractStartDate, interval)
        }
}

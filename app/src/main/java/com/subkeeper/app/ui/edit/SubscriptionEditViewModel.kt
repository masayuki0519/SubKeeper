package com.subkeeper.app.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.subkeeper.app.catalog.PendingServiceSelection
import com.subkeeper.app.data.model.CustomIntervalUnit
import com.subkeeper.app.data.model.ReminderOffset
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.model.SubscriptionCategory
import com.subkeeper.app.data.repository.SubscriptionRepository
import com.subkeeper.app.domain.date.RenewalDateCalculator
import com.subkeeper.app.domain.date.RenewalInterval
import com.subkeeper.app.domain.url.WebsiteUrlValidator
import com.subkeeper.app.notification.NotificationScheduler
import com.subkeeper.app.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SubscriptionEditViewModel @Inject constructor(
    private val repository: SubscriptionRepository,
    private val notificationScheduler: NotificationScheduler,
    private val pendingServiceSelection: PendingServiceSelection,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val subscriptionId: Long? =
        savedStateHandle.get<Long>(Screen.EDIT_ARG_ID)?.takeIf { it != Screen.NEW_SUBSCRIPTION_ID }

    private val _uiState = MutableStateFlow(SubscriptionEditUiState(id = subscriptionId))
    val uiState: StateFlow<SubscriptionEditUiState> = _uiState.asStateFlow()

    init {
        if (subscriptionId == null) {
            pendingServiceSelection.consume()?.let { preset ->
                _uiState.update {
                    it.copy(
                        serviceName = preset.displayName,
                        websiteUrl = preset.websiteUrl,
                        serviceId = preset.id,
                        category = preset.category,
                    )
                }
            }
        } else {
            viewModelScope.launch {
                repository.getById(subscriptionId)?.let { subscription ->
                    _uiState.update {
                        it.copy(
                            id = subscription.id,
                            serviceName = subscription.serviceName,
                            priceText = subscription.price.toString(),
                            contractStartDate = subscription.contractStartDate,
                            frequency = subscription.frequency,
                            customIntervalValueText = subscription.customIntervalValue?.toString().orEmpty(),
                            customIntervalUnit = subscription.customIntervalUnit ?: CustomIntervalUnit.MONTH,
                            memo = subscription.memo,
                            serviceId = subscription.serviceId,
                            websiteUrl = subscription.websiteUrl.orEmpty(),
                            category = subscription.category,
                            reminderOffsets = subscription.reminderOffsets,
                        )
                    }
                }
            }
        }
    }

    fun onServiceNameChange(value: String) {
        _uiState.update { it.copy(serviceName = value, serviceNameError = false) }
    }

    fun onPriceChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(9)
        _uiState.update { it.copy(priceText = filtered, priceError = false) }
    }

    fun onContractStartDateChange(date: LocalDate) {
        _uiState.update { it.copy(contractStartDate = date, contractStartDateError = false) }
    }

    fun onFrequencyChange(frequency: RenewalFrequency) {
        _uiState.update { it.copy(frequency = frequency, customIntervalError = false) }
    }

    fun onCustomIntervalValueChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(3)
        _uiState.update { it.copy(customIntervalValueText = filtered, customIntervalError = false) }
    }

    fun onCustomIntervalUnitChange(unit: CustomIntervalUnit) {
        _uiState.update { it.copy(customIntervalUnit = unit, customIntervalError = false) }
    }

    fun onMemoChange(value: String) {
        _uiState.update { it.copy(memo = value) }
    }

    fun onWebsiteUrlChange(value: String) {
        _uiState.update { it.copy(websiteUrl = value, websiteUrlError = false) }
    }

    fun onCategoryChange(category: SubscriptionCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun onReminderOffsetToggle(offset: ReminderOffset, selected: Boolean) {
        _uiState.update {
            val updated = if (selected) it.reminderOffsets + offset else it.reminderOffsets - offset
            it.copy(reminderOffsets = updated)
        }
    }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val today = LocalDate.now()
        val nameValid = state.serviceName.isNotBlank()
        val priceValid = state.priceText.toLongOrNull()?.let { it > 0 } == true
        val normalizedUrl = WebsiteUrlValidator.normalize(state.websiteUrl)
        val urlValid = state.websiteUrl.isBlank() || normalizedUrl != null
        val startDateValid = !state.contractStartDate.isAfter(today)
        val customInterval = if (state.frequency == RenewalFrequency.CUSTOM) state.resolvedCustomInterval else null
        val customIntervalValid = state.frequency != RenewalFrequency.CUSTOM || customInterval != null

        if (!nameValid || !priceValid || !urlValid || !startDateValid || !customIntervalValid) {
            _uiState.update {
                it.copy(
                    serviceNameError = !nameValid,
                    priceError = !priceValid,
                    websiteUrlError = !urlValid,
                    contractStartDateError = !startDateValid,
                    customIntervalError = !customIntervalValid,
                )
            }
            return
        }

        viewModelScope.launch {
            val interval = customInterval ?: RenewalInterval.of(state.frequency, null, null)
            val nextRenewalDate = RenewalDateCalculator.nextRenewalDate(state.contractStartDate, interval, today)
            val subscription = Subscription(
                id = state.id ?: 0,
                serviceName = state.serviceName.trim(),
                price = state.priceText.toLong(),
                contractStartDate = state.contractStartDate,
                nextRenewalDate = nextRenewalDate,
                frequency = state.frequency,
                customIntervalValue = if (state.frequency == RenewalFrequency.CUSTOM) state.customIntervalValueText.toInt() else null,
                customIntervalUnit = if (state.frequency == RenewalFrequency.CUSTOM) state.customIntervalUnit else null,
                memo = state.memo.trim(),
                serviceId = state.serviceId,
                websiteUrl = normalizedUrl,
                category = state.category,
                reminderOffsets = state.reminderOffsets,
            )
            val saved = if (state.id == null) {
                subscription.copy(id = repository.add(subscription))
            } else {
                repository.update(subscription)
                subscription
            }
            notificationScheduler.scheduleReminders(saved)
            onSaved()
        }
    }
}

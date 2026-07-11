package com.subkeeper.app.ui.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.subkeeper.app.data.model.RenewalFrequency
import com.subkeeper.app.data.model.Subscription
import com.subkeeper.app.data.repository.SubscriptionRepository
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
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val subscriptionId: Long? =
        savedStateHandle.get<Long>(Screen.EDIT_ARG_ID)?.takeIf { it != Screen.NEW_SUBSCRIPTION_ID }

    private val _uiState = MutableStateFlow(SubscriptionEditUiState(id = subscriptionId))
    val uiState: StateFlow<SubscriptionEditUiState> = _uiState.asStateFlow()

    init {
        subscriptionId?.let { id ->
            viewModelScope.launch {
                repository.getById(id)?.let { subscription ->
                    _uiState.update {
                        it.copy(
                            id = subscription.id,
                            serviceName = subscription.serviceName,
                            priceText = subscription.price.toString(),
                            nextRenewalDate = subscription.nextRenewalDate,
                            frequency = subscription.frequency,
                            memo = subscription.memo,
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

    fun onDateChange(date: LocalDate) {
        _uiState.update { it.copy(nextRenewalDate = date) }
    }

    fun onFrequencyChange(frequency: RenewalFrequency) {
        _uiState.update { it.copy(frequency = frequency) }
    }

    fun onMemoChange(value: String) {
        _uiState.update { it.copy(memo = value) }
    }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        val nameValid = state.serviceName.isNotBlank()
        val priceValid = state.priceText.toLongOrNull()?.let { it > 0 } == true
        if (!nameValid || !priceValid) {
            _uiState.update { it.copy(serviceNameError = !nameValid, priceError = !priceValid) }
            return
        }

        viewModelScope.launch {
            val subscription = Subscription(
                id = state.id ?: 0,
                serviceName = state.serviceName.trim(),
                price = state.priceText.toLong(),
                nextRenewalDate = state.nextRenewalDate,
                frequency = state.frequency,
                memo = state.memo.trim(),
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

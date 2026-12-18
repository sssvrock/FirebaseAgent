package com.vinodsakala.firebaseagent.presentation.travel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vinodsakala.firebaseagent.data.repository.FirebaseAIRepository
import com.vinodsakala.firebaseagent.domain.model.HolidayItinerary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class TravelAdvisorUiState(
    val destination: String = "",
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val adultsCount: Int = 2,
    val childrenCount: Int = 0,
    val travelStyle: String = "Family & Culture",
    val isDatePickerOpen: Boolean = false,
    val isLoading: Boolean = false,
    val itinerary: HolidayItinerary? = null,
    val errorMessage: String? = null
) {
    private val formatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

    val formattedFromDate: String
        get() = startDateMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)
        } ?: "Select Start Date"

    val formattedToDate: String
        get() = endDateMillis?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(formatter)
        } ?: "Select End Date"

    val totalDays: Long
        get() = if (startDateMillis != null && endDateMillis != null && endDateMillis >= startDateMillis) {
            ChronoUnit.DAYS.between(
                Instant.ofEpochMilli(startDateMillis).atZone(ZoneId.systemDefault()).toLocalDate(),
                Instant.ofEpochMilli(endDateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            ) + 1
        } else 0L
}

sealed interface TravelIntent {
    data class UpdateDestination(val value: String) : TravelIntent
    data class UpdateTravelStyle(val style: String) : TravelIntent
    data class SetDatePickerOpen(val open: Boolean) : TravelIntent
    data class UpdateDateRange(val startMillis: Long?, val endMillis: Long?) : TravelIntent
    data object IncrementAdults : TravelIntent
    data object DecrementAdults : TravelIntent
    data object IncrementChildren : TravelIntent
    data object DecrementChildren : TravelIntent
    data object GenerateItinerary : TravelIntent
}

@HiltViewModel
class TravelAdvisorViewModel @Inject constructor(
    private val repository: FirebaseAIRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TravelAdvisorUiState())
    val state: StateFlow<TravelAdvisorUiState> = _state.asStateFlow()

    fun onIntent(intent: TravelIntent) {
        when (intent) {
            is TravelIntent.UpdateDestination -> _state.update { it.copy(destination = intent.value, errorMessage = null) }
            is TravelIntent.UpdateTravelStyle -> _state.update { it.copy(travelStyle = intent.style) }
            is TravelIntent.SetDatePickerOpen -> _state.update { it.copy(isDatePickerOpen = intent.open) }
            is TravelIntent.UpdateDateRange -> _state.update {
                it.copy(
                    startDateMillis = intent.startMillis,
                    endDateMillis = intent.endMillis,
                    isDatePickerOpen = false,
                    errorMessage = null
                )
            }
            TravelIntent.IncrementAdults -> _state.update { it.copy(adultsCount = (it.adultsCount + 1).coerceAtMost(12)) }
            TravelIntent.DecrementAdults -> _state.update { it.copy(adultsCount = (it.adultsCount - 1).coerceAtLeast(1)) }
            TravelIntent.IncrementChildren -> _state.update { it.copy(childrenCount = (it.childrenCount + 1).coerceAtMost(10)) }
            TravelIntent.DecrementChildren -> _state.update { it.copy(childrenCount = (it.childrenCount - 1).coerceAtLeast(0)) }
            TravelIntent.GenerateItinerary -> generatePlan()
        }
    }

    private fun generatePlan() {
        val current = _state.value
        if (current.destination.isBlank()) {
            _state.update { it.copy(errorMessage = "Please enter a holiday destination.") }
            return
        }
        if (current.startDateMillis == null || current.endDateMillis == null) {
            _state.update { it.copy(errorMessage = "Please select both From and To dates.") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                repository.generateHolidayPlan(
                    destination = current.destination.trim(),
                    fromDate = current.formattedFromDate,
                    toDate = current.formattedToDate,
                    adults = current.adultsCount,
                    children = current.childrenCount,
                    preferences = current.travelStyle
                )
            }.onSuccess { result ->
                Log.d("TravelAdvisorViewModel :" ,"Result: $result")
                _state.update { it.copy(isLoading = false, itinerary = result) }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to build holiday itinerary."
                    )
                }
            }
        }
    }
}
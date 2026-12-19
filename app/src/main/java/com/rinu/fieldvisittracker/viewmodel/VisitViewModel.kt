package com.rinu.fieldvisittracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rinu.fieldvisittracker.data.Visit
import com.rinu.fieldvisittracker.data.VisitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

/** UI-facing state and actions for visits. */
class VisitViewModel(
    private val visitRepository: VisitRepository,
) : ViewModel() {
    private val _todaysVisits = MutableStateFlow<List<Visit>>(emptyList())
    val todaysVisits: StateFlow<List<Visit>> = _todaysVisits.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isAddingVisit = MutableStateFlow(false)
    val isAddingVisit: StateFlow<Boolean> = _isAddingVisit.asStateFlow()

    private val _retryingVisitId = MutableStateFlow<Long?>(null)
    val retryingVisitId: StateFlow<Long?> = _retryingVisitId.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            visitRepository.observeTodaysVisits()
                .onStart { _isLoading.value = true }
                .catch { exception ->
                    _error.value = exception.message ?: "Unable to load today's visits."
                    _isLoading.value = false
                }
                .collect { visits ->
                    _todaysVisits.value = visits
                    _isLoading.value = false
                }
        }
    }

    /** Saves locally and lets the repository attempt synchronization. */
    fun addVisit(shopName: String, outcome: String, notes: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isAddingVisit.value = true
            _error.value = null
            try {
                visitRepository.addVisit(shopName, outcome, notes)
                onSaved()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _error.value = exception.message ?: "Unable to save the visit."
            } finally {
                _isAddingVisit.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    /** Retries synchronization for a visit whose saved status is Failed. */
    fun retryFailedVisit(id: Long) {
        viewModelScope.launch {
            _retryingVisitId.value = id
            _error.value = null
            try {
                visitRepository.retryFailedVisit(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _error.value = exception.message ?: "Unable to retry visit synchronization."
            } finally {
                _retryingVisitId.value = null
            }
        }
    }
}

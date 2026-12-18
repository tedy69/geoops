package com.geoops.app.feature.comparison

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.domain.model.ComparisonEngine
import com.geoops.app.domain.model.ComparisonSnapshot
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.repository.GeoOpsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ComparisonUiState(
    val loading: Boolean = false,
    val result: ComparisonSnapshot? = null,
    val error: String? = null,
)

@HiltViewModel
class ComparisonViewModel @Inject constructor(
    private val repository: GeoOpsRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ComparisonUiState())
    val state: StateFlow<ComparisonUiState> = mutableState.asStateFlow()
    private var job: Job? = null
    private var request = 0

    fun compare(primary: Filter, secondary: Filter) {
        job?.cancel()
        val current = ++request
        mutableState.value = ComparisonUiState(loading = true)
        job = viewModelScope.launch {
            try {
                val primaryResult = repository.loadWorkspace(primary)
                val secondaryResult = repository.loadWorkspace(secondary)
                if (current != request) return@launch
                val first = primaryResult.getOrElse { error ->
                    if (error is CancellationException) throw error
                    mutableState.value = ComparisonUiState(error = error.userMessage())
                    return@launch
                }
                val second = secondaryResult.getOrElse { error ->
                    if (error is CancellationException) throw error
                    mutableState.value = ComparisonUiState(error = error.userMessage())
                    return@launch
                }
                mutableState.value = ComparisonUiState(result = ComparisonEngine.compare(first, second))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (current == request) mutableState.value = ComparisonUiState(error = error.userMessage())
            }
        }
    }

    fun clear() {
        job?.cancel()
        job = null
        request += 1
        mutableState.value = ComparisonUiState()
    }

    private fun Throwable.userMessage(): String =
        message?.takeIf { it.isNotBlank() } ?: "GeoOps could not compare these cohorts. Try again."

    override fun onCleared() {
        job?.cancel()
    }
}

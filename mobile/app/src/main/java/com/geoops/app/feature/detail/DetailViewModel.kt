package com.geoops.app.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.repository.GeoOpsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Ready(
        val detail: RecordDetail,
        val regionNames: Map<String, String>,
    ) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GeoOpsRepository,
) : ViewModel() {
    private val selection: Selection? = parseSelection(
        type = savedStateHandle["selectionType"],
        id = savedStateHandle["id"],
    )
    private val mutableState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        val currentSelection = selection
        if (currentSelection == null) {
            mutableState.value = DetailUiState.Error("That record is unavailable.")
            return
        }
        viewModelScope.launch {
            mutableState.value = DetailUiState.Loading
            val detailResult = repository.loadDetail(currentSelection)
            val detail = detailResult.getOrElse { error ->
                if (error is CancellationException) throw error
                mutableState.value = DetailUiState.Error(error.userMessage())
                return@launch
            }
            val regions = repository.datasetInfo().getOrNull()?.regionNames.orEmpty()
            mutableState.value = DetailUiState.Ready(detail, regions)
        }
    }

    private fun Throwable.userMessage(): String = when (this) {
        is IllegalArgumentException, is NoSuchElementException ->
            message?.takeIf { it.isNotBlank() } ?: "GeoOps could not open this record. Try again."
        else -> "GeoOps could not open this record. Try again."
    }

    private fun parseSelection(type: String?, id: String?): Selection? {
        if (id.isNullOrBlank()) return null
        return when (type) {
            "activity" -> Selection.Activity(id)
            "asset" -> Selection.Asset(id)
            "facility" -> Selection.Facility(id)
            else -> null
        }
    }
}

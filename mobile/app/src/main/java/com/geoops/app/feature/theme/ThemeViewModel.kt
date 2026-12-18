package com.geoops.app.feature.theme

import androidx.lifecycle.ViewModel
import com.geoops.app.domain.model.ThemeMode
import com.geoops.app.domain.repository.ThemeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val repository: ThemeRepository,
) : ViewModel() {
    val mode: StateFlow<ThemeMode> = repository.mode

    fun setMode(mode: ThemeMode) {
        repository.setMode(mode)
    }
}

package com.geoops.app.domain.repository

import com.geoops.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

interface ThemeRepository {
    val mode: StateFlow<ThemeMode>
    fun setMode(mode: ThemeMode)
}

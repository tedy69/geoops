package com.geoops.app.data.theme

import android.content.Context
import com.geoops.app.domain.model.ThemeMode
import com.geoops.app.domain.repository.ThemeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class SharedPreferencesThemeRepository @Inject constructor(
    @ApplicationContext context: Context,
) : ThemeRepository {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val mutableMode = MutableStateFlow(ThemeMode.fromWire(preferences.getString(KEY_THEME, null)))

    override val mode: StateFlow<ThemeMode> = mutableMode.asStateFlow()

    override fun setMode(mode: ThemeMode) {
        preferences.edit().putString(KEY_THEME, mode.wire).apply()
        mutableMode.value = mode
    }

    companion object {
        const val PREFERENCES_NAME = "geoops_settings"
        const val KEY_THEME = "appearance_mode"
    }
}

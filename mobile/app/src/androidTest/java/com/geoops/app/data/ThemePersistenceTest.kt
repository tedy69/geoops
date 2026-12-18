package com.geoops.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.data.theme.SharedPreferencesThemeRepository
import com.geoops.app.domain.model.ThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemePersistenceTest {
    private lateinit var context: Context
    private val preferencesName = SharedPreferencesThemeRepository.PREFERENCES_NAME

    @Before
    fun clearPreferences() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun restorePreferences() {
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun selectedAppearanceIsPersistedAndRestoredByANewRepositoryInstance() {
        val first = SharedPreferencesThemeRepository(context)
        assertEquals(ThemeMode.System, first.mode.value)
        first.setMode(ThemeMode.Dark)
        assertEquals(ThemeMode.Dark, first.mode.value)
        val reopened = SharedPreferencesThemeRepository(context)
        assertEquals(ThemeMode.Dark, reopened.mode.value)
        reopened.setMode(ThemeMode.Light)
        assertEquals(ThemeMode.Light, SharedPreferencesThemeRepository(context).mode.value)
        reopened.setMode(ThemeMode.System)
        assertEquals(ThemeMode.System, SharedPreferencesThemeRepository(context).mode.value)
    }
}

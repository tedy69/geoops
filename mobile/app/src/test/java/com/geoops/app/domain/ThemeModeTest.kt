package com.geoops.app.domain

import com.geoops.app.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun resolvesSystemLightAndDarkPreferences() {
        assertFalse(ThemeMode.System.resolveDark(systemDark = false))
        assertTrue(ThemeMode.System.resolveDark(systemDark = true))
        assertFalse(ThemeMode.Light.resolveDark(systemDark = true))
        assertTrue(ThemeMode.Dark.resolveDark(systemDark = false))
    }

    @Test
    fun parsesPersistedWireValuesAndFallsBackToSystem() {
        assertEquals(ThemeMode.Dark, ThemeMode.fromWire("dark"))
        assertEquals(ThemeMode.Light, ThemeMode.fromWire("light"))
        assertEquals(ThemeMode.System, ThemeMode.fromWire("system"))
        assertEquals(ThemeMode.System, ThemeMode.fromWire(null))
        assertEquals(ThemeMode.System, ThemeMode.fromWire("unexpected"))
    }
}

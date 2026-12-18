package com.geoops.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.core.designsystem.theme.GeoOpsTheme
import com.geoops.app.core.designsystem.theme.GeoPaletteState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeContentColorTest {
    @get:Rule
    val compose = createComposeRule()

    @After
    fun restorePalette() {
        GeoPaletteState.resetForTests()
    }

    @Test
    fun defaultContentColorTracksDarkAndLightAppearance() {
        var observed = Color.Unspecified
        GeoPaletteState.isDark = true
        compose.setContent {
            GeoOpsTheme {
                observed = LocalContentColor.current
                Text("Probe")
            }
        }
        compose.waitForIdle()
        assertEquals(Color(0xFFFFFFFF), observed)

        GeoPaletteState.isDark = false
        compose.waitForIdle()
        assertEquals(Color(0xFF000000), observed)
    }
}

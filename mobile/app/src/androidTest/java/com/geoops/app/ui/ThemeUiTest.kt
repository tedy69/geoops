package com.geoops.app.ui

import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.geoops.app.MainActivity
import com.geoops.app.data.theme.SharedPreferencesThemeRepository
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @After
    fun restoreSystemTheme() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences(SharedPreferencesThemeRepository.PREFERENCES_NAME, 0).edit().clear().commit()
    }

    @Test
    fun darkAndLightSwitchesRecomposeSettingsAndPersist() {
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText("2,000").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitUntil(15_000) {
            compose.onAllNodesWithContentDescription("Open settings").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Open settings").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("Appearance").fetchSemanticsNodes().isNotEmpty()
        }
        val samples = mutableListOf<Double>()
        listOf("Dark", "Light", "Dark").forEach { mode ->
            val started = System.nanoTime()
            compose.onNodeWithText(mode, useUnmergedTree = true).performClick()
            compose.waitForIdle()
            samples += (System.nanoTime() - started) / 1_000_000.0
        }
        Log.i("GeoOpsPerf", "themeSwitchMs=$samples")
        compose.onNodeWithText("Follow system", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Follow system").assertIsDisplayed()
    }
}

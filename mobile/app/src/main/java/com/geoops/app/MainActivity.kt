package com.geoops.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoOpsTheme
import com.geoops.app.feature.navigation.GeoOpsApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val surface = GeoLight.SurfaceCanvas.toArgb()
        val barStyle = SystemBarStyle.light(surface, GeoLight.TextPrimary.toArgb())
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        setContent {
            GeoOpsTheme {
                GeoOpsApp()
            }
        }
    }
}

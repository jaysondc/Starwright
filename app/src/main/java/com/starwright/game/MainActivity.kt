package com.starwright.game

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.WindowInfoTracker
import com.starwright.game.ui.StarwrightApp
import com.starwright.game.ui.adaptive.LocalPosture
import com.starwright.game.ui.adaptive.postureOf
import com.starwright.game.ui.theme.StarwrightTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light status/navigation icons on the night-sky background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            // Hinge position and fold state, for tabletop and book layouts on foldables.
            val layoutInfo by remember { WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this) }
                .collectAsStateWithLifecycle(initialValue = null)
            StarwrightTheme {
                CompositionLocalProvider(LocalPosture provides postureOf(layoutInfo)) {
                    StarwrightApp()
                }
            }
        }
    }
}

package com.funnelbase.demo.trading

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * The app's single Activity, and all of it: every screen is the shared `App()`.
 *
 * A tapped push starts this Activity too, and nothing here reads it. The SDK reports the open and
 * hands the push to the tap handler the shared code set, whether the app was running or not.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}

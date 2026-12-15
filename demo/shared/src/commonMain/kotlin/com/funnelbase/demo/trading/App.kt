package com.funnelbase.demo.trading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.funnelbase.demo.trading.push.PushRouting
import com.funnelbase.demo.trading.ui.nav.AppNavHost
import com.funnelbase.demo.trading.ui.theme.TradeDemoTheme
import com.funnelbase.kmp.Analytics
import com.funnelbase.kmp.AnalyticsConfig
import com.funnelbase.kmp.IosOptions

/**
 * Starts analytics, once, before anything is shown: from `Application.onCreate` on Android and
 * from the app delegate on iOS. The call itself is shared; only the key differs, because an
 * ingest key belongs to one platform of an app.
 *
 * **With no key configured the app runs normally and initialises no SDK.** That is deliberate,
 * and the same choice the other demos make: a demo that crashes on a fresh clone is worse than
 * one that quietly collects nothing. Every `Analytics` call is a no-op until `initialize`.
 *
 * @return whether analytics is on.
 */
fun startAnalytics(apiKey: String, endpoint: String, debugLogging: Boolean, iosAppGroup: String? = null): Boolean {
    if (apiKey.isBlank() || !endpoint.startsWith("http")) {
        println("[TradeDemo] No ingest key configured — analytics is off. See demo/README.md.")
        return false
    }
    Analytics.initialize(
        AnalyticsConfig(
            apiKey = apiKey,
            endpoint = endpoint,
            debugLogging = debugLogging,
            // Shared with the notification service extension, and the reason a receipt recorded
            // in that process reaches this one's upload queue.
            ios = IosOptions(appGroup = iosAppGroup),
        ),
    )
    return true
}

/**
 * The whole app: every screen is shared, and each platform's app shows this one composable.
 *
 * It is one Activity on Android and one view controller on iOS, which is why the SDK's own
 * screen tracking is left off (`AndroidOptions.autoTrackScreenViews`): it would report the host
 * and nothing else. Screen names come from `TrackScreenView` in each screen instead.
 */
@Composable
fun App() {
    // Where a tapped push wants to go. The SDK has already recorded the open, on either platform
    // and whether or not the app was running; all that is left is the routing — which the SDK
    // cannot do, because only the app knows its own screens. A tap that launched the app is held
    // by the SDK until this handler is set.
    var pushRoute by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        Analytics.push.setTapHandler { payload, actionId ->
            pushRoute = PushRouting.routeFor(PushRouting.linkFor(payload, actionId))
        }
        onDispose { Analytics.push.setTapHandler(null) }
    }

    TradeDemoTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            color = MaterialTheme.colorScheme.background,
        ) {
            AppNavHost(
                appState = rememberAppState(),
                pushRoute = pushRoute,
                onPushRouted = { pushRoute = null },
            )
        }
    }
}

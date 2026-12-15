package com.funnelbase.demo.trading

import android.app.Application
import android.util.Log
import com.funnelbase.sdk.fcm.AnalyticsMessagingService

/**
 * The Android app around the shared screens. It hands the shared code this build's key —
 * analytics starts in shared code (`startAnalytics` in :demo:shared) — and does the one thing
 * that is Android's alone: asking Firebase for this install's token.
 */
class TradingDemoApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val started = startDemo(
            context = this,
            apiKey = BuildConfig.ANALYTICS_API_KEY,
            endpoint = BuildConfig.ANALYTICS_ENDPOINT,
            debugLogging = BuildConfig.DEBUG,
        )
        if (started) registerPushToken()
    }

    /**
     * Asks Firebase for this install's token once per launch.
     *
     * `onNewToken` fires when a token *changes*, so an install whose token was issued before the
     * app had analytics would never register it otherwise. Without a Firebase project there is
     * nothing to ask, and the glue says so rather than failing: the Notifications screen registers
     * a token of your own instead.
     */
    private fun registerPushToken() {
        runCatching { AnalyticsMessagingService.registerCurrentToken(this) }
            .onFailure { Log.w("TradeDemo", "Could not ask Firebase for a push token: ${it.message}") }
    }
}

package com.funnelbase.demo.trading

import android.content.Context
import com.funnelbase.demo.trading.platform.AndroidApp

/**
 * Everything the Android app does before its first screen: hands the shared code a context for
 * its small store, and starts analytics. Called from `Application.onCreate`.
 */
fun startDemo(context: Context, apiKey: String, endpoint: String, debugLogging: Boolean): Boolean {
    AndroidApp.context = context.applicationContext
    return startAnalytics(apiKey, endpoint, debugLogging)
}

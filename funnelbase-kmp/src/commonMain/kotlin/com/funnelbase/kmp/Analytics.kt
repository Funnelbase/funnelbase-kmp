package com.funnelbase.kmp

/**
 * The Funnelbase SDK for shared Kotlin code, on Android and iOS.
 *
 * ```kotlin
 * Analytics.initialize(AnalyticsConfig(apiKey = key, endpoint = "https://ingest.funnel-base.com"))
 * Analytics.track("instrument_viewed", mapOf("symbol" to "AAPL"))
 * ```
 *
 * It is a thin layer: on Android every call goes to the Funnelbase Android SDK and on iOS to the
 * Funnelbase iOS SDK, which queue, batch, upload and keep the identity and the session. So an app
 * that moves from a native SDK to this one keeps its installs' ids and queued events, and native
 * code in the same app may call the native SDK directly: there is one SDK in the process.
 *
 * Every method is safe from any thread, and safe before [initialize]: an uninitialised SDK logs
 * and drops the call.
 */
public object Analytics {

    /**
     * Starts the SDK. Call once, while the app launches: from `Application.onCreate` on Android
     * and from the app's `init` or app delegate on iOS. Later works for events, but a push tapped
     * while the app was closed is reported, and reaches the tap handler, only if the SDK is
     * running by the time the system delivers the tap. A second call is ignored.
     */
    public fun initialize(config: AnalyticsConfig) {
        Native.initialize(config)
    }

    /**
     * Records a custom event. Values may be a string, a number, a boolean or a date, and types are
     * kept end to end, so send `42` rather than `"42"` if you will ever filter on a range. An
     * [AnalyticsDay] is sent as a calendar day (`2026-11-03`) and a [kotlin.time.Instant] as an
     * exact moment in UTC (`2026-11-03T09:00:00Z`). A null value is left out. Names starting with
     * `$` are the SDK's own and are refused.
     */
    public fun track(eventName: String, properties: Map<String, Any?> = emptyMap()) {
        Native.track(eventName, properties.typed())
    }

    /** Records a screen view. The screen's name is the dimension a dashboard groups by. */
    public fun screen(screenName: String, properties: Map<String, Any?> = emptyMap()) {
        Native.screen(screenName, properties.typed())
    }

    /**
     * Associates what follows with a known account, and updates their traits. Call at sign-in, at
     * sign-up, and on every launch while signed in, before the first screen view of that launch.
     * Traits take the same values as [track]'s properties, dates included.
     */
    public fun identify(userId: String, traits: Map<String, Any?> = emptyMap()) {
        Native.identify(userId, traits.typed())
    }

    /** Uploads queued events now instead of waiting for the next interval. */
    public fun flush() {
        Native.flush()
    }

    /**
     * Sign-out: a new anonymous id and a new session. Without it, the next person to use the
     * device inherits the last one's identity.
     */
    public fun reset() {
        Native.reset()
    }

    /** Push: registering this install's token, asking for permission, and routing a tap. */
    public val push: AnalyticsPush get() = AnalyticsPush

    /** Notification topics: the app's list, and switching one on or off for this person. */
    public val topics: AnalyticsTopics get() = AnalyticsTopics
}

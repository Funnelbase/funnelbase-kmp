package com.funnelbase.kmp

/**
 * How the SDK behaves. Only the key and the endpoint have no default.
 *
 * The same fields and defaults as the Android and iOS SDKs' own configuration, which this is
 * handed to. What only one platform has is in [android] and [ios].
 */
public data class AnalyticsConfig(
    /** The ingest key of this app's platform, from the dashboard. One per platform. */
    val apiKey: String,
    /** Where events are sent: `https://ingest.funnel-base.com`, or your own deployment's address. */
    val endpoint: String,
    val flushIntervalSeconds: Long = 30,
    val flushBatchSize: Int = 20,
    val maxQueuedEvents: Int = 1_000,
    val sessionTimeoutMinutes: Long = 30,
    /** Flush when the app goes to the background. */
    val trackApplicationLifecycle: Boolean = true,
    val debugLogging: Boolean = false,
    val android: AndroidOptions = AndroidOptions(),
    val ios: IosOptions = IosOptions(),
) {
    init {
        require(apiKey.isNotBlank()) { "apiKey must not be blank" }
        require(endpoint.startsWith("http")) { "endpoint must be an absolute http(s) URL" }
        require(flushBatchSize in 1..MAX_BATCH_SIZE) { "flushBatchSize must be between 1 and $MAX_BATCH_SIZE" }
        require(maxQueuedEvents >= flushBatchSize) { "maxQueuedEvents must be at least flushBatchSize" }
    }

    private companion object {
        /** The ingestion API's own per-batch limit. */
        const val MAX_BATCH_SIZE = 500
    }
}

/** What only Android has. Ignored on iOS. */
public data class AndroidOptions(
    /**
     * A `$screen_view` per Activity, named after its class. Off by default: a Compose app is
     * usually one Activity, and its screens are reported with [Analytics.screen].
     */
    val autoTrackScreenViews: Boolean = false,
    /** The notification channel a push lands on when the message names none. Created if missing. */
    val pushChannelId: String = "analytics-push",
    /** What the person sees in the system's notification settings for [pushChannelId]. */
    val pushChannelName: String = "Notifications",
    /** The notifications' small icon, as a drawable resource id. Zero means the app's own icon. */
    val pushSmallIconResId: Int = 0,
    /** How large an image is downloaded for a rich notification; past it, the push is shown without. */
    val pushMaxImageBytes: Long = 1_000_000,
)

/** What only iOS has. Ignored on Android. */
public data class IosOptions(
    /**
     * The app group the app shares with its notification service extension. Push needs it: the
     * extension is a separate process, and a receipt it records reaches the app's queue only
     * through shared storage.
     */
    val appGroup: String? = null,
    /**
     * Makes a delegate of the SDK's own the notification center's delegate when the SDK is
     * initialized, so a tapped push is reported and reaches [AnalyticsPush.setTapHandler] with no
     * Swift written. It answers Funnelbase's pushes and passes every other to the delegate it
     * replaced. Turn it off in an app that is the delegate itself and calls the iOS SDK's
     * `FunnelbasePush.handleResponse` from there.
     */
    val installNotificationDelegate: Boolean = true,
)

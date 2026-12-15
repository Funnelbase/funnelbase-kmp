package com.funnelbase.kmp

import kotlin.concurrent.Volatile
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** What a push token is, said by whoever hands it over. */
public object TokenKinds {
    /** Firebase Cloud Messaging. */
    public const val FCM: String = "fcm"

    /** An Apple device token, for a deployment that talks to Apple directly. */
    public const val APNS: String = "apns"

    /** An id some other gateway understands. */
    public const val OPAQUE: String = "opaque"
}

/** One action button under a notification. [id] is what the open reports as `action_id`. */
public data class PushButton(
    val id: String,
    val title: String,
    /** Where this button leads, overriding the message's own deep link. */
    val deepLink: String? = null,
)

/** A push Funnelbase sent, as it arrived. */
public data class PushPayload(
    val deliveryId: String,
    val runId: String,
    val title: String = "",
    val body: String = "",
    val imageUrl: String? = null,
    val deepLink: String? = null,
    val collapseKey: String? = null,
    val buttons: List<PushButton> = emptyList(),
    /** Whatever the campaign added, without the keys the delivery layer uses. */
    val data: Map<String, String> = emptyMap(),
) {
    /** Where a tap leads: the tapped button's link when it has one, else the message's. */
    public fun linkFor(actionId: String?): String? =
        actionId?.let { id -> buttons.firstOrNull { it.id == id }?.deepLink } ?: deepLink
}

/**
 * The app's router for tapped pushes: the push, and which button was tapped, or null for the
 * notification itself. Called on the main thread.
 */
public fun interface PushTapHandler {
    public fun onPushOpened(payload: PushPayload, actionId: String?)
}

/**
 * Push, as the SDK sees it: a token to register and a tap to hand to the app. Reached as
 * [Analytics.push].
 *
 * The SDK knows nothing about Firebase or APNs. Whoever holds the token hands it over with its
 * kind, so an app on Firebase, on Apple directly or on a gateway of its own all work the same way.
 * Showing the notification and reporting that it arrived and was opened is the native SDKs' work
 * and needs no call from shared code.
 */
public object AnalyticsPush {

    /**
     * Registers this install's push token. Safe to call on every launch: it is sent only when it
     * says something the server does not already know.
     */
    public fun setToken(token: String, kind: String = TokenKinds.FCM) {
        Native.setPushToken(token, kind)
    }

    /**
     * Registers the last token again if the notification permission, the phone's language or its
     * time zone changed under it. The SDK does this at startup; call it after asking for
     * permission yourself.
     */
    public fun refreshToken() {
        Native.refreshPushToken()
    }

    /** The token last registered, for a settings or debug screen. */
    public fun registeredToken(): String? = Native.registeredPushToken()

    /**
     * Asks the person for permission to show notifications and registers the answer. True when
     * notifications are allowed afterwards. On Android before 13 there is nothing to ask and the
     * current state is returned.
     */
    public suspend fun requestPermission(): Boolean = suspendCoroutine { continuation ->
        Native.requestPushPermission { continuation.resume(it) }
    }

    /** Whether notifications are allowed right now. */
    public suspend fun notificationsEnabled(): Boolean = suspendCoroutine { continuation ->
        Native.notificationsEnabled { continuation.resume(it) }
    }

    /**
     * Registers the app's router for taps, or clears it with null. The open is already reported
     * by the time the handler runs; the handler only decides where the app goes.
     *
     * A tap that arrived before a handler was set is kept, the last one only, and handed to the
     * first handler set. So the tap that launched the app reaches a handler registered later by
     * shared code, as long as the SDK was initialized while the app launched. Call on the main
     * thread.
     */
    public fun setTapHandler(handler: PushTapHandler?) {
        TapRelay.setHandler(handler)
    }
}

/**
 * Between the native SDKs, which report a tap the moment it happens, and shared code, which may
 * not have run yet. Main thread only: both platforms deliver taps there.
 */
internal object TapRelay {

    @Volatile
    private var handler: PushTapHandler? = null

    @Volatile
    private var pending: Pair<PushPayload, String?>? = null

    fun setHandler(handler: PushTapHandler?) {
        this.handler = handler
        val waiting = pending ?: return
        if (handler != null) {
            pending = null
            handler.onPushOpened(waiting.first, waiting.second)
        }
    }

    /** Called by each platform when the native SDK hands over a tap. */
    fun arrived(payload: PushPayload, actionId: String?) {
        val current = handler
        if (current != null) current.onPushOpened(payload, actionId) else pending = payload to actionId
    }

    /** Tests only. */
    internal fun clear() {
        handler = null
        pending = null
    }
}

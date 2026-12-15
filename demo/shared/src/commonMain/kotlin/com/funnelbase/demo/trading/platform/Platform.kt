package com.funnelbase.demo.trading.platform

/**
 * The few things the shared screens need that only a platform has. Everything else in the demo,
 * the SDK calls included, is common code.
 */

/** SHA-256 of [bytes]: `MessageDigest` on Android, CommonCrypto on iOS. */
internal expect fun sha256(bytes: ByteArray): ByteArray

/**
 * A small key-value store that outlives the process: `SharedPreferences` on Android,
 * `NSUserDefaults` on iOS. Two keys read once at startup need nothing more.
 */
internal interface Preferences {
    fun getString(key: String): String?

    /** Null removes the key. */
    fun putString(key: String, value: String?)

    fun getStringSet(key: String): Set<String>?
    fun putStringSet(key: String, value: Set<String>)
    fun contains(key: String): Boolean
}

internal expect fun preferences(name: String): Preferences

/** Opens the system's notification settings for this app: the only place a blocked app is unblocked. */
internal expect fun openNotificationSettings()

/** Android, where the Notifications screen explains the permission in Android's terms. */
internal expect val isAndroid: Boolean

/**
 * The host machine as this device reaches it, for the simulated campaign's image: an Android
 * emulator's alias for the host, or the loopback an iOS simulator shares with it.
 */
internal expect val hostLoopback: String

/**
 * Shows a campaign's payload as a notification without a provider.
 *
 * Android hands the map to the Android SDK, exactly as a messaging service would. iOS has no such
 * entry point — a real push goes through the notification service extension — so the Swift app
 * posts a local notification shaped like one and sets [onIos] at launch (iosApp/PushSimulation.swift).
 */
object PushSimulator {
    /** Set by the iOS app. Unused on Android. */
    var onIos: ((Map<String, String>) -> Unit)? = null

    internal fun post(data: Map<String, String>) = simulatePush(data)
}

internal expect fun simulatePush(data: Map<String, String>)

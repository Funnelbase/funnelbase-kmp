package com.funnelbase.demo.trading.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.security.MessageDigest

/**
 * The application context, for the two actuals that need one. Set by [com.funnelbase.demo.trading.startDemo]
 * before anything is shown.
 */
internal object AndroidApp {
    lateinit var context: Context
}

internal actual fun sha256(bytes: ByteArray): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(bytes)

internal actual fun preferences(name: String): Preferences = object : Preferences {
    private val store = AndroidApp.context.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun getString(key: String): String? = store.getString(key, null)

    override fun putString(key: String, value: String?) {
        store.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }

    // Copied out: SharedPreferences forbids mutating the returned set, and the instance it hands
    // back is shared with its own cache.
    override fun getStringSet(key: String): Set<String>? = store.getStringSet(key, null)?.toSet()

    override fun putStringSet(key: String, value: Set<String>) {
        store.edit().putStringSet(key, value).apply()
    }

    override fun contains(key: String): Boolean = store.contains(key)
}

internal actual fun openNotificationSettings() {
    val context = AndroidApp.context
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .setData(Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

internal actual val isAndroid: Boolean = true

internal actual val hostLoopback: String = "10.0.2.2"

// The Android SDK's own entry point for a message, which the KMP library exposes as it is: the
// call a Firebase messaging service makes, and the one thing here that is not shared API.
internal actual fun simulatePush(data: Map<String, String>) {
    com.funnelbase.sdk.Analytics.push.handleMessage(data)
}

@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.funnelbase.demo.trading.platform

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString

internal actual fun sha256(bytes: ByteArray): ByteArray {
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)
    // An empty array cannot be pinned at an element; hashing nothing needs no input pointer.
    if (bytes.isEmpty()) {
        digest.usePinned { out -> CC_SHA256(null, 0u, out.addressOf(0)) }
    } else {
        bytes.usePinned { input ->
            digest.usePinned { out -> CC_SHA256(input.addressOf(0), bytes.size.convert(), out.addressOf(0)) }
        }
    }
    return digest.toByteArray()
}

internal actual fun preferences(name: String): Preferences = object : Preferences {
    // The app's own defaults, prefixed: an app group's survive a reinstall, and per-install state
    // must not (the same reason the iOS SDK keeps its install state out of the group).
    private val store = NSUserDefaults.standardUserDefaults
    private fun full(key: String) = "$name.$key"

    override fun getString(key: String): String? = store.stringForKey(full(key))

    override fun putString(key: String, value: String?) {
        if (value == null) store.removeObjectForKey(full(key)) else store.setObject(value, full(key))
    }

    override fun getStringSet(key: String): Set<String>? =
        store.stringArrayForKey(full(key))?.filterIsInstance<String>()?.toSet()

    override fun putStringSet(key: String, value: Set<String>) {
        store.setObject(value.toList(), full(key))
    }

    override fun contains(key: String): Boolean = store.objectForKey(full(key)) != null
}

internal actual fun openNotificationSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString) ?: return
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
}

internal actual val isAndroid: Boolean = false

internal actual val hostLoopback: String = "localhost"

internal actual fun simulatePush(data: Map<String, String>) {
    PushSimulator.onIos?.invoke(data)
}

package com.funnelbase.kmp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import com.funnelbase.sdk.Analytics as Sdk
import com.funnelbase.sdk.AnalyticsConfig as SdkConfig
import com.funnelbase.sdk.TopicsException as SdkTopicsException

/** The Funnelbase Android SDK. */
internal actual object Native {

    private const val TAG = "Analytics"

    actual fun initialize(config: AnalyticsConfig) {
        val context = Host.context
        if (context == null) {
            Log.e(
                TAG,
                "Analytics.initialize found no application context: App Startup's provider is not in " +
                    "the manifest. Call Analytics.initialize(context, config) instead. Nothing was started.",
            )
            return
        }
        Sdk.initialize(
            context,
            SdkConfig(
                apiKey = config.apiKey,
                endpoint = config.endpoint,
                flushIntervalSeconds = config.flushIntervalSeconds,
                flushBatchSize = config.flushBatchSize,
                maxQueuedEvents = config.maxQueuedEvents,
                sessionTimeoutMinutes = config.sessionTimeoutMinutes,
                trackApplicationLifecycle = config.trackApplicationLifecycle,
                autoTrackScreenViews = config.android.autoTrackScreenViews,
                debugLogging = config.debugLogging,
                pushChannelId = config.android.pushChannelId,
                pushChannelName = config.android.pushChannelName,
                pushSmallIconResId = config.android.pushSmallIconResId,
                pushMaxImageBytes = config.android.pushMaxImageBytes,
            ),
        )
    }

    actual fun track(eventName: String, properties: Map<String, Value>) = Sdk.track(eventName, properties.forSdk())

    actual fun screen(screenName: String, properties: Map<String, Value>) = Sdk.screen(screenName, properties.forSdk())

    actual fun identify(userId: String, traits: Map<String, Value>) = Sdk.identify(userId, traits.forSdk())

    actual fun flush() = Sdk.flush()

    actual fun reset() = Sdk.reset()

    // MARK: push

    actual fun setPushToken(token: String, kind: String) = Sdk.push.setToken(token, kind)

    actual fun refreshPushToken() = Sdk.push.refreshToken()

    actual fun registeredPushToken(): String? = Sdk.push.registeredToken()

    actual fun notificationsEnabled(done: (Boolean) -> Unit) = done(Sdk.push.notificationsEnabled())

    actual fun requestPushPermission(done: (Boolean) -> Unit) {
        Handler(Looper.getMainLooper()).post {
            val activity = Host.activity
            val granted = activity != null &&
                activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            // Nothing to ask before Android 13, nobody to ask without an Activity on screen, and
            // nothing left to ask once it is granted.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || activity == null || granted) {
                answer(done)
                return@post
            }
            if (activity !is ComponentActivity) {
                Log.w(TAG, "The Activity on screen is not a ComponentActivity, so the permission cannot be asked from shared code")
                answer(done)
                return@post
            }
            var launcher: ActivityResultLauncher<String>? = null
            launcher = activity.activityResultRegistry.register(
                "com.funnelbase.kmp.notifications",
                ActivityResultContracts.RequestPermission(),
            ) {
                launcher?.unregister()
                answer(done)
            }
            runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }.onFailure {
                Log.w(TAG, "The notification permission could not be asked: ${it.message}")
                launcher.unregister()
                answer(done)
            }
        }
    }

    /** Registers whatever the permission is now, and says what it is. */
    private fun answer(done: (Boolean) -> Unit) {
        Sdk.push.refreshToken()
        done(Sdk.push.notificationsEnabled())
    }

    // MARK: topics

    actual fun setTopic(key: String, subscribed: Boolean) = Sdk.topics.set(key, subscribed)

    actual fun fetchTopics(done: (Result<List<TopicChoice>>) -> Unit) {
        Sdk.topics.fetch { result ->
            done(
                result.fold(
                    onSuccess = { topics ->
                        Result.success(topics.map { TopicChoice(it.key, it.name, it.description, it.subscribed, it.chosen) })
                    },
                    onFailure = { Result.failure(it.toShared()) },
                ),
            )
        }
    }
}

/** The values as the Android SDK types them: a `LocalDate` is a day, an `Instant` a moment. */
internal fun Map<String, Value>.forSdk(): Map<String, Any?> = mapValues { (_, value) ->
    when (value) {
        is Value.Text -> value.value
        is Value.Integer -> value.value
        is Value.Decimal -> value.value
        is Value.Flag -> value.value
        // A day that does not exist has no LocalDate. It is sent as written, as on iOS, and the
        // server refuses it.
        is Value.Day -> try {
            LocalDate.of(value.value.year, value.value.month, value.value.day)
        } catch (_: DateTimeException) {
            value.value.toString()
        }
        is Value.Moment -> Instant.ofEpochMilli(value.epochMillis)
    }
}

internal fun Throwable.toShared(): TopicsException = when (this) {
    is SdkTopicsException.NotInitialized -> TopicsException.NotInitialized()
    is SdkTopicsException.Http -> TopicsException.Http(status)
    is SdkTopicsException.Network -> TopicsException.Network(message ?: "No answer")
    else -> TopicsException.Malformed(message ?: "Unreadable topics response")
}

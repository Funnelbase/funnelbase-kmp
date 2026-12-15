@file:OptIn(ExperimentalForeignApi::class)

package com.funnelbase.kmp

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.Foundation.NSThread
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbaseAnalytics
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbaseConfig
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbasePush
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbasePushButton
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbasePushPayload
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbaseTopicChoice
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbaseTopics
import swiftPMImport.com.funnel.base.funnelbase.kmp.FunnelbaseValues

/** The Funnelbase iOS SDK, through `FunnelbaseObjC`, its product for callers that cannot use Swift. */
internal actual object Native {

    actual fun initialize(config: AnalyticsConfig) {
        val native = FunnelbaseConfig(apiKey = config.apiKey, endpoint = config.endpoint)
        native.flushIntervalSeconds = config.flushIntervalSeconds.toDouble()
        native.flushBatchSize = config.flushBatchSize.toLong()
        native.maxQueuedEvents = config.maxQueuedEvents.toLong()
        native.sessionTimeoutMinutes = config.sessionTimeoutMinutes.toDouble()
        native.trackApplicationLifecycle = config.trackApplicationLifecycle
        native.debugLogging = config.debugLogging
        native.appGroup = config.ios.appGroup
        FunnelbaseAnalytics.initializeWithConfig(native)

        // Before the delegate below can hear a tap, so the first one has somewhere to go: the
        // relay keeps it until shared code sets its own handler.
        FunnelbasePush.setTapHandler { payload, actionId ->
            if (payload != null) TapRelay.arrived(payload.toShared(), actionId)
            true
        }
        if (config.ios.installNotificationDelegate) {
            // Apple hands the tap that launched the app to whatever is the delegate when launching
            // finishes, so on the main thread this must not wait for a later turn of the loop.
            if (NSThread.isMainThread) {
                FunnelbasePush.installNotificationDelegate()
            } else {
                dispatch_async(dispatch_get_main_queue()) { FunnelbasePush.installNotificationDelegate() }
            }
        }
    }

    actual fun track(eventName: String, properties: Map<String, Value>) =
        FunnelbaseAnalytics.track(eventName, properties = properties.forSdk())

    actual fun screen(screenName: String, properties: Map<String, Value>) =
        FunnelbaseAnalytics.screen(screenName, properties = properties.forSdk())

    actual fun identify(userId: String, traits: Map<String, Value>) =
        FunnelbaseAnalytics.identify(userId, traits = traits.forSdk())

    actual fun flush() = FunnelbaseAnalytics.flush()

    actual fun reset() = FunnelbaseAnalytics.reset()

    // MARK: push

    actual fun setPushToken(token: String, kind: String) = FunnelbasePush.setToken(token, kind = kind)

    actual fun refreshPushToken() = FunnelbasePush.refreshToken()

    actual fun registeredPushToken(): String? = FunnelbasePush.registeredToken()

    actual fun requestPushPermission(done: (Boolean) -> Unit) =
        FunnelbasePush.requestAuthorizationWithCompletion { granted -> done(granted) }

    actual fun notificationsEnabled(done: (Boolean) -> Unit) =
        FunnelbasePush.notificationsEnabledWithCompletion { enabled -> done(enabled) }

    // MARK: topics

    actual fun setTopic(key: String, subscribed: Boolean) = FunnelbaseTopics.setTopic(key, subscribed = subscribed)

    actual fun fetchTopics(done: (Result<List<TopicChoice>>) -> Unit) {
        FunnelbaseTopics.fetchWithCompletion { choices, error ->
            done(
                if (choices != null) {
                    Result.success(
                        choices.filterIsInstance<FunnelbaseTopicChoice>().map {
                            TopicChoice(it.key, it.name, it.topicDescription, it.subscribed, it.chosen)
                        },
                    )
                } else {
                    Result.failure(error.toShared())
                },
            )
        }
    }
}

/** The values as the facade takes them: one setter per type, so nothing is guessed from a number. */
internal fun Map<String, Value>.forSdk(): FunnelbaseValues {
    val values = FunnelbaseValues()
    for ((key, value) in this) {
        when (value) {
            is Value.Text -> values.setString(value.value, forKey = key)
            is Value.Integer -> values.setInteger(value.value, forKey = key)
            is Value.Decimal -> values.setDouble(value.value, forKey = key)
            is Value.Flag -> values.setBool(value.value, forKey = key)
            is Value.Day -> values.setDayWithYear(
                value.value.year.toLong(),
                month = value.value.month.toLong(),
                day = value.value.day.toLong(),
                forKey = key,
            )
            is Value.Moment -> values.setMomentWithMillisecondsSince1970(value.epochMillis, forKey = key)
        }
    }
    return values
}

internal fun FunnelbasePushPayload.toShared(): PushPayload = PushPayload(
    deliveryId = deliveryId,
    runId = runId,
    title = title,
    body = body,
    imageUrl = imageUrl,
    deepLink = deepLink,
    collapseKey = collapseKey,
    buttons = buttons.filterIsInstance<FunnelbasePushButton>().map { PushButton(it.id, it.title, it.deepLink) },
    data = data.entries.mapNotNull { (key, value) -> if (key is String && value is String) key to value else null }.toMap(),
)

internal fun NSError?.toShared(): TopicsException {
    val message = this?.localizedDescription ?: "The topics could not be read"
    return when (this?.code) {
        FunnelbaseTopics.errorNotInitialized -> TopicsException.NotInitialized()
        FunnelbaseTopics.errorHttp ->
            TopicsException.Http((userInfo[FunnelbaseTopics.errorStatusKey] as? NSNumber)?.intValue ?: 0)
        FunnelbaseTopics.errorNetwork -> TopicsException.Network(message)
        else -> TopicsException.Malformed(message)
    }
}

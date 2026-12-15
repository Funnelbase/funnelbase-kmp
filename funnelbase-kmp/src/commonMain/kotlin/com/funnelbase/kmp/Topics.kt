package com.funnelbase.kmp

import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * One notification topic and this person's choice on it.
 *
 * [subscribed] is always an answer: the stored choice when there is one, else the topic's
 * default. [chosen] says which: false means the person never touched it.
 */
public data class TopicChoice(
    val key: String,
    val name: String,
    val description: String? = null,
    val subscribed: Boolean,
    val chosen: Boolean,
)

/** Why the topics could not be read. The caller shows an error and a retry; nothing is cached. */
public sealed class TopicsException(message: String) : Exception(message) {
    /** [Analytics.initialize] has not run. */
    public class NotInitialized : TopicsException("Analytics.initialize has not been called")

    /** The server answered, but not with a list: a 503, or a 401 for a revoked key. */
    public class Http(public val status: Int) : TopicsException("HTTP $status")

    /** No answer at all: offline, a timeout, a refused connection. */
    public class Network(message: String) : TopicsException(message)

    /** An answer that was not the documented shape. */
    public class Malformed(message: String) : TopicsException(message)
}

/**
 * Notification topics: the short list of kinds of message an app sends (`promotions`,
 * `price_alerts`), each of which a person may switch off. Reached as [Analytics.topics].
 *
 * The list is the app's, managed in the dashboard, so an app never hard-codes it: it asks with
 * [fetch] and shows what comes back. A choice is the person's, not the device's.
 */
public object AnalyticsTopics {

    /**
     * Switches one topic on or off for whoever is using the app now. Queued, and kept offline like
     * every event; [fetch] shows it straight away.
     */
    public fun set(key: String, subscribed: Boolean) {
        Native.setTopic(key, subscribed)
    }

    /**
     * The app's active topics and this person's choice on each. A failure is a [TopicsException]
     * in the result, the caller's to show with a retry.
     */
    public suspend fun fetch(): Result<List<TopicChoice>> = suspendCoroutine { continuation ->
        Native.fetchTopics { continuation.resume(it) }
    }
}

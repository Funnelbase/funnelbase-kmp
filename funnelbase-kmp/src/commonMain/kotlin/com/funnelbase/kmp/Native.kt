package com.funnelbase.kmp

/**
 * The native SDK of the platform this is compiled for. Everything the library does ends in one of
 * these calls: the Funnelbase Android SDK on Android, the Funnelbase iOS SDK's Objective-C facade
 * on iOS.
 */
internal expect object Native {
    fun initialize(config: AnalyticsConfig)
    fun track(eventName: String, properties: Map<String, Value>)
    fun screen(screenName: String, properties: Map<String, Value>)
    fun identify(userId: String, traits: Map<String, Value>)
    fun flush()
    fun reset()

    fun setPushToken(token: String, kind: String)
    fun refreshPushToken()
    fun registeredPushToken(): String?
    fun requestPushPermission(done: (Boolean) -> Unit)
    fun notificationsEnabled(done: (Boolean) -> Unit)

    fun setTopic(key: String, subscribed: Boolean)
    fun fetchTopics(done: (Result<List<TopicChoice>>) -> Unit)
}

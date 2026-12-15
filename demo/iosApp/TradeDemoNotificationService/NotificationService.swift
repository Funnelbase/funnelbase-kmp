import FunnelbaseNotificationService

/// The whole extension. The iOS SDK's class reports the receipt, fetches the image and registers
/// the buttons; this names the app group it shares with the app, and nothing else.
///
/// It is Swift because it has to be: the system starts this process on its own, before the app,
/// and Kotlin code has no part in it. An app on the Kotlin Multiplatform SDK adds it exactly as
/// an app on the iOS SDK does.
class NotificationService: AnalyticsNotificationService {

    override var appGroup: String? { "group.com.analytics.demo.trading" }

    // A local push provider serves the image over plain http, and Apple's transport security
    // would otherwise refuse it here even though the Info.plist allows local networking.
    override var allowInsecureImages: Bool { true }
}

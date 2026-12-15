import Funnelbase
import Shared
import SwiftUI
import UIKit

/// The iOS app: a Swift shell around the shared Compose screens.
///
/// Everything a person sees is `Shared`'s `App()`. What is left here is what only an iOS app can
/// do: read this build's key, hand APNs's token to the SDK, and post the simulated notifications.
@main
struct TradeDemoApp: App {

    /// SwiftUI has no hook for the APNs token, so there is still an app delegate.
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var delegate

    var body: some Scene {
        WindowGroup {
            SharedScreens().ignoresSafeArea()
        }
    }
}

/// The shared UI, as SwiftUI shows a view controller.
private struct SharedScreens: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController { IosKt.MainViewController() }
    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}

/// The settings the app reads at runtime, from the Info.plist, from Build.xcconfig.
///
/// The key is a credential and is not in the repository: `Config.xcconfig` is gitignored and
/// absent on a clean clone, exactly as the Android half's `local.properties` is. So a clone
/// builds with a blank key, and a blank key means the SDK is never initialised.
enum DemoConfig {

    static var apiKey: String { string("AnalyticsApiKey") }
    static var endpoint: String { string("AnalyticsEndpoint") }

    /// Shared with the notification service extension. It has to match the entitlement on both
    /// targets.
    static let appGroup = "group.com.analytics.demo.trading"

    private static func string(_ key: String) -> String {
        (Bundle.main.object(forInfoDictionaryKey: key) as? String ?? "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
    }
}

final class AppDelegate: NSObject, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        var debugLogging = false
        #if DEBUG
        debugLogging = true
        #endif

        // Shared code starts the SDK, the same call the Android app makes. Before launching
        // finishes, because the SDK takes the notification centre's delegate here: set any
        // later, a tap that started the app is delivered to nobody and its open is lost.
        let started = AppKt.startAnalytics(
            apiKey: DemoConfig.apiKey,
            endpoint: DemoConfig.endpoint,
            debugLogging: debugLogging,
            iosAppGroup: DemoConfig.appGroup
        )

        // How "See a campaign" shows a notification on iOS (PushSimulation.swift).
        PushSimulator.shared.onIos = { data in PushSimulation.post(data) }

        if started { registerForPushIfAlreadyAllowed(application) }
        return true
    }

    /// Asks APNs for this install's token on every launch, when the person has already allowed
    /// notifications. A token can be reissued without the app being told, and asking is free
    /// when permission is already granted. The shared Notifications screen is where a person who
    /// has not decided yet is asked.
    private func registerForPushIfAlreadyAllowed(_ application: UIApplication) {
        Analytics.push.notificationsEnabled { allowed in
            guard allowed else { return }
            DispatchQueue.main.async { application.registerForRemoteNotifications() }
        }
    }

    // MARK: - The token

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        // Apple's own token, handed to the iOS SDK as it is. This is the SDK the Kotlin library
        // wraps, the same instance, so shared code sees the token as registered.
        Analytics.push.setAPNSToken(deviceToken)
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        // A simulator with no push support and a build with no provisioning both land here, and
        // neither is a reason to stop. The Notifications screen can register a token by hand.
        NSLog("[TradeDemo] APNs would not issue a token: %@", error.localizedDescription)
    }

    // No UNUserNotificationCenterDelegate here. The SDK is the delegate (IosOptions'
    // installNotificationDelegate): it reports the open and hands the tap to the handler the
    // shared code set, whether the app was running or not.
}

import Funnelbase
import Foundation
import UserNotifications

/// Shows a campaign's payload as a notification, without a provider.
///
/// The payloads themselves are shared code (`PushSimulation.kt`); this is the one step that is
/// iOS's own. A real push reaches an iPhone through the notification service extension, so there
/// is no SDK call that takes a payload and shows it. A local notification shaped like one is the
/// closest thing, and tapping it goes through the SDK exactly as a real one does.
enum PushSimulation {

    /// Posts one, as a local notification.
    ///
    /// `NotificationPlan` is the SDK's own decision about what a push should become, and the
    /// service extension builds a real one from exactly this — so the category identifier here
    /// is the identifier a real delivery of the same payload would use, and the buttons are
    /// registered under it the same way. What is missing is the image, which is a download the
    /// extension does and this does not.
    ///
    /// A few seconds of delay so the banner can be seen after backgrounding the app, which is
    /// where a notification is actually worth looking at.
    static func post(_ data: [String: String], after delay: TimeInterval = 3) {
        guard let payload = PushParser.parse(data) else { return }
        let plan = NotificationPlan.of(payload, allowInsecureImages: true)

        let content = UNMutableNotificationContent()
        content.title = payload.title
        content.body = payload.body
        content.sound = .default
        content.userInfo = data
        if let thread = plan.threadIdentifier {
            content.threadIdentifier = thread
        }
        if let category = plan.categoryIdentifier {
            register(buttons: plan.buttons, under: category)
            content.categoryIdentifier = category
        }

        // A collapse key replaces: the request identifier is what the system de-duplicates on,
        // so two of these become one notification rather than two.
        let identifier = payload.collapseKey ?? payload.deliveryId
        let request = UNNotificationRequest(
            identifier: identifier,
            content: content,
            trigger: UNTimeIntervalNotificationTrigger(timeInterval: max(delay, 1), repeats: false)
        )
        UNUserNotificationCenter.current().add(request)
    }

    /// Existing categories are kept: an app that registered its own must not lose them because
    /// a simulated campaign was posted.
    private static func register(buttons: [PushButton], under identifier: String) {
        let center = UNUserNotificationCenter.current()
        let actions = buttons.map {
            UNNotificationAction(identifier: $0.id, title: $0.title, options: [.foreground])
        }
        let category = UNNotificationCategory(
            identifier: identifier,
            actions: actions,
            intentIdentifiers: [],
            options: []
        )
        center.getNotificationCategories { existing in
            var categories = existing.filter { $0.identifier != identifier }
            categories.insert(category)
            center.setNotificationCategories(categories)
        }
    }
}

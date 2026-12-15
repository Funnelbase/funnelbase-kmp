# The Kotlin Multiplatform SDK

`com.funnel-base:funnelbase-kmp` is one API for shared Kotlin code on Android and iOS. It wraps
the two native SDKs and is never a copy of them: on Android it calls
`com.funnel-base:funnelbase-android`, on iOS the `FunnelbaseObjC` product of
[funnelbase-ios](https://github.com/Funnelbase/funnelbase-ios). Events, identity, sessions, the
offline queue, uploads and push rendering all happen in the native SDK, so:

- what an app sends is exactly what a native app sends, with the native SDK's own `sdk_name`
  (`android` or `ios`) and version;
- an app that used a native SDK and moves to this library keeps its `device_id`, its
  `anonymous_id`, its signed-in user and its queue, and sends no second `$first_open`;
- a change to the [event contract](https://funnel-base.com/docs/event-contract/) needs nothing
  here. A new public method on the native SDKs gets its counterpart here after they are released.

## Versions

| | |
|---|---|
| Kotlin in the app | 2.5.0 or newer. A Kotlin/Native library cannot be read by an older compiler. |
| Android | API 26 and up, the Android SDK's own floor |
| iOS | 16 and up, the iOS SDK's own floor; `iosArm64` and `iosSimulatorArm64` |
| Wraps | funnelbase-android 0.5.0, funnelbase-ios 0.4.0 |

The iOS SDK reaches the app through the Kotlin Gradle plugin's Swift package import, which
Kotlin marks **Alpha**. In practice that is one command in the app, described next; a Kotlin
release may change it, and each release of this library is tried in a consuming app first.

## Installing

The dependency goes in the shared module's `commonMain`:

```kotlin
implementation("com.funnel-base:funnelbase-kmp:0.1.0")
```

**Android** needs nothing more. The library picks up the application context by itself (through
`androidx.startup`), which is why `Analytics.initialize(config)` takes no context. An app that has
removed androidx.startup's provider calls `Analytics.initialize(context, config)` instead.

**iOS** needs the Swift package linked into the app, once:

```bash
XCODEPROJ_PATH=iosApp/iosApp.xcodeproj ./gradlew :shared:integrateLinkagePackage
```

The task writes `KotlinMultiplatformLinkedPackage/` beside the Xcode project, a local package that
depends on funnelbase-ios at the version this library names, and adds it to the app target. Commit
both. Nothing is added in Xcode by hand, and the app declares no Swift package for analytics
itself. Run the task again after raising this library's version.

## Starting

```kotlin
Analytics.initialize(
    AnalyticsConfig(
        apiKey = apiKey,
        endpoint = "https://ingest.funnel-base.com",
    ),
)
```

Call it once, during launch, on both platforms: from `Application.onCreate` on Android, and from
the app delegate's `didFinishLaunching` or the SwiftUI `App`'s `init` on iOS. An ingest key
belongs to one platform of an app, so each side passes its own. Every other call is a no-op until
`initialize` has run, which is what lets a build with no key configured simply collect nothing.

| Setting | Default | |
|---|---|---|
| `apiKey`, `endpoint` | required | The platform's ingest key and the ingestion address |
| `flushIntervalSeconds` | 30 | How often the queue is uploaded |
| `flushBatchSize` | 20 | Queued events that trigger an upload early |
| `maxQueuedEvents` | 1,000 | Oldest events are dropped past this while offline |
| `sessionTimeoutMinutes` | 30 | Inactivity that ends a session |
| `trackApplicationLifecycle` | true | Flush when the app goes to the background |
| `debugLogging` | false | The native SDK's log lines |
| `android.autoTrackScreenViews` | false | A `$screen_view` per Activity; a Compose app reports its own screens |
| `android.pushChannelId`, `pushChannelName`, `pushSmallIconResId`, `pushMaxImageBytes` | | How the Android SDK shows a push |
| `ios.appGroup` | none | The app group shared with the notification service extension; push on iOS needs it |
| `ios.installNotificationDelegate` | true | See "Push", below |

## Events and identity

```kotlin
Analytics.screen("markets")
Analytics.track("order_created", mapOf("symbol" to "AAPL", "quantity" to 10, "limit" to 211.5))
Analytics.identify("user-42", mapOf("plan" to "pro"))
Analytics.flush()
Analytics.reset()
```

`identify` is sign-in, sign-up and every launch while signed in; the first event carrying both
ids is the link, and there is no alias call. `reset` is sign-out. Signing in as a different
account resets by itself first.

Property and trait values keep their type on both platforms:

| Kotlin value | Sent as |
|---|---|
| `String` | text |
| `Int`, `Long`, `Short`, `Byte` | a whole number |
| `Double`, `Float` | a decimal |
| `Boolean` | true / false |
| `AnalyticsDay(2027, 1, 13)` | a calendar day, `2027-01-13` |
| `kotlin.time.Instant` | a moment, in UTC |
| `null` | left out |
| anything else | its `toString()` |

A day and a moment are different things on purpose: a renewal date is a day wherever the person
is, a purchase happened at an instant. Use the one the catalog's `date` property means.

## Topics

```kotlin
Analytics.topics.set("promotions", subscribed = false)

Analytics.topics.fetch()
    .onSuccess { topics -> /* key, name, description, subscribed, chosen */ }
    .onFailure { error -> /* a TopicsException: NotInitialized, Http(status), Network, Malformed */ }
```

The list is the dashboard's (Engagement → Topics), so an app hard-codes none of it. A choice is
queued like an event and shown as chosen until the server has it.

## Push

Push is the native SDKs' push. They render the notification and report the receipt in places
where no shared code runs (a messaging service on Android, a notification service extension on
iOS), so those two pieces are set up per platform, exactly as in a native app. Everything else is
shared:

```kotlin
Analytics.push.setToken(token, TokenKinds.FCM)   // or APNS, or OPAQUE for your own gateway
Analytics.push.refreshToken()                    // after the permission or the language changes
Analytics.push.registeredToken()
val allowed = Analytics.push.requestPermission() // shows the system's prompt
val enabled = Analytics.push.notificationsEnabled()

Analytics.push.setTapHandler { payload, actionId ->
    navigate(payload.linkFor(actionId))          // the button's link, else the message's
}
```

**The tap.** The SDK reports `$push_opened` itself, once per tap, whether the app was in front,
in the background or closed. It then hands the push to the handler, and only the routing is the
app's. A tap that started the app arrives before any screen exists, so the library holds the last
tap until `setTapHandler` is called; set it when the UI starts. For that to work the SDK must be
initialized during launch.

**Android.**

- Declare `POST_NOTIFICATIONS` in the app's manifest. `requestPermission()` asks from the Activity
  on screen, which must be a `ComponentActivity` (every Compose Activity is).
- To receive through Firebase, add `com.funnel-base:funnelbase-android-fcm` to the Android app: one
  messaging service, no code. With a gateway of your own, hand each message's data to the Android
  SDK, which this library exposes as it is: `com.funnelbase.sdk.Analytics.push.handleMessage(data)`.
- After a tap the library brings the app forward as it is, or starts it when it was closed. It
  does not restart the Activity the person was on.

**iOS.**

- Add a notification service extension whose class extends the iOS SDK's
  `AnalyticsNotificationService` (the `FunnelbaseNotificationService` product of the funnelbase-ios
  Swift package, at the version this library names), give the app and the extension one app
  group, and pass it as `ios.appGroup`. The extension is Swift; it is five lines
  ([the demo's](../demo/iosApp/TradeDemoNotificationService/NotificationService.swift)).
- Hand APNs's token over from the app delegate. In Swift, with the same package:
  `Analytics.push.setAPNSToken(deviceToken)`. It is the same SDK instance the library wraps.
- By default the SDK makes itself the notification centre's delegate at `initialize`: it answers
  Funnelbase's notifications and forwards every other one to the delegate that was there. An app
  that must stay the delegate sets `ios.installNotificationDelegate = false` and calls the iOS
  SDK's `Analytics.push.handle(response:)` from its own.

## What it does not do

- **Other targets.** Android and iOS only: no desktop, web or watch targets. A shared module with
  more targets keeps its analytics calls in a source set those two share.
- **Export as a Swift package.** A module that uses the library cannot itself be exported as a
  Swift package yet (a limit of Kotlin's Swift package import).
- **A lower Kotlin.** Apps on Kotlin older than 2.5.0 cannot use it.

## Working on both SDKs

To build against a copy of funnelbase-ios that is not released, tag the commit locally with the
version `gradle/libs.versions.toml` names and point the build at the clone:

```bash
./gradlew :funnelbase-kmp:iosSimulatorArm64Test -PfunnelbaseIosUrl=file:///path/to/funnelbase-ios
```

The published library always names the public repository.

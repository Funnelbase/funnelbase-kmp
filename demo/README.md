# The demo: a trading app in Compose Multiplatform

The same trading app as the [Android](https://github.com/Funnelbase/funnelbase-android),
[iOS](https://github.com/Funnelbase/funnelbase-ios) and
[Flutter](https://github.com/Funnelbase/funnelbase-flutter) demos, screen for screen, with every
screen written once. It uses the SDK the way a customer's shared module would, and it is the proof
that the library works on a device.

| | |
|---|---|
| `shared/` | Every screen, in Compose Multiplatform, and every analytics call (`commonMain`). The few things only a platform has (a small store, SHA-256, opening the system's settings) are `expect` / `actual` in `platform/`. |
| `androidApp/` | The Android app: an `Application` that hands the shared code this build's key, and one Activity. |
| `iosApp/` | The iOS app: a Swift shell that does the same, forwards APNs's token, and holds the notification service extension. |

## Configuration

No key is committed, and without one the app runs normally and sends nothing.

Create an app in the dashboard (Manage → Apps), enable Android and iOS, and generate a key for
each. Then:

**Android**: in `local.properties` at the repository root (gitignored):

```properties
ANALYTICS_API_KEY_DEBUG=<the Android key>
# ANALYTICS_ENDPOINT_DEBUG=http://10.0.2.2:8080     the default: an emulator's route to the host
```

**iOS**: copy `iosApp/Config.example.xcconfig` to `iosApp/Config.xcconfig` (gitignored) and fill
in the iOS key. The default endpoint is `http://localhost:8080`, a simulator's route to the host.

The app sends one custom event, `instrument_viewed` with `symbol`, and the traits `username`,
`plan` and `plan_renews_on`. They must be in the app's catalog first, or ingestion rejects them
(declare them under Data → Event catalog).

## Running

```bash
./gradlew :demo:androidApp:installDebug          # Android, on a running emulator or a device
open demo/iosApp/TradeDemo.xcodeproj             # iOS: run the TradeDemo scheme on a simulator
```

The Xcode project builds the shared code itself (a build phase runs
`:demo:shared:embedAndSignAppleFrameworkForXcode`).

In Android Studio or IntelliJ IDEA with the Kotlin Multiplatform plugin, both apps are in the
run menu: `demo.androidApp`, and `demo.iosApp` (shared from `.run/`), which builds and runs the
`TradeDemo` scheme on the simulator or device picked beside it.

## What it shows

- **Screens**: `Analytics.screen` from one `TrackScreenView` composable at the top of each screen.
  Names are in `analytics/Screens.kt`; custom events in `analytics/Events.kt`.
- **Identity** (`AppState.kt`): `identify` at sign-in, sign-up and each launch while signed in,
  `reset` at sign-out. The "Pro plan" switch on sign-in sends `plan_renews_on` as an
  `AnalyticsDay`.
- **Topics**: a switch per topic the dashboard lists, read with `Analytics.topics.fetch`.
- **Push** (Notifications, from the dashboard screen): the permission asked from shared code, a
  token registered by hand for a custom gateway, and three simulated campaigns. Tapping one
  reports the open and lands on the screen its link names, whether the app was in front, in the
  background or closed: the tap handler is set once, in `App.kt`.

### Push through a provider

- **Android, Firebase**: put the Firebase project's `google-services.json` in `androidApp/`
  (gitignored). The build then applies Firebase's plugin, and
  `com.funnel-base:funnelbase-android-fcm` receives messages and registers the token. Without the
  file the app builds and runs the same, without Firebase.
- **iOS, APNs**: the app registers with APNs once notifications are allowed and hands the token to
  the SDK. `TradeDemoNotificationService` is the extension that reports receipts and shows images;
  it shares the app group `group.com.analytics.demo.trading` with the app. A real device needs a
  development team on both targets; a simulator needs none.

The simulated campaigns need no provider. On Android the payload is handed to the Android SDK as
a messaging service would; on iOS the Swift app posts a local notification shaped like one
(`iosApp/TradeDemo/PushSimulation.swift`), since a real one arrives through the extension.

## The iOS app

`iosApp/TradeDemo.xcodeproj` is generated from `iosApp/project.yml` with
[xcodegen](https://github.com/yonaskolb/XcodeGen) and committed, so a clone opens without it.
After editing the spec: `xcodegen generate` in `iosApp/`.

`iosApp/KotlinMultiplatformLinkedPackage/` is what links the iOS SDK's Swift package beside the
Kotlin framework. It is written by Gradle and committed; after raising the SDK's version:

```bash
XCODEPROJ_PATH=demo/iosApp/TradeDemo.xcodeproj ./gradlew :demo:shared:integrateLinkagePackage
```

The project also names funnelbase-ios directly, at the same version, for the one product Kotlin
cannot use: the notification service extension's base class.

## Released or local

`FUNNELBASE_LOCAL_SDK` in `local.properties` (or the environment) says which library the demo
builds against:

| Value | Builds against |
|---|---|
| unset or `false` (the default) | the released library on Maven Central, `funnelbaseKmp` in `gradle/libs.versions.toml` |
| `true` | the library's source in this repository, `:funnelbase-kmp` |

Android needs nothing more. The iOS app links the iOS SDK through
`iosApp/KotlinMultiplatformLinkedPackage/`, which is committed for the released library; after
switching either way, write it again before building in Xcode, and do not commit the local form:

```bash
XCODEPROJ_PATH=demo/iosApp/TradeDemo.xcodeproj ./gradlew :demo:shared:integrateLinkagePackage
```

To try an iOS SDK that is not released either, see "Working on both SDKs" in
[docs/sdk-kmp.md](../docs/sdk-kmp.md).

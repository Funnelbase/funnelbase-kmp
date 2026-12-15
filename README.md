# Funnelbase Kotlin Multiplatform SDK

Product analytics and push for Kotlin Multiplatform apps on Android and iOS, sending to
[Funnelbase](https://funnel-base.com). One API for shared code, over the
[Funnelbase Android SDK](https://github.com/Funnelbase/funnelbase-android) on Android and the
[Funnelbase iOS SDK](https://github.com/Funnelbase/funnelbase-ios) on iOS: events, identity,
sessions, the offline queue and push are theirs, so an app on this library behaves exactly like an
app on either.

- Android (API 26+) and iOS (16+)
- Kotlin 2.5.0 or newer in the app
- Apache 2.0

Also available: [Android](https://github.com/Funnelbase/funnelbase-android),
[iOS](https://github.com/Funnelbase/funnelbase-ios) and
[Flutter](https://github.com/Funnelbase/funnelbase-flutter).

## Install

**1. Add the library** to the shared module:

```kotlin
// shared/build.gradle.kts
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("com.funnel-base:funnelbase-kmp:0.1.0")
        }
    }
}
```

Android needs nothing else. The Android SDK comes with the library.

**2. Link the iOS SDK into the iOS app**, once. The iOS SDK is a Swift package, and the library
names it; this command writes a small local package beside the Xcode project that resolves it, and
adds it to the app target:

```bash
XCODEPROJ_PATH=iosApp/iosApp.xcodeproj ./gradlew :shared:integrateLinkagePackage
```

Commit what it wrote (`KotlinMultiplatformLinkedPackage/` and the change to the project). Run it
again after raising the library's version. The app's deployment target must be iOS 16 or later.

**3. Start it during launch**, from shared code:

```kotlin
import com.funnelbase.kmp.Analytics
import com.funnelbase.kmp.AnalyticsConfig

fun startAnalytics(apiKey: String) {
    Analytics.initialize(
        AnalyticsConfig(
            apiKey = apiKey,                                // one key per platform: Manage → Platforms
            endpoint = "https://ingest.funnel-base.com",
        ),
    )
}
```

Call it from `Application.onCreate` on Android and from the app delegate (or the `App`'s `init`)
on iOS, each with its own platform's key. Later than launch loses the tap that started the app
from a notification.

## Use

```kotlin
Analytics.screen("markets")
Analytics.track("instrument_viewed", mapOf("symbol" to "AAPL"))

// Sign-in, sign-up and every launch while signed in. There is no alias call.
Analytics.identify("user-42", mapOf("plan" to "pro", "plan_renews_on" to AnalyticsDay(2027, 1, 13)))

Analytics.reset()                                           // sign-out

// Notification topics
Analytics.topics.set("promotions", subscribed = false)
val topics = Analytics.topics.fetch().getOrNull()

// Push
Analytics.push.setToken(token, TokenKinds.FCM)              // whoever holds a token hands it over
val allowed = Analytics.push.requestPermission()
Analytics.push.setTapHandler { payload, actionId -> navigate(payload.linkFor(actionId)) }
```

An event and its properties must be declared in the app's catalog first (Data → Event catalog), or
ingestion rejects them. The full reference, push setup on each platform and what the library does
not do are in [docs/sdk-kmp.md](docs/sdk-kmp.md). What goes over the wire is the
[event contract](https://funnel-base.com/docs/event-contract/), which the two native SDKs
implement; this library holds no copy of it.

## The demo

[`demo/`](demo/README.md) is a trading app in Compose Multiplatform, screen for screen with the
Android, iOS and Flutter demos: every screen is shared code, in an Android app and a Swift iOS app.

## Development

```bash
./gradlew :funnelbase-kmp:testAndroidHostTest          # the shared tests, on the JVM
./gradlew :funnelbase-kmp:iosSimulatorArm64Test        # the same on an iOS simulator (a Mac)
./gradlew :demo:shared:testAndroidHostTest :demo:androidApp:assembleDebug
```

Releases: [RELEASING.md](RELEASING.md). Changes: [CHANGELOG.md](CHANGELOG.md).

## License

[Apache 2.0](LICENSE).

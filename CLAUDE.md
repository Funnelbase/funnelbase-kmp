# funnelbase-kmp

The Funnelbase Kotlin Multiplatform SDK: one API for shared code over the native SDKs, never a
copy of them. `funnelbase-kmp/` is the library (`com.funnel-base:funnelbase-kmp`, Android over
`com.funnel-base:funnelbase-android`, iOS over the `FunnelbaseObjC` product of funnelbase-ios
through Kotlin's Swift package import); `demo/` is the trading app in Compose Multiplatform,
screen for screen with the other demos. Public repository, Apache 2.0.

Read before changing an area: [docs/sdk-kmp.md](docs/sdk-kmp.md), [demo/README.md](demo/README.md),
[RELEASING.md](RELEASING.md).

## Rules

- **No copy of the contract here.** Events, identity, sessions, the queue and push rendering are
  the native SDKs'. A wire change needs nothing here; a new public method on the native SDKs gets
  its counterpart in `commonMain`, an `expect` in `Native.kt` and both actuals in the same change,
  after the native versions are released.
- **Values are typed in common code** (`Values.kt`) and handed to the iOS facade through one
  setter per type. Never pass a raw map to Swift: an integer `1` would be read as `true`.
- **The API is parity with Flutter's.** A method added to one wrapper is added to the other.
- **Android and iOS only.**
- **Versions live in `gradle/libs.versions.toml`.** The native SDK versions are raised only to
  released ones; the iOS one is exact. Kotlin's Swift package import is Alpha: after a Kotlin
  bump, run the demo on both platforms before releasing.
- **The demo's iOS project is generated.** Edit `demo/iosApp/project.yml`, run `xcodegen generate`
  there, and commit the project. `KotlinMultiplatformLinkedPackage/` is written by
  `:demo:shared:integrateLinkagePackage`; never edit it by hand.
- **No secrets in the repo.** `local.properties` and `demo/iosApp/Config.xcconfig` (ingest keys),
  `google-services.json` and `GoogleService-Info.plist` are gitignored.

## Checks

```bash
./gradlew :funnelbase-kmp:testAndroidHostTest :funnelbase-kmp:assemble
./gradlew :funnelbase-kmp:iosSimulatorArm64Test
./gradlew :demo:shared:testAndroidHostTest :demo:shared:iosSimulatorArm64Test :demo:androidApp:assembleDebug
(cd demo/iosApp && xcodebuild -project TradeDemo.xcodeproj -scheme TradeDemo \
  -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build)
```

## Working here

- Every change on its own branch (`feature/`, `fix/`, `change-request/`, `refactor/`, `chore/`,
  `docs/` + a slug) cut from `origin/main`, through a pull request. Nothing is committed until
  the maintainer approves opening the PR, and nothing merged until they approve that separately.
- Ask before pushing anything to GitHub: this repository is public.
- **A release is irreversible.** A version on Maven Central can never be deleted or reused. A tag
  `v<version>` uploads it; a person publishes it in the portal. Never tag without being asked
  (RELEASING.md).
- Commits are authored as `Funnelbase <349443583+Funnelbase@users.noreply.github.com>`.

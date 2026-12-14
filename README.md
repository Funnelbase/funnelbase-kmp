# Funnelbase Kotlin Multiplatform SDK

Product analytics and push for Kotlin Multiplatform apps on Android and iOS, sending to
[Funnelbase](https://funnel-base.com). One API for shared code, over the
[Funnelbase Android SDK](https://github.com/Funnelbase/funnelbase-android) on Android and the
[Funnelbase iOS SDK](https://github.com/Funnelbase/funnelbase-ios) on iOS.

**Not released yet.** The library is being built; there is no version on Maven Central to
install. This page will carry the install steps with the first release.

- Android and iOS
- Kotlin 2.5.0 or newer in the app
- Apache 2.0

Also available: [Android](https://github.com/Funnelbase/funnelbase-android),
[iOS](https://github.com/Funnelbase/funnelbase-ios) and
[Flutter](https://github.com/Funnelbase/funnelbase-flutter).

## Development

```bash
./gradlew :funnelbase-kmp:testAndroidHostTest          # the shared tests, on the JVM
./gradlew :funnelbase-kmp:iosSimulatorArm64Test        # the same on an iOS simulator (a Mac)
```

## License

[Apache 2.0](LICENSE).

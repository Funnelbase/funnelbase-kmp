# Changelog

## 0.1.0

The first release: the Funnelbase SDK for Kotlin Multiplatform, on Android and iOS.

- `Analytics.initialize`, `track`, `screen`, `identify`, `flush` and `reset` from shared code,
  with `AnalyticsDay` for a calendar day and `kotlin.time.Instant` for a moment.
- `Analytics.topics`: `set` and `fetch`.
- `Analytics.push`: `setToken` with its kind, `refreshToken`, `registeredToken`,
  `requestPermission`, `notificationsEnabled` and `setTapHandler`. A tap that starts the app is
  held until shared code sets its handler.
- Over funnelbase-android 0.5.0 and funnelbase-ios 0.4.0. An install that used either keeps its
  ids and its queue.

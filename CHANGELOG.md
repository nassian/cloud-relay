# Changelog

Notable changes to Cloud Relay. Versions match `versionName` in
`app/build.gradle.kts`.

## Unreleased

## 0.5.1 (8) — 2026-12-18

- Shrink and obfuscate the release build with R8, for a smaller app.

## 0.5.0 (7) — 2026-12-18

- Open-source link on the home screen, opening the public repository.
- Package Apache 2.0 notices for bundled AndroidX and Kotlin libraries.
- Ask frequent players for a Google Play rating with Google Play's in-app review
  sheet: only for Google Play installs, after at least five player sessions of five
  minutes or more on three different days, a week or more after the first, at most
  once every 120 days and three times in total.

## 0.4.2 (6) — 2026-12-11

First Google Play release.

- In-app privacy policy and Play Store listing assets.
- Optional release signing from environment variables.
- Stream stats overlay in the player menu.
- Player menu button pinned to a chosen top corner, with an auto-hiding edge handle.
- Boosteroid resolution presets and a display information tooltip.
- Fixed built-in controller rumble on Odin 2 handhelds.
- Fixed a frozen Boosteroid stream on Odin 2 Portal.
- Fixed device tests on older WebViews.

## 0.4.1 (5) — 2026-12-09

- Separate debug (`com.nassian.cloudrelay.debug`) and release builds, with a shared
  debug signing key.
- Fixed a Boosteroid black screen caused by a collapsed WebView viewport.
- Native UI migrated to Jetpack Compose with component previews.
- detekt analysis and a standard Kotlin style.
- Fixed landscape service cards to fill the available height.

## 0.4.1 — 2026-12-07

- Initial Cloud Relay source.

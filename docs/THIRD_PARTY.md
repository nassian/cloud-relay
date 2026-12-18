# Third-party provenance

Cloud Relay's original code is MIT-licensed by nassian. Required upstream notices
are retained in `app/src/main/assets/THIRD_PARTY_NOTICES.txt`, packaged in the APK.

## Xbox adapter

The resolution profiles, data-channel negotiation, and decoder feedback guard
in `xbox.js` follow protocol research and implementations in:

- [Better xCloud](https://github.com/redphx/better-xcloud),
  [MIT license](https://github.com/redphx/better-xcloud/blob/main/LICENSE).
- [xCloud Enhanced](https://github.com/MatheusDourado/xbox-xcloud-image-enhancer),
  [MIT license](https://github.com/MatheusDourado/xbox-xcloud-image-enhancer/blob/main/LICENSE),
  including its [play.xbox.com research](https://github.com/MatheusDourado/xbox-xcloud-image-enhancer/blob/main/docs/play-xbox-com.md).

The bundled notice preserves upstream copyright holders, including redphx,
Advanced Micro Devices, Inc., and Phosphor Icons. This does not imply their
other code, shaders, or icon libraries are bundled here.

## Controller rumble

`ControllerRumble.kt` (a persistent controller vibrator handle, stronger-channel
amplitude, repeating waveform, and cancellation watchdog) is nassian's own original
work, distributed under Cloud Relay's MIT license. It contains no provider code.

## Build dependencies

AndroidX, the Kotlin standard library, kotlinx.coroutines, and their transitive
runtime dependencies (Guava ListenableFuture, JSpecify, JetBrains annotations) are
resolved by Gradle and bundled in the APK under the Apache License 2.0. Their
notices and the license text are included in `THIRD_PARTY_NOTICES.txt`. JUnit
(EPL 1.0) and AndroidX Test are test-only and not distributed. When adding a runtime
dependency, check `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`
and extend the bundled notice if it brings a new license.

Google Play In-App Review (`com.google.android.play:review`) and its dependencies
`core-common`, `play-services-basement`, and `play-services-tasks` are also bundled.
They are proprietary Google libraries, used under the Play Core Software Development
Kit Terms of Service and the Android Software Development Kit License, and are listed
separately in the bundled notice. They are only used to show Google Play's rating
sheet; a build without them would need `ReviewPromptController` removed.

The Gradle wrapper is generated tooling under Apache 2.0; its scripts retain their
upstream headers. The distribution checksum is pinned and CI validates the wrapper
JAR against Gradle's published checksums.

# Development

## Structure

- `domain` contains dimensions, observations, resolutions, and session state.
- `data` contains display/controller integration, preferences, browser adapters,
  sample parsing, and NVIDIA device authorization.
- `ui/home` contains the Compose service chooser and its focused component files.
- `ui/session` contains Compose player controls, dialogs, sign-in chrome, and the
  session controller that owns WebView, authentication, display, and controller resources.
- `ui/theme` defines the shared Compose theme. Activities only host content and
  forward platform callbacks; they do not construct UI widgets.
- `app/src/main/assets` contains origin-scoped document-start JavaScript adapters.
  Video decoding and playback remain in Android's browser engine.

Kotlin source and tests use `com.nassian.cloudrelay`. Existing `relay*` JavaScript
bridge identifiers are internal protocol names retained across the rename.

## Compose components and previews

Keep each independent composable in its own file; closely related helpers and route/content
pairs may share a file. Include `@Preview` examples alongside each component group.
Screens accept state and callbacks so previews never need an account, real WebView,
or activity. Home previews cover portrait, landscape, and large text. Player previews
cover controls, dialogs, sign-in chrome, and browser placeholders.

Use `AndroidView` only for actual WebViews and provider fullscreen views. A session
controller owns each browser for the activity lifetime; changing menu state or
recomposing a screen must never recreate or reload it. Resource cleanup, permission
checks, refresh-rate matching, and provider authentication stay outside composables.

The Compose compiler plugin matches Kotlin 2.1.20. BOM 2025.05.01 keeps UI libraries
compatible with this project's existing AGP/Kotlin toolchain. Upgrade them together
when adopting newer Kotlin metadata or Android Gradle Plugin requirements.

## Kotlin style and static analysis

Use explicit imports throughout app and test sources. Wildcard imports are rejected
by detekt, including Compose, JUnit, and Java package imports. `.editorconfig`
prevents Android Studio from automatically collapsing imports into wildcards.

Use named call arguments, with each argument on a separate line, even for a single
argument. Put declaration parameters on separate lines as well and include trailing
commas. Trailing lambdas stay outside parentheses. Kotlin does not support named
arguments for Java APIs or function-value calls; varargs also keep positional values
where needed. These arguments still go on separate lines. `.editorconfig` configures
Android Studio's parameter wrapping and trailing commas.

Detekt 1.23.8 and its formatting rules are pinned in Gradle. `:app:detektAll` runs
formatting/static checks across production, JVM-test, and instrumentation-test sources,
plus the debug type-aware tasks needed to enforce `NamedArguments`. Plain `:app:detekt`
does not resolve types and cannot enforce that rule. The Gradle plugin also attaches
analysis to `check`. CI runs `detektAll` explicitly.

Configuration lives in `config/detekt/detekt.yml`, with Compose/preview exceptions.
`config/detekt/baseline.xml` records existing complexity and return-count findings
individually; it does not exempt argument style. Review and remove baseline entries
as their code is simplified instead of regenerating the baseline to accept new debt.
HTML and SARIF reports are written under `app/build/reports/detekt/`.

To apply supported formatting fixes locally, run `./gradlew :app:detekt --auto-correct`,
then run `:app:detektAll` again. Named arguments require a source edit; detekt does not
add them automatically.

## Toolchain and tests

Use JDK 17, SDK Platform 36, Build-Tools 35.0.0, and the Gradle wrapper. SDK setup
is described in the [README](../README.md). Node.js 22 runs the JavaScript suite
without npm packages. CI uses the same toolchain and also compiles the Android UI
test APK; running that APK still requires a device/emulator.

```sh
./gradlew :app:detektAll :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
node --test app/src/test/js/*.test.cjs
```

JVM tests exercise session state, provider ownership, device-grant validation,
and resolution selection. JavaScript tests exercise rumble, Xbox resolution
negotiation, and foreground recovery using local mocks.

For instrumentation tests, attach an Android 11+ device with USB debugging enabled
or start an API 30+ emulator with an up-to-date WebView:

```sh
adb devices
./gradlew :app:connectedDebugAndroidTest
```

Compose instrumentation tests exercise service navigation/recent-state updates,
keyboard activation, provider-specific menus, resolution callbacks, cancellation,
and browser retention across UI changes. Select nodes by semantics or test tags,
not child positions in the Android View hierarchy.

Fixtures intercept provider requests and supply local content; they do not need
real accounts. Activity tests can also navigate to live provider landing pages,
so allow network access. The controller hardware probe logs available motor IDs;
it does not prove physical feedback. Test reports are under `app/build/reports/`.

## Manual acceptance

Check the launcher name and service chooser in portrait and landscape, touch and
controller navigation, and lifecycle changes. The longer app name should remain
readable alongside the header label.

For each provider, test sign-in, starting a game, menus, background/resume, sign-out,
controller input, and physical rumble with your own account. Check actual received
dimensions after starting a new stream and refresh-rate behavior on supported
hardware. Record device/WebView versions and limitations. Requested resolution
and frame counters do not measure input-to-screen latency.

See [playing](PLAYING.md).
Do not publish account details, raw storage, or sensitive network captures.

Local platform overrides, such as a custom `aapt2`, belong in user-level
Gradle properties or command-line options, never in the repository. The checked-in
configuration targets the standard Android desktop toolchain.

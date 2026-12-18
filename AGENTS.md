# UI conventions

- Use explicit imports. Wildcard imports are prohibited, including Compose and test imports.
- Name Kotlin call arguments and place each argument and declaration parameter on its own line, with trailing commas. Keep trailing lambdas outside parentheses. Java APIs, function-value calls, and varargs may require positional arguments.
- Use Jetpack Compose for native UI. Reserve `AndroidView` for WebViews and provider fullscreen views.
- Give each independent composable its own file. Closely related composables and route/content pairs may share a file.
- Include colocated `@Preview` examples for each component group, covering important layout and state variants.
- Keep screen content stateless with state and callbacks. Previews must work without real browsers, provider accounts, or network access.
- Keep activities limited to hosting content and forwarding platform callbacks. Own browser, permission, controller, and display resources in lifecycle-aware controllers, not composables or ViewModels.
- Retain the same WebView across recompositions and handled configuration changes. Preserve provider origin/frame checks, browser authorization, fullscreen behavior, refresh-rate matching, and rumble cleanup.
- Use Compose semantics/test tags for UI tests; do not rely on Android View child positions.

# Validation

```sh
./gradlew :app:detektAll :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
node --test app/src/test/js/*.test.cjs
```

Run `:app:connectedDebugAndroidTest` when a device/emulator is available. Report compiled tests separately from executed device tests.

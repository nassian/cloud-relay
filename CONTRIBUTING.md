# Contributing to Cloud Relay

Bug reports, documentation fixes, and focused pull requests are welcome. Discuss
large changes in an issue before implementation. Follow the [code of conduct](CODE_OF_CONDUCT.md)
and keep feedback specific to the work.

Branch from `develop` and open pull requests against `develop`, the default
branch. `main` only receives releases; see [branches and releases](docs/RELEASING.md).

Follow the [README](README.md#build-and-install) and
[developer guide](docs/DEVELOPMENT.md). No provider credentials or signing keys
are required to build or run automated fixture tests.

Keep changes focused. Use explicit imports; wildcard imports are prohibited.
Name Kotlin call arguments and put each argument on its own
line, including single-argument calls. Use one declaration parameter per line and
trailing commas. Keep trailing lambdas outside parentheses; Java APIs, function-value
invocations, and varargs use positional arguments where Kotlin requires them.
Build native UI with
Jetpack Compose. Give each independent composable its own file and colocated
previews; closely related composables may share a file. Keep activities small and
put platform resource/lifecycle handling outside UI components. Scope provider adapters
to their intended origins and frames. Preserve authentication isolation, permission
checks, and rumble cancellation on lifecycle transitions. Add meaningful regression
tests for behavior changes; documentation changes need link and accuracy checks.

Before submitting, run:

```sh
./gradlew :app:detektAll :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
node --test app/src/test/js/*.test.cjs
```

Run relevant Android fixtures when a device/emulator is available. Say which
checks you ran and which you could not run. Distinguish fixture results from
signed-in gameplay observations.

For reports, include the provider, app version, device model, Android and WebView
versions, controller if relevant, reproduction steps, and expected versus actual
behavior. Attach only sanitized screenshots and logs. Remove credentials, tokens,
cookies, device authorization codes, account details, and private network information.
Review browser storage dumps and signed-in HAR files before sharing them.

Use [private security reporting](SECURITY.md) for vulnerabilities. Do not put
security-sensitive reproduction details in a public issue.

Contribute only material you have the right to share. Identify third-party sources
and preserve their licenses and notices. Contributions to Cloud Relay's own code
are provided under its [MIT license](LICENSE). No contributor agreement is required.

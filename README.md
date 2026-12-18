# Cloud Relay

An independent Android client built with Kotlin and Jetpack Compose for **Boosteroid**, **NVIDIA GeForce NOW**,
and **Xbox Cloud Gaming**. Choose a provider, sign in with your own account, and
play through Android's WebView with controller rumble, stream resolution options,
and refresh-rate matching where supported.

Install it from [Google Play](https://play.google.com/store/apps/details?id=com.nassian.cloudrelay)
or build it yourself.

Cloud Relay is experimental. Provider website changes can break integrations.
See [playing and provider limitations](docs/PLAYING.md) for what has been checked
and what is known not to work.

## Requirements

- Android 11 (API 30) or newer, with an up-to-date Android System WebView.
- Your own provider account and any required subscription, supported region, and games.
- A suitable internet connection; controller feedback depends on Android/controller support.

Cloud Relay does not include games, subscriptions, provider credentials, or a backend service.
It is not affiliated with or endorsed by Boosteroid, NVIDIA, or Microsoft.
Provider names and trademarks belong to their respective owners.

## Build and install

Install JDK 17 and Android SDK Platform 36, Build-Tools 35.0.0, and Platform-Tools
using Android Studio's SDK Manager or the Android command-line tools. Accept the
SDK licenses. Node.js 22 is used for the dependency-free JavaScript tests.

```sh
git clone https://github.com/nassian/cloud-relay.git
cd cloud-relay
export ANDROID_HOME=/absolute/path/to/your/android-sdk
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `gradlew.bat` and set `ANDROID_HOME` in your environment.
Alternatively, open the repository in a compatible Android Studio and select your
SDK, or put `sdk.dir=/absolute/path/to/your/android-sdk` in an untracked
`local.properties`. Use the included Gradle wrapper; do not commit SDK paths or
machine-specific build overrides. The first build downloads dependencies.

Debug and release builds can be installed together and keep separate sign-ins and
preferences. Both use the Kotlin namespace `com.nassian.cloudrelay`.

| Variant | Application ID | Launcher name | Signing |
| --- | --- | --- | --- |
| Debug | `com.nassian.cloudrelay.debug` | Cloud Relay Debug | Shared repository debug key |
| Release | `com.nassian.cloudrelay` | Cloud Relay | Private release key required for installation |

The current version is set in [app/build.gradle.kts](app/build.gradle.kts); debug
builds add a `-debug` suffix. See the [changelog](CHANGELOG.md) for release history.

Debug builds use the committed [development key](signing/README.md), so builds
from different machines can update the same debug installation. Older debug builds
used the release application ID; the new debug variant installs separately and
does not migrate their data. Both variants also install separately from the
predecessor `app.relay.desktopstream`.

Build the release APK with:

```sh
./gradlew :app:assembleRelease
```

The output is `app/build/outputs/apk/release/app-release-unsigned.apk`. Sign it
with your private release key before installing or distributing it. Release builds
are not debuggable and never use the repository debug key.

To sign with your own key, set the `CLOUD_RELAY_KEYSTORE` environment variables
described in [signing/README.md](signing/README.md); the output is then
`app/build/outputs/apk/release/app-release.apk`. Official Google Play builds are
signed by the maintainer with a key that is not part of this repository.

## Checks

```sh
./gradlew :app:detektAll :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
node --test app/src/test/js/*.test.cjs
```

CI runs these checks without provider accounts. For Android fixture tests on a
connected device or emulator:

```sh
./gradlew :app:connectedDebugAndroidTest
```

See the [developer guide](docs/DEVELOPMENT.md) for test prerequisites and physical
hardware checks. Automated fixtures do not establish live provider compatibility.

## Documentation and contributions

- [Playing and provider behavior](docs/PLAYING.md)
- [Architecture and development](docs/DEVELOPMENT.md)
- [Privacy and permissions](docs/PRIVACY.md)
- [Contributing](CONTRIBUTING.md) and [code of conduct](CODE_OF_CONDUCT.md)
- [Changelog](CHANGELOG.md)
- [Security reporting](SECURITY.md)
- [Branches and releases](docs/RELEASING.md)

## License and credits

Cloud Relay's own code is available under the [MIT license](LICENSE).
[Third-party notices](app/src/main/assets/THIRD_PARTY_NOTICES.txt) are packaged
with the app. See [provenance](docs/THIRD_PARTY.md) for source references and
build dependency licensing.

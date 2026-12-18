# Cloud Relay privacy policy

Updated 18 December 2026. Cloud Relay is developed by Nassian.
Privacy and support: [nassiandev@gmail.com](mailto:nassiandev@gmail.com).

This policy describes the Cloud Relay Android app. Provider websites and identity
providers have their own privacy policies and data handling.

## Connections and authentication

Cloud Relay loads Boosteroid, NVIDIA GeForce NOW, or Xbox Cloud Gaming directly
in Android's WebView. Providers and sign-in services receive requests, account
information, device/browser information, and gameplay traffic needed by their
web clients. Cloud Relay does not operate a relay server and contains no analytics,
advertising, or crash-reporting SDK of its own.

Boosteroid and Microsoft sign-in can use in-app WebView windows. NVIDIA device
authorization opens a verification link and code in the default browser. Cloud
Relay exchanges the device grant with the fixed NVIDIA token endpoint and returns
the response to the requesting trusted main frame. That native exchange does not
send browser cookies, follow redirects, or persist or log tokens/codes. NVIDIA's
web client manages its authenticated session storage.

## On-device storage

WebView cookies and site storage, including provider-managed authentication state,
can persist between launches. Third-party cookies are enabled for provider sign-in.
Cloud Relay stores the last provider, stream resolution preferences, and
refresh-rate preference in private Android preferences. It also keeps private
play counters (how many player sessions longer than five minutes you have had, on
how many days, and when it last asked for a rating) to decide when to suggest a
Google Play rating. These counters never leave your device. Sign out using each
provider's account menu. Android's Clear storage action or uninstalling Cloud
Relay clears its app-local data; external browser login state is separate.
Android application backup is disabled.

## Permissions and diagnostics

- Internet access loads provider sites, authentication, and game streams.
- Microphone access is requested when the active provider page asks for audio
  capture. Only audio capture from the selected provider is granted after Android
  permission approval. Revoke it through Android's app permission settings.
- Vibration forwards gamepad effects to a matching Android controller and supports
  the explicit rumble test. Hardware support varies.

The app reads display, video, and controller metadata for resolution, frame-rate
matching, diagnostics, and controller routing. Video metadata is sampled while
visible; the app does not add a video recorder. Debug builds enable WebView
inspection and log fixed NVIDIA authentication status names. Inspect and redact
logs or browser captures before sharing. The app does not upload those diagnostics
to a project server.

Cloud Relay is installed separately from earlier preview builds and does not
import their cookies, login state, or preferences.

## Retention and deletion

Cloud Relay does not create its own user accounts. Local preferences, cookies,
and provider site storage remain until you sign out where supported, clear the
app storage in Android Settings, or uninstall the app. Clear external browser
cookies separately if you used browser authorization. These actions do not delete
your provider account or data already held by a provider. Use that provider's
account settings or privacy request process to request account and server-side
data deletion. Contact the developer at nassiandev@gmail.com for questions about
Cloud Relay's handling of data.

## Google Play ratings

When Cloud Relay is installed from Google Play, it may show Google Play's in-app
rating sheet after a player session, only to people who have played regularly
over at least a week, and at most once every four months. Google Play decides
whether the sheet appears. Your rating and review are sent to and handled by
Google Play under Google's privacy policy; Cloud Relay does not see them.

## Provider policies

- Boosteroid: https://boosteroid.com/privacy-policy/
- NVIDIA: https://www.nvidia.com/en-us/about-nvidia/privacy-policy/
- Microsoft: https://privacy.microsoft.com/privacystatement
- Google Play: https://policies.google.com/privacy

Provider features may transmit account identifiers, email, device/browser and
network information, game activity, purchases, and microphone audio when you
enable voice features. Data received and retained by providers is governed by
their policies. All supported provider entry points use HTTPS. Cloud Relay does
not sell personal information or add advertising SDKs.

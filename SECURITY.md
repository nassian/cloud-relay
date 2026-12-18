# Security policy

Use [GitHub private vulnerability reporting](https://github.com/nassian/cloud-relay/security/advisories/new).
Include the affected revision, impact, reproduction steps, and a minimal sanitized
example. Do not post exploit details, credentials, cookies, tokens, or authorization
codes in public issues or pull requests.

If the private reporting form is unavailable, do not open a public issue
containing vulnerability details; email nassiandev@gmail.com instead.

Security fixes target the current `main` branch. Older versions do not have a
promised maintenance period, and there is no guaranteed response timeline.
Provider account or service vulnerabilities should also be reported directly to
the relevant provider through its official security channel.

Cloud Relay embeds provider web clients and exposes origin-scoped native bridges
for vibration, refresh-rate matching, and NVIDIA device authorization. Changes to
origin/frame validation, navigation, microphone permissions, token exchange, or
debug logging deserve particular review. See [privacy](docs/PRIVACY.md).

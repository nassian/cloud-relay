# Branches and releases

## Branches

| Branch | Purpose | How changes arrive |
| --- | --- | --- |
| `develop` | Default branch. Integration of finished work for the next release. | Pull requests from feature branches, usually squash-merged. |
| `main` | Released code only. Every commit on `main` is a published release. | Pull requests from `develop` (releases) or `hotfix/*` (urgent fixes), merged with a merge commit. |

Both branches are protected: no direct pushes, force pushes, or deletion, and the
`Build and test` and `JavaScript tests` checks must pass. Pull requests into `main`
must also pass the `Release source` check, which rejects any source branch other
than `develop` or `hotfix/*`. Release tags (`v*`) cannot be moved or deleted.

## Releasing

1. On a branch from `develop`, bump `versionCode` and `versionName` in
   `app/build.gradle.kts`, move the `Unreleased` entries in `CHANGELOG.md` under the
   new version, and update `store/listing/*/release-notes.txt`. Merge it into `develop`.
2. Open a pull request from `develop` into `main` titled `Release X.Y.Z`. Merge it
   with **Create a merge commit** once checks pass.
3. Tag the merge commit on `main` and push the tag:

   ```sh
   git switch main && git pull
   git tag -a vX.Y.Z -m "Cloud Relay X.Y.Z"
   git push origin vX.Y.Z
   ```

4. Publish the tag to Google Play with the **Publish to Google Play** workflow: in
   the Actions tab choose **Run workflow**, pick the `vX.Y.Z` tag as the ref, and
   choose the track (start with `internal`), roll-out percentage and whether to upload
   a draft. Approve the `google-play` deployment when GitHub asks. The workflow
   checks the tag matches `versionName`, builds and signs the bundle, checks it
   carries the upload certificate, keeps the bundle and mapping as a run artifact for
   90 days, and uploads it with the release notes from `store/listing`. Production
   uploads go to Google's review; managed publishing is off, so an approved release
   goes live at once. To publish by hand instead, build the signed bundle from the tag
   (see [signing](../signing/README.md)) and upload it in Play Console. Optionally
   publish a GitHub release for the tag with the changelog entry.
5. Keep the R8 mapping file with the release. The release build is shrunk and
   obfuscated; the bundle embeds its mapping
   (`BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map`), so Play
   attaches it automatically and deobfuscates crash and ANR stack traces. Keep a copy
   of `app/build/outputs/mapping/release/mapping.txt` with the tag for local
   retracing; a later build produces a different mapping. Upload it by hand (App
   bundle explorer → Downloads → Assets) only for an APK, or if Play reports a missing
   deobfuscation file.

The website in `store/site` (landing page and privacy policy) is published to
<https://nassian.github.io/cloud-relay/> by the **Website** workflow whenever a merge
into `main` changes it. After editing `docs/PRIVACY.md`, run
`python3 store/render-privacy.py` to regenerate the in-app and website copies.

### Publishing workflow setup

The workflow only runs from a `v*` tag, only for the repository owner, and reads its
secrets from the `google-play` environment. Configure it once:

1. **Play service account.** In Google Cloud, create a service account in a project
   with the Google Play Android Developer API enabled, and create a JSON key for it.
   In Play Console, under **Users and permissions**, invite the service account's
   email, give it access to Cloud Relay, and allow **Release apps to testing tracks**,
   **Manage testing tracks** and **Release to production**.
2. **Environment.** In the repository settings, create the `google-play`
   environment. Add yourself as a required reviewer, and limit deployments to
   selected tags matching `v*`.
3. **Secrets.** Add these environment secrets to `google-play`:

   | Secret | Value |
   | --- | --- |
   | `CLOUD_RELAY_KEYSTORE_BASE64` | The PKCS12 upload keystore, base64-encoded |
   | `CLOUD_RELAY_KEYSTORE_PASSWORD` | Store password |
   | `CLOUD_RELAY_KEY_ALIAS` | Key alias (optional, default `cloud-relay-release`) |
   | `CLOUD_RELAY_KEY_PASSWORD` | Key password (optional, default: the store password) |
   | `PLAY_SERVICE_ACCOUNT_JSON` | The service account's JSON key |

   The signing values can be copied from 1Password without showing them:

   ```sh
   item="op://Cloud Relay/Cloud Relay release signing key"
   env=(--repo nassian/cloud-relay --env google-play)
   op read "$item/keystore" --out-file /tmp/release.p12 --force
   base64 < /tmp/release.p12 | gh secret set CLOUD_RELAY_KEYSTORE_BASE64 "${env[@]}"
   rm /tmp/release.p12
   op read "$item/password" | gh secret set CLOUD_RELAY_KEYSTORE_PASSWORD "${env[@]}"
   op read "$item/key alias" | gh secret set CLOUD_RELAY_KEY_ALIAS "${env[@]}"
   gh secret set PLAY_SERVICE_ACCOUNT_JSON "${env[@]}" < path/to/service-account.json
   ```

   Delete the downloaded JSON key file after storing it. Rotate it in Google Cloud if
   it is ever exposed.

## Hotfixes

1. Branch `hotfix/short-name` from `main`, fix, and bump the patch version.
2. Open a pull request into `main`, merge with a merge commit, and tag it as above.
3. Open a pull request from `main` into `develop` and merge it with a merge commit
   so `develop` contains the fix.

## Before distributing a build

- Review resolved runtime dependency licenses and extend
  `app/src/main/assets/THIRD_PARTY_NOTICES.txt` for any new license
  ([provenance](THIRD_PARTY.md)).
- Never commit release signing keys or passwords. The public
  [debug key](../signing/README.md) is not a release identity.
- Verify installation, provider sign-in and gameplay, and controller behavior on a
  device. Publish only supported claims and known limitations.

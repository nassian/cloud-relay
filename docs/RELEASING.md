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

4. Build the signed bundle from that tag (see [signing](../signing/README.md)) and
   upload it to Google Play. Optionally publish a GitHub release for the tag with the
   changelog entry.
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

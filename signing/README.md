# Shared debug signing key

`debug.keystore` is a deliberately public development key used by the debug build
on developer machines and CI. Keep it stable so debug APKs can update an existing
debug installation without uninstalling the app.

- Format: JKS
- Alias: `androiddebugkey`
- Store password: `android`
- Key password: `android`

Inspect the certificate with:

```sh
keytool -list -v -keystore signing/debug.keystore -storepass android
```

This key is only for `com.nassian.cloudrelay.debug`. Anyone with this repository
can sign debug APKs with it. Never use it to sign release builds; keep release
signing material outside version control. The default release build is unsigned.

# Release signing

The release key is not in this repository. Official builds are signed by the
maintainer; the upload certificate SHA-256 is:

`76:FE:D5:F8:36:DF:DA:A4:F0:A0:57:F8:EA:55:30:82:6C:FF:CE:7F:4C:80:E7:D6:8D:CE:78:61:D7:E7:0F:A0`

The build signs release output only when these environment variables are set,
so other machines and CI keep building an unsigned release. Use them with your
own PKCS12 keystore to sign a build yourself:

| Variable | Meaning |
| --- | --- |
| `CLOUD_RELAY_KEYSTORE` | Path to the PKCS12 keystore |
| `CLOUD_RELAY_KEYSTORE_PASSWORD` | Store password |
| `CLOUD_RELAY_KEY_ALIAS` | Key alias (default `cloud-relay-release`) |
| `CLOUD_RELAY_KEY_PASSWORD` | Key password (default: the store password) |

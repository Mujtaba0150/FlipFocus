# Release signing

## The throwaway key

`local-release.keystore` is a self-signed key kept in the repo so that anyone can build
and install a release (`./gradlew :app:assembleRelease` or `installRelease`). Everyone who
builds this repo gets the same key, so it proves nothing about who built an APK. Don't
publish with it.

## The real release key

Published releases are signed with a separate key that is never committed. The release
build uses it whenever these environment variables are set, and falls back to the
throwaway key otherwise:

| Variable | What it is |
|---|---|
| `FLIPFOCUS_KEYSTORE_FILE` | Path to the keystore file |
| `FLIPFOCUS_KEYSTORE_PASSWORD` | The keystore's password |
| `FLIPFOCUS_KEY_ALIAS` | The key's alias in the keystore |
| `FLIPFOCUS_KEY_PASSWORD` | The key's password |

The Build APKs workflow (`.github/workflows/build-apks.yml`) sets them from these
repository secrets:

| Secret | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The keystore file, base64-encoded (`base64 -w0 release.jks`) |
| `SIGNING_KEYSTORE_PASSWORD` | The keystore's password |
| `SIGNING_KEY_ALIAS` | The key's alias |
| `SIGNING_KEY_PASSWORD` | The key's password |

Without them, as in a fork, the workflow still builds, using the throwaway key.

Keep a backup of the real keystore and its password somewhere safe. Android only installs
an update signed with the same key as the installed app, so losing the key means users
have to uninstall (and lose their data) to move to a newer version.

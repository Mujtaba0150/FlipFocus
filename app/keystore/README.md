# Local release keystore

`local-release.keystore` is a throwaway, self-signed key used only so that
`./gradlew installRelease` produces something adb is willing to install. It is
**not** a production signing key — anyone building this repo gets the same key,
so it provides no real security or Play-Store eligibility.

Before publishing a real release anywhere, generate your own keystore, keep it
out of version control, and point `signingConfigs.localRelease` (or a new
`release` config) at it via environment variables / a local, gitignored
`keystore.properties` file instead of hardcoded values.

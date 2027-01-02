# Android releases

- Confirm the latest Google Play version and increment both version fields in
  `app/build.gradle`. Run `./gradlew :app:testDebugUnitTest` before signing.
- On macOS, initialise the SDK with `eval "$("$AI_DOTFILES"/bin/android-env)"`.
  Use a JDK with `keytool` and `jarsigner` on PATH. Run
  `./scripts/sign_release.py` from the repository root.
- The script builds the release AAB, checks the upload certificate and verifies
  the signed bundle. Upload only `app/release/app-release-<versionName>-<versionCode>.aab`.
  Existing bundles are preserved. Check with the user before replacing one.
- The keystore is `~/StudioProjects/Keys/redd.jks`. The macOS Keychain generic
  password uses its absolute path as the service and `redd` as the account and
  key alias. Approve access in macOS when prompted. Never print the password,
  request it in chat or commit credentials or release artefacts.
- Signing is local. Get explicit permission before publishing. For GitHub,
  use the signed universal APK from Google Play so the app signing key matches.

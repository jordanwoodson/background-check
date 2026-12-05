# Working on Background Check

- Work on `main` and push it to the private `jordanwoodson/background-check` repository.
- App, Gradle and release-workflow changes pushed to `main` publish a signed GitHub release automatically. Obtainium on the phone tracks this repository, as it does Cana.
- Do not manually create release tags, publish APKs, or bump the default version. CI assigns `1.1.1-bgcheck.N` and version code `3 + N`; the locally installed 1.1.1 baseline was code 3.
- Never replace the Background Check signing key. CI checks its certificate against the established SHA-256 fingerprint before publishing.
- Keep signing files and credentials outside Git. CI uses repository Actions secrets; local builds use `~/.local/share/background-check/signing.properties`.
- Before pushing app changes, run `scripts/verify` with JDK 21 and Android SDK 36. It runs `./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` and prints only the result; the full log is in the file it names.
- Write readable commit subjects: they become release notes. Documentation-only pushes do not publish an app update.
- Devices: read `~/projects/android/AGENTS.md` before using an emulator or the phone. It has the rules
  for `android-emu` (a disposable Pixel 11 Pro Fold emulator of your own) and `android-phone` (the one
  real Motorola, Jordan's dedicated development phone) that every Android repo here shares.
- Debug builds are `dev.bgcheck.app.debug` ("Background Check debug") and install beside the release
  app, on the phone too. Code that needs the app's own id reads it from the build, never a literal.

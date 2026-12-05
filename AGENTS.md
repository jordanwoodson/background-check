# Working on Background Check

- Work on `main` and push it to the private `jordanwoodson/background-check` repository.
- App, Gradle and release-workflow changes pushed to `main` publish a signed GitHub release automatically. Obtainium on the phone tracks this repository, as it does Cana.
- Do not manually create release tags, publish APKs, or bump the default version. CI assigns `1.1.1-bgcheck.N` and version code `3 + N`; the locally installed 1.1.1 baseline was code 3.
- Never replace the Background Check signing key. CI checks its certificate against the established SHA-256 fingerprint before publishing.
- Keep signing files and credentials outside Git. CI uses repository Actions secrets; local builds use `~/.local/share/background-check/signing.properties`.
- Before pushing app changes, run `scripts/verify` with JDK 21 and Android SDK 36. It runs `./gradlew :app:testDebugUnitTest :app:verifyRoborazziDebug :app:lintRelease :app:assembleRelease` and prints only the result; the full log is in the file it names.
- Write readable commit subjects: they become release notes. Documentation-only pushes do not publish an app update.
- Devices: read `~/projects/android/AGENTS.md` before using an emulator or the phone. It has the rules
  for `android-emu` (a disposable Pixel 11 Pro Fold emulator of your own) and `android-phone` (the one
  real Motorola, Jordan's dedicated development phone) that every Android repo here shares.
- Debug builds are `dev.bgcheck.app.debug` ("Background Check debug") and install beside the release
  app, on the phone too. Code that needs the app's own id reads it from the build, never a literal.

## Screenshots

The JVM suite in `app/src/test/java/dev/bgcheck/app/screenshots` renders the production Compose screens
with Robolectric and Roborazzi. It supplies a fixed app inventory, processes, battery readings,
background policy and firewall rules. It covers Overview, Apps (populated, empty and app detail),
Network (rules and scan failure), Monitor (live processes and battery use), and Settings (Shizuku
missing, awaiting permission and connected). Each runs on the Motorola edge 2025 in light and dark
system modes and the Pixel 11 Pro Fold cover and unfolded inner displays. The app uses its Dracula
palette in both system modes. Unfolded captures include the rail, hinge and secondary pane.

- Run `scripts/screenshots check` after a change to layouts, theme, strings or UI libraries. It forces
  a fresh render and stays quiet on a match. For each difference it names the reference and a
  reference | difference | new image under `app/build/screenshots/diff`. The default `scripts/verify`
  also compares the references. The release workflow's plain unit-test task excludes this suite.
- Run `scripts/screenshots render` to inspect the current layout. Read each `*.uitree.json` for text
  and bounds, then open its PNG in `app/build/screenshots/render`. Images are stored at half scale.
- For an intended change, inspect the diff first, then run `scripts/screenshots record --reason "<why>"`.
  It updates `screenshots/reference` and logs the reason, author and changed images in
  `screenshots/records.log`. List the changed images in your report. Leave unexplained differences
  visible. Keep the comparison tolerance and all affected tests intact.
- Every agent must use the record command for reference changes. `scripts/screenshot-guard`
  blocks manual edits to references and their log, and direct record tasks: it is a hook for Claude
  Code (`.claude/settings.json`) and, through `~/.local/share/agent-hooks`, for Codex and Antigravity.
- The suite uses Android's generic icon for fixture packages. Live enforcement, system prompts,
  backups, logs, additional profiles and transient dialogs are outside its scope.

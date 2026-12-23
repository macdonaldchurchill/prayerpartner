# Prayer Helper

A private Android prayer companion inspired by Ecclesiastes 11:3: one prayer request, three guided daily sessions, and an animated cloud that fills with rain.

**Status:** Milestone 13 (release preparation) done: release build and signing configuration, privacy policy, Data safety answers, store listing and release checklist are in `docs/release/`. Publishing is waiting on the owner-only items listed there (upload key, public privacy-policy address, artwork rights, Play account and closed testing, real-device testing). The release is the standard edition (no AI, no network).

- Product requirements: [`docs/PRD.md`](docs/PRD.md)
- Approved plan, product rules and roadmap: [`docs/TECHNICAL_PLAN.md`](docs/TECHNICAL_PLAN.md)

## The web app (hosted on GitHub)

`web/` holds the Prayer Partner web app: pray, and a sheep fills with rain. GitHub Pages builds and hosts it. There is no Supabase, no Render, no server and no account. See [`web/README.md`](web/README.md).

## Prayer Partner for Android

On an Android phone, open [PrayerPartner.apk](https://github.com/macdonaldchurchill/prayerpartner/releases/latest/download/PrayerPartner.apk) and install it. It has the same screens as the web app, kept inside the phone, and its reminders ring with the app closed. See [`mobile/README.md`](mobile/README.md).

## The first app (Prayer Helper): install the latest test build

Every push builds a test APK automatically.

1. Open the repository on GitHub in your phone's browser and sign in. (The GitHub app does not show build downloads, so use the browser.)
2. Tap **Actions**, then the newest **Android CI** run with a green tick ✓.
3. Scroll to **Artifacts** and tap **PrayerHelper-debug-build-N**. A `.zip` file downloads.
4. Open your **Files** app → **Downloads** → tap the `.zip` → **Extract**.
5. Tap `PrayerHelper-debug-build-N.apk` → **Install**. If Android asks, allow your Files app to *install unknown apps*, then go back and tap **Install** again.
6. Open **Prayer Helper**. **Settings** shows the build number so you can confirm which build you have.

Newer test builds install over older ones without uninstalling.

## What each build checks automatically
- The debug APK builds.
- Poppins is the only typeface (`scripts/check-typography.sh`), and every text style and every on-screen text uses it.
- All 40 approved cloud and schedule test cases (CE-01 to CE-40) pass, including a 10,000-sequence random test.
- Data layer: saving, restarts, date and time-zone changes, rollback of failed saves, corruption recovery, settings and every backup-rule combination.
- On Android 8.0, 8.1, 9 and 14 emulators: the app's real data survives a device restart, and `bmgr` backup/restore round trips prove prayer data is backed up only when encrypted (`scripts/device-data-checks.sh`).
- Unit tests pass, including all five tabs on Android 8.0 and Android 16 (Robolectric).
- The app installs on Android 8.0 and Android 14 emulators, and all five tabs are tested there.
- Lint reports no errors.
- The APK does **not** request internet or network-state access (`scripts/check-apk-permissions.sh`).

## For developers
- Requirements: JDK 21 and the Android SDK (platform 36). Gradle is provided by the wrapper.
- Build: `./gradlew assembleDebug`
- Tests: `./gradlew :core:domain:test testDebugUnitTest`
- Lint: `./gradlew lintDebug :core:domain:lint`
- Modules: `app` (shell, navigation, backup agent), `core:database` (Room), `core:data` (repositories, settings, backup policy), `core:domain` (pure Kotlin product rules: `PrayerTracker`, `CloudEngine`, `PrayerCalendar`, `PrayerSchedule`), `core:designsystem` (theme and Poppins typography).
- Typography: Poppins only (rule R21). Use `MaterialTheme.typography` styles, and never set another font family.
- `app/debug.keystore` is a shared **debug-only** key, so test builds can update each other. Release keys must never be committed.

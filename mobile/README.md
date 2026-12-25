# Prayer Partner for Android

The screens come from `../web`, packed inside the app. Kotlin does what a web page cannot: reminders that ring with the app closed, saving a copy and sharing.

- Internet is used for one thing: sending the prayer request to our prayer service (`../server/partner`), which has Gemini write the person's own prayers. Notes and history stay on the phone. The phone side is told only the prayer times and which prayers are done.
- `ReminderClock` (in `ReminderPlan.kt`) decides when to ring and has unit tests. `Reminders.kt` sets the alarms again after a restart, an update, or a clock or time-zone change.
- Every push builds the APK. `scripts/device_check.py` then uses it on an Android emulator: it closes the app, waits for the ring, restarts the phone and waits for the next one. Only a passing build reaches the Releases page.
- Signing: with the two repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` set, builds are signed with the owner's private key. Without them they fall back to the shared test key in `../app/debug.keystore`, which is public, so such a build must never go to a store. The private key must never be committed. If it is lost, the app can no longer be updated.
- Store pictures and words are in `../store`.

Build it: `cd web && npm ci && npm run build`, then `cd ../mobile && ../gradlew assembleRelease`.

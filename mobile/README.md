# Prayer Partner for Android

A native app: Kotlin and Jetpack Compose, with no web page in it. It looks and prays the same as the website in `../web`.

- `data`: the prayers, readings, sheep and settings, and what is saved. `OldApp.kt` carries over everything from version 2, which was made of web pages, the first time the new one opens.
- `art`: the moving paintings, the sheep and the rain, drawn straight on the screen.
- `ui`: every screen. Sizes are in dp; `Screen` in `Look.kt` grows them for tablets and turns the layout sideways.
- The paintings, the recorded voice and `liturgy.json` are packed from `../web`. After changing `prayer-book.ts` or `liturgy`, run `cd web && node --experimental-strip-types scripts/app-data.mjs`. The tests fail if the app and the website would pray different words.
- **A change to a screen must be made in both places:** here and in `../web`.

- Internet is used for one thing: sending the prayer request to our prayer service (`../server/partner`), which has Gemini write the person's own prayers. Notes and history stay on the phone. The phone side is told only the prayer times and which prayers are done.
- `ReminderClock` (in `ReminderPlan.kt`) decides when to ring and has unit tests. `Reminders.kt` sets the alarms again after a restart, an update, or a clock or time-zone change.
- Every push builds the APK and tests it on Android emulators. `scripts/device_check.py` updates from the last web-page version and checks that nothing is lost, then closes the app, waits for the ring, restarts the phone and waits for the next one. `scripts/tour.py` photographs every screen on phones and tablets. Only a passing build reaches the Releases page.
- Signing: with the two repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` set, builds are signed with the owner's private key. Without them they fall back to the shared test key in `../app/debug.keystore`, which is public, so such a build must never go to a store. The private key must never be committed. If it is lost, the app can no longer be updated.
- Store pictures and words are in `../store`.

Build it: `cd mobile && ../gradlew assembleRelease`.

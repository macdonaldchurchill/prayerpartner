# Release checklist and status: Prayer Helper 1.0 (standard edition)

**Release target:** the **standard edition** only. It has no INTERNET permission and no AI. The AI edition
(`-PaiProxyUrl`) is **not** a release target: it is blocked by the legal review (`docs/LEGAL_REVIEW_AI.md`, **not done**),
and the Gradle build refuses to make a release build with it.

## 1. Release build: status

| Item | Status |
|---|---|
| Release APK and Android App Bundle build | Done: `./gradlew assembleRelease bundleRelease` |
| Bundle size | About 13 MB (target under 30 MB). CI fails above 30 MB |
| Not debuggable; debug-only screens hidden (short timers, cloud preview, test reminder) | Verified in the built release manifest |
| Permissions | Notifications, exact alarms, boot, Do Not Disturb access. **No internet.** Checked on the release APK |
| No API keys or secrets in the APK or source | Checked on the release APK and the repository |
| Poppins only | Checked |
| Unit tests (279), lint, emulator jobs on Android 8.0, 8.1, 9, 14 | Passing at Milestone 12; re-run in CI on this commit |
| Release is never signed with the debug key | By construction: signed only from the environment, else left unsigned |
| Code shrinking (R8) | **Deliberately off for 1.0.** The app is small, and a shrunk build can only be proven on real phones. Turn it on later after testing |
| Version | `1.0.0-rc1`. The version code comes from the CI run number and rises every build |

## 2. Signing arrangements
- **Play App Signing** (recommended, default for new apps): Google holds the real app-signing key. You sign uploads with an
  **upload key** that you create. If the upload key is lost, Google can reset it; if the app-signing key were lost without
  Play App Signing, the app could never be updated. Keep the application ID `app.prayerhelper.android` (permanent).
- **The keystore and passwords are never in the repository.** The build reads `RELEASE_KEYSTORE_FILE`,
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` from the environment. The `Release build`
  workflow reads them from four GitHub Secrets.
- The committed `app/debug.keystore` is for test builds only and is public. It is never used for release.
- The signing path was proven with a throwaway key (the output was signed by that key, not the debug key); the key was deleted.

**Create the upload key once (on a computer, or in Termux on an Android phone):**
```
keytool -genkeypair -v -keystore prayerhelper-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 prayerhelper-upload.jks      # prints the text for RELEASE_KEYSTORE_BASE64
```
Back up the `.jks` file and both passwords somewhere safe and private (not in the repository, not in email).
In GitHub: **Settings > Secrets and variables > Actions > New repository secret** for `RELEASE_KEYSTORE_BASE64`,
`RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` (`upload`) and `RELEASE_KEY_PASSWORD`. Then run
**Actions > Release build > Run workflow**, and download the `.aab` artifact.

## 3. Outstanding release blockers (must be cleared before publishing)

| # | Blocker | Owner | Notes |
|---|---|---|---|
| 1 | **Upload keystore and the four GitHub Secrets** | You | Section 2. Nothing can be signed without them |
| 2 | **Privacy policy published at a public web address**, with the operator name, contact email and date filled in | You | `docs/release/PRIVACY_POLICY.md`. Play requires the URL. A lawyer's review is advised; it has not had one |
| 3 | **Artwork rights: Jesus carrying a sheep.** Record who created it and the licence that allows commercial use in an app, or replace it | You | `docs/LICENSES.md` flags this. A listing or release with an image you may not use is a takedown risk |
| 4 | **Google Play developer account** (one-off fee) and **closed testing**: new personal accounts must run a closed test with a minimum number of testers for a minimum period before production. At the last check this was 12 testers for 14 days. **Confirm the current rule in Play Console** | You | Plan this first: it sets the earliest release date |
| 5 | **Real-device testing not yet done:** persistent reminders (Android 12 to 15), the tilt effect, the stillness timer and screen-on, read aloud, the file picker for export and import, the app lock, ambient sound (never heard by the developer), Do Not Disturb with permission, and **at least one Tecno, Infinix or itel phone** | You | Plan section 7.2. Use the debug APK from CI, and the "Short timers" and "test reminder" buttons |
| 6 | **Content review** of the prayers, hymns and Scripture picks: `docs/content/CONTENT_REVIEW.md` | You, ideally with a pastor | Not yet reviewed |
| 7 | **Store graphics:** 512 px icon, 1024 × 500 feature graphic, 2 to 8 phone screenshots | You | `STORE_LISTING.md` lists them |
| 8 | **Play Console forms:** Data safety, content rating (IARC), target audience, ads, app access | You | Answers prepared in `DATA_SAFETY.md`. Confirm against Console wording, especially how Android backup is treated |
| 9 | **Target audience 13+** confirmed | You | Proposed in the plan |
| 10 | **Check Google's current developer-verification and sideloading rules** for any APK testing in Nigeria | You | Plan 7.3 |

Not blockers for this release (because they are not in it): the AI edition and its legal review, advertising, accounts and cloud backup.

## 4. Exact next steps, in order
1. Create the upload key and add the four secrets (section 2).
2. Fill in and publish the privacy policy; put its URL in the listing and Console.
3. Settle the artwork rights (blocker 3).
4. Create the Play developer account and the app (name "Prayer Helper", free, application ID as above); enable Play App Signing.
5. Run **Release build**; download the `.aab`; upload it to an **Internal testing** track and install it on your phone from Play.
6. Do the real-device testing (blocker 5) and fix anything found.
7. Complete the content review (blocker 6), take screenshots, finish the store listing and Console forms.
8. Start the **closed test** with your testers for the required period; then apply for production access.
9. Publish. Afterwards, consider turning on code shrinking, once tested on devices.

## 5. What stays out of this release
- The AI edition, its proxy and consent flow: built and disabled; needs the legal review, a chosen host and provider, and its own Data safety answers.
- Advertising (AdMob): not implemented. Adding it needs the INTERNET permission, new Data safety answers and a privacy review.
- Accounts, cloud backup and hymn audio.

# Prayer Helper — Product Analysis & Technical Plan

**Status:** Draft for approval. No application code has been written.
**Source of truth:** `docs/PRD.md` (converted from *Prayer Helper Product Requirements Document v1.0*).
**How to use this document:** Section 3 lists decisions that need your approval. Each has a numbered ID (D1, D2, …) and a recommendation. Reply with "approve all" or change specific IDs, for example "D4: option B".

---

## 1. Product understanding

Prayer Helper is a private Android prayer companion. It helps a Christian stay with **one** prayer request, through a structured routine three times a day, until **they** decide the prayer has been answered.

The product rests on three things:

1. **One active prayer point.** The user writes one specific request. It stays on screen everywhere and never expires on its own.
2. **The cloud.** This is a living illustration based on Ecclesiastes 11:3. It fills with water as the day's prayer sessions are completed and gently releases rain as time passes. It shows how far the user is through *today's routine*. It never measures faith, God's attention or how likely an answer is.
3. **Three guided sessions a day.** Morning (60%), afternoon (25%) and evening (15%) each follow the same six-stage sequence: opening prayer → Scripture → praise → stillness → personal prayer → thanksgiving. The morning session is the longest. The other two are shorter.

**Primary experience:** The user opens the app to a calm, animated sky. The main cloud carries Jesus holding a sheep, and its water level is visible. The cloud tilts gently with the phone. The user sees their prayer request, today's progress (morning ✓, afternoon upcoming…) and one clear **Begin prayer** button. A reminder arrives at the scheduled time. The user is guided stage by stage, and when they finish, the cloud visibly fills. Over weeks the journey counter grows (Day 1 … Day 100). When the user believes God has answered, they record a testimony, the journey moves into private history, and a new one can begin.

**Defining features:** the animated rain-filling cloud (not a progress bar), the one-request rule, the 60/25/15 session structure, persistent but respectful reminders, biblically grounded content that never fabricates Scripture, and complete privacy.

**What it deliberately is not:** a game (no points, leaderboards or streak punishments), a social network, or anything that promises outcomes.

---

## 2. Requirements analysis

### 2.1 Major modules

| Module | Responsibility |
|---|---|
| **Prayer Point & Journey** | Create, edit and close the single active request. Count journey days. Record answered prayers and testimonies. Keep the history. |
| **Cloud Engine** | Pure calculation that turns completions and timestamps into *daily completion* and *current fullness*. No UI and no Android dependency. |
| **Cloud Renderer** | Sky, background clouds, main cloud, water, waves, rain, Jesus-and-sheep artwork, parallax. |
| **Prayer Day & Schedule** | Defines what "today" is, when sessions open, and whether a session is missed. Handles time zones and the daily reset. |
| **Guided Session** | Six-stage flow, timers, resume after the app is closed, completion rules, awarding the contribution. |
| **Content** | Bundled Bible text, a curated library of prayers, Psalms and hymns, a selection engine that avoids repeats, and an optional AI layer. |
| **Reminders & Alarm** | Scheduled notifications, the persistent alarm, snooze and reschedule, rescheduling after a reboot or time change, permission flows. |
| **Journal** | Private written reflections from the personal-prayer stage. |
| **Motion** | Device-orientation sensor input that drives the parallax. |
| **Settings & Privacy** | Schedule, alarm style, timers, translation, audio, motion, accessibility, app lock, data deletion and export. |
| **AI backend** (Phase 3) | A secure server proxy that holds the AI key, generates prayers, and returns only *references* for Scripture. |

### 2.2 User-facing screens
Splash, Onboarding (3–4 pages), Prayer-point creation, Permissions explainer, Home, Session flow (Opening prayer, Scripture, Praise, Stillness, Personal prayer, Thanksgiving & closing, Session complete), Alarm (full-screen), Journey, Answered prayer / Testimony, Close journey, History list, History detail, Journal, Settings with sub-screens, About & Privacy. The full map is in section 5.

### 2.3 Important interactions
- Creating, editing and closing the prayer point. Only one can be active (enforced in the database, not just the UI).
- Begin prayer → moving through the stages in order, pausing and resuming, finishing.
- Timers: start, pause, extend, finish. The screen stays awake during timed stages.
- Writing an optional journal reflection.
- Notification actions: **Begin**, **Snooze**, **Reschedule**, **Dismiss for today** (always available).
- Tilting the phone moves the cloud.
- Text-to-speech playback of prayers and Scripture.
- "My prayer has been answered" → testimony → journey completed → start a new journey.

### 2.4 Background processes
| Process | Mechanism |
|---|---|
| Fire session reminders at exact times | `AlarmManager.setExactAndAllowWhileIdle` (or the inexact fallback) → `BroadcastReceiver` → notification |
| Repeat the reminder until the session is started or snoozed | Chained alarms with a cap |
| Reschedule after a reboot, app update, time change or time-zone change | `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` receivers |
| Mark sessions as missed at day rollover | Calculated *lazily* from timestamps whenever data is read. No background job is needed. |
| Cloud depletion | **No background process.** It is calculated from timestamps whenever the screen is shown (PRD 16.1). |
| Pre-fetch upcoming AI content (Phase 3) | `WorkManager` periodic job, only when a network is available and the device is charging or has enough battery |
| Housekeeping (pruning old cache) | `WorkManager` weekly job |

### 2.5 Android-specific functionality
Runtime notification permission (Android 13+), exact-alarm permission (Android 12+, denied by default for new installs on Android 14+), full-screen-intent permission (Android 14+), notification channels, battery-optimisation guidance, sensor framework (`TYPE_GAME_ROTATION_VECTOR`), `TextToSpeech`, keeping the screen on during timers, optional Do Not Disturb access during meditation, biometric app lock, backup rules (`dataExtractionRules`), predictive back, edge-to-edge display, dynamic font sizes and TalkBack.

### 2.6 External services and integrations
| Need | Phase | Recommendation |
|---|---|---|
| Bible text | 1 | **Bundled offline database** of public-domain translations. No network needed. |
| Hymn lyrics | 1 | Public-domain lyrics bundled. Recordings deferred (licensing). |
| Ambient audio | 2 | Bundled royalty-free or CC0 loops |
| AI prayer generation | 3 | Server-side proxy (Supabase Edge Function) → Claude API. The key is never in the app. |
| Accounts, backup | 4 | Supabase Auth + Postgres with row-level security, client-side encryption |
| Push (FCM) | Not needed | Local alarms handle every reminder. Avoid adding it. |
| Analytics | Decision D17 | Recommend none in v1, or privacy-respecting and opt-in only |

---

## 3. Missing decisions, contradictions and ambiguities

Each item states the problem and then my recommendation. **Nothing here will be built until you approve.**

### D1. The cloud cannot both deplete *and* reach 100% by simple addition ⚠️ *contradiction*
PRD 5.2 says morning → 60%, afternoon → 85%, evening → 100%. PRD 5.3 says the cloud releases rain between sessions. If contributions are simply *added* to whatever water is left, a user who completes all three sessions never sees 100%. Example: 60 → drains to 40 → +25 = 65 → drains to 45 → +15 = **60%**. Users who did everything right would see a partly empty cloud.

| Option | How it works | Result for a perfect day |
|---|---|---|
| **A — Refill to milestone (recommended)** | Completing a session refills the water to *today's total completion* (60, 85 or 100). Between sessions the water drains. | Full cloud after the evening session. The full cloud then "empties itself upon the earth" overnight, which matches Ecclesiastes 11:3. |
| B — Pure addition | Water = leftover water + contribution | Never reaches 100% |
| C — Addition, but no draining while a session is "due" | More complex rules | Hard for users to understand |

**Recommendation: Option A.** It keeps the PRD's promised numbers (60/85/100), keeps the depletion, and the user can always understand it: *"Finishing a prayer fills the cloud to today's level; the rain then falls gradually."*

### D2. Depletion rate (PRD only says "predictable")
**Recommendation:** The cloud drains in a straight line so that it is **empty exactly at the morning prayer time of the following prayer day** (see D3). The formula is:

`fullness(now) = levelAtLastFill × (time from now until emptyAt ÷ time from lastFill until emptyAt)`, kept between 0 and 100. Here `emptyAt` is the scheduled morning time of the prayer day *after* the day of the last fill. Using the following day means a morning prayed early (e.g. 05:00) does not drain within an hour.

Using the default times (6:00 / 13:00 / 21:00), a perfect day looks like this:
| Time | Event | Water |
|---|---|---|
| 06:00 | Morning done | 60% |
| 12:59 | — | ≈ 42% |
| 13:00 | Afternoon done | 85% |
| 20:59 | — | ≈ 45% |
| 21:00 | Evening done | **100%** (gentle rain) |
| 01:30 | — | 50% |
| 06:00 | Next morning | 0% (a fresh cloud for the new day) |

This is driven only by timestamps, so closing the app has no effect. It never jumps backwards, and there is no punishment beyond the natural drain. One configuration constant can change the rate later.

### D3. What counts as "a day" and when does it reset?
If someone prays their evening session at 00:30, the PRD does not say which day it belongs to.
**Recommendation:** A **prayer day** runs from **03:00 to 02:59 local time** (adjustable in Settings → Advanced). Daily completion resets at 03:00. Water does *not* jump to zero at the reset; it keeps draining smoothly toward the morning time (D2). Each daily record is stored under its local prayer-day date. Every event is stored as an exact UTC instant.

### D4. When can each session be prayed? Can sessions be done late or out of order?
The PRD allows completing a missed session later, but if there are no limits, someone could do all three at 06:00.
**Recommendation:**
- The morning session is available from the start of the prayer day.
- The afternoon and evening sessions **open 30 minutes before** their scheduled time.
- Once open, a session stays available **until the prayer day ends** (02:59). Late completion still awards its full contribution, as PRD 16.2 allows.
- A session is marked **Missed** only after the prayer day ends without it. The wording stays gentle: "Not prayed".
- Each session can award its contribution **once per day**. Repeating a session is allowed for devotion but awards nothing.
- **Begin prayer** opens the earliest uncompleted session that is currently open.

### D5. What exactly completes a session?
The PRD says "after the required activities", but does not define them.
**Recommendation:** All six stages must be passed in order.
| Stage | Completion condition |
|---|---|
| Opening prayer | Tap "Amen / Continue" (available after a minimum of 10 s, to discourage skimming) |
| Scripture | Tap Continue (minimum 15 s) |
| Praise | Tap Continue (minimum 10 s) |
| Stillness | **Timer must finish.** Pausing is allowed. The user may shorten the duration in Settings but cannot skip the stage. |
| Personal prayer | The timer is optional (PRD). Tap "I have prayed" (minimum 60 s). Journal entry optional. |
| Thanksgiving & closing | Tap "Amen" → contribution awarded → completion animation |

Progress is saved after every stage. If the app is closed, the user resumes where they left off on the same prayer day. Partial sessions award **0%**. The minimum times are configurable constants and can be removed if you prefer.

### D6. Session lengths (afternoon and evening are "shorter", but by how much?)
**Recommended defaults (all adjustable):**
| | Stillness | Personal prayer timer | Content length |
|---|---|---|---|
| Morning | 5 min | 10 min | Full: passage of ~4–12 verses, a whole Psalm or hymn |
| Afternoon | 2 min | 3 min | Short: 1–4 verses, a Psalm excerpt |
| Evening | 3 min | 5 min | Medium, with a reflective tone ("review your day") |

### D7. One Scripture per *day* or per *session*? ⚠️ *contradiction*
PRD 6.1 says "one Scripture selection per session". PRD 7.2 says "one relevant Scripture" per day.
**Recommendation:** Each day has a **theme** and an anchor "Scripture of the Day" used in the morning. The afternoon and evening sessions each get **one different, shorter passage on the same theme**. That gives three passages a day, each session still has exactly one, and the passages are not repeated within a 30-day window.

### D8. How does the app know what the prayer is about without AI?
Phases 1 and 2 have no AI, yet Scripture must "relate meaningfully" to the request.
**Recommendation:** During creation, the user picks **one theme** from a short list in addition to writing the request: Provision & Work, Healing & Health, Family & Relationships, Guidance & Decisions, Peace & Anxiety, Salvation of a Loved One, Breakthrough & Waiting, Other. Curated content is tagged by theme. This also lets Phase 3 send only the theme, not the private text, if the user declines AI consent (D13).

### D9. Who writes the curated prayers? *(content, not code)*
Phase 1 needs a human-reviewed library: roughly 8 themes × 3 session types × about 10 variants of opening, closing, meditation and personal-prayer prompts.
**Recommendation:** I draft the library as structured data files. **You (or a pastor you trust) review and approve it before release.** Scripture references are checked automatically against the Bible database by a test that fails the build if any reference does not exist.

### D10. Bible translation and licensing ⚠️ *legal*
"Preferred translation" implies a choice, but popular translations (NIV, ESV, NKJV, NLT) need licences.
**Recommendation:** Bundle **World English Bible (WEB)** and **Berean Standard Bible (BSB)**. Both are public domain. Offer **KJV** as well, but note that in the **United Kingdom the KJV is under Crown copyright** (Letters Patent). If you plan to distribute in the UK, keep KJV out until this is checked. Licensed translations through a provider such as API.Bible are a Phase 4 business decision.

### D11. Hymns and audio ⚠️ *copyright*
Many well-known hymns ("Great Is Thy Faithfulness", for example) are still under copyright, and even public-domain hymns usually have copyrighted *recordings*.
**Recommendation:** v1 uses **Psalms as the primary source** (PRD preference), plus a small set of hymns whose lyrics are verified as public domain (for example "Holy, Holy, Holy", "Amazing Grace", "Come Thou Fount", "All People That on Earth Do Dwell"). No hymn audio in v1. Ambient sounds for meditation come from CC0 or self-produced audio.

### D12. AI-generated content and Scripture safety
**Recommendation (Phase 3):**
- The AI **never produces Scripture text**. It may only choose a **reference** from a curated, theme-tagged list of passages. The app then loads the text from the bundled Bible database. Any reference that is not on the list is rejected and replaced from the curated library.
- The AI generates only *prayers and prompts*. These always carry the label **"A prayer for today"**, styled differently from Scripture, which carries the label "Scripture · WEB".
- The AI does not quote verses inside prayers. Any quotation marks or verse-like references in its output are checked automatically, and the text is rejected if they appear.
- The server-side prompt forbids promising outcomes and keeps the content within historic Christian orthodoxy.
- Content is generated **ahead of time** (the next 3–7 days) and cached. Without a network connection, the app uses the curated library.
- Model: the latest Claude model available at that time, accessed through our own backend. The specific model choice is made in Milestone 12.

### D13. Privacy and AI consent ⚠️ *privacy*
**Recommendation:** AI is **off by default**. When the user turns it on, a consent screen offers two choices: *"Use my theme only"* (no private text leaves the phone) or *"Use my prayer request text"* (better personalisation). Journal entries and testimonies are **never** sent. The backend does not store request text after generation.

### D14. Notifications ship in Phase 2, but FR-14 says "Critical" ⚠️ *contradiction*
**Recommendation:** Move **basic scheduled notifications into Phase 1** (Milestone 7). A three-times-daily habit app is hard to test properly without them. The *persistent alarm* stays in Phase 2.

### D15. Persistent alarm behaviour (within Android's rules)
Android 14+ lets users swipe away "ongoing" notifications. Full-screen alarms need a permission that Google Play restricts to alarm and calling apps. Exact alarms are denied by default for new installs on Android 14+.
**Recommendation:** three reminder styles in Settings:
1. **Gentle** — one notification.
2. **Persistent (default)** — the notification re-alerts every **10 min**, up to **3 times**, until the session is started, snoozed or dismissed for today.
3. **Alarm** (opt-in) — a full-screen alarm page with sound, shown only if the user grants the permission. Otherwise the app falls back to style 2.

Every reminder has **Begin**, **Snooze** (10/15/30 min) and **Reschedule** (choose a new time *today only*). There is always a visible **"Dismiss for today"** and a Settings switch to turn reminders off (the emergency off option). Once a session is started, the alarm stops. If the session is left unfinished, one follow-up reminder is sent 30 minutes later. Reminders for sessions that are already completed are skipped. The "Your cloud is releasing its rain" message is used for the follow-up reminder, not as an extra notification.

If exact-alarm permission is denied, reminders may arrive up to about 10 minutes late, and the app says so plainly.

### D16. "No notifications during meditation"
An app cannot block *other* apps' notifications without Do Not Disturb access.
**Recommendation:** The app always suppresses its own notifications and keeps the screen on during meditation. An optional "Turn on Do Not Disturb during stillness" setting asks for the special access and restores the previous state afterwards.

### D17. Analytics and Firebase
The PRD lists Firebase Analytics and FCM, but also requires strong privacy.
**Recommendation:** **No analytics SDK in v1.** The success metrics in PRD §18 can be shown *to the user locally* (their consistency). If you need product metrics later, add a privacy-first, opt-in, anonymous counter through the same backend. No FCM.

### D18. Device backup
Android automatically backs up app data to Google Drive by default, which would include prayer requests.
**Recommendation:** **Exclude prayer data from automatic cloud backup.** Offer a manual, user-initiated **export** (an encrypted file) in Phase 2, and proper encrypted backup in Phase 4. Add an optional **biometric/PIN app lock** in Phase 2.

### D19. Closing a journey without an answer; editing the request
Rule 2 mentions "chooses to close the prayer journey", but there is no flow for it.
**Recommendation:**
- **Edit wording** at any time. The journey continues and the day count is unaffected.
- **Close journey** (without an answer). Optional note. It moves to History with the status "Closed", not "Answered". A new journey can then start.
- **Answered.** The testimony flow (PRD 8.4).
- History can be deleted item by item, with confirmation.

### D20. Journey day counting and consistency
**Recommendation:** Day 1 = the prayer day on which the journey was created, counted in calendar prayer-days. Milestone markers at Days 7, 30, 60, 100 show a gentle message only, with no badge. The Journey screen shows "sessions prayed this week" and a 30-day calm dot calendar. There is **no streak counter** (PRD Risk 1).

### D21. Journal timing ⚠️ *minor contradiction*
Stage 5 (Phase 1) says the user can write a reflection, but "Prayer journal" is listed in Phase 2.
**Recommendation:** Phase 1 includes the reflection text box in Stage 5 and saves it. Phase 2 adds the Journal screen for browsing, editing and searching entries.

### D22. Jesus-and-sheep artwork ⚠️ *needs an asset*
This must be a respectful, non-cartoonish illustration, and code cannot produce one to that standard.
**Recommendation:** I build the sky, clouds, water and rain in code. The Jesus-and-sheep figure is a **separate layered artwork** (vector or high-resolution PNG with transparency) that you commission or license. Until then a tasteful placeholder silhouette is used. Some Christian traditions avoid depicting Jesus, so a Settings option "Show cloud only" may be worth adding. Please confirm.

### D23. User's name and onboarding fields
**Recommendation:** Onboarding asks for an optional first name (used in greetings and, with consent, in prayers), the prayer request and theme, preferred times (defaults 6:00/13:00/21:00), and translation. The time zone is taken from the device automatically.

### D24. Minimum Android version
**Recommendation:** `minSdk 26` (Android 8.0) covers the vast majority of active devices. Target the SDK level Google Play currently requires.

### D25. Accounts
**Recommendation:** No account is required to use the app, in any phase. Accounts are optional in Phase 4, only for backup and sync.

---

## 4. Technical architecture

### 4.1 Recommendation summary
| Concern | Choice | Why |
|---|---|---|
| Language/UI | **Kotlin + Jetpack Compose (Material 3)** | Your preference. It is the modern standard and well suited to custom animation. |
| Architecture pattern | **MVVM + unidirectional data flow** (screens observe `StateFlow` from ViewModels; ViewModels call use-cases/repositories) | Predictable and testable. Widely understood by Android developers you may hire later. |
| Dependency injection | **Hilt** | Standard. Wiring is easy to swap in tests. |
| Local database | **Room** (+ migrations tested from day one) | Your preference. Reactive `Flow` queries. |
| Settings | **DataStore (Preferences)** | Simple key-value settings, separate from the domain data |
| Bible text | A separate **read-only SQLite database shipped in the app** and opened with Room | Fast offline verse lookup. Shipped as an asset and never modified. |
| Time | `java.time` + an injectable `Clock` | Lets the cloud and day logic be tested by "time travel" |
| Cloud animation | **Custom Compose Canvas** (clipped cloud shape, animated wave surface, particle rain, layered parallax). Optional AGSL shader on Android 13+ for water shimmer. | The water level is *continuous and data-driven* and must react to the gyroscope. Canvas gives exact control and keeps the PRD's visual identity. **Lottie** is reserved for small one-off flourishes, such as the completion sparkle. |
| Sensors | `SensorManager` with `TYPE_GAME_ROTATION_VECTOR` → falls back to accelerometer → falls back to static | Smooth and drift-free, without the magnetometer |
| Reminders | **AlarmManager** for the exact times; **WorkManager** only for deferrable jobs (content prefetch, cleanup) | WorkManager cannot fire at exact clock times. AlarmManager can. |
| Text-to-speech | Android `TextToSpeech` | Built in and works offline on most devices |
| Backend | **None for Phases 1–2.** **Supabase** (Edge Functions + Postgres + Auth) from Phase 3 | Only needed to protect the AI key and, later, for backup |
| CI | **GitHub Actions**: build, unit tests, lint, debug APK attached to every run | You can download and install every milestone yourself |

### 4.2 Layers (plain-language)
```
 UI (Compose screens)  ── what you see
   ↓ observes state / sends user actions
 ViewModels            ── decide what to show, hold screen state
   ↓ calls
 Domain (pure Kotlin)  ── the rules: CloudEngine, PrayerDayCalculator, SessionRules
   ↓ uses interfaces
 Data (Room, DataStore, Bible DB, content files, AI client)
 Platform (Alarms, Notifications, Sensors, TTS)
```
The **domain layer has no Android code**. That means the cloud maths, day reset and session rules can be tested in seconds on any computer, with simulated clocks, which is how we prove D1–D5 behave correctly.

### 4.3 Advantages and disadvantages
| Choice | Advantages | Disadvantages / mitigation |
|---|---|---|
| Native Kotlin/Compose (vs Flutter/React Native) | Best sensor, alarm and notification reliability, which is critical here. Best animation performance. | Android only. An iOS version would need separate work later. Accepted, since the PRD is Android-first. |
| Canvas over Lottie for the cloud | Exact, dynamic water level; parallax; no designer round-trips for each state | More engineering. Visual polish depends on iteration. Mitigated by a debug "level slider" screen for fast review. |
| Local-first, no backend in v1 | Privacy by design, works fully offline, no running costs, no outages | No sync between devices until Phase 4 |
| Supabase over Firebase (Phase 3+) | Postgres plus open-source tooling. Edge Functions on the free tier. Row-level security. Less Google-ecosystem lock-in. | Smaller ecosystem than Firebase. Either would work, and the choice is easy to revisit before Milestone 12. |
| Bundled Bible DB | Zero fabrication risk, offline, instant | Larger APK (each translation is about 4–5 MB compressed). Acceptable. |
| Hilt | Standard, reduces wiring code | Slight build-time cost |
| Modest multi-module setup (see §7) | Domain rules isolated and fast to test. Clear boundaries. | More Gradle files. Kept to a handful of modules, not dozens. |

### 4.4 Core data model (Room)
- `prayer_point` — id, text, theme, createdAt, status (ACTIVE / ANSWERED / CLOSED), answeredAt, closedAt, closingNote. **Partial unique index** so that at most one row can be ACTIVE.
- `prayer_day` — prayerPointId, localDate, timezoneId. Daily completion is *derived* from the session rows.
- `session_record` — id, prayerPointId, localDate, type (MORNING / AFTERNOON / EVENING), status (IN_PROGRESS / COMPLETED), currentStage, startedAt, completedAt, contentRef (which prayers and passages were shown), meditationSeconds, personalPrayerSeconds. Unique on (prayerPointId, localDate, type, completed).
- `cloud_fill_event` — instant, levelAfterFill. This is the single source the Cloud Engine reads.
- `journal_entry` — id, sessionId?, prayerPointId, createdAt, text.
- `testimony` — prayerPointId, whatPrayedFor, whatHappened, answeredOn, remembrance.
- `content_history` — date, sessionType, itemIds (to avoid repeats).
- Settings in DataStore: schedule times, reminder style, snooze length, timer defaults, translation, motion on/off, reduced motion, TTS voice, app-lock, AI consent level.

---

## 5. Application screen map

| # | Screen | Purpose & key elements | Goes to |
|---|---|---|---|
| 1 | **Splash** | System splash API: sky gradient + app mark. Under 1 s. Decides whether to show onboarding or Home. | Onboarding / Home |
| 2 | **Onboarding (3–4 pages)** | (a) Ecclesiastes 11:3 and the cloud idea; (b) the one-prayer-point philosophy (PRD 8.1 quote); (c) the three daily sessions and 60/25/15, and that the cloud shows *routine, not faith*; (d) optional name and translation | Prayer point creation |
| 3 | **Prayer point creation** | Guidance text, examples, multi-line field (up to 500 chars) with a gentle "be specific" hint, theme chips (D8), confirm | Schedule setup |
| 4 | **Schedule & permissions** | Three time pickers (defaults), reminder style, plain-language explanation → system permission prompts (notifications, exact alarms), battery-optimisation tip for affected brands | Home |
| 5 | **Home** | Animated sky + main cloud with water + Jesus/sheep. Fullness % (with an accessible text description). The active prayer point (tap to view/edit). Three session indicators (✓ / open / upcoming / not prayed). Next session time. **Begin prayer** button. Daily encouragement line (curated verse reference + text from the DB). | Session flow, Journey, Settings |
| 6 | **Prayer tab / Session hub** | Today's three sessions with status. Resume an in-progress session. Start any open session. | Session flow |
| 7 | **Session: Opening prayer** | Prayer request shown at top. Generated or curated prayer labelled "A prayer for today". TTS button. Large readable text. | Scripture |
| 8 | **Session: Scripture** | Short context intro → passage text → reference + translation → meditation prompt. TTS. | Praise |
| 9 | **Session: Praise & worship** | One Psalm or public-domain hymn, "read, sing or reflect" prompt | Stillness |
| 10 | **Session: Stillness / meditation** | "Be still, and know that I am God" (Ps 46:10). Minimal UI: dim sky, slow-breathing cloud, a circular timer drawn as a *soft cloud glow*, not a bar. Optional ambient sound. Pause. Screen kept on. | Personal prayer |
| 11 | **Session: Personal prayer** | The prayer request shown prominently. PRD 6.1 encouragement text. Optional timer. Optional private reflection text box. "I have prayed". | Thanksgiving |
| 12 | **Session: Thanksgiving & closing** | Psalm or hymn of thanksgiving, short closing prayer, "Amen" | Session complete |
| 13 | **Session complete** | The cloud fills to the new level (animated), a gentle message, and the next session's time. Rain if the cloud is at 100%. | Home |
| 14 | **Alarm (full-screen, opt-in)** | Calm sky, session name, Begin / Snooze / Reschedule, a clearly visible "Dismiss for today" | Session / dismiss |
| 15 | **Journey** | Request, "Day N of your journey", milestones, sessions this week, 30-day dot calendar, journal shortcut, "My prayer has been answered", "Close journey" | Testimony, Journal |
| 16 | **Answered prayer / Testimony** | Guided fields (what you prayed for, pre-filled; what happened; date; how you'd like to remember it). Saved privately. A peaceful completion moment. | History / New journey |
| 17 | **Close journey (no answer)** | Gentle confirmation, optional note | History / New journey |
| 18 | **History (testimony history)** | List of past journeys: request, dates, duration, Answered/Closed badge | History detail |
| 19 | **History detail** | Full testimony, journey stats, linked journal entries, delete | — |
| 20 | **Journal** (Phase 2) | Reflections by date, edit and delete | — |
| 21 | **Settings** | Prayer schedule · Reminder style & snooze · Timers · Bible translation · Audio & TTS · Motion & reduced motion · Text size · App lock · AI & privacy consent · Export / delete my data · About & licences | Sub-screens |

Bottom navigation (PRD §10): **Home · Prayer · Journey · History · Settings**. Session screens are full-screen without the bottom bar, so that prayer is not interrupted.

---

## 6. Development roadmap

Every milestone produces a **downloadable debug APK from GitHub Actions** that you can install on your phone, along with the automated test results. I will not mark a milestone done until its tests pass and I have checked the behaviour myself.

### Milestone 0 — Project foundation
- **Features:** Gradle project, Compose, Material 3 theme (sky palette, typography), Hilt, empty navigation shell with 5 tabs, CI workflow, `.gitignore`, secrets policy, README.
- **Files:** `settings.gradle.kts`, `gradle/libs.versions.toml`, `app/`, `core/*` stubs, `.github/workflows/android.yml`.
- **Depends on:** your approval of this plan.
- **Acceptance:** CI builds and runs the (initially trivial) tests, and the APK installs and shows 5 tabs.
- **You test:** download the APK from the Actions run → install → tap the tabs.

### Milestone 1 — Domain core: cloud and prayer-day rules (no UI)
- **Features:** `CloudEngine` (D1, D2), `PrayerDayCalculator` (D3), `SessionAvailability` (D4), `SessionCompletionRules` (D5), time-zone handling.
- **Files:** `core/domain/...` + extensive unit tests.
- **Depends on:** M0; decisions D1–D5.
- **Acceptance:** ≥ 40 scenario tests pass. Examples: the perfect-day table in D2; a missed afternoon; a late evening at 00:30; a time-zone change mid-day; a phone switched off for 2 days; daylight-saving changes.
- **You test:** read the plain-English test report in CI (tests are named like sentences, e.g. *"completing evening at 21:00 after all sessions gives 100 percent"*).

### Milestone 2 — Data layer
- **Features:** Room schema (§4.4), DAOs, repositories, DataStore settings, single-active-prayer-point constraint, backup exclusion (D18), migration test harness.
- **Files:** `core/data/...`, `core/database/...`.
- **Acceptance:** instrumented DB tests pass, and trying to create a second active prayer point is rejected.
- **You test:** CI report. There is no visible UI change yet.

### Milestone 3 — Onboarding, prayer point creation, basic Home
- **Features:** Screens 1–5 (Home shows a simple placeholder cloud and the real percentage), editing the prayer point.
- **Acceptance:** fresh install → onboarding → create request → Home shows the request and 0%; closing and reopening keeps everything.
- **You test:** install, go through onboarding, force-close the app, reopen.

### Milestone 4 — The cloud renderer
- **Features:** Canvas sky, drifting background clouds, main cloud with clipped water and a moving wave, the 4 visual states (empty / partial / nearly full / full), rain at 100%, smooth fill and drain transitions, reduced-motion mode, TalkBack description. Debug-only "cloud preview" slider. Placeholder Jesus/sheep silhouette (D22).
- **Files:** `feature/home/cloud/*`.
- **Acceptance:** stays at 60 fps on a mid-range device or emulator (checked with the frame-timing tool); no garbage-collection stutter; animation pauses when the app is in the background.
- **You test:** drag the debug slider from 0 to 100 and judge the look. **This is a design review checkpoint**, and we iterate here until you are happy.

### Milestone 5 — Bible database and curated content library
- **Features:** bundled WEB + BSB database (D10), passage lookup, curated theme-tagged content files (D8, D9), selection engine with a no-repeat window (D7), daily theme.
- **Files:** `core/content/...`, `app/src/main/assets/bible/*.db`, `content/*.json`, build-time import script.
- **Acceptance:** **automated test verifies that every Scripture reference in the content library exists in each bundled translation**; no passage repeats within 30 days in a simulated 90-day run.
- **You test:** review the generated **content review document** (all prayers and passage references listed for your or your pastor's approval).

### Milestone 6 — Guided prayer session
- **Features:** screens 6–13; stage gating (D5) and timers (D6); resuming after the app is killed; Stage 5 reflection box (D21); awarding the contribution; completion animation; TTS.
- **Acceptance:** completing a morning session fills the cloud to 60%; killing the app mid-session and reopening resumes at the same stage; partial sessions award nothing; repeating a session awards nothing.
- **You test:** pray through a real morning session (with a "short timers" debug toggle for quick testing).

### Milestone 7 — Scheduled reminders (moved into Phase 1, D14)
- **Features:** notification channels, permission explainer, exact alarms with inexact fallback, reschedule on boot / time / time-zone change, skip reminders for completed sessions, tap to open the right session.
- **Acceptance:** reminders arrive at the configured times with the app closed and after a phone restart.
- **You test:** set reminders 2 minutes ahead, lock the phone, wait; then restart the phone and repeat.

### Milestone 8 — Journey, answered prayer, history
- **Features:** screens 15–19, day counter (D20), close journey (D19), testimony, history, deletion.
- **Acceptance:** an answered journey appears in History with its testimony, and a new journey can begin; only one is ever active.
- **You test:** complete a full journey lifecycle.

### Milestone 9 — Persistent alarm experience (Phase 2)
- **Features:** reminder styles (D15), re-alert chain, Snooze / Reschedule / Dismiss-for-today actions, full-screen alarm (opt-in), follow-up for unfinished sessions, emergency off.
- **Acceptance:** behaviour matches the D15 rules on Android 12, 13, 14 and 15 emulators; it can never get stuck in an endless alarm.
- **You test:** a scripted checklist: snooze, reschedule, dismiss, start-but-abandon.

### Milestone 10 — Motion parallax and final artwork
- **Features:** rotation-vector input, smoothing, neutral-position calibration, clamped offsets, multi-layer parallax, sensor off when the screen is not visible, settings toggle; integrate the commissioned Jesus/sheep art.
- **Acceptance:** movement is smooth and bounded; there is no drift; battery use is negligible (sensor off in the background); the static fallback works on emulators without sensors.
- **You test:** tilt the phone and judge the feel.

### Milestone 11 — Settings, journal, accessibility, privacy polish (completes Phase 2)
- **Features:** all Settings sub-screens, Journal screen, text size, reduced motion, app lock, export / delete data, ambient sounds, Do Not Disturb option (D16).
- **Acceptance:** TalkBack can complete a whole session; the largest font size breaks no layouts; export produces a readable file.

### Milestone 12 — AI content (Phase 3)
- **Features:** Supabase project, Edge Function proxy (API key stored as a server secret), anonymous device authentication + rate limiting, consent screen (D13), generation of prayers and prompts, **reference-only Scripture selection validated against the allow-list** (D12), prefetch via WorkManager, offline fallback.
- **Acceptance:** with AI on, content changes daily and is labelled; with the network off, the curated library is used; an automated test feeds deliberately bad AI output (a fake verse, an unknown reference) and confirms it is rejected; no API key appears anywhere in the APK (checked by a CI scan).
- **You test:** toggle AI on/off, review a week of generated content.

### Milestone 13 — Release readiness
- **Features:** app icon, store listing assets, privacy policy, Play Data Safety form answers, signing setup (your keys, never in the repository), R8 shrinking, crash-safe startup, device testing on Samsung, Pixel and Xiaomi (via Firebase Test Lab or physical devices), internal testing track.

---

## 7. Project structure

```
prayerhelper/
├── app/                         # Application entry, navigation graph, DI setup, manifest, receivers wiring
├── core/
│   ├── domain/                  # PURE KOTLIN: CloudEngine, PrayerDayCalculator, SessionRules, models
│   ├── data/                    # Repositories (implement domain interfaces)
│   ├── database/                # Room entities, DAOs, migrations
│   ├── datastore/               # Settings
│   ├── content/                 # Bible DB access, curated library, selection engine, (Phase 3) AI client
│   ├── notifications/           # Channels, AlarmScheduler, receivers, permission helpers
│   ├── sensors/                 # Orientation provider with fallbacks
│   └── designsystem/            # Theme, typography, colours, shared components
├── feature/
│   ├── onboarding/
│   ├── home/                    # incl. cloud/ renderer
│   ├── session/                 # the six-stage guided flow
│   ├── journey/                 # journey, testimony, close journey
│   ├── history/
│   ├── journal/
│   └── settings/
├── content/                     # Source data: curated prayers (JSON), passage allow-list, hymn texts
├── tools/                       # Scripts: build Bible DB from public-domain sources, content validator
├── backend/                     # (Phase 3) supabase/functions, migrations
├── docs/                        # PRD, this plan, decisions log, content review docs
└── .github/workflows/           # CI
```
Pragmatic note: these start as packages inside fewer Gradle modules (`app`, `core:domain`, `core:data`, `core:content`) and are split further only when it helps. `core:domain` is a separate pure-Kotlin module from day one so the rules stay testable.

---

## 8. Technical risks

| Area | Risk | Mitigation |
|---|---|---|
| **Exact alarms** | Android 14+ denies `SCHEDULE_EXACT_ALARM` by default. `USE_EXACT_ALARM` is restricted by Play policy to alarm-clock and calendar apps. | Ask for permission with a clear explanation; fall back to inexact windowed alarms (±10 min) and tell the user; re-check on every app start. |
| **OEM battery killers** | Samsung, Xiaomi, Huawei, OnePlus and others may kill apps and drop alarms. | Per-brand guidance screen, battery-optimisation exemption request where Play allows it, reschedule on every app open, testing on real devices. |
| **Persistent alarm** | Android 14 makes ongoing notifications dismissible; full-screen intent is restricted. | The tiered styles in D15. Never promise "can't be dismissed". |
| **Boot and time changes** | Alarms are lost on reboot; time-zone or DST changes shift schedules. | Receivers reschedule everything; all logic uses instants + zone; DST cases are covered in the M1 tests. |
| **Sensors** | Missing gyroscope, drift, jitter, battery drain. | Game rotation vector → accelerometer → static fallback; low-pass filter; clamp; unregister when not visible; user toggle. |
| **Animation performance** | Canvas redraws every frame, particle rain, overdraw on low-end phones. | Reuse paths and objects (no per-frame allocation); cap particles; draw static layers once; pause when in the background; reduced-motion mode; frame benchmarking in M4. |
| **Battery** | Continuous animation + sensors. | Animate only while Home is visible; lower frame activity when idle; no background work for the cloud. |
| **Data privacy** | Highly personal content; cloud backups; shoulder-surfing. | Local-first; backup exclusion; optional app lock; no analytics; AI off by default with theme-only mode; delete-everything option; notifications never show the request text on the lock screen. |
| **AI** | Fabricated verses, heterodox or promising language, cost, outages, prompt injection via the request text. | Reference-only Scripture validated against the DB; output filters; server-side system prompt; pre-generation and caching; curated fallback; rate limits; the request text is treated as data, not instructions. |
| **API key exposure** | Keys extracted from an APK. | Keys exist only as server secrets; the app talks to our proxy; CI secret scanning. |
| **Copyright** | Bible translations, hymns, recordings, artwork. | Public-domain texts only (D10, D11); licence register in `docs/`; commissioned art with a written licence. |
| **Theological tone** | Content perceived as gamified or promising outcomes. | Wording guidelines; human review of the curated library (D9); no streaks or points. |
| **Clock manipulation** | A user changes the device clock. | Low impact (the only "reward" is the cloud); ignore completions dated in the future; not worth heavy defences. |
| **Testing environment** | Some behaviours (OEM killers, real sensors) can't be fully verified in CI or emulators. | I will state clearly which checks were automated and which need your phone. |

---

## 9. What I need from you
1. Approve or amend decisions **D1–D25** (or reply "approve all").
2. Confirm the target distribution countries (this affects KJV, D10).
3. Tell me how the Jesus-and-sheep artwork will be sourced (D22).
4. Tell me who will review the curated prayer content (D9).

Once approved, I start with **Milestone 0**.

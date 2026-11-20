# Prayer Helper — Product Analysis & Technical Plan

**Status:** Architecture and product direction **approved**, with amendments, on 18 November 2026. Implementation has not started.
**Source of truth for the product:** `docs/PRD.md` (Product Requirements Document v1.0). Where this plan refines or resolves the PRD, the approved rules in sections 2–4 apply.

---

## 1. Product understanding

Prayer Helper is a private Android prayer companion. It helps a Christian stay with **one** prayer request, through a structured routine three times a day, until **they** decide the prayer has been answered.

- **One active prayer point.** It stays visible throughout the app and never expires on its own.
- **The cloud** (Ecclesiastes 11:3). It fills with water as the day's sessions are completed and gently releases rain over time. It reflects *today's prayer routine*, never faith, God's attention or the likelihood of an answer.
- **Three guided sessions a day.** Morning (60%), afternoon (25%) and evening (15%). Each follows six stages: opening prayer → Scripture → praise → stillness → personal prayer → thanksgiving.

The first release targets **Nigeria**, and the app is available **internationally in English** from day one (section 7).

---

## 2. Approved product rules

| # | Rule |
|---|---|
| R1 | Only one prayer point can be active at a time. This is enforced in the database. |
| R2 | A prayer point never expires and is never marked answered automatically. |
| R3 | A journey ends only when the user chooses **Answered** (with a testimony) or **Closed** (with an optional note). The two statuses are kept separate. |
| R4 | The request wording can be edited at any time. The journey and its day count continue. |
| R5 | Three sessions a day: Morning, Afternoon, Evening. Their contributions are **60 / 25 / 15**. |
| R6 | A **prayer day** runs from **03:00 to 02:59 local time**. The start time can be adjusted under Settings → Advanced. |
| R7 | Default **opening times**: Morning **06:00**, Afternoon **12:30**, Evening **20:30**. Before its opening time a session is *Upcoming* and cannot be started. In particular, **morning is not available between 03:00 and 06:00 by default.** |
| R8 | Default **reminder times**: Morning 06:00, Afternoon 13:00, Evening 21:00 (PRD 9.1). |
| R9 | Once open, a session stays available until the prayer day ends (03:00). Late completion earns the full contribution. |
| R10 | A session is marked **Not prayed** (stored as *missed*) only once its prayer day has ended without it being completed. |
| R11 | Each session type earns its contribution **at most once per prayer day**. Repeating a session is allowed for devotion but earns nothing and does not refill the cloud. |
| R12 | All six stages are completed **in order**, each by an **intentional user action** (Continue / Amen / I'm ready). There are **no artificial waiting periods**. |
| R13 | The stillness stage uses a timer that must run to its end. Pausing is allowed. The duration is adjustable by the user. Defaults: Morning 5 min, Afternoon 2 min, Evening 2 min. |
| R14 | Personal prayer has an optional timer and can be completed whenever the user is ready. The journal entry is optional. |
| R15 | A session earns its contribution **only when the thanksgiving stage is completed**. Partial sessions earn nothing. Progress is saved after each stage so the user can resume. |
| R16 | **Today's completion**, **water level**, **completed sessions** and **missed sessions** are four separate values. Each is stored or derived separately and never inferred from another. |
| R17 | Completing a session must **never lower** the current water level. |
| R18 | No streaks, points, badges or leaderboards. Journey milestones (Days 7, 30, 60, 100) bring a gentle message only. |
| R19 | Generated text is always labelled as a prayer. Scripture text comes only from the bundled Bible database. No verse or reference is ever fabricated. |
| R20 | No account is required. Phase 1 has no AI, no Firebase, no Supabase and no network access. |
| R21 | **Poppins is the only typeface**, permanently. Every app-controlled text element (headings, body, buttons, navigation, labels, captions, numbers and percentages, forms, settings, dialogues and all future components) uses Poppins. No system fonts, no Roboto, no other typeface. Light, Regular, Medium, SemiBold and Bold are bundled in the app, so they work offline. Poppins is applied centrally through the design system, so every screen inherits it automatically, and CI blocks any other typeface (section 8.3). |
| R22 | **YouTube channel promotion** (permanent). A built-in "Join Us for Live Prayer" section promotes https://www.youtube.com/@prayer.partner?sub_confirmation=1: morning live prayer, daily prayer sessions, live prayer broadcasts, daily devotionals and Christian teachings. It is stored in the app and shows offline. Tapping opens the YouTube app, or the browser as a fallback. No embedded video, no internet permission, Poppins only. |
| R23 | **Monetisation** (permanent). The app is free; the core prayer experience is never paid. Future Google AdMob **banner ads only**, in non-prayer areas. Never: pop-ups or full-screen ads; ads during any session stage (Scripture, stillness, personal prayer included); ads over the cloud, journal entries or testimonies; ads that obstruct navigation or controls. Prayer requests, journal, testimonies, themes and prayer activity are **never** used for ad targeting; ads are contextual or non-personalised and follow Google's sensitive-category policies. *Not implemented yet: no ad SDK or internet permission until that milestone is approved.* Adding ads will need the INTERNET permission, an update to the "no internet" CI check and the Data safety answers, and a legal/privacy review. Prayer data stays on the device regardless. |
| R24 | **Offline-first** (permanent). Prayer requests, all sessions and stages, the cloud, bundled Bible text, journal, history, settings and reminders all work with no connection. Prayer data stays on the device; future ads must not require moving it to any cloud service. |

---

## 3. Cloud calculation specification

### 3.1 Definitions
- **Contribution(type):** Morning 60, Afternoon 25, Evening 15.
- **Completion(day):** the sum of the contributions of sessions completed on that prayer day. Possible values: 0, 15, 25, 40, 60, 75, 85, 100.
- **Fill event:** written when a session is completed. It stores:
  - `instant`: the UTC time of the fill.
  - `level`: the water level at the fill (0–100).
  - `emptyAt`: the UTC time at which the cloud will reach 0.
  - `prayerDay`: the prayer day the fill belongs to.
- **Water(now):** calculated from the most recent fill event. It is never stored as a running value.

### 3.2 Rules
1. **When a session is completed** on prayer day D at time *t*:
   - `current = Water(t)`, worked out from the previous fill, or 0 if there is none.
   - `level = max(Completion(D), current)`. This is the never-lower rule (R17).
   - `emptyAt` = the **morning opening time of prayer day D+1**, converted to an instant in the time zone in force at *t*.
   - Store the fill event.
2. **At any time** *now*, with the latest fill *F*:
   - If `now ≤ F.instant`, water = `F.level`. This protects against a device clock that has been moved backwards.
   - Otherwise, water = `F.level × (F.emptyAt − now) ÷ (F.emptyAt − F.instant)`, kept between 0 and 100.
3. **Day rollover at 03:00:** Completion starts again at 0 for the new prayer day. The water does **not** jump; it continues on its line from the last fill.
4. **Schedule changes** take effect straight away for future reminders and for opening times that have not yet passed today. A session that is already open stays open. **A stored `emptyAt` is never recalculated**, so changing a setting never makes the water jump.
5. **Time zone:** all events are stored as UTC instants. Opening times, reminder times and the day boundary are local wall-clock times, worked out in the device's *current* time zone. Water is a pure function of instants, so travelling never makes it jump.
6. **Display:** the percentage is rounded to the nearest whole number, with halves rounded up (42.5 → 43). Calculations keep full precision.
7. **Visual states** (starting defaults, to be tuned at the Milestone 4 design review):

   | State | Water level |
   |---|---|
   | Empty | under 10% |
   | Partial | 10–74% |
   | Nearly full | 75–94% |
   | Full | 95–100% |

   Gentle rain falls while the cloud releases water after a day with Completion = 100.

No background process is needed. The values are recalculated whenever a screen shows them.

### 3.3 Worked examples (default schedule, Africa/Lagos)

**Example A — a complete day, followed by overnight depletion (Tue → Wed)**
| Time | Event | Completion (Tue) | Calculation | Water |
|---|---|---|---|---|
| Tue 06:00 | Morning completed | 60 | max(60, 0); empty at Wed 06:00 (24 h) | **60.0** |
| 09:00 | — | 60 | 60 × 21/24 | 52.5 |
| 13:00 | Afternoon completed | 85 | water before = 60 × 17/24 = 42.5 → max(85, 42.5); 17 h left | **85.0** |
| 17:00 | — | 85 | 85 × 13/17 | 65.0 |
| 21:00 | Evening completed | 100 | water before = 85 × 9/17 = 45.0 → max(100, 45); 9 h left | **100.0** |
| Wed 00:00 | — | 100 | 100 × 6/9 | 66.67 |
| Wed 03:00 | New prayer day | Tue stays 100; **Wed = 0** | 100 × 3/9 | 33.33 |
| Wed 06:00 | Wed morning opens | Wed 0 | at empty time | **0.0** |

**Example B — afternoon missed**
| Time | Event | Completion | Calculation | Water |
|---|---|---|---|---|
| 06:00 | Morning completed | 60 | | 60.0 |
| 12:30 | Afternoon opens | 60 | 60 × 17.5/24 | 43.75 |
| 13:00 | Reminder; user does not pray | 60 | 60 × 17/24 | 42.5 |
| 21:00 | Evening completed | 60 + 15 = **75** | water before = 60 × 9/24 = 22.5 → max(75, 22.5) | **75.0** |
| 00:00 | — | 75 | 75 × 6/9 | 50.0 |
| 02:59 | Afternoon is still **Open** | 75 | | ≈ 25.1 |
| 03:00 | Day ends; afternoon becomes **Not prayed** | 75 (final) | 75 × 3/9 | 25.0 |
| 06:00 | — | | | 0.0 |

**Example C — late completion of the missed afternoon (same day as B)**
| Time | Event | Completion | Calculation | Water |
|---|---|---|---|---|
| 21:00 | Evening completed | 75 | | 75.0 |
| 22:00 | Afternoon completed late | **100** | water before = 75 × 8/9 = 66.67 → max(100, 66.67); 8 h left | **100.0** |
| 02:00 | — | 100 | 100 × 4/8 | 50.0 |
| 03:00 | Day ends; nothing missed | 100 | 100 × 3/8 | 37.5 |

**Example D — morning missed, evening missed**
| Time | Event | Completion | Calculation | Water |
|---|---|---|---|---|
| 06:00 | Morning opens; not prayed | 0 | | 0.0 |
| 13:00 | Afternoon completed | 25 | max(25, 0); 17 h left | 25.0 |
| 14:00 | Morning completed late | 85 | water before = 25 × 16/17 = 23.53 → max(85, 23.53); 16 h left | 85.0 |
| 22:00 | Evening not prayed | 85 | 85 × 8/16 | 42.5 |
| 03:00 | Evening becomes **Not prayed** | 85 (final) | 85 × 3/16 | 15.94 |

**Example E — prayer-day boundary (an evening prayed after midnight)**
Morning and afternoon are completed on Tuesday. The evening is completed at **Wed 01:30**, which still belongs to Tuesday's prayer day. Completion(Tue) = 100. Water = 100, with an empty time of Wed 06:00 (4.5 h away). At 03:00 the water is 100 × 3/4.5 = **66.67**, and Completion(Wed) = 0. Trying to start Tuesday's evening session at 03:05 is refused, because that day has ended.

**Example F — schedule change and the never-lower rule**
1. Tuesday's evening is completed at Wed 02:30. Water = 100. The stored empty time is Wed 06:00, 3.5 h away.
2. At 02:45 the user changes the morning opening time to 03:00.
3. Wednesday's morning session is completed at 03:10. The water before it is 100 × (2 h 50 min ÷ 3 h 30 min) = **80.95**, and Completion(Wed) = 60.
4. Under the never-lower rule, level = max(60, 80.95) = **80.95**, not 60. The new empty time is Thursday 03:00.

### 3.4 Cloud and schedule test cases

These become automated tests in Milestone 1 (pure Kotlin, with a controllable clock). The expected values are exact. Tests compare to within 0.01 percentage points.

**Filling and depletion**
| ID | Scenario | Expected |
|---|---|---|
| CE-01 | No sessions all day | Completion 0, water 0 at every hour |
| CE-02 | Morning at 06:00 | Completion 60, water 60.0 |
| CE-03 | Then 09:00 / 12:59 / 13:00 (before the afternoon) | 52.5 / ≈ 42.54 / 42.5 |
| CE-04 | Afternoon at 13:00 | Completion 85, water 85.0 |
| CE-05 | Then 17:00 / 21:00 (before the evening) | 65.0 / 45.0 |
| CE-06 | Evening at 21:00 | Completion 100, water 100.0, state Full |
| CE-07 | Overnight: 00:00 / 03:00 / 06:00 / 07:00 | 66.67 / 33.33 / 0.0 / 0.0 (kept at 0) |
| CE-08 | 02:59:59 compared with 03:00:00 | Water differs by < 0.01 (no jump). Completion goes from 100 to 0 for the new day. |

**Missed sessions and late completion**
| ID | Scenario | Expected |
|---|---|---|
| CE-09 | Example B | Completion 75. Water 75 → 50 → 25 → 0 at 21:00 / 00:00 / 03:00 / 06:00 |
| CE-10 | Afternoon status at 02:59 (Example B) | **Open**, not missed |
| CE-11 | Afternoon status at 03:00 (Example B) | **Missed**. The missed count for Tuesday is 1. |
| CE-12 | Example C (late afternoon at 22:00) | Completion 100. Water 100 at 22:00, 50 at 02:00, 37.5 at 03:00. Missed count 0. |
| CE-13 | Example D | Water 85.0 at 14:00 and 42.5 at 22:00. Evening missed at 03:00. Completion 85. |
| CE-14 | No prayer for a whole day | All three sessions missed, completion 0, water 0. Earlier days' records unchanged. |
| CE-15 | Phone off for 2 days, then the app opens | Water 0. Both days show their missed sessions. The journey day count has advanced by 2. Nothing has been awarded. |

**Availability and the prayer-day boundary**
| ID | Scenario | Expected |
|---|---|---|
| CE-16 | Morning at 03:00, 05:59 and 06:00 | Upcoming, Upcoming, **Open** |
| CE-17 | Afternoon at 12:29 / 12:30; evening at 20:29 / 20:30 | Upcoming → Open in each case |
| CE-18 | Example E (evening at 01:30) | Counts for Tuesday. Completion(Tue) = 100. Water at 03:00 = 66.67. |
| CE-19 | Trying to start Tuesday's evening at 03:05 | Refused. The session is missed. |
| CE-20 | Prayer-day grace period (P1) | (a) Evening started at 02:50 and completed at 03:20 → credited to the previous day. (b) Started at 02:50 and completed at 04:10 → no credit for the previous day. (c) Started at 03:00 → belongs to the new prayer day. |

**Single award, partial sessions and the never-lower rule**
| ID | Scenario | Expected |
|---|---|---|
| CE-21 | Morning repeated at 08:00 after completion at 06:00 | Completion stays 60. No new fill event. Water still on the original line (55.0 at 08:00). |
| CE-22 | Session stopped after stage 5 | Earns nothing. Completion and water unchanged. |
| CE-23 | That session resumed at 07:30 and thanksgiving completed | Earns 60 at 07:30. Water 60.0. |
| CE-24 | Example F | Morning fill level is 80.95, not 60 |

**Schedule changes**
| ID | Scenario | Expected |
|---|---|---|
| CE-25 | At 10:00 the afternoon opening is moved from 12:30 to 14:00 | Afternoon is Upcoming at 13:30 and Open at 14:00. The water at 10:00 is the same before and after the change. |
| CE-26 | After the 21:00 fill, the morning opening is moved from 06:00 to 08:00 | The stored empty time (06:00) is kept, so the water reaches 0 at 06:00. The next morning opens at 08:00. The next fill's empty time uses 08:00. |
| CE-27 | At 21:00, with the evening already open, the evening opening is moved to 22:00 | The evening stays Open |
| CE-28 | Any schedule change | Completed sessions and completion values are unchanged |
| CE-29 | Reminder time changed | The next reminder is rescheduled to the new local time. A reminder for an already-completed session is not scheduled. |

**Time zones and daylight saving**
| ID | Scenario | Expected |
|---|---|---|
| CE-30 | Example A in Africa/Lagos (UTC+1, no daylight saving) | Matches Example A exactly |
| CE-31 | Afternoon at 13:00 Lagos, then the device switches to Europe/London (winter, UTC+0) at 18:00 UTC | Water 55.0 immediately before and after the switch. The evening opens at 20:30 **London** time. Evening completed at 21:00 London → water 100. The new empty time is 06:00 London. |
| CE-32 | Europe/London, spring forward on 28 Mar 2027: evening at 21:00 on Sat 27 Mar | The night is 8 h of real time. Water at 03:00 local = **37.5** (not 33.33). Water reaches 0 at 06:00 BST. |
| CE-33 | America/New_York, fall back on 1 Nov 2026: evening at 21:00 on Sat 31 Oct | The night is 10 h of real time. Water at 03:00 local = **30.0**. |
| CE-34 | New York fall back: one session event at 01:30 EDT and another at 01:30 EST | Both belong to Saturday's prayer day. No contribution is awarded twice. |
| CE-35 | Day boundary set to 02:30 in a zone whose clocks skip 02:00–03:00 | The boundary falls at the first valid instant (03:00). No exception. |

**Robustness and invariants**
| ID | Scenario | Expected |
|---|---|---|
| CE-36 | App process killed and restarted | Water after the restart equals the continuous value (it is calculated from stored events) |
| CE-37 | Device clock moved back to before the last fill | Water = level of the last fill. No negative values, nothing above 100, nothing awarded. |
| CE-38 | Property test: 10,000 random sequences of completions, schedule changes and zone changes | Always: 0 ≤ water ≤ 100. Completion is in {0, 15, 25, 40, 60, 75, 85, 100}. At most one award per session type per prayer day. Water just after a fill ≥ water just before it. |
| CE-39 | Separation of values (R16) | In Example C, the afternoon shows *Completed*, not *Missed*. Completion, water, completed count and missed count are each checked independently. |
| CE-40 | Display rounding | 42.5 → "43%", 66.666… → "67%", 0.4 → "0%", 100 → "100%" |

---

## 4. Approved decision register

| ID | Decision | Approved outcome |
|---|---|---|
| D1 | Fill model | Refill to today's completion (60 / 85 / 100). Never lower the water (R17). |
| D2 | Depletion | Straight-line, timestamp-based drain to 0 at the next prayer day's morning opening time (section 3). |
| D3 | Day boundary | Prayer day 03:00–02:59 local, adjustable. |
| D4 | Availability | **Amended:** opening times Morning 06:00, Afternoon 12:30, Evening 20:30. Sessions stay open until 03:00. Late completion earns in full. Morning is not open from 03:00 by default. |
| D5 | Completion | **Amended:** six stages in order, each completed by an intentional action, with no waiting periods. Stillness timer required and adjustable (morning default 5 min). Personal prayer completes when the user is ready. The contribution is earned at thanksgiving. |
| D6 | Session lengths | Stillness / personal-prayer timer: Morning 5 / 10 min, Afternoon 2 / 3 min, Evening 2 / 4 min. All adjustable. |
| D7 | Scripture | One passage per session on a shared daily theme. A morning "Scripture of the Day". Repeats are avoided by picking the least recently used passage (targets: 30 days for the morning, 14 for the afternoon and evening, as library size allows). |
| D8 | Themes | The user picks one theme when creating the request (8 themes, including Other). |
| D9 | Content library | **Amended:** start with a **smaller, reviewed launch library** (section 11, Milestone 5). Expand later. Every Scripture reference is checked automatically. |
| D10 | Translations | **Amended:** World English Bible and Berean Standard Bible, **subject to verifying the exact source files and the attribution and naming requirements** (Milestone 5). KJV deferred until distribution rights are confirmed for every release market. |
| D11 | Hymns and audio | Psalms first, plus a small set of public-domain hymns chosen to be safe in all markets (section 7.4). No hymn audio in version 1. CC0 or self-produced ambient sound. |
| D12 | AI safety (Phase 3) | The AI chooses Scripture references only from an approved list, and the text comes from the bundled Bible. Prayers are labelled. Output is filtered. |
| D13 | AI consent (Phase 3) | Off by default. Choice of "theme only" or "request text". Journal entries and testimonies are never sent. |
| D14 | Reminders in Phase 1 | Basic scheduled reminders (Gentle style) in Phase 1. |
| D15 | Reminder styles | **Amended:** **Gentle** and **Persistent** only. Persistent becomes the default once it ships (Milestone 9). The **full-screen Alarm is deferred** until its technical and Google Play eligibility are verified. |
| D16 | Silence during meditation | The app's own notifications are suppressed, and the screen stays on. Do Not Disturb is optional. |
| D17 | Analytics | None in version 1. Privacy and Data-safety disclosures must match the actual behaviour (section 7.3). |
| D18 | Backup | **Amended:** encrypted-only device backup, with the conditions set out in section 6. A manual encrypted export in Phase 2. |
| D19 | Journeys | Wording can be edited. **Answered** and **Closed** are separate statuses. History items can be deleted. |
| D20 | Journey days | Counted in prayer days. Gentle milestones. No streaks. |
| D21 | Journal | The reflection box and saving are in Phase 1. The Journal browsing screen is in Phase 2. |
| D22 | Artwork | The cloud is drawn in code. The Jesus-and-sheep figure is a placeholder until commissioned artwork is ready. A "Show cloud only" option is planned. |
| D23 | Onboarding | Name optional. Request + theme, opening and reminder times, translation. Time zone detected automatically. |
| D24 | Android version | minSdk 26 (Android 8.0). Target the API level Google Play currently requires. |
| D25 | Accounts | Never required. Optional accounts only in Phase 4. |

---

## 5. Requirements analysis

### 5.1 Modules
| Module | Responsibility |
|---|---|
| Prayer Point & Journey | Create, edit, answer or close the request. Day count, testimonies, history. |
| Cloud Engine | Pure calculation of section 3. No Android code. |
| Prayer Day & Schedule | Prayer-day identity, opening and reminder times, availability, missed status, time zones. |
| Cloud Renderer | Sky, clouds, water, waves, rain, placeholder figure, parallax. |
| Guided Session | Six-stage flow, timers, resuming, awarding the contribution. |
| Content | Bundled Bible database, curated library, selection engine. (AI in Phase 3.) |
| Reminders | Notification channels, exact and inexact alarms, snooze and reschedule, rescheduling after reboot or time change. |
| Journal | Reflections. |
| Motion | Orientation sensor with fallbacks. |
| Settings, Privacy & Backup | Preferences, backup agent, export/import, data deletion. |

### 5.2 Background processes
| Process | Mechanism |
|---|---|
| Reminders at local wall-clock times | `AlarmManager` exact alarms where permitted, otherwise an inexact window → receiver → notification |
| Persistent re-alerts (Milestone 9) | Chained alarms, capped |
| Rescheduling after boot, update, time change, time-zone change, or restore from backup | Broadcast receivers plus a check on every app start |
| Cloud depletion and missed status | **None.** Calculated from timestamps when needed. |
| Content cache clean-up | `WorkManager`, weekly |
| AI prefetch (Phase 3 only) | `WorkManager`, only on an unmetered network |

### 5.3 Android-specific features
Notification permission (13+), exact-alarm permission (12+; off by default on 14+), notification channels, battery-optimisation guidance (including Tecno, Infinix and itel, section 7.2), `TYPE_GAME_ROTATION_VECTOR`, `TextToSpeech`, keep-screen-on, optional Do Not Disturb access, custom `BackupAgent`, Storage Access Framework for export, the low-RAM device signal, edge-to-edge display, predictive back, font scaling and TalkBack.

### 5.4 External services
**Phase 1–2: none.** The Phase 1 app does **not request the INTERNET permission**. This is a verifiable privacy guarantee, and it means the app works with no data plan at all.
In Phase 3, a backend proxy (Supabase Edge Functions is the provisional choice) is used for AI only. In Phase 4: optional accounts and cloud backup.

---

## 6. Backup and data protection design (D18)

### 6.1 Principle
Prayer data leaves the phone through Android backup **only when that backup is end-to-end encrypted**, or when the user is transferring directly to their own new device. Otherwise it is not included, and the app says so plainly and offers an encrypted export instead.

### 6.2 Data groups
| Group | Contents | Device backup | Export (Phase 2) |
|---|---|---|---|
| **A. Sensitive** | Prayer points and history, testimonies, journal entries, session records, fill events, optional first name | Only under the conditions in 6.3 | Yes (encrypted) |
| **B. Preferences** | Opening and reminder times, reminder style, timer lengths, translation, motion and text-size settings | Yes (contains nothing personal) | Yes |
| **C. Never backed up** | Bundled Bible database (re-installed with the app), content and AI caches, app-lock keys (stored in the Android Keystore, which cannot be exported), backup status logs | No | No |

### 6.3 Conditions by Android version and transfer type
| Situation | Group A included? | How it is enforced |
|---|---|---|
| Android 8.0–8.1 (API 26–27), cloud backup | **No.** The platform cannot signal client-side encryption. | The custom `BackupAgent` skips Group A on these versions |
| Android 9+ (API 28+), cloud backup, **with** a screen lock and client-side encryption reported by the backup transport | **Yes** | The agent checks the transport flag `FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED` before writing Group A |
| Android 9+, cloud backup, **without** a screen lock, or a transport that does not report encryption (this includes some manufacturer backup services) | **No** | Same flag check |
| Android 12+ (API 31+) | As above. In addition, the `dataExtractionRules` file declares `cloud-backup` with `disableIfNoEncryptionCapabilities="true"` as a second safeguard. | XML rules plus the agent |
| **Device-to-device transfer** (setting up a new phone from the old one by cable or local Wi-Fi, e.g. the setup wizard or a brand transfer tool that uses Android's transfer API) | **Yes**: a direct, user-initiated transfer between the user's own devices | Agent checks `FLAG_DEVICE_TO_DEVICE_TRANSFER` where the platform provides it. Where it doesn't, the cloud rules above apply. |
| User has switched off "Include prayer data in device backup" | **No** in all cases | The agent reads the preference |
| Manufacturer or third-party backup tools that copy app data without using Android's backup API (e.g. rooted backups) | Outside our control | Documented in the privacy policy. App sandbox and file-based encryption still apply on the device. |

**Settings → Privacy → Backup** shows the real result of the last backup. It reads either "Your prayer data was included in your phone's encrypted backup on …" or "Your prayer data was **not** included in the last backup because encryption was not available. Set a screen lock or use Export." The switch defaults to **on**, but it only has an effect when the conditions above are met.

**After a restore:** reminders are rescheduled, permissions are checked again, and the app lock (if used) must be set up again, because Keystore keys are not restored. The one-active-prayer-point rule is re-checked.

**Verification:** these rules depend on platform behaviour. They will be tested on emulators running Android 8, 9, 12 and 14+, using the `bmgr` backup tool and a device-transfer simulation, in Milestones 2 and 11. Until Milestone 2 ships the agent, the app opts out of backup entirely.

### 6.3a As built in Milestone 2
- **`PrayerBackupAgent`** (app module) decides at backup time, using the pure, unit-tested `BackupPolicy`:
  - The settings file (Group B) is always written.
  - The database file (Group A) is written only if the user's switch is on AND the transport reports end-to-end encryption or a device-to-device transfer. On Android 8.0 and 8.1 it is never written.
  - If the settings cannot be read, the agent treats the switch as off.
  - Before copying, the database's write-ahead log is checkpointed. If that fails, the log file is copied too, so the backup is always complete and consistent.
- **Allowed files:** `backup_rules.xml` (Android 8–11) and `data_extraction_rules.xml` (12+) list the only three files that may ever be backed up or restored. On 12+, cloud backup is disabled without encryption.
- **Backup record:** each backup writes what it actually contained to `no_backup/backup/last-backup.properties` (Group C, never backed up), and Settings shows it. A restore leaves a marker, so start-up checks run on the next launch.
- **Schedule:** the authoritative schedule history lives in the database (needed for rule 4). A copy of the current schedule is kept in settings (Group B), so the user's times come back even from a backup that had to leave prayer data out.
- **Test-only encryption flag:** when Android's local test transport is told to simulate encryption, it reports a hidden test-only flag (1 shl 31), not the real one.
  - **Release builds:** never accept it.
  - **Debug builds:** accept it, so CI can prove the encrypted backup-and-restore path end to end. This is unit-tested.
- **Finding on Android 14:** with the local test transport, Android 14 still asked the app to back up when there was no encryption (flags = 0). The `dataExtractionRules` safeguard did not stop it there, so the agent's own check is the guard that matters. The CI run confirmed it held: settings only, no prayer data.
- **Verified on emulators (CI, every build):** Android 8.0, 8.1, 9 and 14, using `scripts/device-data-checks.sh`:
  - a device restart;
  - an unencrypted backup followed by a restore (no prayer data comes back);
  - an encrypted backup followed by a restore (prayer data comes back on 9+, never on 8.x);
  - the user's switch turned off.

### 6.4 Manual encrypted export (Phase 2, Milestone 11)
- **Contents:** Groups A and B, as versioned JSON inside an encrypted file (`.prayerhelper`).
- **Encryption:** AES-256-GCM with a key derived from a user-chosen passphrase by a memory-hard key-derivation function (Argon2id from a vetted library; PBKDF2-HMAC-SHA256 with a high iteration count as the fallback). A random salt and nonce are used each time.
- **Saving:** the user chooses where to save it through Android's file picker. The app itself never uploads anything.
- **Passphrase:** cannot be recovered. This is stated clearly before export.
- **Import:** validates the file and asks before replacing existing data. The single-active-journey rule is preserved.

---

## 7. Launch markets, localisation and compliance

### 7.1 Distribution
- Primary launch market: **Nigeria**. Available **internationally in English** from the first release.
- There are **no country, phone-number or SIM restrictions** in the app. The app never asks for a phone number.
- Google Play country availability will be set to all English-speaking markets you choose (default: all available countries), not to Nigeria alone.

### 7.2 Localisation and device realities
- **Time:** the time zone is detected automatically and follows the device (Nigeria uses Africa/Lagos, UTC+1, with no daylight saving). Opening times, reminder times and the day boundary are local wall-clock times. They are rescheduled whenever the time zone or clock changes. Daylight-saving behaviour is covered by tests CE-32 to CE-35.
- **Formats:** times follow the device's 12-hour or 24-hour setting. Dates follow the device locale (en-NG, en-GB, en-US and so on).
- **Language:** English only in version 1. All text lives in resource files so other languages (for example Yoruba, Igbo, Hausa or Nigerian Pidgin) can be added later without code changes. Curated content uses clear international English.
- **Devices:** many Nigerian users have entry-level phones, including Android Go devices with 1–2 GB of RAM.
  - The app detects low-RAM devices and starts in reduced-motion mode.
  - The rain particle count is lower on these devices.
  - The renderer's performance target is checked on a low-end emulator profile.
- **Battery management:** Tecno, Infinix and itel (HiOS / XOS / itel OS) close background apps aggressively, as do Samsung and Xiaomi. Reminder reliability guidance includes these brands, and real-device testing includes at least one of them.
- **Data cost and connectivity:** Phases 1–2 need no internet. The download size target is **under 30 MB** (Android App Bundle, compressed Bible databases).
- **Power cuts and phones switched off:** the timestamp-based calculation means nothing is lost (test CE-15).

### 7.3 Privacy and store compliance
- **Sensitive data:** religious belief is treated as *sensitive* or *special-category* data under the **Nigeria Data Protection Act 2023**, the **EU / UK GDPR**, and similar laws (for example South Africa's POPIA and Kenya's Data Protection Act).
- **Phases 1–2:** all data stays on the device, and the developer collects nothing. This keeps the regulatory exposure as small as possible.
- **Before Phase 3 goes live:** a legal review is required, covering consent, cross-border transfer to an AI provider, retention, and a data protection impact assessment. This plan is not legal advice.
- **Google Play Data safety:** answers must match the real behaviour of the build being submitted. The expected Phase 1 answer is *no data collected or shared*. That will be confirmed against Google's current definitions, including how system backup is treated, at Milestone 13.
- **Privacy policy:** Google Play requires one at a public URL. It will describe on-device storage, the backup conditions in section 6, export, deletion, and (from Phase 3) AI processing.
- **Target audience:** proposed **13+** (or 18+) to stay outside Google Play's Families programme requirements. To be confirmed at Milestone 13.
- **New developer accounts:** new personal Google Play accounts must currently run a closed test with a minimum number of testers before production access. Plan for this at Milestone 13. Google's requirements for sideloaded apps and developer verification are being rolled out by region, so we will check whether they affect APK testing in Nigeria at that point.

### 7.4 Content rights across markets
- **Bible translations:**
  - The WEB and BSB public-domain dedications apply worldwide.
  - Milestone 5 will record the exact source files, versions, checksums and any naming or attribution conditions in `docs/LICENSES.md`. For example, the WEB's name is a trademark and must not be used for a modified text.
  - The KJV is deferred everywhere until its rights are confirmed (Crown rights apply in the UK).
- **Hymns:** copyright terms differ by country (for example, life + 70 years under Nigeria's Copyright Act 2022). Only hymns whose authors **and translators** died more than 100 years ago are used, so they are public domain in every target market. Sources are recorded in `docs/LICENSES.md`.

---

## 8. Technical architecture

| Concern | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Pattern | MVVM with unidirectional data flow (ViewModels expose `StateFlow`) |
| Dependency injection | Hilt |
| Database | Room, with migration tests from the first schema |
| Preferences | DataStore |
| Bible text | Read-only SQLite asset accessed through Room |
| Time | `java.time` with an injected `Clock` and `ZoneId` provider |
| Cloud | Custom Compose Canvas, with Lottie only for small flourishes |
| Sensors | Game rotation vector → accelerometer → static |
| Reminders | AlarmManager (exact where permitted, otherwise a ±10 min window); WorkManager only for deferrable jobs |
| Backup | Custom `BackupAgent` + `dataExtractionRules` (section 6) |
| Text-to-speech | Android `TextToSpeech` |
| Backend | **None in Phases 1–2.** Phase 3: a server-side AI proxy (Supabase Edge Functions is the provisional choice; to be confirmed before Milestone 12). |
| CI | GitHub Actions: build, unit tests, lint, debug APK artifact |

### 8.1 Layers
```
 UI (Compose screens)  ── what you see
   ↓ observes state / sends user actions
 ViewModels            ── decide what to show, hold screen state
   ↓ calls
 Domain (pure Kotlin)  ── the rules: CloudEngine, PrayerDayCalculator, availability, SessionRules
   ↓ uses interfaces
 Data (Room, DataStore, Bible DB, content files; AI client from Phase 3)
 Platform (Alarms, Notifications, Sensors, TTS, Backup)
```
The domain layer has no Android code. The cloud maths, day reset and session rules are therefore tested in seconds with simulated clocks and time zones (section 3.4).

### 8.2 Advantages and disadvantages
| Choice | Advantages | Disadvantages / mitigation |
|---|---|---|
| Native Kotlin / Compose | Best reliability for sensors, alarms and notifications; best animation performance | Android only. iOS would be separate work later. |
| Canvas rather than Lottie for the cloud | Exact, continuously changing water level; parallax | More engineering. The debug level slider speeds up design review. |
| Local-first, no network in Phases 1–2 | Privacy by design, works without data, no running costs or outages | No sync between devices until Phase 4. Encrypted export covers moving data manually. |
| Supabase for Phase 3 (provisional) | Postgres, Edge Functions, row-level security | Smaller ecosystem than Firebase. To be reconfirmed before Milestone 12. |
| Bundled Bible database | No risk of fabricated text; offline; instant | Larger download (about 4–5 MB per translation) |
| Hilt | Standard; less wiring code | Slight build-time cost |
| Few Gradle modules | Domain isolated and easy to test | Slightly more build configuration |

### 8.3 Typography: Poppins only (rule R21)
- **Fonts:** the five Poppins weights live in `core/designsystem/src/main/res/font/` and are bundled in the APK. Licence (SIL OFL 1.1) and checksums: `docs/LICENSES.md`.
- **Compose:** `PoppinsFontFamily` and `PrayerHelperTypography` (all 15 Material 3 text styles set to Poppins) are provided by `PrayerHelperTheme`, which also sets the default text style. Any `Text` or Material component inside the theme uses Poppins automatically.
  - Weights: display Light, headlines Medium, title-large SemiBold, other titles Medium, body Regular, labels Medium, and Bold for emphasis.
- **Android views:** the window theme sets `android:fontFamily="@font/poppins"`, so any text Android draws inside the app's windows also uses Poppins.
- **Enforcement:**
  - `scripts/check-typography.sh` (run in CI) fails the build if code or XML references any other typeface, or if any font file other than the five Poppins weights is added.
  - Unit tests check that all 15 styles use Poppins with bundled weights.
  - UI tests check that every piece of text on every tab is actually laid out in Poppins.
- **Limits outside the app's control:** the app name under the launcher icon, Android's own permission dialogs, the system notification shade and the system status bar are drawn by Android itself in the phone's font. App-controlled notification content will be reviewed in Milestone 7 to use Poppins wherever Android allows.

### 8.4 Core data model (Room, as built in Milestone 2)
Database `prayerhelper.db`, schema version 1, exported to `core/database/schemas/` and checked by a migration test.

| Table | Holds | Integrity rules |
|---|---|---|
| `prayer_point` | Request, theme, journey start day, status (ACTIVE/ANSWERED/CLOSED), answered/closed times, closing note | `active_slot` is 1 only for the active row, with a UNIQUE index, so the database itself refuses a second active prayer point (R1) |
| `testimony` | What was prayed for, what happened, date answered, remembrance | One per prayer point; deleted with it |
| `journal_entry` | Reflection text, optional session it belongs to | Must reference a real prayer point; deleted with it |
| `completed_session` | Prayer day, session type, started/completed times, prayer point | UNIQUE (prayer day, session): never credited twice (R11). Kept if a journey is deleted (no personal text) |
| `session_progress` | Unfinished session: stage reached, stillness time, repeat flag | One per (prayer day, session); saved after every stage |
| `fill_event` | Cloud fills (time, level, empty time, prayer day, completion) | The only source of the water level |
| `schedule_version` | Reminder times and day start, with the time each took effect | Append-only history (rule 4) |
| `missed_session` | "Not prayed" records, written once each prayer day has fully ended (after the 04:00 grace) | One per (prayer day, session) |
| `user_profile` | Optional first name | Single row |
| `app_meta` | Internal bookkeeping (last closed prayer day) | — |

- **Storage formats:** instants are stored as UTC milliseconds, prayer days as ISO dates, local times as ISO times.
- **The cloud is daily engagement:** completions and fills belong to the user's prayer days, not to one journey (rule R5). Each completion still records which journey was active.
- **Repositories** (`core:data`): `PrayerDayRepository`, `PrayerPointRepository`, `JournalRepository`, `ProfileRepository`, `SettingsRepository` (DataStore), `DatabaseHealth`, `BackupStatusStore`.
- **Atomicity:** every rules operation runs as one database transaction behind a lock: load records, apply `PrayerTracker`, save only the changes.
- **Integrity safeguards:**
  - No destructive migration fallback. A database written by a newer app version is refused, never wiped.
  - A corrupted file is copied to `no_backup/database-recovery/` before Android replaces it.
  - Start-up runs `PRAGMA quick_check`, a foreign-key check and the one-active check.
- **Settings (DataStore, Group B):** reminder style, snooze, timers, translation, motion, reduced motion, text size, the backup switch, onboarding state, and the schedule copy. A damaged settings file falls back to defaults.

---

## 9. Requirements by phase (approved)

| Phase | Contents | Network | Backend |
|---|---|---|---|
| **1 — Core** | Onboarding, single prayer point, Home with the cloud, filling and depletion, three guided sessions, curated Scripture, praise and thanksgiving content, stillness timer, personal prayer with a reflection box, completion tracking, **basic Gentle reminders** | None | None |
| **2 — Engagement** | Persistent reminders (becomes the default), journey duration and milestones, answered prayer and testimony, closed journeys, history, gyroscope parallax, Journal screen, encrypted export, backup agent status screen, app lock, Do Not Disturb option, ambient sound | None | None |
| **3 — Intelligent** | AI prayers and prompts, AI selection from the approved Scripture list, consent | Yes, opt-in | AI proxy |
| **4 — Future** | Optional accounts, encrypted cloud backup, more translations (licensed), languages, audio | Yes | Yes |

---

## 10. Screen map

| # | Screen | Key elements |
|---|---|---|
| 1 | Splash | Sky gradient and app mark; routes to onboarding or Home |
| 2 | Onboarding | Ecclesiastes 11:3; one prayer point; three sessions and 60/25/15 (routine, not faith); privacy summary including backup; optional name and translation |
| 3 | Prayer point creation | Guidance, examples, text up to 500 characters, theme chips |
| 4 | Schedule & permissions | Opening and reminder times (defaults per R7 / R8), reminder style, plain-language permission explanations, battery tips for the user's phone brand |
| 5 | Home | Cloud with water and placeholder figure, percentage with accessible description, prayer request, session statuses (Completed / Open / Upcoming at time / Not prayed), next session, Begin prayer, daily verse |
| 6 | Prayer hub | Today's sessions, resume, start any open session |
| 7–12 | Session stages | Opening prayer · Scripture · Praise · Stillness (required timer) · Personal prayer (request shown, optional timer, optional reflection, "I'm ready to continue") · Thanksgiving & closing ("Amen" earns the contribution). Every stage has a clear continue action and no waiting periods. |
| 13 | Session complete | The cloud fills to its new level and the next session is shown |
| 14 | Journey | Request, Day N, milestones, sessions this week, 30-day dot calendar, Answered / Close |
| 15 | Testimony | Guided fields, saved privately |
| 16 | Close journey | Optional note |
| 17–18 | History list and detail | Answered and Closed badges, testimony, delete |
| 19 | Journal (Phase 2) | Browse, edit and delete reflections |
| 20 | Settings | Schedule · Reminders · Timers · Translation · Audio & TTS · Motion & reduced motion · Text size · Privacy & Backup · Export / Import / Delete data · Advanced (day boundary) · About & licences |

The full-screen alarm screen is **deferred** (D15). Bottom navigation: Home · Prayer · Journey · History · Settings.

---

## 11. Development roadmap

Every milestone produces a debug APK from GitHub Actions and a test report. A milestone is reported as done only after its tests pass and its behaviour has been checked. Anything that could not be checked automatically or on an emulator is listed explicitly.

### Phase 1 — Core (no network, no backend, no AI)

**M0 — Project foundation and first installable APK** *(scope in section 14)*

**M1 — Domain core, plus Poppins typography (R21)**
- **Build:** Cloud Engine, Prayer Day calculator, availability, completion rules and schedule-change rules, as pure Kotlin. The Poppins-only typography system is also built in this milestone.
- **Acceptance:** test cases CE-01 to CE-40 implemented and passing (including the P1 grace period in CE-20).
- **You test:** read the CI test report, where each test is named as an English sentence.

**M2 — Data layer**
- **Build:** Room schema, repositories, DataStore, the single-active constraint, the `BackupAgent` with section 6 rules, migration tests.
- **Acceptance:** DB tests pass; a second active prayer point is rejected; backup rules verified with `bmgr` on API 26, 27, 28 and 34 emulators (26 added as the minimum supported version).

**M3 — Onboarding, prayer point, basic Home** *(done: also the R22 YouTube section; the "Coming soon" labels replace milestone numbers in the UI)*
- **Build:** screens 1–5 with a simple cloud placeholder.
- **Acceptance:** fresh install → onboarding → Home shows the request and 0%. Data survives force-closing the app.

**M4 — Cloud renderer** *(done: Canvas sky with drifting clouds, main cloud with water and wave, four states, rain, reduced motion including the phone's "remove animations", low-RAM mode, TalkBack description, test-build preview slider, placeholder figure (D22). Frame timing not yet measured on a device. Design review **approved** by the product owner on 19 November 2026, with the owner-supplied Jesus carrying a sheep figure.)*
- **Build:** the Canvas cloud, all four visual states, rain, reduced motion, low-RAM mode, TalkBack description, and a debug slider for previewing levels.
- **Acceptance:** smooth on a mid-range emulator and acceptable on a low-end profile. **Design review with you.**

**M5 — Bible database and launch content library** *(done: WEB and BSB in a read-only database in the no-backup folder; library of 141 passages (12 per theme plus 45 general), 25 praise and 12 thanksgiving Psalms, 23 hymns, 74 original prayers and prompts; rotation-based selection engine with no stored history; review document `docs/content/CONTENT_REVIEW.md`. 23 traditional hymns added to the praise stage alongside the Psalms (see `docs/LICENSES.md`). Opening prayers: 2 per theme shared by all sessions, plus 3 per session for every theme. Awaiting content review.)*
- **Build:** WEB and BSB imported from verified sources (`docs/LICENSES.md`, checksums), the selection engine, and the launch library.
- **Launch library target** (D9 amended):
  - About 12 passages per theme, plus a general pool of about 40.
  - 2 opening prayers per session type per theme.
  - 3 closing prayers, 3 meditation introductions and 3 personal-prayer prompts per session type, shared across themes.
  - About 20 Psalms or hymns for praise and 12 for thanksgiving.
  - Roughly 150–200 items in all.
- **Acceptance:** every reference resolves in both translations; repeat avoidance verified in a simulated 90-day run.
- **You review:** a content review document.

**M6 — Guided session** *(done: Prayer tab hub, six-stage session, required stillness timer with pause, optional personal-prayer timer, reflection saved to the journal, saved progress and resume, award at thanksgiving with the cloud filling, read aloud with the phone's voice, test-build "Short timers" switch in Settings. CE-21 to CE-23 run in the app code with real stored data. Not yet tried on a phone.)*
- **Build:** six stages, the required stillness timer, resuming after the app is killed, the reflection box, awarding at thanksgiving, completion animation, TTS.
- **Acceptance:** CE-21 to CE-23 work in the real app; a debug "short timers" toggle makes quick testing possible.

**M7 — Basic reminders (Gentle style)** *(done: one "Prayer reminders" channel; the next reminder is kept as one alarm and set again after each one, after a session, when the request or schedule changes, at app start, and after a restart, app update, clock change, time-zone change or change of exact-alarm permission; exact alarms where allowed, otherwise within a ten-minute window after the time; no reminder for a session already prayed or in progress; Home card explains the notification permission, exact timing and battery use, and disappears once everything is set; test builds have a "Send a test reminder" button. Verified in automated tests; not yet tried on a real phone. Notification text uses Android's own font; Poppins cannot be applied to system notifications.)*
- **Build:** notification channels, permission explanation, exact alarms with an inexact fallback, rescheduling after reboot, time change and time-zone change, skipping completed sessions.
- **Acceptance:** reminders arrive with the app closed and after a restart. Tested on an emulator and on your phone.

### Phase 2 — Engagement (still no network)
- **M8 — Journey, Answered, Closed, History** (R3, R4, D19, D20). *(Done: Journey tab with the request, Day N, gentle milestone messages at Days 7, 30, 60 and 100, sessions this week and the 30-day dot calendar with no streaks; Answered with a testimony form; Closed with an optional note; History list and detail with Answered and Closed badges and delete. Tested in the running app and in the rules tests.)*
- **M9 — Persistent reminders** *(done, see below)*, then made the default: re-alerts every 10 min up to 3 times, Snooze, Reschedule (today), Dismiss for today, a follow-up for unfinished sessions, and an off switch. Tested on Android 12, 13, 14 and 15. *The full-screen Alarm style remains deferred pending a separate eligibility check.* **M9 status:** Persistent is now the default style; re-alerts come back up to three times, ten minutes apart; the notification has Snooze (10, 15 or 30 minutes), Later today (a time picker) and Dismiss for today; a session left unfinished gets one follow-up 30 minutes later; Settings has a Reminders card with the off switch, the style and the snooze length. Verified in automated tests; not yet tried on real phones (Android 12 to 15 testing is left to the product owner).
- **M10 — Motion parallax**, with the art layer ready for commissioned artwork. *(Done: the sky clouds, the cloud with its water and figure, and any listed artwork layers shift by depth as the phone tilts, using the game rotation vector, then the accelerometer, then staying still. Off with Reduce motion, the phone's "Remove animations", entry-level phones, or the Tilt effect switch. Settings has a Motion card with both switches. Commissioned artwork is added as described in `docs/ART_LAYERS.md`. Frame timing and the feel of the tilt are not yet checked on a phone.)*
- **M11 — Settings complete, Journal screen, encrypted export and import, backup status screen, app lock, Do Not Disturb option, ambient sound, accessibility pass.** *(Done. Settings: prayer times and the day start, reminders, timers, translation, sound, motion, text size, privacy and backup, about and licences. Journal: browse, edit and delete. Export and import: AES-256-GCM with a key from the passphrase by PBKDF2-HMAC-SHA256 (600,000 rounds; the plan's fallback to Argon2id, which would need a new library), saved through Android's file picker; import asks first and replaces everything; Delete all my data. App lock: the phone's own screen lock, asked when the app opens and again after 30 seconds away (no separate code and no keys stored; the plan's Keystore design is not needed for this). Do Not Disturb during a session is optional and needs the user's permission. Ambient sound is self-produced. Text size multiplies the phone's own font size. Switches are single TalkBack controls with at least 48dp touch areas. Not yet tried on a phone: the file picker, the unlock screen and the ambient sound have not been heard or seen.)*

### Phase 3 — Intelligent features
- **M12 — AI proxy and content** (D12, D13). Includes the legal review (section 7.3) and a CI check that no API key is present in the APK. *(Built and tested, not deployed and not switched on: the app side of the optional AI features, a provider-neutral reference proxy, the consent screen, labels, safety filters and CI checks. See `docs/AI_PROXY.md`. The legal review is **not done**: `docs/LEGAL_REVIEW_AI.md` is the brief for counsel and a release gate. The host, provider and key are for the owner to choose. A normal build keeps no INTERNET permission; the AI edition is built only with `-PaiProxyUrl`.)*

### Release
- **M13 — Release readiness** *(preparation done; publishing is blocked on items only the owner can complete: see `docs/release/RELEASE_CHECKLIST.md`. Built: signed-release configuration read from the environment, a manual signed-release workflow, a CI check of the unsigned release bundle, the privacy policy, the Data safety answers, the store listing and the release checklist.)* privacy policy, Data safety answers, target audience, signing (release keys never stored in the repository), closed testing track with testers, and a device matrix that includes a Tecno, Infinix or itel phone. The release can follow Phase 1 or Phase 2; that is your call nearer the time.

---

## 12. Project structure

```
prayerhelper/
├── app/                    # Entry point, navigation, DI, manifest, receivers, BackupAgent
├── core/
│   ├── domain/             # Pure Kotlin: CloudEngine, PrayerDay, availability, rules (M1)
│   ├── data/ database/ datastore/
│   ├── content/            # Bible DB access, launch library, selection engine
│   ├── notifications/      # Channels, AlarmScheduler, receivers
│   ├── sensors/
│   └── designsystem/       # Theme, typography, colours, components
├── feature/                # onboarding, home (+cloud), session, journey, history, journal, settings
├── content/                # Curated library source files (JSON)
├── tools/                  # Bible DB import, content validator
├── docs/                   # PRD, this plan, LICENSES.md, content review documents
└── .github/workflows/      # CI
```

---

## 13. Technical risks

| Area | Risk | Mitigation |
|---|---|---|
| Exact alarms | Off by default on Android 14+ | Explain and request the permission; fall back to inexact alarms and tell the user |
| Manufacturer battery killers (Tecno, Infinix, itel, Samsung, Xiaomi) | Reminders dropped | Brand-specific guidance, rescheduling on every app start, real-device testing |
| Reminder persistence | Notifications are dismissible on Android 14+; full-screen alarms are restricted | Gentle and Persistent styles only; full-screen alarm deferred |
| Time | Reboots, daylight saving, travel | Instants plus local rules; CE-30 to CE-35 |
| Sensors | Missing hardware, jitter, battery | Fallbacks, smoothing, unregister when hidden |
| Animation on low-end phones | Dropped frames, battery drain | Low-RAM mode, particle caps, no per-frame allocation, pause when hidden |
| Backup | Unencrypted copies of sensitive data | Section 6 conditional agent, emulator verification, status shown to the user |
| Privacy law | Religious data is sensitive in Nigeria, the EU and the UK | On-device only in Phases 1–2; legal review before Phase 3 |
| Copyright | Translations, hymns, art | Verified public-domain sources and `docs/LICENSES.md`; commissioned art |
| AI (Phase 3) | Fabrication, cost, prompt injection | Approved-list Scripture, filters, caching, curated fallback, rate limits |
| Testing limits | Some behaviour can only be confirmed on real hardware | Each milestone report says what was verified where |

---

## 14. Milestone 0 — exact scope

**Included**
1. Android Gradle project (Kotlin DSL, version catalogue). Gradle modules `app`, `core:domain` (pure Kotlin) and `core:designsystem`.
2. minSdk 26. compileSdk and targetSdk set to the level Google Play currently requires.
3. Single activity with Jetpack Compose, Material 3, Hilt and Navigation Compose.
4. A **five-tab shell** (Home · Prayer · Journey · History · Settings). Each tab shows a calm placeholder with the sky palette and a "Coming in Milestone N" note.
5. Splash screen API, a placeholder app icon (simple cloud), the app name "Prayer Helper", and portrait orientation (P4).
6. **No INTERNET permission, no Firebase, no Supabase, no analytics, no AI.**
7. Backup **disabled** until the Milestone 2 agent exists (`allowBackup=false`).
8. All user-facing text in `strings.xml`, English, ready for localisation.
9. A placeholder unit test in `core:domain` and a Compose smoke test, so CI exercises the test pipeline.
10. **GitHub Actions workflow:** on every push to the working branch it builds the debug APK, runs unit tests and lint, and uploads `PrayerHelper-debug.apk` as a downloadable artifact.
11. A **shared debug signing key** committed to the repository. A debug key is not secret, and sharing it lets each new test APK install over the previous one. Release keys are never committed.
12. README: how to download the APK from GitHub Actions and install it on an Android phone.

**Not included:** database, cloud engine, cloud animation, sessions, reminders, content.

**Acceptance criteria**
- CI run is green (build, tests, lint).
- The APK installs on Android 8.0+ and opens to Home without crashing.
- All five tabs navigate. The back button behaves correctly.
- The app's permissions list shows **no network access**.

**How you test:** open the repository's *Actions* tab → latest run → download the artifact → install the APK on your phone (allowing installation from your browser or file manager) → open the app and tap through the tabs.

---

## 15. Confirmed points (approved 18 November 2026)

| ID | Decision |
|---|---|
| P1 | A session **started before 03:00** can be completed **by 04:00** and is credited to the previous prayer day. A session started **at or after 03:00** belongs to the new prayer day. A session started before 03:00 but completed **after 04:00** gets **no credit for the previous day**. |
| P2 | Changing the morning reminder also changes the morning opening time. Afternoon and evening open **30 minutes before** their reminder times. |
| P3 | Stillness timer range: **1–30 minutes**. |
| P4 | **Portrait only** in version 1. |
| P5 | Permanent application ID: **`app.prayerhelper.android`**. |

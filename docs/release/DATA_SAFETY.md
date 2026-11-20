# Google Play Data safety and declarations: answers for the standard edition

These are the answers to enter in Play Console for **version 1, the standard edition** (no AI, no network
permission, no ads). They are prepared from what the code does, **not yet confirmed against Play Console's current
wording**: read each question as you enter it. Nothing here claims a legal review. If a question is ambiguous, prefer
the more cautious answer and ask counsel.

## Data safety form

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | Nothing is sent off the phone by the app. There is no INTERNET permission (checked in CI on every build). |
| Is all of the user data collected by your app encrypted in transit? | Not applicable | No data is collected or transmitted. |
| Do you provide a way for users to request that their data is deleted? | Not applicable (nothing is collected); in-app deletion exists | **Settings > Privacy and backup > Delete all my data**. No account exists. |
| Data types (personal info, health, location, messages, photos, audio, files, contacts, app activity, web history, device IDs...) | None collected, none shared | Prayer requests, testimonies, journal entries and the optional first name stay in the app's private storage. |
| Independent security review | No | |

**About Android backup.** Prayer Helper participates in Android's device backup, limited to **end-to-end encrypted
or device-to-device backups** for prayer data (settings are always eligible). Google's guidance has treated data
only ever stored by the user's own backup service as not "collected" by the developer, but the plan flagged that this
must be **confirmed against Google's current definitions at submission**. If Play Console asks about it, the accurate
description is: "Backup is performed by the Android system; prayer data is included only when end-to-end encrypted or
transferred directly between the user's own devices; the developer never receives it."

## Data safety must stay true
Answer **No** only for builds without `-PaiProxyUrl`. The optional AI edition would send the prayer theme and,
with consent, the prayer-request text to a server; it would need **different** answers (data shared with a processor,
user-provided content, off by default and optional) and a legal review first (`docs/LEGAL_REVIEW_AI.md`). It is not
part of this release.

## App content declarations

| Declaration | Answer |
|---|---|
| Contains ads | **No** (planned future banner ads in non-prayer areas are not implemented) |
| App access (is login needed?) | All features are available without login or special access |
| Target audience and content | **13 and over** (proposed in the plan; confirm). Not designed for children, so no Families policy |
| Content rating (IARC questionnaire) | Religious content (Christian prayer and Scripture). No violence, sexual content, gambling, user-generated content shared with others, or location sharing. Expect a low rating; answer the questionnaire honestly |
| Government app / News app / Health or medical app / Financial features | **No** to all |
| Generative AI content | The standard edition has **no generative AI** |
| User-generated content | None shared. Journal entries are private |
| Data deletion for accounts | Not applicable: no accounts |
| Privacy policy URL | Required: the published `PRIVACY_POLICY.md` (see checklist) |

## Permission declarations
| Permission | Used for | Notes |
|---|---|---|
| POST_NOTIFICATIONS | Prayer reminders | Requested in context, with an explanation card |
| SCHEDULE_EXACT_ALARM | Reminders at the user's chosen times | User-revocable; the app falls back to a 10-minute window if refused. Core functionality is reminders |
| RECEIVE_BOOT_COMPLETED | Re-set reminders after restart | |
| ACCESS_NOTIFICATION_POLICY | Optional Do Not Disturb during a session | The user must grant it in Android settings; off by default |
| (No INTERNET, location, contacts, camera, microphone, storage, advertising ID permissions) | | |

The merged APK also contains the AndroidX-generated `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, an internal app permission.

## Third-party content to disclose in the listing
- Poppins typeface: SIL Open Font License 1.1.
- World English Bible and Berean Standard Bible: public domain. The listing and About screen name them accurately and do not
  alter their names. See `docs/LICENSES.md`.
- Hymns: traditional, public domain.
- Artwork of Jesus carrying a sheep: **rights to be confirmed before release** (a release blocker).

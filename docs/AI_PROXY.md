# The optional AI features and the AI proxy (Milestone 12)

**Status:** built and tested, **not deployed and not switched on.** A normal Prayer Helper build contains no AI
network access and no INTERNET permission. Nothing described here runs until the owner chooses a host, supplies a
provider key to the server, completes the legal review (`docs/LEGAL_REVIEW_AI.md`) and builds the AI edition.

## The rules, and where each is enforced

| Rule | Enforced by |
|---|---|
| AI is off by default | `UserSettings.aiMode` defaults to `OFF`. The AI settings card only appears in the AI edition and turning it on needs an explicit "Allow" after a plain-language disclosure. Tests: `AiFeaturesTest`. |
| Explicit consent before request text is sent | Two modes: **Theme only** and **Theme and request**. `AiRequest.forMode` includes the request text only in the second. Tests: `AiTest`, `AiFeaturesTest`. |
| Journal, testimonies, reflections and name are never sent | `AiRequest` has no field that could hold them, and `AiSessionService` is never given them. A test writes secret words in all of them and checks none is sent. The proxy also drops unknown fields. |
| Bible text is never generated or rewritten by AI | The AI returns only a passage **id**. The app looks the id up in its own approved library and reads the words from the bundled Bible database. Text the AI writes is never used as Scripture. |
| Scripture selection uses only the approved Bible database | The request lists 12 or fewer approved passages (id and reference only). An answer with any other id is thrown away, on the server and again on the phone. |
| AI prayers and prompts are clearly labelled | "AI-generated prayer" and "AI-generated question" labels, a note on AI-chosen passages, and a disclaimer line. Tests check the labels' state. |
| No keys or secrets in the app | The provider key lives only in the server's environment (`AI_API_KEY`). The app holds only the proxy's web address. CI runs `scripts/check-no-secrets.py` on the built APK and the source tree. |
| Core prayer works offline without AI | AI never blocks a session. Curated content shows first; AI content replaces a part only if it arrives before that part is shown, within 6 seconds. Failures and rejected answers change nothing. |
| No network in a normal build | The INTERNET permission is added only when building with `-PaiProxyUrl=https://...`. CI checks both manifests (`scripts/check-ai-manifest.sh`). |

## The contract

`POST https://<proxy>/ai`, `Content-Type: application/json`:

```json
{
  "v": 1,
  "installId": "random UUID made on the phone (identifies no person)",
  "theme": "HEALING_AND_HEALTH",
  "session": "MORNING",
  "appVersion": "0.13.0-m12",
  "requestText": "optional: only in 'Theme and request' mode",
  "candidates": [ { "id": "p012", "ref": "MAT 6:25-34" } ]
}
```

Answer `200`:

```json
{ "scriptureId": "p012", "prayer": "…at most 700 characters…", "prompt": "…at most 300 characters…" }
```

Any other status means "not available" and the phone uses the curated content. The phone rejects an answer that
contains a Bible reference, a long quotation, a link, markup or a promise of a result (`AiOutputFilter`).

## Reference server

`server/ai-proxy/` is a dependency-free Node 18+ implementation of the contract (`handler.js`, `server.js`) with tests
(`node --test server/ai-proxy/handler.test.js`, run in CI). It validates and trims the request, builds a prompt that
treats the person's words as the subject of prayer and never as instructions, calls an OpenAI-compatible chat endpoint
with the server-side key, checks the answer again, and rate-limits per install and overall. It logs and stores nothing.

**Decisions left to the owner** (nothing was created or deployed on their behalf):
1. Where to host the proxy (the plan's provisional choice was Supabase Edge Functions; the reference server runs anywhere).
2. Which AI provider and model, and its terms for data processing and retention.
3. The legal review and the Play Data safety answers before the AI edition is released.

## Building the AI edition

```
./gradlew assembleDebug -PaiProxyUrl=https://your-proxy.example/ai
```
The address must start with `https://`. Without it the build is the normal, network-free app.

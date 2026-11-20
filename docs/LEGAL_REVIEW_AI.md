# Legal review brief: optional AI features (plan section 7.3)

**This is a briefing for a qualified lawyer. It is not legal advice, and the review has NOT been done.**
The AI edition must not be released until it has been, and the answers below are confirmed or corrected.

## What the feature does
- Off by default. The user opts in, choosing **Theme only** or **Theme and request**, after a disclosure screen.
- Data sent, per session at most once, over HTTPS to the operator's own proxy, which forwards it to an AI provider:
  a random install number, the prayer theme (for example "Healing and health"), the session type, the app version,
  a list of approved Scripture references (public text), and **only in the second mode**, the words of the user's
  current prayer request.
- Never sent: journal entries, testimonies, reflections, name, device identifiers, location, contacts, any account.
- Returned: a short prayer and question (labelled as AI-generated) and the id of one approved passage.
- The proxy logs and stores no request or answer text. It keeps only short-lived counters for rate limiting.
- Prayer data otherwise stays on the device. There is no account.

## Why it needs review
Prayer requests reveal religious belief and may reveal health, family or other sensitive facts. Religious belief is
special-category or sensitive personal data under the Nigeria Data Protection Act 2023, EU/UK GDPR, South Africa's POPIA
and Kenya's Data Protection Act, among others.

## Questions for counsel
1. **Consent:** is the disclosure screen (see `ai_consent_*` strings) specific, informed, unambiguous and freely given for
   each market? Is withdrawal as easy as giving it (the Off option)? Is a separate parental or age gate needed (target 13+)?
2. **Lawful basis and special-category data:** is explicit consent sufficient for "Theme and request" mode? Is "Theme only"
   still personal data?
3. **Cross-border transfer:** what mechanism is needed to send data from Nigeria and other markets to the proxy host and the
   AI provider (adequacy, standard contractual clauses, NDPC requirements)?
4. **Processor terms:** what data processing agreement, no-training and zero or short retention terms must the AI provider
   and the proxy host sign? Which provider settings must be switched off (training, abuse-monitoring retention)?
5. **Retention:** is "no storage by the operator" accurate for the chosen host's own logs (IP addresses in gateway logs)?
6. **DPIA:** complete a data protection impact assessment (outline below).
7. **Notices:** privacy policy wording (on-device storage, backup conditions, export, deletion, AI processing), Google Play
   Data safety answers for the AI edition, and any in-app notice.
8. **Content liability:** are the labels, the disclaimer and the output filter (no quoted Scripture, no promises of results,
   no claims to speak for God) adequate for prayer content?
9. **Children:** confirm the audience statement and whether AI should be hidden for under-18s.

## DPIA outline (to be completed)
- **Purpose and necessity:** optional personalisation of prayers. The app is fully usable without it.
- **Data and flows:** as above, phone to proxy to provider, request/answer only, no profile or identifier beyond a random install number.
- **Risks:** disclosure of sensitive requests in transit or at the provider; provider retention or training use; re-identification
  from request text; harmful or doctrinally unsound output; prompt injection through request text.
- **Mitigations built in:** opt-in with two levels; no private writing ever sent; HTTPS only; no keys in the app; server-side
  rate limits; output filters on the server and the phone; approved-list Scripture; labels; curated fallback; off at any time.
- **Residual risk and sign-off:** to be recorded by the owner and counsel.

## Release gate
Do not build or publish with `-PaiProxyUrl` until: this review is done, the provider and host agreements are signed, the privacy
policy and Data safety answers are updated, and the owner has tested the proxy end to end.

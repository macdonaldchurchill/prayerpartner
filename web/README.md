# Prayer Partner, web app

Pray, and your sheep fills with rain. When it is full, it rains, the sheep hops and flowers grow.
"If the clouds be full of rain, they empty themselves upon the earth." Ecclesiastes 11:3 (KJV)

Everything lives on GitHub. The app is static files on GitHub Pages. Prayers stay on the phone (IndexedDB).

## Run it

```bash
cd web
npm install
npm run dev      # http://localhost:5173
npm test
npm run build
```

A push to the default branch that touches `web/` publishes the site (`.github/workflows/pages.yml`).

## Rules to keep

1. Each screen fits one phone view with no scrolling. Check 390x844 and 360x640, a tablet upright (600x895) and turned (960x552), and a computer (1440x900).
2. Fills every screen (`src/lib/layout.ts`): one column upright, picture and words side by side when wide. Sizes are in rem, never px, so everything grows together.
3. Square corners (except the day streak and flock badges and the sheep at the top of the flock page, which are circles), Poppins (400 and 500). The brand colour is the blue of the logo, `#012c6f` (`public/logo.svg`). Not yellow. The big cloud is white at all times, even when it rains, and never flat grey.
4. While praying, the painting keeps about a third of the page or more and the words get the rest. `src/lib/fit-text.ts` measures the words, uses as few pages as it can and fills them evenly.
5. Few words on screen.
6. Prayer cannot be skipped. Meditation (3 minutes) must finish before Continue works.
7. No ads, no paywall, and no donation request inside prayer. Sheep are earned, never bought, never taken back.
8. One prayer request at a time. It goes only to our prayer service and Google Gemini, to write the person's prayers, and is not stored there. It is never in a shared picture.
9. Do not add anything that needs a server or a secret key.

## Where things are

| File | What it does |
|---|---|
| `public/art/` | The paintings, split into layers (sky, land, shepherd, sheep, cloud) so they can move and change with the time of day. All follow the one shepherd picture. `name.webp` is a scene with its figures removed; `name-fig.webp` is the figure, so it can breathe and sway. |
| `src/lib/sheep-art.ts` | Water inside the painted sheep, hopping, and what each sheep wears. |
| `src/lib/stage.ts` | Shared motion: rain, sun rays, petals, stars, fireflies. |
| `src/components/scene.tsx` | The shepherd scenes: splash, morning, afternoon, night, scripture, praise, amen, journey. |
| `src/components/sheep-scene.tsx` | The motion: water, rain, splashes, hopping. `home`, `pour` and `still` modes. |
| `src/lib/flock.ts` | The 12 sheep and how each is earned. |
| `src/routes/` | One file per screen. |

People who turn on "reduce motion" on their phone get still pictures.

## Limits of a website

Reminders only work while the app is open. The Android app in [`../mobile`](../mobile) carries these same screens and rings with the app closed. `src/lib/native.ts` is the only link between the two.

## Prayers and voice

- `src/lib/prayer-book.ts` holds every prayer, with the owner's rules for writing them. Each has a title and one exact Bible verse. Verses are from the World English Bible.
- The person's own request is shown but never read aloud. The voice says "This is what I am carrying." and leaves seven quiet seconds for them.
- `public/voice/` holds the recordings (Kokoro voice "Heart", Apache 2.0). No AI runs in the app and listening costs nothing. After changing any words, run `python3 scripts/voice.py <model folder>`; the tests fail if a recording is missing.

## Personal prayers (the heart of the app)

- `server/partner/` takes one person's request and has Gemini write that person's morning, afternoon and night prayers, in the owner's "How to Pray" style. The Gemini key and the style document are settings on the server, never in this public repository.
- Gemini picks Bible references only. The words come from `public/bible/` (World English Bible), so a verse can never be made up.
- `src/lib/partner.ts` asks for the day's prayers and keeps them on the phone. It is switched on by building with `VITE_PARTNER_URL`. Without it the app falls back to the prayer book.

## The flow of a prayer time

The owner's order, from section 6 of `docs/PRD.md`. Do not shorten or reorder it: Opening Prayer, The Word, Praise and Worship, Meditation, Personal Prayer, Thanksgiving, then Amen (the sheep fills and it rains by itself). It lives in `src/lib/liturgy.ts`.

- No prayer, verse, reading or opening may repeat. The phone remembers what was used and the prayer service refuses it.
- While praying, never mention AI, writing or generating. A wait shows a verse and a progress bar. Who handles the words is explained in Settings and in the privacy policy.
- Headings and hymns are centred. Prayers, readings and teachings are justified, and no line holds one word alone.
- Type stays small: 14px words, 16px step names, 20px for a single number. Do not enlarge text to fill a page.
- What can go on by itself does: meditation begins and ends by itself, and after Amen the rain, any new sheep and Home follow with no taps.
- Never tell people how to pray or what to leave out, and never put legal words or privacy links on a prayer screen. Those belong in Settings. "What are you praying for?" stands alone.
- The Word is a full passage with a teaching and encouragement (what is happening, what it says about God, what it means for this request, one thing to think about). Never a lone verse with one line.
- All words read while praying are one size. The painting fills whatever the words leave: no empty space.
- No page titles (Journey, Today, Settings), no labels that say what is already plain ("Prayers", "full today", "No prayer this day").

# Prayer Partner, web app

Pray, and your sheep fills with rain. When it is full, it rains, the sheep hops and flowers grow.
"If the clouds are full of rain, they empty themselves on the earth." Ecclesiastes 11:3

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

1. Each screen fits one phone view with no scrolling. Check 390x844 and 360x640.
2. Square corners, Poppins (400 and 500), cream, gold and ink. Blue is only for the water and what it counts.
3. Few words on screen.
4. Prayer cannot be skipped. Stillness must finish before Continue works.
5. No ads, no paywall, and no donation request inside prayer. Sheep are earned, never bought, never taken back.
6. One prayer request at a time. It never leaves the phone and is never in a shared picture.
7. Do not add anything that needs a server or a secret key.

## Where things are

| File | What it does |
|---|---|
| `src/lib/sheep-art.ts` | Draws the sheep, cloud and flowers in code. The `WATER` colours are here (and `--color-water` in `styles.css`). |
| `src/components/sheep-scene.tsx` | The motion: water, rain, splashes, hopping. `home`, `pour` and `still` modes. |
| `src/lib/flock.ts` | The 12 sheep and how each is earned. |
| `src/routes/` | One file per screen. |
| `scripts/make-icons.py` | Redraws the app icons from the sheep code. |

People who turn on "reduce motion" on their phone get still pictures.

## Limits of a website

Reminders only work while the app is open. Reminders at an exact time with the app closed need the Android app in this repository.

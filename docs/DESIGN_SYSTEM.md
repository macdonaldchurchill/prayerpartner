# Prayer Partner design system

Source of truth: the five-screen reference design supplied by the product owner (Home, My journey, Journey details, Morning prayer, Settings). Cream, sunrise yellow, coral and deep navy; Poppins only.

## Palette (sampled from the reference)
| Token | Hex | Use |
|---|---|---|
| Cream | `#FAF2E9` | screen background (matches the illustrations' own background) |
| Card cream | `#FFFDF8` | cards, tab bar, dialogs |
| Sand / Track | `#EEE6DC` / `#E4DDD2` | request card, progress tracks |
| Ink / Ink soft | `#171717` / `#6B665E` | text: 17.6:1 and 5.4:1 on cream |
| Yellow | `#FDBB2F` | primary action, selected tab, progress (ink on it 11.3:1) |
| Accent text | `#7A5300` | links and labels in the accent colour: 6.3:1 on cream |
| Coral | `#EB5441` | prayer session screen (white only for large text, 3.6:1) |
| Navy | `#23232E` | Journey details header |
Dark appearance follows the phone: navy-black canvas, cream text, the same yellow.
Yellow is never used for small text on cream (1.7:1); text and icons use Ink or Accent text.

## Type
Poppins, three weights only: Light 300 (large numbers), Regular 400 (body), Medium 500 (headings, titles, buttons, labels). No semibold or bold: the files were removed and `scripts/check-typography.sh` fails the build if a heavier weight appears.

## Shape, depth, spacing
Cards 28dp radius, soft shadow, no border. Buttons are pills (56dp minimum). Tab bar: cream card, 28dp, selected tab on a yellow rounded square. 20dp screen margins, 16dp between blocks. Touch targets 48dp or more.

## Illustrations
Five local images in `drawable-nodpi` (WebP), traced to clean flat shapes from the reference artwork: Jesus with the lamb (Home), sheep on the mountain at sunset (My journey), cross at sunset (Journey details), person praying (Morning prayer), lamb on the mountain (Settings). Backgrounds match the screen colours so no picture box shows; the prayer illustration also fades its edges.

## Screens
- **Home**: logo, bell (dot when a session is open), hero, cream arch with the gauge (today's prayer, from the stored records), session dots, request card (edits the request), the open session with an Open button.
- **My journey**: yellow header, one card per journey with real progress (sessions prayed this week out of 21).
- **Journey details**: navy header (Day N, theme, request), weekly ring, last 30 days (faint dots are days before the journey began), Reflections, Answered, Close journey.
- **Morning prayer**: coral screen. One dot per stage, illustration, session title, the stage in a cream card, play button (read aloud), and the cream action pill ("Mark as prayed" on the last stage).
- **Settings**: Prayer times (expands to the three times), Day start, Reminders switch; everything else under "More settings".
- History, Journal, Onboarding, dialogs and the lock screen use the same tokens and components.

## Motion
Unchanged from the shared motion language (`PhMotion`): 140/260/420/700 ms, decelerating, no bounce; tabs fade through, deeper screens drift in, stages drift in, gauge and percent sweep, hero shrinks after the first stage. Reduced motion (the app setting, the phone's remove-animations, or a low-RAM phone) makes everything instant.

## Components (`core/designsystem`, `ui/common`)
`PhCard`, `PhButton`, `PhSecondaryButton`, `PhTextButton`, `PhBadge`, `PhSegmented`, `PhProgressRing`, `PhSkeleton`, `PhEmptyState`, `PhRoundButton`, `PhIcons`; app side: `PartnerLogo`, `ArcGauge`, `cloudSheetPath`, `Dot`, `featherEdges`, `StatusBarIcons`, tab bar in `PrayerHelperApp`.

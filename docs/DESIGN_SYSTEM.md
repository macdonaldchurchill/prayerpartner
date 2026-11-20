# Prayer Helper design system (1.0.0-rc2)

White-dominant, blue primary, silver structure, restrained gold. Poppins only.

## Audit of the previous design (rc1)
- Green primary and tinted sky backdrop on every screen competed with the cloud artwork.
- Mixed Material cards/buttons with inconsistent radii, elevation and press feedback.
- Motion was ad hoc: some screens animated, most snapped; no shared timing or easing.
- Loading and empty states were plain text.
- Settings switches/selected rows relied on colour alone.

## Principles
1. Calm: white canvas, one blue for actions, nothing competes with the cloud.
2. Gold is rare: answered prayers, completed sessions, milestones only.
3. Structure comes from hairline silver borders, not shadows.
4. Motion is slow-in/soft-out, never bouncy, and optional.

## Tokens (`core/designsystem`)
| Token | Light | Use |
|---|---|---|
| Canvas | `#F7F9FC` | screen background |
| Surface | `#FFFFFF` | cards |
| SilverSurface | `#EEF1F5` | secondary buttons, tracks |
| Hairline / Silver | `#E1E6EC` / `#C9D0DA` | borders, dividers |
| Ink / InkSoft | `#0F1B2D` / `#4B5B70` | text |
| FieldOutline / SwitchOff | `#8A96A8` / `#7A879C` | input outlines, switch track (≥3:1 non-text) |
| Blue / BlueDeep / BlueTint | `#2563C9` / `#1B4FA3` / `#E8F0FD` | primary, pressed, selection |
| Gold / GoldTint / GoldText | `#D9B04A` / `#F6E7BE` / `#6B4E0A` | milestones; text uses GoldText |
Dark variants (NightCanvas `#0B1220` etc.) are defined in `Color.kt`.
White on Blue ≈ 5.6:1; Ink on Canvas ≈ 16:1; InkSoft on white ≈ 7:1.

## Type
Poppins only (15 styles, enforced by `scripts/check-typography.sh`). Headlines SemiBold with −0.3sp tracking.

## Shape and spacing
Cards 28dp radius, pills for buttons, 16/20dp gutters, 4dp spacing grid. Touch targets ≥ 48dp (primary button 52dp).

## Components (`Components.kt`)
`PhCard`, `PhButton` (blue pill), `PhSecondaryButton` (silver pill), `PhTextButton`, `PhBadge`, `PhSegmented` (sliding thumb), `PhProgressRing`, `PhSkeleton`, `PhEmptyState`, `PhRoundButton`, `phPress`, `phReveal`. Icons: `PhIcons` vector set.

## Motion (`Motion.kt`)
Durations Quick 140 / Standard 260 / Emphasis 420 / Slow 700 ms. Easing Settle `(0.2,0,0,1)`, Exit `(0.3,0,0.8,0.15)`. No overshoot.
- Tab switches fade through; deeper screens drift in 24dp; back drifts out.
- Session tab bar slides away during a guided session; stages cross-fade with a short drift.
- Lists/cards reveal with a short stagger; presses scale to 0.98.
- Percent counts to its value; stillness timer is a progress ring; completion uses a gold check.

### Reduced motion
`LocalReducedMotion` is true when the in-app setting is on, the phone's remove-animations setting is on, or the device is low-RAM. `phTween` then snaps and transitions become `None`. The cloud artwork and water calculations are unchanged.

## Preserved
Approved illustration, cloud/water engine, prayer-day logic, six-stage flow, content, reminders, export/import, app lock. No new dependencies or permissions.

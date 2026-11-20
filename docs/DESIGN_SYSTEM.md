# Prayer Helper design system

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

## Glass (Milestone 15)
Reference: the Liquid Glass UI Kit image. Borrowed: material, light, depth. Not borrowed: its purple/teal/pink colours.

### How the material is built (`Glass.kt`)
Android has no system glass and there is no backdrop-blur API that works from Android 8, so the glass is composed from layers that run on every supported phone and need no new dependency:
1. soft layered shadow outside the edge (clipped out underneath so the glass stays clear);
2. translucent fill with a faint vertical gradient;
3. top sheen and a bright corner glint;
4. rim that is white where light catches and silver where it falls away.
A light field (pale blue top right, silver lower left, white bloom) is painted once behind every screen (`SkyBackground`) so the glass has light to catch. It is flat gradients: no animation, no blur filter.
Real blur is used where the system offers it: behind dialogs on Android 12+ (window blur-behind 24px, plus a 30% dim).

### Tiers
| Tier | White opacity | Used for |
|---|---|---|
| Content | 90% → 80% | cards |
| Floating | 80% → 66% | tab bar, secondary buttons, round buttons, switch thumb, selected-state chips |
| Scripture | 97% → 93% | Scripture, hymns, session prompts, dialogs: anything long to read |
Ink on the weakest case (Floating over a blue button) is 5.0:1 (InkSoft) and 12.6:1 (Ink); Scripture is 17:1.
Apple's guidance reserves glass for the floating layer; the brief asked for it throughout, so content cards are deliberately the most opaque tier and reading surfaces nearly solid.

### Components
`phGlass` (modifier), `phGloss` (blue primary: lit top, deep base, bright rim, blue glow, press sheen; label stays on the truest blue, 5.7:1), `PhCard(glass = …)`, `PhButton`, `PhSecondaryButton`, `PhRoundButton`, `PhSwitch` (silver track ≥3:1 when off, check in thumb), `PhSegmented`, `PhProgressRing` (frosted track, glow, lit head; turns gold when `complete`), `PhSkeleton` (sheen), `PhAlertDialog`, floating glass tab bar with a soft glow behind the chosen tab.

### Accessibility and performance
- Phone's High contrast text setting: every glass surface becomes solid and flat (`LocalGlassOpaque`).
- Reduced motion: sheens, glow animation, dialog settle and skeleton sheen stop; press feedback is instant.
- Hit targets unchanged (≥48dp). Text and state never depend on glass or colour alone.
- Cost: a handful of draw calls per surface; no RenderEffect, no offscreen layers.
- Haptics (only where the phone's touch feedback is on): tab change and segmented choice (segment tick), switches (on/off), session completion (confirm).
- Content ends above the floating bar (it does not scroll under it) so scrolling and TalkBack focus never leave an item under the glass.

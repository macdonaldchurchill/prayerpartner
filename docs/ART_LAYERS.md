# Art layers: adding commissioned artwork

The cloud scene is built from layers that move by different amounts as the phone is tilted (Milestone 10).
The nearer a layer, the more it moves.

| Layer | Depth | Notes |
|---|---|---|
| Drifting sky clouds | 0.25 | Drawn in code |
| Artwork behind the cloud | your choice (0 to 1) | Listed in `CloudArt.layers` with `inFront = false` |
| The cloud, its water, the rain and the figure | 0.6 | Move together so the figure always stands on the cloud |
| Artwork in front of the cloud | your choice (0 to 1) | Listed in `CloudArt.layers` with `inFront = true` |

## Adding a picture

1. Put the image in `app/src/main/res/drawable-nodpi/` (WebP or PNG, lower-case name, for example `art_hills.webp`).
   Make it the same shape as the cloud area (9 wide by 10 tall) so it fills it without stretching.
2. Add a line to `CloudArt.layers` in `app/src/main/java/app/prayerhelper/android/ui/cloud/ParallaxMath.kt`:
   `ArtLayer(R.drawable.art_hills, depth = 0.1f)`. Use a small depth for far-away scenery and a larger one for things close to you.
3. Record the artist, the licence and any changes in `docs/LICENSES.md` before release.

Nothing else is needed. The layer follows the same rules as the rest of the scene:
it does not move when **Reduce motion** is on, when the phone's "Remove animations" setting is on,
on entry-level phones, or when the **Tilt effect** switch is off.

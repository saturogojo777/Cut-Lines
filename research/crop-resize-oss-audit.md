# Phase 4 OSS Audit — Crop & Resize (Media3 `Crop` + `Presentation` @ 1.11.1)

Pinned sources (Apache-2.0, `androidx/media` @ `1.11.1`, inspected via GitHub):
`libraries/effect/.../Crop.java`, `libraries/effect/.../Presentation.java`,
`CropPixelTest` golden PNGs (`libraries/test_data/.../electrical_colors/`),
issues #2842, #2143; Phase 3 audit findings carried over (#2466, TransformerUtil).
No third-party crop library is used (Media3 only); GPL code was not copied —
none was needed.

## 1. `Crop` semantics — NDC, y-up, and a constructor-order trap

`Crop(float left, float right, float bottom, float top)` — note the parameter
order (**left, right, bottom, top**), unusual and easy to get wrong.
Coordinates are NDC: the input frame spans −1..1 on both axes. A full-frame
no-op is `Crop(-1, 1, -1, 1)`; values beyond ±1 enlarge (black fill).

**Y orientation (verified against golden pixels, not docs):**
`CropPixelTest` crops the sample frame `original.png` with
`Crop(-0.9, 0.1, -1, 0.5)` → `crop_smaller.png`. In the golden output the
shirt/collar (image bottom) is present and the top ~25% (ceiling) is excluded,
i.e. **NDC y = −1 is the image bottom, +1 is the image top** (standard GL
y-up). Horizontally −1 = image left, +1 = image right.

Locked UI→NDC conversion (UI rect is 0..1, y-down from top):
`ndcLeft = 2·left − 1`, `ndcRight = 2·right − 1`,
`ndcTop = 1 − 2·top`, `ndcBottom = 1 − 2·bottom`, then
`Crop(ndcLeft, ndcRight, ndcBottom, ndcTop)`.

## 2. `Crop.configure()` rounding — odd dims and the zero-size trap

`configure()` returns `round(input · scale)` per axis. Two hazards:
- **Odd output dims** mid-chain (harmless here — see §4).
- **Zero dims** for tiny crops (`round(1920 · 0.0002) = 0`). Downstream
  `Presentation.configure()` would throw `IllegalArgumentException`
  (input must be positive), surfacing as an export error. The planner's
  minimum-crop guard (≥16px per axis in source-display pixels) prevents
  ever reaching this.

## 3. `Presentation` — exact output dims, three layouts

`Presentation.createForWidthAndHeight(w, h, layout)` sets both target dims;
`configure()` then returns **exactly** `(w, h)` (after computing the layout
matrix). Layouts (from `applyAspectRatio()` source):
- `LAYOUT_SCALE_TO_FIT` (Fit): whole input visible, letterboxed inside frame.
- `LAYOUT_SCALE_TO_FIT_WITH_CROP` (Fill): input scaled to fill frame,
  overflow cropped (center).
- `LAYOUT_STRETCH_TO_FIT` (Stretch): input distorted to frame exactly.

Alternative considered: `createForHeight(h).copyWithUnsetSideRoundedTo(2)`
(preserve aspect, round unset side to even). Rejected: aspect-preservation
is decided by the planner anyway, and exact-frame `createForWidthAndHeight`
makes coded output dims **exactly** the planned even dims — simplest strict
validation. Both classes are `@UnstableApi` (already opted-in in our exporter).

## 4. Chain order and pixel path

Effects apply in list order: **`Crop` first (source space), then
`Presentation` (target frame)**. `Crop`/`Presentation` are not `Rotation`
effects, so `TransformerUtil`'s metadata shortcut never applies — pixels are
always re-encoded, and coded dims must equal the planned output exactly
(single-candidate validation, stricter than Phase 3's two candidates).
Because `Presentation` pins final dims, `Crop`'s odd intermediate size is
irrelevant to encoder safety; the planner still even-floors the final frame.

## 5. Preview pitfall — don't put effects on the preview player

Issue **#2842**: `PlayerView`'s `RESIZE_MODE` does not reliably track the
effected output size when `setVideoEffects` is used. Phase 4 avoids the
issue entirely: the preview player shows the **source** frame (no video
effects) inside a container sized to the exact displayed rect; the crop
overlay (scrim + thirds guides + handles) sits in that same rect in
source-display coordinates. Overlay coordinates *are* the planner inputs,
so preview geometry == export geometry by construction. (Phase 3's
effect-on-preview approach remains correct for rotate/flip, which has no
spatial overlay.) Issue #2143 confirms Media3 ships no crop-view widget —
the overlay is ours to build.

## 6. Rotation metadata (carried from Phase 3)

Pipeline is treated as display-oriented: UI crop rects are in
rotation-applied display coordinates (probe via `MediaExtractor`
`KEY_ROTATION`, ExoPlayer `unappliedRotationDegrees` fallback — same as
Rotate & Flip). On-device verify items: (a) portrait-phone video — exported
crop region matches the preview region; (b) Y-orientation — crop only the
top third, confirm the output shows the top third (guards the §1 conversion).

## Decision summary

Media3 `Crop` + `Presentation.createForWidthAndHeight` over the shared
Transformer pipeline; planner-owned geometry (NDC conversion, aspect locks,
output-frame math, even flooring, min-crop guard); source-frame preview with
overlay; strict coded-dims validation. **Zero new dependencies**
(`media3-effect` already transitive via `media3-transformer:1.11.1`),
**zero manifest changes**.

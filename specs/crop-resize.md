# Phase 4 Spec — Crop & Resize

Status: approved direction (audit: `research/crop-resize-oss-audit.md`).
Branch: from `main` @ `8f6c3a5`.

## Goal

Reframe a video without leaving the app: drag a crop rectangle over the
preview (optional aspect lock), choose how the crop maps onto the output
frame (Fit / Fill / Stretch) and an output resolution, then save a cropped
copy to `Movies/Cutline/<name>/<name>_cropped.mp4`. The original is never
modified. Crop/Resize **re-encodes** — the UI says so plainly.

## Canonical model (locked, pure Kotlin in `core/crop/CropPlanner.kt`)

- State: normalized crop rect `left/top/right/bottom ∈ 0..1` (UI coords,
  y-down, relative to rotation-applied display dims), aspect preset,
  layout mode, resolution preset.
- NDC conversion for Media3 `Crop` (y-up; constructor order
  `(left, right, bottom, top)`):
  `ndcLeft = 2·left−1`, `ndcRight = 2·right−1`,
  `ndcTop = 1−2·top`, `ndcBottom = 1−2·bottom`.
- Aspect presets lock rect aspect during drags: `Free` (Custom, unlocked),
  `Original` (input display aspect), `9:16`, `16:9`, `1:1`, `4:3`.
  Selecting a locked preset re-fits the rect (center-anchored, clamped).
- Output frame:
  - `Original` resolution: even-floored cropped pixel dims (min 2×2).
  - `1080p / 720p / 480p`: canonical frame (1920×1080 / 1280×720 / 854×480),
    swapped when the crop is portrait; uniformly scaled **down** when the
    crop's long edge is smaller — presets never upscale. Even-floored.
  - Layout maps to `Presentation`: Fit=`LAYOUT_SCALE_TO_FIT`,
    Fill=`LAYOUT_SCALE_TO_FIT_WITH_CROP`, Stretch=`LAYOUT_STRETCH_TO_FIT`.
    Always applied via `createForWidthAndHeight` so coded dims are exact.
- Guards: crop ≥ 16×16 source-display px per axis (planner rejects smaller —
  prevents `Crop.configure()` zero-size); rect clamped to `0..1`.
- Naming deterministic: `<base>_cropped.mp4` (sanitized base; MediaStore
  de-dupes collisions).

## UX flow (locked Cutline B&W)

Home **Crop & Resize** tile (or its Photo Picker) → Crop & Resize screen:

1. Video preview (source frame, no preview effects — audit §5) with an
   interactive crop overlay: drag corners/edges to resize, drag inside to
   move, subtle rule-of-thirds guides, outside-rect scrim, all clamped.
2. Aspect chips: **Free / 9:16 / 16:9 / 1:1 / 4:3**.
3. **Fit / Fill / Stretch** segmented toggle.
4. Resolution selector: **Original / 1080p / 720p / 480p** pills.
5. **Reset** restores full-frame rect + Free + Fit + Original.
6. Live readout: `Input 1920×1080 → Output 1080×1080 · 1:1 · Fit · 1080p`.
7. Honest disclosure: "Crop/Resize re-encodes the video — the copy may
   differ slightly in size. Your original is untouched."
8. **`Save Cropped Copy`** CTA → foreground WorkManager export with
   progress + Cancel → green success only after closed-file validation
   (video track, duration window −600ms/+2s, coded dims == planned output);
   path shown on success.

## Edge cases

- **Rotation metadata** (portrait phone video): rect is in display coords;
  preview and export compose identically (Phase 3 assumption).
  *On-device verify items #1–2.*
- **Tiny crops**: UI clamps fraction (≥2%); planner rejects <16px crops with
  an honest message instead of exporting garbage.
- **Full-frame crop at Original**: still re-encodes (predictable, no no-op
  shortcut); dims = even-floored source dims.
- **Fill with mismatched aspects**: center-crops overflow — user-selected,
  disclosed by the mode name; Fit letterboxes with black bars instead.
- **Odd source/crop dims**: mid-chain rounding is absorbed by
  `Presentation`'s exact even frame; readout always shows true output dims.
- **VFR/stall/codec failures**: inherited 180s watchdog + honest error text;
  nothing published on failure; temp files always cleaned.

## Out of Scope

- Combining with rotate/flip (separate tool), arbitrary-angle/perspective
  correction, pinch-to-zoom gestures beyond drag handles
- Filters, text/watermarks, color adjustments
- Batch/multiple files, timeline editing
- New dependencies (**zero** — `media3-effect` already transitive) and
  manifest changes (**zero** — no new permissions, no `INTERNET`)

## Verification gate

- `core` unit tests: NDC conversion (incl. constructor-order values),
  aspect re-fit math, output-frame math (Original, presets, portrait swap,
  no-upscale, even flooring), min-crop guard, deterministic naming.
- CI (`android.yml` + `web.yml`): lint, unit tests, assembleDebug, APK
  checks; web `node --check` + leak gate.
- Closed-file validation on every export; green success only after it passes.
- Tracker honesty: CI Compiled = Yes only when CI is green;
  **Device Tested = No** until the user runs the on-device checklist
  (incl. Y-orientation top-third crop check and portrait-region match).

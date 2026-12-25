# Phase 3 Spec — Rotate & Flip

Status: approved direction (audit: `research/rotate-flip-oss-audit.md`).
Branch: from `main` @ `b845236`.

## Goal

Fix video orientation and mirror footage without leaving the app: rotate by
90°/180°/270° and/or flip horizontal/vertical, then save a **corrected copy**
with baked pixels to `Movies/Cutline/<name>/<name>_rotated.mp4`. The original
is never modified. Rotate/Flip **re-encodes** — the UI says so plainly; no
lossless claim is ever shown.

## Canonical transform model (locked)

- State: `quarterTurns` (0–3, **clockwise** UI turns), `flipHorizontal`,
  `flipVertical` — pure Kotlin in `core/rotate/RotatePlanner.kt`.
- Order (preview == export, Android == web): source display rotation
  (metadata, renderer-applied) → **flip (scale) first** → **rotate second**.
  This matches `ScaleAndRotateTransformation`'s internal
  `postScale`→`postRotate` composition.
- Android mapping: SART rotation is counterclockwise, so the exporter passes
  `(360 − quarterTurns×90) % 360`; scale = flip signs × even-fix factors.
  Web mapping: CSS `rotate(quarterTurns×90deg) scale(±1, ±1)`.
- **Pixels are authoritative; one lossless exception.** Flips and odd-dim
  sources always bake pixels. A *pure* rotation (multiples of 90°, no flip)
  on an already-even source may take Transformer's metadata-only shortcut
  (`TransformerUtil`): coded pixels are reused and rotation is stored as
  metadata — displayed correctly by rotation-aware players (Android gallery,
  Chrome, iOS) and lossless. Forcing a bake there would drift output dims
  (scale-fit rounding) and break exact validation, so instead validation
  accepts **either** candidate coded size (baked effective dims, or the
  input's coded dims) and the readout always shows *display* dims.
  `setPortraitEncodingEnabled` stays at its default (false) to avoid
  double-rotation interactions with muxer rotation metadata.
- Effective output dims swap for odd quarter counts; dims are floored to
  even (min 2×2) for yuv420 encoder safety via scale factors ≤ 1.0.
- Naming is deterministic: `<base>_rotated.mp4` (sanitized base, same rule as
  Splitter/Trimmer). MediaStore de-dupes collisions.

## UX flow (locked Cutline B&W)

Home **Rotate & Flip** tile (or its Photo Picker) → Rotate & Flip screen:

1. Live preview (ExoPlayer + identical video effects) — tap play/pause;
   preview updates instantly as buttons change (no re-buffer).
2. Rotation segmented buttons **0° / 90° / 180° / 270°** (absolute, clockwise).
3. **Flip H** and **Flip V** toggle pills; **Reset** restores 0° + no flips.
4. Live readout: `Input 1920×1080 → Output 1080×1920 · 90° CW · Flip H`
   (input dims are display-aware: source rotation metadata swaps them).
5. Honest disclosure line: "Rotate/Flip re-encodes the video — the copy may
   differ slightly in size. Your original is untouched."
6. **`Save Corrected Copy`** CTA → foreground WorkManager export with
   progress + Cancel → green success only after closed-file validation
   (video track, duration window −600ms/+2s vs source, coded dims == planned
   dims when the container reports them); path shown on success.

## Edge cases

- **Source rotation metadata** (typical portrait phone video): probed for the
  readout; pipeline is display-oriented (TransformerUtil evidence), so user
  transforms compose on displayed pixels. *On-device verify item #1.*
- **Odd dimensions** (1919×1079): floored to even via scale; readout shows
  the actual output dims; never silently crops beyond the ≤1px floor.
- **Tiny inputs** (1×1): clamped to 2×2 minimum; invalid/zero dims surface an
  honest error instead of exporting garbage.
- **180° + both flips** ≡ 0° visually except pixel path: still re-encodes and
  bakes (deterministic), no special-casing.
- **Rotation 0 + no flips**: still exports a corrected copy (re-encode);
  no-op shortcut is deliberately not offered (predictable behavior).
- **VFR/stall/codec failures**: inherited 180s watchdog + honest error text;
  nothing published on failure; temp files always cleaned.
- **EXIF/metadata-only videos**: rotation lives in MP4 metadata; baked output
  carries no rotation metadata (pixels are authoritative).

## Out of Scope

- Arbitrary angles, crop-to-fill after rotation, aspect-ratio reframing
- Metadata-only (lossless) rotation mode or stream-copy rotation
- Batch/multiple files, timeline editing, audio manipulation
- New dependencies (**zero** — `media3-effect` is already transitive via the
  approved `media3-transformer:1.11.1`; see audit §6) and manifest changes
  (**zero** — no new permissions, no `INTERNET`)

## Verification gate

- `core` unit tests: quarter normalization, dim swap, even flooring
  (incl. 1×1→2×2), scale-factor signs/magnitudes, deterministic naming,
  readout text.
- CI (`android.yml` + `web.yml`): lint, unit tests, assembleDebug, APK
  checks (aapt2, permissions incl. no-INTERNET assert, apksigner, 16 KiB
  zipalign); web `node --check` + leak gate.
- Closed-file validation on every export; green success only after it passes.
- Tracker honesty: CI Compiled = Yes only when CI is green; **Device Tested
  = No** until the user runs the on-device checklist (incl. portrait-phone
  double-rotation check and clockwise-direction check).

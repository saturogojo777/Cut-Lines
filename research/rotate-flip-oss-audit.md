# Phase 3 — Rotate & Flip: OSS Audit

Date: 2026-12-25 · Media3 pinned: **1.11.1** (same as Phases 1–2; **zero new dependencies**)
Scope: `ScaleAndRotateTransformation` semantics, Transformer rotation handling,
preview/export parity, and the three classic bugs (metadata double-rotation,
odd dimensions, preview≠export order). No GPL code was copied; Media3 is
Apache-2.0 and its source/issues are the primary evidence.

## 1. `ScaleAndRotateTransformation` (media3-effect, androidx.media3:media3-effect)

Source: `libraries/effect/.../ScaleAndRotateTransformation.java` @ 1.11.1.

- Builder: `setScale(scaleX, scaleY)` (negative = flip) and
  `setRotationDegrees(deg)` — **counterclockwise**, normalized to `[0,360)`.
- Matrix construction: `postScale(...)` then `postRotate(...)` →
  points map as `R(S(p))`: **flip/scale is applied FIRST (in input pixel
  space), rotation SECOND**. This is the canonical order Cutline locks:
  *flip first, then rotate*.
- `configure(inputW, inputH)` fits all input pixels into the output:
  output size = transformed bounds. For exact 90°/270° turns the dims swap
  exactly (no black bars); output dims are `round(input * boundsScale)` —
  **odd inputs can yield odd outputs** (encoder risk, §3).
- Because `configure()` re-fits content to the output bounds, a pure
  down-scale (e.g. 0.5×) shrinks the *output canvas*, not the content
  framing — androidx/media#2466 ("rotation works, scaling has no visible
  effect" in ExoPlayer) is this fit behavior, not a bug. Our even-dimension
  factors (<1.0 by <0.1%) therefore shrink the canvas to even dims while
  content still fills it: exactly what we want.

## 2. Transformer rotation handling — the metadata shortcut (!)

Source: `TransformerUtil.java` @ 1.11.1 (`maybeCalculateTotalRotationDegreesAppliedInEffects`,
`maybeSetMuxerWrapperAdditionalRotationDegrees`):

- If the *only* video effects are regular rotations (multiples of 90°)
  with scale **exactly** 1×1, Transformer **does not rotate pixels** — it
  transmuxes and writes rotation *metadata* (`360 − CCW` degrees, since
  muxer rotation is clockwise) via `MuxerWrapper.setAdditionalRotationDegrees`.
- Any flip (scale −1), non-unit scale, or non-90° effect forces the full
  pixel transcode path.
- `Transformer.Builder.setPortraitEncodingEnabled(false)` is the default:
  portrait videos are encoded landscape with rotation metadata ("encoding
  landscape is more widely supported… enabling portrait encoding… is likely
  to result in more failures").

**Decision (locked in spec, refined after source review): pixels are
authoritative, with one lossless exception.** Flips and odd-dim sources
always bake pixels (flip signs / even-fix factors ≠ 1 defeat the shortcut).
A pure rotation on an already-even source may take the metadata path —
displayed correctly by rotation-aware players (Android gallery, Chrome,
iOS) — because forcing a bake via a 0.999 scale would drift output dims
through `configure()`'s fit rounding (1920×1080 → 1918×1079, odd again) and
break exact closed-file validation. Instead, validation accepts either
candidate coded size (baked effective dims or input coded dims) and the UI
readout shows display dims. `setPortraitEncodingEnabled(true)` was
considered and rejected: combined with muxer rotation metadata it risks
double rotation; the default (landscape encode + metadata) composes
correctly in all observed paths. #2788's iOS/VLC disagreement was an HLS
segmentation artifact, not plain MP4 rotation metadata.

Input rotation metadata: `TransformerUtil` derives effect no-op checks from
display-oriented dims (`inputFormat.rotationDegrees`), i.e. the pipeline is
rotation-aware before user effects — same as ExoPlayer preview, which applies
rotation metadata in its video renderer. We still probe the source rotation
for the readout and keep an explicit on-device verification item (portrait
phone video in → export → compare), because this is the classic
double-rotation bug class (#2788, #3044).

## 3. Bugs found in the wild

| Issue | What | Mitigation in Cutline |
|---|---|---|
| androidx/media#2788 "output video has flipped width and height" | Same file displays differently across iOS/VLC/ExoPlayer — coded dims vs rotation metadata confusion | Always bake pixels; coded dims == displayed dims; validate coded dims against planner |
| androidx/media#3044 "How to rotate videos in landscape mode?" | Rotation support varies by rendering method/pipeline | Single pipeline (Transformer encode + ExoPlayer preview, same `Effect` instance parameters) |
| androidx/media#2466 SART scaling "no visible effect" in ExoPlayer | `configure()` fit-to-bounds normalization (by design) | Understand canvas-shrink semantics; preview and export use identical factors |
| androidx/media#3357 / #3501 (Phase 2 audit) | VFR stall watchdog; Opus pre-roll in multi-item | Inherited: 180s stall watchdog; single-item compositions |

Odd dimensions: yuv420 hardware encoders commonly reject or crop odd
width/height (portrait phones often record 1080×1920 — even — but screen
recordings and downloads are frequently odd, e.g. 1919×1079). The planner
floors effective dims to even (minimum 2×2) via scale factors ≤ 1.0, so the
encoder never sees odd output.

## 4. Preview/export parity

`ExoPlayer.setVideoEffects(List<Effect>)` accepts the same
`ScaleAndRotateTransformation` type used in `EditedMediaItem` effects
(#2466 confirms it works in preview). Using one planner-produced parameter
set (SART degrees CCW = 360 − clockwise-quarters×90; scale incl. flip signs
and even-fix factors) for **both** pipelines guarantees identical order:
metadata rotation (renderer) → flip → rotate. Web preview mirrors the same
canonical order with CSS (`rotate() scale()` = scale applied first).

## 5. Direction semantics (locked)

UI quarter-turns count **clockwise** (gallery convention: "Rotate 90°"
turns the image clockwise). Mapping: SART (CCW) degrees =
`(360 − quarters×90) % 360`; web CSS `rotate(quarters×90deg)` (CSS positive
is clockwise). `TransformerUtil`'s own comment confirms SART=CCW vs
muxer/metadata=CW. On-device checklist verifies the visual direction.

## 6. Licensing / dependencies

- Media3 (Apache-2.0) source + issues only; no code copied into Cutline.
- `media3-effect` is already a **transitive** dependency of the approved
  `media3-transformer:1.11.1` (Phase 2). Phase 3 first tries to compile
  against it transitively — **zero new artifacts**; if the build requires an
  explicit declaration of the same 1.11.1 artifact (no new download, binary
  unchanged), that is stated in the PR.
- No other OSS trimmer/rotator code consulted beyond the Phase 2 audit set;
  behavior references only.

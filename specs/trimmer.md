# Spec — Phase 2: Video Trimmer + Exact Frame-Accurate Re-encode

Status: Approved scope (user instruction, 2026-12-25). Research:
`research/trimmer-oss-audit.md`. Builds on Phase 1 Splitter (`specs/splitter.md`).

## Goal
One precise trim range per video — set by dragging handles, typing exact
`MM:SS.mmm` times, or nudging frame-by-frame (±1f) — exported in two honest
modes: **Fast** (stream-copy, keyframe-snapped, instant) and **Exact**
(Media3 Transformer re-encode, frame-accurate start/end, slower). The same
Exact engine replaces Splitter's "Exact · Phase 2" placeholder: every planned
clip can be exported frame-accurately.

## UX flow (locked Cutline B&W design — no new visual language)
1. Home → Trimmer card (or Splitter) → system Photo Picker (no storage
   permission) → tool screen. Zero uploads, works fully offline.
2. **Trimmer screen:** header (back + `TRIMMER`), 16:9 ExoPlayer preview,
   play/pause + scrubber + `MM:SS.mmm / MM:SS.mmm` timecode, resolution badge.
3. Big readout: red-dot current position; `Start 00:03.250 · End 00:09.750 ·
   Duration 00:06.500`.
4. Filmstrip (12 thumbnails, tap-to-seek) with **two draggable handles**
   (start/end). Trimmed-out regions are dimmed. Handles respect bounds and the
   **0.5 s minimum gap** (`SplitPlanner.MIN_CLIP_MS`): `start ∈ [0, end−500ms]`,
   `end ∈ [start+500ms, duration]` (bounds = shortest A/V track, Phase 1 rule).
5. **Typed inputs:** Start/End text fields in `MM:SS.mmm` (also accepts
   `HH:MM:SS.mmm`, `MM:SS`, bare seconds-ms). Invalid text shows an inline
   error and is never applied; valid values clamp into the legal range.
6. **Frame nudge:** `−1f / +1f` buttons for Start and End independently; step =
   `round(1000 / fps)` ms (fps from `MediaMetadataRetriever`, fallback 30;
   approximate on VFR — see audit §4). Nudging seeks the preview to that edge.
7. Mode toggle: `Fast (Stream Copy)` / `Exact (Re-encode)`. Fast keeps the
   honest amber keyframe-snap warning when a cut moves >40 ms. Exact shows
   "Frame-accurate cuts · re-encodes, slower" and no keyframe warning.
8. CTA `Trim Video (00:06.500)` → WorkManager foreground export with live
   progress + Cancel → green `#10B981` success **only after closed-file
   validation** (video track present, duration within −600 ms/+2 s of the
   expected range, zero-length rejected). Output publishes to
   `Movies/Cutline/<base><_trim>.mp4`; the original is never modified or
   overwritten. Splitter Exact uses identical rules per clip
   (`<base>_01.mp4`…), sequential exports, one validation per clip.

## Android implementation
- `core/trim/TrimPlanner.kt` (pure Kotlin, JVM-tested): `TrimRange`,
  `planTrim(...)` (Ok/TooShort/Invalid), `moveStart`/`moveEnd` clamping,
  `formatTimecode(ms)` → `MM:SS.mmm`, typed `parseTimecode(String)` →
  `Ok(ms)`/`Error(reason)`, frame math (`frameDurationMs`, `stepForward`,
  `stepBackward`, `frameIndexAt`, `timeForFrame`, `parseFps` w/ 30 fallback).
  Unit tests for every rule incl. parse failures and bounds.
- `app/export/ExactTransformerExporter.kt`: Media3 Transformer 1.11.1 bridge —
  dedicated `HandlerThread` Looper via `Builder.setLooper(...)`; all
  Transformer calls confined to it; `MediaItem` + `ClippingConfiguration`
  (`setStartPositionMs`/`setEndPositionMs`) + `EditedMediaItem`; single-item
  compositions; `experimentalSetTrimOptimizationEnabled(true)` (auto-fallback),
  MP4 edit-list trim **off** (throws — audit §1); progress polling on the
  Looper (300 ms) → suspended `(percent)` callback; Cancel →
  `transformer.cancel()`; **180 s stall watchdog** (audit #3357); listener
  completion bridged with `suspendCancellableCoroutine`; temp files always
  cleaned in `finally`.
- Workers: `TrimExportWorker` (single range) and Splitter's `SplitExportWorker`
  gains `KEY_MODE=fast|exact` (Exact loops `ExactTransformerExporter` per clip).
  Shared closed-file validation/publish extracted to one support object.
- UI: `ui/trimmer/TrimmerScreen.kt` (locked B&W, mirrors Splitter patterns);
  `Route.Trimmer(uri,name)`; Splitter's Exact pill unlocked (label
  `Exact (Re-encode)`, Phase-2 hint removed).

## Web parity (same PR)
`web/` mirrors the Trimmer screen: local `<input type=file>` preview (zero
uploads), draggable start/end handles over canvas thumbnails, typed
`MM:SS.mmm` inputs (same grammar, JS mirror), `−1f/+1f` nudge at 30 fps
(browser fps probing is unreliable — disclosed in UI copy path via honest CTA),
Fast/Exact toggle, and Exact unlocked on the Splitter UI. Export itself stays
app-only with the existing honest note — the web never fakes a download.
Locked easing `cubic-bezier(0.22,1,0.36,1)`; leak gate must pass.

## Edge cases
- Duration unknown/0, audio shorter than video (clamp to shortest track),
  range < 0.5 s (rejected with reason, never silently fixed), inverted typed
  range (error, not applied), end beyond duration (clamped), playhead outside
  handles, export cancelled mid-flight (partial temp deleted, no publish),
  stall on VFR input (watchdog cancels with honest message), portrait/rotation
  (Transformer defaults; validated by duration/track probe), no-audio inputs
  (video-only ranges allowed), very long videos (progress is % of total range).
- Exact on a range starting at 0:00.000 must not depend on "first frame is a
  keyframe" assumptions — Transformer handles it; validation still applies.

## Out of Scope
- Multi-range trim in one Trimmer export (Splitter covers multi-clip).
- Effects, filters, speed ramps, subtitles, watermark text/track editing.
- MP4 edit-list trimming (throws — audit §1), output codec/resolution/bitrate
  settings UI (Transformer defaults; 16 KB alignment already guarded by CI).
- iOS/desktop targets; cloud anything. No `INTERNET` permission — ever.

## Dependencies & permissions
- **New (only approved):** `androidx.media3:media3-transformer:1.11.1`
  (Apache-2.0). No other dependency, no manifest change (foreground-export
  permissions from Phase 1 already cover both workers).

## Verification gate (Definition of Done)
- PR CI 100% green: lint + all unit tests (core incl. new trim/timecode/frame
  tests) + assemble + aapt2/apksigner/zipalign-16K + no-INTERNET guardrail;
  web `node --check` ×2 + leak gate.
- Post-merge CI on `main` green; Master Tracker updated honestly
  (**Device Tested = No** until the user's phone test passes).
- Phone test: Trim via handles/typing/±1f in Fast and Exact; Splitter Exact
  multi-clip; outputs play in ≥2 players with correct durations and audio sync.

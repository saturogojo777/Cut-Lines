# Phase 7 Spec — Speed Changer

Research: `research/speed-oss-audit.md` (Drive folder 01). Pinned Media3 1.11.1.
One video in → one re-encoded video out at constant speed. Home tile wired
(no more dead click). Originals never touched.

## Scope

- Android: `SpeedPlanner` (core, JVM-tested) + `exportMerged` reuse via
  `SpeedExportWorker` (ID 4217) + `SpeedScreen` (ExoPlayer preview at synced
  speed/pitch/volume) + Home/MainActivity wiring.
- Web: `#speed` workspace — local file, `video.playbackRate` preview at the
  chosen speed, `preservesPitch` toggle parity, before→after readout.
- Out of scope: variable speed ramps (would re-open #3539), trimming,
  resolution changes (native dims kept), audio-only inputs.

## A. Core (`core/speed/SpeedPlanner.kt`, JVM-tested)

- `PRESETS`: `[0.25, 0.5, 0.75, 1.0, 1.5, 2.0, 3.0, 4.0]` (Float).
- `outputDurationMs(inputMs, speed) = round(inputMs / speed)` (input ≤ 0 → 0).
- `isValidSpeed(speed)`: finite, > 0, within `[0.25, 4.0]`.
- `speedLabel(speed)`: `2.0 → "2"`, `0.5 → "0.5"`, `1.25 → "1.25"` (trimmed).
- `outputFileName(base, speed) = "<base>_<label>x.mp4"`; base sanitized via
  `SplitPlanner.sanitizeBaseName`, suffix applied after sanitizing.
- `frameRateCap(sourceFps: Float?, speed): Int?` — null when speed ≤ 1;
  else `round(sourceFps)` clamped to `15..120`, fallback `30` when fps
  unknown/non-positive.
- `AudioMode { KEEP_PITCH, NATURAL, MUTE }` enum (core-visible so worker +
  screen share semantics; worker maps to `shouldMaintainPitch` / track types).
- `validate(durationMs, speed)`: duration > 0 and speed valid, else reason.

## B. Export (`app/export/SpeedExportWorker.kt`, ID 4217)

- Inputs: uri, display name, speed, audio mode, UI duration fallback.
- Probes (MediaExtractor): video dims/rotation/**frame rate**/duration,
  audio presence + duration. Effective duration = shortest A/V track.
  Null/video-less → failure with plain reason.
- Builds one `EditedMediaItem`:
  `setSpeed(SpeedParameters(constantProvider, maintainPitch = (mode == KEEP_PITCH)))`,
  `setFrameRate(cap)` when planner returns one. No video effects →
  native resolution/rotation handling by Transformer (device-verified).
- Track types: `{AUDIO, VIDEO}` iff input has audio and mode ≠ MUTE,
  else `{VIDEO}`.
- Runs through shared `ExactTransformerExporter.exportMerged` (dedicated
  Looper + 180 s stall watchdog + cancel) with speed-worded error/stall
  messages; progress is percent-driven.
- Validates closed temp file vs `outputDurationMs(effectiveMs, speed)`
  (−600 ms/+2 s), publishes `Movies/Cutline/<base>/<base>_<speed>x.mp4`,
  cleans temps on every path, foreground progress notification.

## C. UI (`SpeedScreen`, locked B&W, mirrors Crop/Merger)

- ExoPlayer preview (`PlayerView`, no video effects) with
  `playbackParameters` updated on speed/pitch change:
  Keep Pitch → `PlaybackParameters(speed)`; Natural →
  `PlaybackParameters(speed, speed)`; Mute → `volume = 0f` (else 1f).
  Player errors surfaced inline; player released on dispose.
- Speed pills (8 presets, selected = filled) in a horizontally scrollable row.
- Audio mode segmented control: Keep Pitch / Natural / Mute.
- Before→after readout: `<in timecode> → <out timecode> at <label>×`
  (+ frame-rate cap note when applicable).
- Disclosures: always re-encoded (originals untouched); slow-motion
  pitch-preserved audio may sound stretched (shown when speed < 1 and
  Keep Pitch); no-audio inputs export silent video.
- CTA states: disabled while probing; progress bar + Cancel while running;
  success → path + Open Folder; failure → reason + Try again.

## D. Web (`#speed`)

- Open-first workspace: pick local video → preview plays at chosen
  `playbackRate`; pills for the same 8 presets; audio mode pills map to
  `preservesPitch` (Keep Pitch) / pitch-follows (Natural — browser default
  behavior when `preservesPitch` is false) / `muted` (Mute).
- Readout mirrors Android: input → output duration at chosen speed.
- Zero uploads; grid tile leaves Coming-soon; Escape/back return home.
- Note: browser `playbackRate` pitch behavior differs from Android Sonic —
  copy says the Android app does the real pitch-preserving export.

## E. Edge cases

- Speed 1x still re-encodes (shared pipeline) — allowed; readout shows
  identical durations.
- Missing fps metadata → cap fallback 30 (speed > 1 only).
- Very short clips at 4x → sub-second outputs validated by the same gate.
- E-AC3 / offload preview quirks (#2283/#3656): export path unaffected;
  preview oddities are device-check items, not blockers.
- No-audio input: mode pills still shown; export is video-only regardless.

## F. Verification gate

- Core JVM tests for planner math/labels/caps in CI.
- Web: `node --check`, leak gate, jsdom DOM-simulation (labelled as such).
- Zero new dependencies, zero manifest changes, zero `INTERNET` permission.
- Merge only when Android + Web CI green; tracker row: CI Compiled = Yes,
  Device Tested = No until the Oppo A96 checklist passes.

# Phase 8 Spec — Video to Images

Research: `research/frames-oss-audit.md` (Drive folder 01). One video in →
up to 100 still images out. Home tile wired. Originals never touched.

## Scope

- Android: `FrameExtractPlanner` (core, JVM-tested) +
  `ClipExportSupport.publishImage` + `FrameExtractWorker` (ID 4218) +
  `VideoToImagesScreen` (player preview + scrubber) + Home/MainActivity wiring.
- Web: `#frames` workspace — local file, scrubber, mode/interval/count
  planner parity, canvas capture with real downloads.
- Out of scope: scaling/resizing frames, GIF assembly (Phase 10), video
  frame-range trimming around extraction.

## A. Core (`core/frames/FrameExtractPlanner.kt`, JVM-tested)

- `MAX_FRAMES = 100`.
- `enum class Mode { SINGLE, EVERY_N_SEC, EQUAL_COUNT }`
- `enum class StillFormat { JPEG, PNG }` with `extension` (`jpg`/`png`) and
  `mimeType` (`image/jpeg`/`image/png`) — shared by worker + UI.
- `data class Plan(timestampsMs: List<Long>, capped: Boolean)`
- `plan(mode, durationMs, singleMs, intervalSec, count): Plan`
  - duration ≤ 0 → empty plan.
  - SINGLE → `[clamp(singleMs)]`.
  - EVERY_N_SEC → `0, step, 2·step, …` while `< duration`
    (step = `intervalSec` coerced to ≥ 1 s); first 100 kept, `capped=true`
    when more existed.
  - EQUAL_COUNT → count coerced to `1..100`; centered timestamps
    `t_i = (2i+1)·duration / (2·count)` for `i in 0 until count`
    (midpoint for count=1; avoids black first frame and end edge).
  - Every timestamp clamped to `[0, durationMs − 1]`.
- `frameFileName(base, index1Based, format)` →
  `<sanitizedBase>_frame_001.jpg` (zero-padded width 3; index coerced ≥ 1).
- `validate(durationMs, plan)`: duration > 0 and plan non-empty.

## B. Publish (`ClipExportSupport.publishImage`, app/export)

Mirrors video `publish` for stills:
`publishImage(context, sourceFile, displayName, baseName, mimeType)` →
API 29+: MediaStore Images insert (`Pictures/Cutline/<base>`, IS_PENDING),
stream copy, unpublish; failure → legacy
`getExternalFilesDir(DIRECTORY_PICTURES)/Cutline/<base>/` copy.
Returns `(contentUri?, displayPath)` exactly like `publish`.

## C. Worker (`app/export/FrameExtractWorker.kt`, ID 4218)

- Inputs: uri, display name, timestamps (LongArray), format key.
- Re-probes coded dims + rotation + duration (MediaExtractor); validates
  via planner with the probed duration (timestamps are already clamped by
  the planner in the screen; worker clamps again defensively).
- Foreground notification; per-frame progress permille.
- Retriever from PFD file descriptor, released in finally. Per timestamp:
  `getFrameAtTime(t·1000, OPTION_CLOSEST)` on API 27+ else
  `OPTION_CLOSEST_SYNC`; null → retry with the other option; still null →
  skip + count. Adaptive rotation correction (audit §2), then compress
  (JPEG q90 / PNG) to a temp file, recycle bitmap immediately.
- Publishes each temp via `publishImage`; deletes temp after publish.
  Cancel stops the loop promptly and cleans the temp dir.
- Result: success only if ≥ 1 frame saved; carries saved count, first
  frame uri + folder path. All-failed → honest failure reason.

## D. UI (`VideoToImagesScreen`, locked B&W, mirrors Speed)

- ExoPlayer preview (tap play/pause via custom transport) + scrubber Slider
  synced to playback position; dragging seeks the player. Aspect from
  `VideoSize` listener (SpeedScreen pattern).
- Mode pills: Single / Every N Sec / Equal Count.
  - Single: readout shows capture time = slider position.
  - Every N Sec: stepper (− / value / +) seconds, 1..60, default 5.
  - Equal Count: stepper frames, 1..100, default 10.
- Format pills: JPEG / PNG.
- Readout: `"<count> frame(s)"` + mode detail; amber `capped` note when the
  planner capped at 100; disclosure that the video stays untouched.
- CTA "Extract <n> Frame(s)" (disabled while probing / empty plan);
  progress per frame + Cancel; success → count + path + Open Folder
  (image mime); failure → reason + Try again.

## E. Web (`#frames`)

- Open-first workspace: video + range scrubber + time labels; mode pills;
  interval/count number inputs; JPEG/PNG pills; count readout mirroring the
  core planner math (same formulas).
- Capture: seek through planned timestamps, draw each frame to canvas,
  emit download links (`<base>_frame_001.jpg`) with small thumbnails.
  Canvas failures degrade to an honest note (jsdom has no canvas).
- Zero uploads; grid tile leaves Coming-soon; Escape/back return home.

## F. Edge cases

- Duration 0 / unreadable → empty plan, CTA disabled, honest copy.
- Timestamps at/after duration clamped to `duration − 1` ms.
- Very long GOP sources: CLOSEST decode cost per frame bounded by the
  100-frame cap; progress shows real per-frame advancement.
- Square videos: rotation correction skipped (ambiguous aspect class).
- Duplicate display names across runs: MediaStore auto-uniquifies
  (`name (1).jpg`) on API 29+; legacy path overwrites — acceptable, matches
  video tools' behaviour.

## G. Verification gate

- Core JVM tests for planner math/caps/naming in CI.
- Web: `node --check`, leak gate, jsdom DOM-simulation (labelled as such).
- Zero new dependencies, zero manifest changes, zero `INTERNET` permission.
- Merge only when Android + Web CI green; tracker row: CI Compiled = Yes,
  Device Tested = No until the Oppo A96 checklist passes.

# Phase 9 Spec — Compressor

Research: `research/compressor-oss-audit.md` (Drive folder 01). Pinned Media3 1.11.1.
One video in → one smaller (intended) H.264 MP4 out. Home tile wired.
Originals never touched.

## Scope

- Android: `CompressPlanner` (core, JVM-tested) + encoder-factory hook in
  `ExactTransformerExporter.exportMerged` + `CompressExportWorker` (ID 4219)
  + `CompressorScreen` + Home/MainActivity wiring.
- Web: `#compressor` workspace — local metadata, Quality/Target controls,
  live estimate mirroring the same math.
- Out of scope: H.265/HEVC toggle (deferred, see audit §3), mute option,
  trimming, audio-only inputs, CRF-style quality (MediaCodec has no CRF).

## A. Core (`core/compress/CompressPlanner.kt`, JVM-tested)

- `enum class QualityPreset(label, bitrateFraction)`: SMALL 0.40,
  BALANCED 0.65, HIGH 0.90.
- `enum class ResolutionCap(label, boxWidth, boxHeight)`: ORIGINAL (∞ box),
  P1080 (1920×1080), P720 (1280×720), P480 (854×480).
- `enum class Mode { QUALITY, TARGET_SIZE }`.
- Constants: `MIN_VIDEO_BITRATE_BPS = 200_000`,
  `DEFAULT_AUDIO_BITRATE_BPS = 128_000`, custom target band `1..1000` MB.
- `SourceFacts(durationMs, fileSizeBytes, displayWidth, displayHeight, hasAudio)`.
- `Plan(videoBitrateBps, audioBitrateBps, outputWidth, outputHeight,
  estimatedBytes, alreadySmaller, resolutionCapped)`.
- `sourceBitrateBps(fileSizeBytes, durationMs)`: total-stream estimate,
  0 when unmeasurable.
- `resolveOutputSize(displayW, displayH, cap)`: fit-inside-box preserving
  aspect; never upscale; even dims ≥ 2 (RotatePlanner helpers); unusable
  display → 1280×720.
- `plan(mode, quality, targetMb, cap, source): Plan?` — null when the mode
  can't be computed (QUALITY with unmeasurable source bitrate).
  - audio = 128k if hasAudio else 0.
  - QUALITY: `video = clamp(sourceVideo × fraction, MIN, sourceVideo)`.
  - TARGET_SIZE: `total = targetMb×8e6/durationSec`;
    `video = clamp(total − audio, MIN, sourceVideo?)` (upper clamp only
    when source measurable); `alreadySmaller = fileSize ≤ targetBytes`.
  - `estimatedBytes = (video + audio) × durationSec / 8`.
- `validate(mode, source)`: duration > 0, display usable; QUALITY needs
  measurable source bitrate — honest reasons.
- `outputFileName(name)` = `<sanitized>_compressed.mp4`.
- `formatBytes(bytes)`: `412 B` / `1.5 KB` / `12.4 MB` / `1.25 GB` (US locale).

## B. Export (`ExactTransformerExporter` hook + `CompressExportWorker`, ID 4219)

- `exportMerged` gains `encoderFactory: Codec.EncoderFactory? = null`;
  non-null → `Transformer.Builder.setEncoderFactory(...)` (Merger/Speed
  paths unchanged).
- Worker inputs: uri, name, mode/quality/targetMb/cap keys (worker re-probes
  and re-plans — screen readout uses the same planner, so they agree).
- Probe: duration (video track, UI fallback), coded dims + rotation →
  display dims, audio presence, file size (SIZE column → AFD length).
- Builds `DefaultEncoderFactory` with requested video/audio bitrates
  (VBR) + an item with `Presentation` pinned to the planned size
  (SCALE_TO_FIT; planner aspect guarantees no distortion).
- Shared pipeline (Looper + 180 s watchdog + cancel) with compress-worded
  error/stall messages; validates closed file duration (unchanged) via
  `probeClip`; reports before/after byte sizes; publishes
  `Movies/Cutline/<base>/<base>_compressed.mp4`. Temps always cleaned.
- Success data: beforeBytes, afterBytes, firstUri, savePath.

## C. UI (`CompressorScreen`, locked B&W, mirrors Speed)

- Player preview (tap toggles play; Play/Pause button) with source facts
  readout: size, resolution, approx bitrate, duration.
- Mode segmented control: Quality | Target Size.
  - Quality: Small / Balanced / High pills.
  - Target Size: 16 MB / 25 MB / 50 MB / Custom pills + stepper
    (1..1000 MB) shown for Custom.
- Resolution pills: Original / 1080p / 720p / 480p.
- Live estimate: `≈ <est> (from <actual>)` + amber already-smaller warning
  ("already smaller than the target") + disclosure "Estimate only —
  hardware encoders vary."
- CTA "Compress Video"; progress + Cancel; success shows honest delta
  ("48.2 MB → 12.1 MB") with amber warning when output ≥ input, plus
  Open Folder; failure shows reason + Try again.

## D. Web (`#compressor`)

- Open-first workspace: local file → video metadata (duration, dims,
  file size → bitrate estimate); Quality/Target toggle with the same
  pills (custom MB number input); resolution pills; live estimate line
  mirroring planner math; "approximate" disclosure; zero uploads.
- CTA shows the Android-app note (web previews math locally; encoding
  would need the app's encoders).

## E. Edge cases

- Unknown file size: Target Size still plans; Quality refuses honestly.
- Source already below target: re-encode at source bitrate (no fake
  shrink claims; UI warned before, after-size shown after).
- Output larger than input (encoder clamp/VBR spend, cf. #1992): reported
  honestly on the success screen, never hidden.
- Tiny sources (144p): planner keeps dims; factory resolution floor is a
  device-check item (#3451).
- No-audio sources: silent plan (audio bitrate 0, video-only track types).

## F. Verification gate

- Core JVM tests for planner math/caps/formatting in CI.
- Web: `node --check`, leak gate, jsdom DOM-simulation (labelled as such).
- Zero new dependencies, zero manifest changes, zero `INTERNET` permission.
- Merge only when Android + Web CI green; tracker row: CI Compiled = Yes,
  Device Tested = No until the Oppo A96 checklist passes.

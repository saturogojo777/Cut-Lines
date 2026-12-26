# Cutline — Full 10-Tool Expert Audit (Phase A)

Date: 2026-12-24 · Baseline audited: `main` @ merge commit `5201732` (v0.12.1-preview)
Scope: every export worker in `app/export/`, every pure planner in `core/`, the
shared Media3 pipeline (`ExactTransformerExporter`), shared publishing
(`ClipExportSupport`/`ExportFolder`), and the picker→screen name flow.

Trigger: on-device report (Oppo A96, Android 13 / ColorOS 13, Snapdragon 680):
Splitter Fast By-Size failed in clip 1, Compressor produced ~34.19 MB and
~34.18 MB outputs for two different settings from a 21.74 MB original, and
exports landed in numeric folders (`1001251403/`, `1001251413/`).

Severity key: **P0** = headline feature broken on a real device. **P1** =
correctness/honesty/memory defect confirmed by code inspection. **P2** =
quality/speed limitation or rare-edge risk.

---

## 1. Open-source references studied (nothing copied from non-permissive code)

| # | Repository | Pinned commit | License | What was taken into the plan |
|---|-----------|---------------|---------|------------------------------|
| 1 | [androidx/media](https://github.com/androidx/media) (Media3 1.11.1, pinned in our Gradle) | release branch; 1.11.1 sources read directly | Apache-2.0 | `DefaultEncoderFactory.resolveVideoEncoderConfiguration`: requested bitrate is used to *select and clamp* an encoder; requested settings *"may be ignored to improve encoding quality"* (javadoc). `Codec.EncoderFactory`/`Codec.getName()` is the sanctioned hook to observe the actually-chosen encoder. Trim-optimization and muxed-item paths in `Transformer` can bypass encoding entirely when no transformation is present. |
| 2 | [AbedElazizShe/LightCompressor](https://github.com/AbedElazizShe/LightCompressor) | `e858e91e0c36e0facc908116c996829001d067ad` | Apache-2.0 | Explicit `MediaFormat` for compression: `KEY_BIT_RATE` + **CBR** (`BITRATE_MODE_CBR`), highest supported profile/level, frame-rate pinned. Qualcomm-specific workaround in `Compressor.kt:512` (`prepareEncoder`): devices with `c2.qti.avc.encoder` get `c2.android.avc.encoder` instead (QTI encoder produced corrupt/oversized output). We adopt the *observable* parts (CBR for target-size, encoder-name diagnostics); we do not switch encoder selection blindly. |
| 3 | [natario1/Transcoder](https://github.com/natario1/Transcoder) | `5c3af2e02c19ae0606cf2e58321c88104543dd3f` | **none in repo** (no LICENSE file; GitHub license null) | Architecture patterns only (pipeline/track strategy). **No code copied.** |
| 4 | [MasayukiSuda/Mp4Composer-android](https://github.com/MasayukiSuda/Mp4Composer-android) | `84b20be5218af7da25f2523bed5c19c482325518` | MIT | Surface decode→transform→encode pipeline shape and rotation handling reference. |
| 5 | [linkedin/LiTr](https://github.com/linkedin/LiTr) | `dc141118fe24959b4bb93acd3a04f2bac1163148` | BSD-2-Clause | Session/callback transcoder architecture: isolated per-track loops, explicit buffer ownership, timestamp discipline reference. |
| 6 | [google/grafika](https://github.com/google/grafika) | `b1df331e89cffeab621f02b102d4c2c25eb6088a` | Apache-2.0 | Canonical MediaCodec buffer-drain patterns (input/output loop, EOS flags) against which our WAV decode loop was compared. |
| 7 | [SysAdminDoc/ClearCut](https://github.com/SysAdminDoc/ClearCut) | `997fdaa91bf94ca2a657f6ad064e73d80850ea26` | MIT | Media3+Compose editor structure; notable: it ships a dedicated `Media3TrimOptimizationInstrumentationTest`, corroborating that trim optimization is a behaviour-changing path to treat with care. |
| 8 | [fahimfarhan/SimpleVideoEditor](https://github.com/fahimfarhan/SimpleVideoEditor) | `acd1b4c20b3c2be1b672c8a539c81bad933fbdf0` (dev) | MIT | Minimal Mp4Composer-based trim/crop editor; comparison point for scope creep. |
| 9 | [devhyper/open-video-editor](https://github.com/devhyper/open-video-editor) | `1be6279778d032afe85891bda033fae8bd3e103e` | GPL-3.0 | **Structure/UX study only. No code read for reuse, nothing copied.** |
| 10 | [LLhon/Android-Video-Editor](https://github.com/LLhon/Android-Video-Editor) | `63d47268f624aaf2119e9376e5f261f69d2b34e0` | none | **Structure study only. No code copied.** |

---

## 2. Confirmed bugs (code-inspection proven, with file:line)

### Shared / cross-tool

| ID | Sev | Bug | Evidence |
|----|-----|-----|----------|
| S-1 | **P0** | Numeric export folders: Photo-Picker URIs (`…/media/1001251403`) yield no usable `DISPLAY_NAME` on ColorOS, and the fallback is `uri.lastPathSegment` — the numeric picker id — which then becomes the folder name via `sanitizeBaseName` (digits pass through). | `HomeScreen.kt:647` (`displayName()`), `ChooseVideoScreen.kt:538` (`chooseDisplayName()`), `MergerScreen.kt:678` (falls back to `"video"`, losing the real name), `SplitPlanner.kt:116` (`sanitizeBaseName` accepts all-digit stems). |
| S-2 | **P1** | Stream-copy loops in Trim-Fast and Audio-M4A reuse a fixed 2 MB direct buffer **without `clear()` and without growth** — the exact failure class that broke Splitter clip 1 (buffer position creeps until reads fail / truncate mid-file). Splitter already has the fix (`SampleBufferSizing` + clear/grow/retry); the other two loops were never upgraded. | `TrimExportWorker.kt:228` (alloc), `:246` (read); `AudioExtractWorker.kt:249` (alloc), `:263` (read). |
| S-3 | **P1** | Stream-copy writes **raw source timestamps** with no per-clip rebase and no per-track monotonic clamp; a negative-priming first audio sample aborts the whole Splitter copy (`timeUs < 0 → break`), and backward/out-of-order AAC or edit-list timestamps can make `MediaMuxer.writeSampleData` throw. | `SplitExportWorker.kt:356` (abort on negative), `:459` (raw pts); `TrimExportWorker.kt:240`, `:251`; `AudioExtractWorker.kt:262` (rebases globally but no monotonic clamp). |
| S-4 | **P1** | `MediaMuxer.addTrack()` receives the extractor's raw track format with no sanitized fallback; vendor-specific format keys can make `addTrack` throw on some devices, surfacing only as a generic copy failure. | `SplitExportWorker.kt:290` (`openClip` addTrack loop); same pattern `TrimExportWorker.kt:233`, `AudioExtractWorker.kt:257`. |
| S-5 | **P2** | Truncated stream-copies can still call `muxer.stop()` and report success at the copy layer; honesty is currently rescued only by downstream closed-file probes. Copy loops should fail themselves when zero samples were written. | `TrimExportWorker.kt:260` (`trackMap.isEmpty()` is the only gate); `AudioExtractWorker.kt:283`. |

### Tool 9 — Compressor (P0 cluster)

| ID | Sev | Bug | Evidence |
|----|-----|-----|----------|
| C-1 | **P0** | **Requested bitrate never reaches an encoder on the default path.** Same-size Original-cap encodes skip the `Presentation` effect entirely, and `exportMerged` always enables Media3 trim optimization. A no-effect, no-trim `EditedMediaItem` is eligible for Media3's mux/transmux optimisation, in which the `EncoderFactory` (and its requested bitrate) is never consulted — output size is then independent of Quality/Target settings, exactly as reported on the Oppo (34.19 MB vs 34.18 MB). | `CompressExportWorker.kt:122` (effect only when resizing; comment at `:129` documents the skip), `ExactTransformerExporter.kt:233` (`experimentalSetTrimOptimizationEnabled(true)` unconditional in `exportMerged`), `:337` (same in `runItems`). Media3 `DefaultEncoderFactory` javadoc also warns requested settings *"may be ignored to improve encoding quality"*, so even on the encode path the choice must be observed, not assumed. |
| C-2 | **P1** | VBR is requested for Target-Size mode too. On Qualcomm hardware encoders VBR routinely overshoots a size target; LightCompressor (Apache-2.0) uses explicit CBR for predictable size. | `CompressExportWorker.kt:141` (`BITRATE_MODE_VBR` unconditional). |
| C-3 | **P1** | `plan.alreadySmaller` (source already fits the MB target) is computed but ignored by the worker — it re-encodes anyway, producing a *larger* file. | `CompressPlanner.kt:105` sets the flag; `CompressExportWorker.kt:111` consumes `plan` without checking it. |
| C-4 | **P1** | A "compressed" output that is **not smaller** is still published; the screen only shows an amber warning afterwards. | `CompressExportWorker.kt:203` (unconditional `publish`), `CompressorScreen.kt:692` (post-hoc warning row). |
| C-5 | **P1** | No diagnostics anywhere: encoder codec name, requested kbps and actual kbps are never logged or surfaced, so on-device encoder behaviour (e.g. QTI clamping) is unverifiable in beta. | whole `CompressExportWorker.kt` (no `Log.*`, no diagnostic result keys). |

### Tool 1 — Splitter (remaining P0/P1 paths after the buffer fix)

| ID | Sev | Bug | Evidence |
|----|-----|-----|----------|
| SP-1 | **P1** | Negative-timestamp sample (AAC priming/edit-list) terminates the entire sequential copy instead of being skipped. | `SplitExportWorker.kt:356` (`if (timeUs < 0) break`). |
| SP-2 | **P1** | Clip rollovers write continuation clips with absolute source PTS (no rebase); combined with per-track non-monotonic priming samples this is the remaining `writeSampleData` throw path inside a clip. | `SplitExportWorker.kt:459` (`presentationTimeUs = timeUs`), rollover at `:361`. |
| SP-3 | **P1** | A sample that still cannot be read after buffer-growth retries aborts the whole export; one unreadable sample should be dropped (counted, diagnosed) instead of killing every remaining clip. | `SplitExportWorker.kt:420` (grow-retry exhaustion → `failedClip`), `:447` (size<0 → outer break at `:452`). The previously reported generic message also predates the detailed suffix now appended at `:523`, i.e. the device report was from the pre-fix build — but SP-1/SP-2 remain real paths in current code. |
| SP-4 | **P2** | By-Size enumeration on API < 28 measures samples by reading into a fixed 4 MB scratch; a >4 MB sample measures as −1→0 and can under-plan part sizes (bounded by the planner's oversized-GOP handling). | `SplitExportWorker.kt:600`. |

### Tools 2–8, 10 (P1/P2 findings feeding PR 2)

| ID | Sev | Tool | Bug | Evidence |
|----|-----|------|-----|----------|
| T-1 | P1 | Trimmer | Fast-copy buffer defect = S-2; raw-PTS defect = S-3. | `TrimExportWorker.kt:228,246,251` |
| T-2 | P2 | Trimmer | `copyRange` returns true after a mid-file read failure if the muxer stops cleanly; relies on `probeClip` to catch truncation. | `TrimExportWorker.kt:248,260` |
| R-1 | P2 | Rotate/Flip | 180°-only correction is applied through Transformer's rotation handling, but if the device retriever-independent metadata shortcut engages, validation accepts either coded size — correct, yet the preview/export parity for odd-dimension sources relies on that tolerance rather than a pinned output size. No functional defect proven; listed for PR 2 verification pass. | `RotateExportWorker.kt:170`, `ClipExportSupport.kt:53` |
| CR-1 | P2 | Crop & Resize | Full-frame rect + Original resolution still pays a full re-encode (Crop+Presentation). Correct but wasteful; a stream-copy shortcut is unsafe with rotation metadata, so this stays a speed note, not a correctness fix. | `CropExportWorker.kt:160` |
| M-1 | P2 | Merger | Canvas is pinned to the **first** clip's display size; a portrait clip merged after a landscape first clip is heavily letterboxed. Disclosed by design (segment silence is already counted via `MergePlanner.silentSegmentCount`), but the screen should warn when aspect classes differ. | `MergePlanner.kt:97` (`resolveOutputSize`), `MergeExportWorker.kt:105` |
| M-2 | P2 | Merger | Per-clip effective duration uses the shortest A/V track, so a clip whose audio track metadata is shorter than its video is silently truncated in the total. | `MergeExportWorker.kt:231` |
| SPd-1 | P2 | Speed | Slow-motion (<1×) relies on Media3 frame duplication — motion is stepwise, not interpolated. Documented limitation, not a defect. | `SpeedExportWorker.kt:93` |
| A-1 | P1 | Audio Extractor | M4A copy buffer defect = S-2; no monotonic clamp = S-3. WAV path feeds the decoder without an explicit input-buffer reset (works because MediaCodec resets dequeued buffers, but dense loops should not depend on it). | `AudioExtractWorker.kt:249,263`; WAV feed `:353` |
| F-1 | P2 | Video→Images | 180° rotation is not corrected by the adaptive upright guard (aspect-class test cannot see 180°); fully-rotated sources depend on the retriever applying rotation. | `FrameExtractWorker.kt:231` |
| F-2 | P2 | Video→Images | Full-resolution bitmap + rotated copy coexist briefly (peak ≈2× frame bytes) — OOM risk on 4K sources on low-RAM devices. `getScaledFrameAtTime` (API 28+) avoids the oversized intermediate for GIF. | `FrameExtractWorker.kt:206`; `GifExportWorker.kt:167` |
| G-1 | P1 | Video→GIF | A frame the retriever cannot grab is silently skipped while every written frame keeps the same delay, so the GIF plays faster/shorter than the planned range without notice. Skipped delays should accumulate onto the next written frame. | `GifExportWorker.kt:172` (`?: continue`), `:184` (`writer.writeFrame(pixels, plan.delayCs)`) |
| G-2 | P2 | Video→GIF | Same 180° upright limitation as F-1. | `GifExportWorker.kt:197` |

### Already-correct (verified during audit, do not regress)

- Splitter Fast buffer clear/grow/retry + EOS handling and detailed failure
  suffixes (v0.12.1) — `SplitExportWorker.kt:396-471`, `SampleBufferSizing.kt`.
- Closed-file validation before publish on every tool (`ClipExportSupport.probeClip/probeAudio`, GIF header check).
- Merger forces re-encode via a pinned `Presentation` on every item (never transmux) — `MergeExportWorker.kt:105`.
- Speed uses the modern `EditedMediaItem.setSpeed(SpeedParameters(...))` API, never deprecated factories — `SpeedExportWorker.kt:93`.
- Compressor planner math (quality fractions, target-size derivation, floors/clamps) is unit-tested; the failure was downstream of the planner, in encoder-path selection.
- Zero `INTERNET`/broad storage permissions; SAF custom-folder publishing with MediaStore fallback (`ExportFolder.kt`, `ClipExportSupport.publish*`).

---

## 3. Fix plan (Phase B)

**PR 1 (P0)** — Compressor root cause C-1…C-5 (force encode path: trim
optimization off + always-on `Presentation`; CBR for Target-Size; diagnostic
`Codec.EncoderFactory` wrapper reporting codec name / requested kbps / actual
kbps; refuse to publish a non-smaller result; honour `alreadySmaller`),
Splitter remaining paths SP-1…SP-3 (skip negative-PTS samples, per-clip
timestamp rebase with per-track monotonic clamp — new pure-Kotlin
`TimestampRebaser`, drop-and-count unreadable samples instead of aborting),
and S-1 folder naming (shared `PickedVideoNames` resolver + numeric-stem
rejection in `sanitizeBaseName`, clean `Cutline_<timestamp>` fallback).
Regression tests: planner target monotonicity + clamps, `TimestampRebaser`,
video-name policy, numeric sanitize.

**PR 2 (P1)** — S-2/S-3/S-4/S-5 applied to Trimmer-Fast and Audio-M4A copy
loops (clear/grow/retry buffer, rebase+clamp, sanitized `addTrack` fallback,
zero-sample honesty), A-1 WAV input-buffer reset, G-1 GIF skipped-frame delay
accumulation, F-2 scaled frame grabs on API 28+.

P2 items are documented above; those that are limitations by design
(CR-1, SPd-1, M-2) stay documented rather than patched blindly.

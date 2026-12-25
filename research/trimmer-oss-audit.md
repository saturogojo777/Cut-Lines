# Phase 2 Trimmer — OSS Code & Issues Audit (2026-12-25)

Scope: frame-accurate trim (Exact re-encode) for Cutline Trimmer + Splitter Exact mode.
Rule: Apache-2.0/MIT/BSD code may be studied; GPL/AGPL reference-only, never copied.
All findings below are from pinned sources inspected this session (no code copied).

## 1. Media3 Transformer 1.11.1 — API facts (pinned tag `1.11.1`, androidx/media)

Verified directly from source (`libraries/transformer/.../Transformer.java`,
`EditedMediaItem.java`, `ProgressHolder.java` at tag 1.11.1):

- **Trimming is done via `MediaItem.ClippingConfiguration`**
  (`setStartPositionMs`/`setEndPositionMs` on the `MediaItem`), wrapped in an
  `EditedMediaItem`. There is no `EditedMediaItem.setTrim(...)` in 1.11.1.
- **Start API:** `transformer.start(EditedMediaItem, String outputPath)` (also
  `start(Composition, String)` and `start(MediaItem, String)`).
- **Listener:** `onCompleted(Composition, ExportResult)`,
  `onError(Composition, ExportResult, ExportException)`,
  `onFallbackApplied(Composition, ExportResult)`. Default-empty interface methods.
- **Progress:** poll `transformer.getProgress(ProgressHolder)`; returns a
  `@ProgressState` (`PROGRESS_STATE_AVAILABLE` etc.); on AVAILABLE read
  `progressHolder.progress` (plain `int` 0–100, class is `@UnstableApi`).
- **Looper/threading (critical):** `Transformer.Builder` defaults to the creating
  thread's Looper **or the main Looper** when created off-looper, and *all*
  Transformer calls must happen on that Looper (`Builder.setLooper(...)` exists).
  Consequence: in a WorkManager `CoroutineWorker` (no Looper) we must create a
  dedicated `HandlerThread` Looper, call `setLooper(thatLooper)`, and confine
  build/start/getProgress/cancel to it. Building on the worker thread silently
  binds to the **main** Looper — a classic source of ANR/jank bugs.
- **`experimentalSetTrimOptimizationEnabled(true)`** (`@ExperimentalApi`):
  transcodes as little as possible and transmuxes the rest; single-asset MP4
  only; if segments can't be stitched it discards progress and falls back to a
  full export automatically (**safe to enable**). `ExportResult.optimizationResult`
  reports whether it applied.
- **`experimentalSetMp4EditListTrimEnabled(true)` — do NOT enable:**
  throws `IllegalStateException` when its preconditions aren't met (e.g. no
  transcoding happening, non-supporting muxer). Crash risk outweighs benefit;
  players also vary in edit-list respect. Decision: leave disabled, document why.

## 2. Real androidx/media issues that shape our design

- **#3357 — VFR stall:** Transformer export *permanently stalls* then watchdog
  aborts with "Muxer error" on VFR input with long gaps between video samples
  (1.10.1 reported; Pixel 9/Android 16, ~1,850 production occurrences). Mitigation
  in our exporter: progress-stall watchdog — if progress % is unchanged for
  180 s while running, cancel and fail honestly instead of hanging forever.
  (`https://github.com/androidx/media/issues/3357`)
- **#3501 — Opus pre-roll duplication:** transmuxed Opus audio of a *later
  clipped item in a sequence* keeps pre-roll from before clip start, duplicating
  audio at the junction. Reproduces on 1.11.1. Our exports are single-item
  compositions (no sequence junctions), lowering exposure; we still validate
  every output's tracks + duration before publishing.
  (`https://github.com/androidx/media/issues/3501`)
- Carry-overs from the Phase 1 audit: **#3647** (B-frames past trim end in
  transmux — closed-file duration validation catches overruns) and **#921**
  (audio shorter than video — clamp to shortest track). Both still apply to
  Exact inputs; validation tolerances are unchanged (−600 ms / +2 s).
  (`https://github.com/androidx/media/issues/3647`,
  `https://github.com/androidx/media/issues/921`)

## 3. OSS trimmer implementations studied

| Repo | License | Approach | Verdict for Cutline |
|---|---|---|---|
| `a914-gowtham/android-video-trimmer` ★420 | NOASSERTION (unclear) | Since 1.8.0 uses **Media3 Transformer** for transcoding (previously ffmpeg-kit, now deprecated upstream) | Validates the Transformer route for Exact. License unclear → **behavior reference only, no code copied**. |
| `AndroidDeveloperLB/VideoTrimmer` ★149 | MIT | Unmaintained fork of `titansgroup/k4l-video-trimmer`; older ExoPlayer + muxer-era trim | MIT code could be read, but unmaintained/muxer-based adds nothing over Transformer for Exact. **Reference only.** |
| `SuhasDissa/ClipFrames` ★4 | **GPL-3.0** | Frame-accurate clipping concepts | **GPL → reference only, never copied** (per AGENTS.md). |
| `freddyfang/android-video-trimmer` ★60, others | none stated | Various muxer/ffmpeg approaches | No license → no code use. |

Ecosystem conclusion: the maintained path in 2025-26 Android is Media3
Transformer (ffmpeg-kit is deprecated; hand-rolled muxer trimming is the Fast
path we already ship). Exact = Transformer + ClippingConfiguration, exactly as
`specs/splitter.md` anticipated.

## 4. Frame-stepping & handle UX findings

- ExoPlayer preview seeking lands on the requested frame accurately enough for
  ±1f review; the *step size* comes from fps. `MediaMetadataRetriever`
  `METADATA_KEY_FRAME_RATE` exists on API 30+ but is device-dependent and can
  return a nominal value; we parse defensively with a **30 fps fallback**.
- **VFR caveat:** on variable-frame-rate sources a fixed ±1f step is
  approximate (frame durations vary). This mirrors issue #3357's root cause
  class (VFR sample gaps). UI must not claim sample-perfect stepping on VFR;
  typed `MM:SS.mmm` entry remains exact regardless.
- Handle-drag pattern reused from Phase 1 Splitter: neighbor clamping with a
  hard minimum gap (`MIN_CLIP_MS = 500`), now between start/end handles instead
  of adjacent marks.

## 5. Decisions carried into `specs/trimmer.md`

1. Exact engine = Media3 Transformer **1.11.1** (`media3-transformer`,
   Apache-2.0 — the one approved new dependency), single-item compositions,
   dedicated HandlerThread Looper via `setLooper`, progress polling on that
   Looper, Cancel via `transformer.cancel()`, stall watchdog (180 s).
2. `experimentalSetTrimOptimizationEnabled(true)` ON (auto-fallback safe);
   `experimentalSetMp4EditListTrimEnabled` OFF (throws — crash risk).
3. Same closed-file validation + MediaStore publish path as Fast (shared code).
4. Exact unlocks on **both** Trimmer and Splitter; Fast stream-copy unchanged.
5. No GPL code; OSS repos above are behavioral references only.

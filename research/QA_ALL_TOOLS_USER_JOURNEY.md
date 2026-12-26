# Cutline — QA user-journey sweep (all 10 tools)

Date: 2026-12-26 · Baseline: `main` @ `ac23351` (v0.12.3-preview), follows
`research/FULL_10_TOOL_EXPERT_AUDIT.md`.

Method (reproducible without a device): for every tool we traced the full
user journey in code — pick → preview/probe → settings → plan → worker →
validation → publish → result/share — and cross-checked (1) screen↔worker
input-key contracts, (2) planner validation vs. screen guards (no silent
dead buttons), (3) error honesty (every failure path names its cause),
(4) oversize/edge inputs (unknown size/duration, tiny/huge durations,
rotation, missing audio), (5) memory paths (full-res bitmaps, direct-buffer
sizes), (6) cancel behaviour. On-device behaviour that cannot be proven in
CI is marked as such and covered by diagnostics instead of assumptions.

## Trigger case (Oppo A96 screenshot, 2026-12-26 10:18)

Compressor, Target Size “WhatsApp · 16 MB”, source 20.7 MB (MiB display) ·
1280×720 · ≈797 kbps · 03:38. Result refused:

> Result (21 MB) is not smaller … Encoder unknown · requested ~459 kbps · actual ~680 kbps

Arithmetic check: decimal 16 MB target over 218 s = 587 kbps total budget;
minus 128 kbps audio = **459 kbps video requested** ✓ planner correct.
Actual video ≈680 kbps (+48%) and output ≈ source size.

**Root cause (verified in Media3 1.11.1 sources):** our
`DiagnosticEncoderFactory` (PR 1) overrode only the two `create*` methods.
`Codec.EncoderFactory`’s defaults for `videoNeedsEncoding()` /
`audioNeedsEncoding()` return **false**, while `DefaultEncoderFactory`
returns true when settings are non-default. Transformer therefore took the
mux/transmux shortcut and **never called `createForVideoEncoding`** —
hence “Encoder unknown”, ignored bitrate, output ≈ original. Fix: delegate
all three decision methods verbatim (PR 3), plus a measured-overshoot retry:
if attempt 1 lands above the size budget (or not smaller), scale the
request by the measured ratio and encode once more, reporting the final
attempt’s codec/requested/actual.

## Per-tool findings

### Global journey (all tools)
- Pick naming: numeric picker ids rejected at pick time
  (`PickedVideoNames`/`VideoNamePolicy`, PR 1) — **verified**.
- Continue from Choose is always enabled even for a video whose metadata
  probe returns 0 duration; each tool re-probes and disables export with a
  stated reason instead (e.g. Compressor `validate()` problems list,
  Trimmer/Splitter plan reasons rendered in-app). Acceptable; documented P2:
  a friendlier “couldn’t read this video” gate in Choose would save a trip.
- Notification permission is requested at every export start; denial does
  not block export (in-app progress remains). P2 annoyance only.
- Cancel: every worker honours `isStopped`, deletes temps, and
  already-published clips stay published (Splitter) — **verified in code**.
- Share/Open-folder work for both MediaStore URIs and legacy file paths
  (`ExportShare.shareUri`) — **verified**.

### 1 · Splitter
Marks (min-clip and snap-back warnings rendered), By-Size budget
(keyframe-only cuts; oversized-GOP count surfaced), Fast/Exact toggle
(Size forces Fast in the request), part-count honesty incl. sub-GOP merges
— all verified. PR 3 adds: dropped-unreadable-sample count from the worker
(`KEY_DROPPED_SAMPLES`, PR 1) is now **shown** on the success screen —
previously it was recorded but invisible.

### 2 · Trimmer
Range parsing errors, TooShort/Invalid reasons rendered, Fast/Exact keys
match worker. Fast copy hardened in PR 2. No new findings.

### 3 · Rotate & Flip
Quarter-turn + flip state keys match; preview composition order matches
export (`ScaleAndRotateTransformation` flip-then-rotate). Validation
accepts the metadata-shortcut or baked sizes by design. P2 (unchanged):
odd-dimension pure rotations rely on that tolerance rather than a pinned
output size.

### 4 · Crop & Resize
Rect/aspect lock/resolution/layout keys match; Input→Output dims readout
present. P2 UX (documented, not patched blindly): the preview shows the
crop rectangle but not the FIT/FILL/STRETCH mapping into the preset frame,
and resolution presets pin a 16:9/9:16 box aspect — the readout line is
the honest signal, the preview is not WYSIWYG for layout.

### 5 · Audio Extractor
Range text parsing + validation errors shown; M4A rejects non-AAC with a
pointer to WAV; WAV 4 GB guard fires with an actionable message. PR 3:
decoder `getInputBuffer`/`getOutputBuffer` nulls (rare platform case) no
longer crash via `!!` — they retry/end the feed bounded.

### 6 · Merger
Add (max 10)/reorder/remove, probe-failure rejection with message, silent
-segment warning existed. PR 3 adds the missing **orientation warning**:
clips whose portrait/landscape class differs from the first clip’s are
counted (`MergePlanner.mismatchedOrientationCount`, unit-tested) and the
screen warns they will be letterboxed into the pinned canvas. P2
(unchanged): per-clip duration = shortest A/V track, so a clip with a
short audio-metadata track merges truncated — totals are computed from the
same rule, so the readout matches the output.

### 7 · Speed Changer
Discrete speed pills + output-duration readout; pitch modes map to the
modern `SpeedParameters` API; frame-rate cap prevents fps bloat above 1×.
P2 by design: slow-motion duplicates frames (steppy), keep-pitch uses
Sonic stretching (artifacts on music) — platform limits, documented.

### 8 · Video → Images
Single/Every-N/Equal-Count modes, 100-frame cap **is displayed**
(`plan.capped`), JPEG/PNG keys match. P2 (unchanged): 180°-only rotation
depends on the retriever applying track rotation (aspect test can’t see
180°); 4K grabs peak at ~2× frame memory during upright copy.

### 9 · Compressor
Estimate labelled “Estimate only — hardware encoders vary”; Quality mode
blocked with reason when size unknown; target presets + custom MB.
Screenshot case root-caused and fixed in PR 3 (see above): encoder-factory
delegation + overshoot retry + labelled refusal wording. Diagnostics line
now shows the real codec on the Oppo instead of “unknown”.

### 10 · Video → GIF
Span cap 20 s with rendered validation problems; export gated on plan.
PR 2 added skipped-frame delay carry-forward + skip count on success.
P2 (unchanged): 180° retriever dependence as in tool 8; long/high-fps
ranges are slow by nature (sequential retriever seeks).

## PR 3 fix list (this sweep)

1. **Compressor P0:** delegate `videoNeedsEncoding`/`audioNeedsEncoding`/
   `isVideoFormatSupported` in `DiagnosticEncoderFactory` (the screenshot bug).
2. **Compressor P1:** one-shot overshoot retry with measured scaling;
   refusal message labels result vs. original sizes inline with diagnostics.
3. **Audio P2→fixed:** WAV decoder buffer null-safety (no more `!!`).
4. **Merger P2→fixed:** letterbox/orientation-mismatch warning + planner test.
5. **Splitter honesty:** dropped-sample count shown after export.
6. Version 0.12.4 (code 6).

Everything else above is either verified-healthy or a documented P2
platform/design limitation — deliberately not “patched” by guessing.

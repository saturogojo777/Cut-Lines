# Phase 6 — Merger OSS Audit (Media3 1.11.1)

Date: 2026-12-25 · Base `2ae4ff5` (after PR #10) · One re-encoded composition export via the existing Exact pipeline.

## 1. Composition export path (pinned 1.11.1 source)

- `Transformer.start(Composition, String)` exists (Transformer.java:1042) — the multi-item path; the single-item overload wraps `EditedMediaItemSequence.fromSingleItem` into a `Composition`, so our existing Exact exports already run on this machinery.
- `EditedMediaItemSequence.Builder(Set<@TrackType Integer> trackTypes)` (EditedMediaItemSequence.java:121) is the current API: the set "determines which tracks will be included in this sequence's output". The vararg/list builders are `@Deprecated` (trackTypes = NONE/infer) — avoided.
- `Composition.Builder(EditedMediaItemSequence)` (Composition.java:70) — one sequence, items concatenated back-to-back. No overlap (overlap failure #2866 is out of scope by design).

**Decision:** one `EditedMediaItemSequence` built with an explicit track-type set, wrapped in one `Composition`, exported by one `Transformer` on the existing dedicated HandlerThread Looper with the 180 s stall watchdog (the #3357 VFR-stall class our Exact pipeline already guards).

## 2. Issue #3501 — Opus pre-roll duplication (open)

Transmuxed Opus audio of a later clipped item keeps pre-roll before the clip start, duplicating audio at sequence junctions. **Mitigation by construction:** every Merger item carries a `Presentation` effect (needed anyway for mixed sizes), which forces the decode/re-encode path — samples are never transmux-copied, so the pre-roll bug cannot apply. On-device checklist item: merge two clips with an audio junction and listen for doubling.

## 3. Issue #921 — A/V track-length mismatch (open)

Items whose audio and video tracks differ in length can sync-drift. Mitigation: the planner/worker use each clip's *effective* duration (shortest A/V track, same rule as Splitter) for the total-duration expectation, and closed-file validation compares the merged output against that total within the usual −600 ms/+2 s window. Device test: HD1 (audio shorter than video) at a junction.

## 4. Mixed audio presence (clip with audio + clip without)

No open issue reports compositions hard-failing on an audio-less item; the track-type set declares the output shape up front. Strategy:
- Probe every clip. If **any** clip has audio → sequence trackTypes = {AUDIO, VIDEO}; audio-less items contribute silent segments (no audio samples in their window, timestamps intact).
- If **no** clip has audio → trackTypes = {VIDEO} only (never request an audio track that cannot exist).
- UI badges each clip (sound / no sound) and discloses silent segments before export.

## 5. Mixed resolution / orientation / FPS

Every item gets `Presentation.createForWidthAndHeight(targetW, targetH, LAYOUT_SCALE_TO_FIT)` (letterbox to one canvas) — heterogeneous sizes/orientations/FPS all re-encode onto the same canvas. Target size from `MergePlanner`:
- **Match First** (default): first clip's *display* size (90°/270° rotation applied), even-ized (≥2).
- **1080p / 720p**: fit inside 1920×1080 / 1280×720 preserving aspect, **never upscaled**, even-ized.
FPS heterogeneity is handled by the encoder graph (re-encode); duration math uses effective durations, not frame counts.

## 6. Validation & failure honesty

Success only after `probeClip` passes on the merged temp (video track present + total duration in window). Too-few-clips, unreadable clip, codec, stall, and validation failures each surface their own message; nothing publishes speculatively. Output `<first>_merged.mp4` in `Movies/Cutline/<first>_merged/`; shared Open Folder on success.

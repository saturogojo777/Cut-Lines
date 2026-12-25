# Phase 6 Spec — Merger

Status: Approved direction (2026-12-25) · Audit: `research/merger-oss-audit.md`
Base: `2ae4ff5` · Zero new dependencies, zero manifest changes, no `INTERNET`.

## Scope
In: multi-clip concatenation (re-encode), reorder/remove, resolution strategy, web `#merger`.
Out: trimming clips (use Trimmer first), transitions/crossfades, audio mixing beyond concat, stream-copy merge (mixed codecs/sizes make re-encode the only honest path).

## A. Core (`core/merge/MergePlanner.kt`, JVM-tested)
- `ClipSpec(baseName, durationMs /*effective*/, codedWidth, codedHeight, rotationDegrees, hasAudio)` — worker-filled from probes; planner stays pure.
- `MAX_CLIPS = 10`. `validate(clips)` → Ok / TooFew (message) / TooMany / BadClip(index).
- List ops (pure): `moveUp`, `moveDown`, `removeAt` returning new lists (screen state mirrors them).
- `totalDurationMs(clips)` = sum of effective durations.
- `mergedBaseName(firstBase)` = `sanitize(first) + "_merged"`; `outputFileName(firstBase)` = `"<mergedBase>.mp4"`.
- `displaySize(clip)`: swaps w/h on 90°/270°; falls back to coded (or 1280×720) when unusable.
- `ResolutionPreset { MATCH_FIRST, P1080, P720 }`; `resolveOutputSize(clips, preset)`: MATCH_FIRST = first display size; P1080/P720 = fit-inside box preserving aspect of the *first* clip, scale ≤ 1 (never upscale); always even + ≥ 2.
- `anyAudio(clips)`, `silentSegmentCount(clips)` for UI copy.

## B. Export (`app/export/`)
- `ExactTransformerExporter.exportMerged(items, totalDurationMs, outputFile, onProgress, isCancelled)`: one `Transformer` on the existing dedicated Looper, same 180 s stall watchdog + cancel semantics as `runItems`. Each item carries `Effects([presentation])` so the path always re-encodes (also sidesteps #3501 transmux pre-roll).
- `MergeExportWorker` (ID **4216**): inputs `uris[]`, `names[]`, preset. Probes each clip itself (tracks, effective duration = shortest A/V, coded dims + rotation) → `MergePlanner` validation → builds items → `EditedMediaItemSequence.Builder(trackTypes)` (AUDIO iff any clip has audio) → `Composition` → exportMerged → `probeClip(total)` → publish `Movies/Cutline/<mergedBase>/<mergedBase>.mp4`. Outputs `first_uri/save_path/progress/error`. Cancel → false → temp cleanup in `finally`.

## C. UI (`MergerScreen`, locked B&W, mirrors Crop)
- Open-first: Photo Picker (single-pick per Add tap, appended — chosen over `PickMultipleVisualMedia` for API-level safety), seeded with the Home-picked first clip.
- Clip list rows: name, duration · size · sound/no-sound badge, **Move up / Move down / Remove** actions; **Add Video** button (max 10).
- Readout: `N clips · total MM:SS`; resolution pills (Match First / 1080p / 720p) with output-size readout; amber disclosure: "Merging re-encodes — quality preserved, takes longer on big files" + silent-segment note when mixed audio.
- CTA `Merge Video (N clips)`; Running (progress+Cancel) / Success (saved path + **Open Folder** + Done) / Failed (Try again).
- Home tile → picker → `Route.Merger`; Tool-placeholder guard includes `MERGER`.

## D. Web (`#merger`)
Open-first workspace mirroring the app: empty state (Choose Videos, `multiple` file input), clip list (name + duration when metadata loads), Move up/Move down/Remove, total-duration readout, resolution pills (Match First/1080p/720p), re-encode + zero-upload disclosure, CTA → honest in-app note. Grid tile leaves Coming-soon set. Escape/back close; `[hidden]` guard untouched.

## E. Edge cases
<2 clips (CTA disabled + planner message) · 11th clip refused (`MAX_CLIPS`) · unreadable/corrupt clip mid-list (worker fails naming it) · all-silent merge (video-only output) · mixed orientation (letterbox on first clip's canvas) · 4K-heavy list (re-encode time disclosed) · cancel mid-export (temps cleaned, nothing published) · duplicate adds (allowed — same file twice is a legit loop).

## F. Verification gate
Core unit tests (validation caps, move/remove, totals, size strategies incl. rotation swap + never-upscale + even dims) · lint+tests+APK in CI · `node --check` + leak gate · jsdom (Merger open/empty/back, pills, existing flows, 0 errors) · PR green both workflows → merge → post-merge CI + Vercel check → tracker row (CI Compiled=Yes, Device Tested=No) → Oppo A96 checklist (audio junction #3501 listen test, silent-segment, portrait+landscape mix, reorder).

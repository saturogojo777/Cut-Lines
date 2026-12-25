# Phase 5 Spec — Audio Extractor + Splitter `By Size (MB)` + `Open Folder`

Status: Approved direction (2026-12-25) · Audit: `research/audio-extract-oss-audit.md`
Base: `84f2cee` · Zero new dependencies, zero manifest changes, no `INTERNET`.

## Scope
In: Audio Extractor (`.m4a` stream-copy, `.wav` decode) · Splitter `By Size (MB)` Fast mode · `Open Folder` on all export success screens · Web parity (`#audio`, Splitter `By Size`).
Out: MP3 output (spike recorded; dedicated follow-up PR), Transformer audio path, audio editing/trimming beyond optional range, any network/upload.

## A. Core planners (pure Kotlin, JVM-tested)

### `AudioExtractPlanner` (`core/audio/`)
- `inspect(mime, channels, sampleRate, durationMs)` → track present? codec family?
- `check(format, mime)`:
  - `M4A`: copyable iff mime is `audio/mp4a-latm` (AAC). Else Invalid with cause + "use WAV".
  - `WAV`: any decodable mime (`audio/*` non-empty). GTK-level codec absence surfaces at worker decode time as an honest failure.
- `validateRange(durationMs, startMs, endMs)`: 0 ≤ start < end ≤ duration, ≥ `MIN_CLIP_MS` (500) when ranged.
- `outputFileName(base, format)` → `<base>_audio.m4a` / `<base>_audio.wav`.
- `isUsableAudio(...)` guards (channels ≥ 1, sampleRate ≥ 1, duration > 0).

### `SplitPlanner` extension — By Size
- `SampleInfo(timeUs, sizeBytes, isSync)`; `SizePreset { MB_16(16), MB_25(25), MB_50(50), CUSTOM }`; `budgetBytes(mb) = mb * 1_000_000` (decimal MB, conservative vs WhatsApp's 16 MB).
- `planBySize(samples, budgetBytes, minClipMs=500)` → `List<SizePart>`:
  - GOP-walk: accumulate from a sync sample; cut at the next sync sample **before** exceeding budget (a part never ends mid-GOP).
  - `oversized = true` when one GOP alone exceeds budget (part = that GOP; honest UI warning).
  - Min-clip merge: parts < 500 ms merge into the next part (may exceed budget; flagged via `oversized` only when GOP-driven — merge overflow is size-driven, not GOP-driven; keep flag meaning strictly "single GOP > budget").
  - Empty/degenerate sample lists → empty list (worker fails honestly).
  - Final part may be short (no min-clip merge past end).
- Threading through existing `ClipRange(index, startMs, endMs)` (µs→ms floor; starts are exact sync times).

## B. Workers (`app/export/`)

### `AudioExtractWorker` (ID 4215, temp `audio_export_$id`)
Inputs: uri, base, format (`m4a`/`wav`), optional startMs/endMs, reported duration.
- Probe first audio track (mime/channels/rate/duration); planner checks (no-audio / codec / range) → failure with planner reason.
- Foreground notification ("Extracting audio…"), permille progress, Cancel via `isStopped`.
- **m4a:** select audio track, `MediaMuxer(MUXER_OUTPUT_MPEG_4)`, addTrack(extractor format), start, copy samples in [start,end) rebased to 0. Progress by sample time.
- **wav:** `MediaCodec` decode → PCM16 LE written manually; 44-byte placeholder header, patched on finish (sizes, byteRate, blockAlign); >4 GB data → honest failure. Progress by PTS.
- Validation before publish: non-zero size; `probeAudio` (extractor track + duration window −600ms/+2s) for m4a; RIFF/data-size duration window for wav.
- Publish: `Music/Cutline/<base>/` (Audio collection Q+; legacy `files/Music/Cutline/<base>/`). Outputs `first_uri`, `save_path`, `folder_path` (`Music/Cutline/<base>`).
- MP3: not accepted by worker (UI pill disabled; worker format unknown → failure "Unsupported format").

### `SplitExportWorker` — Size mode
- Inputs: `KEY_SPLIT_MODE` (`marks` default | `size`), `KEY_BUDGET_MB` (Float).
- Size mode ⇒ Fast only (Exact ignored with UI preventing selection).
- Enumerate video-track samples once (timeUs, size, SYNC flag) → `SplitPlanner.planBySize` → `ClipRange`s → existing snap/copy/probe/publish loop unchanged (starts already sync-aligned; snap count 0).
- Outputs add `KEY_PART_COUNT`, `KEY_OVERSIZED` (count); success message in UI uses them.

### `ClipExportSupport` additions
- `publishAudio(context, source, displayName, baseName, mimeType)` → `Music/Cutline/<base>/`.
- `probeAudio(file, expectedMs, isWav)`: extractor-based track+duration window; wav via header math.

### `OpenFolder` helper (`app/export/OpenFolder.kt`)
`openExportFolder(context, firstUri, folderPath, mimeType)`:
1. Folder intent: `ACTION_VIEW` + `DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", "primary:$folderPath")`, type `vnd.android.document/directory`.
2. File intent: `ACTION_VIEW` on MediaStore content URI (if present).
3. Fallback: Toast with folder path. First success wins; `runCatching` around starts. Never crashes.

## C. UI (locked B&W, mirrors Rotate/Crop screens)
- **AudioExtractorScreen:** probe (codec label, channels, sample rate, duration); format pills `M4A` / `WAV` / `MP3 · soon` (disabled); Full-clip switch → Start/End text fields (MM:SS) validated by planner (red row on error); `Extract Audio` CTA; Running (progress+Cancel) / Success (saved path + **Open Folder** + Done) / Failed (Try again). No-audio video → planner-style red row, CTA disabled.
- **SplitterScreen:** split-mode pills `By Marks` / `By Size`; size pills `16 MB` / `25 MB` / `50 MB` / `Custom MB` (Custom → number dialog, MB>0); Exact pill disabled in Size mode (note shown). IO-enumerates samples when Size selected → preview readout "≈N parts · ≤X MB each" + amber oversized-GOP warning when flagged; CTA label/size gating uses preview plan. Success adds **Open Folder** (existing Open-file kept).
- **Trimmer/Rotate/Crop:** Success gains **Open Folder** (needs `firstUri` plumbed into their Success states).
- **Home/MainActivity:** `AUDIO` tile → Photo Picker → `Route.AudioExtractor`; Tool-placeholder guard includes `AUDIO`.

## D. Web parity
- `#audio` section: open-first workspace, empty state (`auEmpty`, `data-pick="audio"`), back button, minimal transport, info line (duration + size when loaded), format pills (`.m4a` selected; `MP3 · planned` disabled), Full-clip checkbox + start/end inputs (format-only validation), `Extract Audio` CTA → honest Android-app note.
- `#splitter`: `By Marks`/`By Size` toggle row; size pills 16/25/50/Custom + custom MB input; estimate readout from `file.size` (`≈N parts`) + honest exact-cuts-in-app note; completion note mentions phone `Open Folder`.
- Grid: Audio Extractor → workspace (leaves Coming-soon set). `pickerTarget="audio"`, Escape closes `#audio`. `[hidden]` guard untouched.

## E. Edge cases
No audio track (planner reject) · Opus/AC-3/MP3 source with M4A (reject → WAV suggested) · missing decoder (worker honest failure) · ranged extraction start offset (AAC priming ≤ ~50 ms) · WAV >4 GB (reject) · By Size single GOP > budget (oversized part + warning) · By Size budget ≥ whole file (1 part) · tiny budget (min-clip merges) · ColorOS folder intents (cascade + toast) · cancel in every worker (temp cleanup, nothing published).

## F. Verification gate
Core unit tests (planner + size partitioning incl. oversized-GOP/min-clip/WhatsApp-16MB cases) · `node --check` + leak gate · jsdom suite (previous flows + audio open/empty/pick/back, By Size toggle/pills/custom, 0 errors) · CI green (android+web) → merge → post-merge CI + Vercel check → tracker row (Device Tested **No**) → Oppo A96 checklist (no-audio video, Opus/WAV fallback, By Size vs WhatsApp, Open Folder on ColorOS 13).

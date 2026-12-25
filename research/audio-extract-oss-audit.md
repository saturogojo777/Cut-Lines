# Phase 5 — Audio Extractor OSS Audit (Media3 1.11.1)

Date: 2026-12-25 · Base `84f2cee` · Ships `.m4a` stream-copy + `.wav` decode. MP3 researched only.

## 1. `.m4a` engine candidates

**A. Manual stream copy** (`MediaExtractor` → `MediaMuxer`, `MUXER_OUTPUT_MPEG_4`):
Android MediaMuxer docs: MP4/WebM/3GP containers; single audio track supported on all API levels. Same copy loop Splitter Fast already uses for A/V, audio track only is simpler. AAC samples copy bit-exact: instant, zero quality loss, tiny temp files. Codec support in the MPEG-4 writer is the constraint (see §2).

**B. Transformer** `EditedMediaItem.setRemoveVideo(true)` (exists + tested in 1.11.1; `ExportTest`, `TransformerEndToEndTest` use it): audio path either transmux-copies encoded samples or re-encodes via MediaCodec depending on effects/codec compatibility — behavior not guaranteed/sample-identical, and known audio quirks exist: #3649 (Transformer rejects valid MP3s with trailing metadata, open), #3501 (transmuxed Opus in clipped sequences keeps pre-roll, open). Also drags the whole Transformer graph for a copy job that needs none of it.

**Decision: A for `.m4a`; MediaCodec-decode → manual WAV for everything else.** No Transformer involvement in Phase 5 audio.

## 2. Codec matrix (the honest gate)

| Source audio | `.m4a` copy | `.wav` decode | Notes |
|---|---|---|---|
| AAC (`audio/mp4a-latm`) | ✅ copy | ✅ | The phone-camera default; the 99% path |
| MP3 (`audio/mpeg`) | ❌ planner rejects | ✅ decode | MP4-muxer MP3 track support is device-dependent — never relied on |
| Opus (`audio/opus`, WebM/MP4) | ❌ | ✅ decode | MediaMuxer MPEG_4 has no Opus; WebM muxer could, but output must be `.m4a` |
| AC-3 / E-AC-3 | ❌ | ✅ if licensed decoder present | Some chipsets lack AC-3 decode → worker fails honestly |
| PCM (`audio/raw`) | ❌ | ✅ (re-wrap) | Rare in `.mp4` |
| AMR / other | ❌ | ✅ if decodable | — |
| **No audio track** | ❌ | ❌ | Planner rejects up front: "This video has no audio track" |
| Unknown/empty mime | ❌ | ❌ | Same rejection |

WAV details: `MediaCodec` decode of any supported codec → interleaved PCM16 LE (the output format of virtually all Android audio decoders) → manual 44-byte RIFF header patched at finish. Guards: data > 4 GB−44 reject; duration validated after write; sample rate/channels from decoder output format. AAC priming on ranged starts ≤ ~50 ms (documented, acceptable for extraction).

## 3. Range extraction
Full-clip default. Optional start/end: extractor `seekTo(startUs, SEEK_TO_PREVIOUS_SYNC)` on the audio track, copy/decode samples with PTS in [start, end), rebase first copied PTS to 0. Planner validates 0 ≤ start < end ≤ duration and end−start ≥ 500 ms (mirrors `SplitPlanner.MIN_CLIP_MS`).

## 4. MediaStore destination
- Q+ (Android 10+): `MediaStore.Audio.EXTERNAL_CONTENT_URI`, `RELATIVE_PATH = "Music/Cutline/<base>"`, mime `audio/mp4` (`.m4a`) / `audio/x-wav`. Scoped-storage safe, no permission, IS_PENDING handled like video publish.
- Pre-Q legacy: app-specific `files/Music/Cutline/<base>/` (same convention as video).
- Rejected alternatives: `Movies/Cutline/<base>` (audio in Movies collection mis-files and gallery indexes it as video-less entries), `Downloads/` (generic, no app namespace).
- `Open Folder` (see §6) uses the same relative path.

## 5. MP3 spike — `reynierlabaut/audio2mp3-core` (research only)
Facts (GitHub API + README/Cargo.toml, 2026-12-25): Rust MP3 (MPEG-1 Layer III, CBR) encoder, **MIT OR Apache-2.0**, zero runtime deps, constant memory; PCM S16/F32 1–8 ch 8–192 kHz in (with resample/downmix), Xing info frame for gapless duration; C FFI (`include/audio2mp3.h`) + `crates/audio2mp3-jni` building `libaudio2mp3.so` for arm64-v8a/armeabi-v7a/x86_64, **16 KB-page aligned**, direct-`ByteBuffer` JNI, in production use in the BeatStream Android app. Repo is tiny (161 KB), v0.2.0, rust-version 1.88, single maintainer, 0 stars, some docs in Spanish.

Cost to Cutline if adopted later: Rust cross-compile in CI (cargo + NDK per ABI) **or** vendoring prebuilt `.so` (supply-chain + alignment re-verification each bump), JNI glue (~100 lines), our existing MediaCodec PCM front-end reused, +~0.3–1 MB/ABI APK. No platform MP3 *encoder* exists (MediaCodec decodes MP3 only), and Transformer encodes AAC into MP4 — so MP3 genuinely needs this (or similar) native encoder.

**Verdict: dedicated follow-up PR**, with its own CI job building the `.so` from pinned source (no vendored binary trust), dedicated-`cargo-audit` pass, and device tests. Phase 5 UI shows `MP3 · soon` disabled so the promise is visible but never faked.

## 6. `Open Folder` (all exporters)
Scoped-storage-safe cascade (`app/export/OpenFolder.kt`):
1. Folder intent — `ACTION_VIEW` on `DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", "primary:<folderPath>")` with type `vnd.android.document/directory`. Works on AOSP Files; Oppo ColorOS 13's file manager may or may not register this MIME — hence fallbacks.
2. File intent — `ACTION_VIEW` on the published MediaStore content URI (opens the clip/audio in its viewer).
3. Toast with the folder path. First success wins; every attempt `runCatching` — the button never crashes or dead-ends.

## 7. Splitter `By Size (MB)` algorithm (pure-Kotlin planner)
Input: real per-sample `(timeUs, sizeBytes, isSync)` enumerated by `MediaExtractor` (no decode), budget bytes with **1 MB = 1,000,000** (decimal — staying ≤ WhatsApp's 16 MB under either interpretation).
- Walk samples; accumulate into current part; when the next sample is a sync sample and adding the whole upcoming GOP would exceed budget, cut at that sync sample. Parts therefore never end mid-GOP and (except below) never exceed budget.
- **Oversized GOP:** if a single GOP's bytes > budget, that GOP alone forms a part with `oversized = true` — the UI warns honestly ("one segment is larger than X MB — cuts only happen at keyframes").
- **Min-clip guard:** parts shorter than 500 ms merge forward into the next part (documented: size accuracy yields to the never-tiny-clip rule).
- Container overhead per part (moov etc., tens of KB) is not in sample bytes; UI copy says "about". Parts then feed the existing Fast loop unchanged (starts are exact sync times, snap count 0).
- WhatsApp target: 16 MB preset; a part is ≤ budget ≤ 16,000,000 B + container overhead — under WhatsApp's 16 MB document limit in practice; phone-test item verifies on-device.

## 8. Validation & failure honesty
Audio success only after closed-file probe: `.m4a` re-opened → audio track present, duration within −600 ms/+2 s of expected; `.wav` RIFF header data-size duration within the same window; non-zero size. No-audio, codec, range, decoder, and validation failures each surface their own plain message; nothing publishes speculatively. Cancel deletes temps via the existing `finally` pattern in every worker.

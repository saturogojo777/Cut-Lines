# OSS Research & Code Audit — Splitter (Phase 1)

**Status:** *Researched* (source + GitHub Issues inspected at pinned commits). No code copied. Date: 2026-12-24.

## 1. Repositories inspected (license + pinned HEAD)

| Repository | License | Pinned HEAD | Verdict for Cutline |
|---|---|---|---|
| `androidx/media` (Media3) | **Apache-2.0** | `c2ad13e8f34b72c4b4bf63bfa0af811e0f129e14` (latest tag `1.12.0-rc02`, 2026-12-21) | ✅ **Primary dependency candidate** (Phase 1, Ask First) — preview, clipping, stream-copy trim |
| `Michaeldcs/video-splitter` | ⚠️ **No LICENSE file** (README claims Apache-2.0 components) | `d8e36fb3b0914a3618e885ffea755c0360deed3d` | 🔶 **Architecture reference only** — strong design (StreamCopyEngine = MediaExtractor→MediaMuxer, TranscodeEngine = Media3 Transformer, WorkManager foreground export, Room clip list, zero INTERNET). Do NOT copy until license clarified. |
| `a914-gowtham/android-video-trimmer` | ⚠️ "MIT" claimed, API reports NOASSERTION + bundled FFmpeg | `9a241bba91272ef43a141e901ee33e34c2ca14b1` | 🔶 Ideas only. Its own issue tracker questions the MIT+FFmpeg combination (#108) and FFmpeg-kit retirement (#112). `AccurateCut=false` ≈ 1–3 s inaccuracy — evidence that "fast" keyframe paths must be honest in UI. |
| `AndroidDeveloperLB/VideoTrimmer` | **MIT** ✅ | `c15f1be0a1f9c7692318a1e78ce7680e2ae3bb65` | ✅ Reference OK (mp4parser/keyframe approach) — but unmaintained since 2020. |
| `illwiz/video-trimmer` | ⚠️ No license; derived from Telegram Android (**GPL**) | `6b765f9f14ab63b8f964153c791d5ce723f057fe` | 🛑 **Reference-only — never copy** (GPL provenance, MediaCodec + MP4 Parser). |
| `echoeyecodes/ClipClip` | ⚠️ No license + `ffmpeg-kit-full-gpl` (**GPL**) | `f344558b7d648790207686bafe52d0936aedb39f` | 🛑 **Reference-only — never copy.** Lessons only (below). |
| `pisces312/StreamClip` | **GPL-3.0** | — | 🛑 Reference-only. Confirms `-c copy` stream-copy speed story (seconds, no re-encode). |
| `arthenica/ffmpeg-kit` | LGPL-3.0 (GPL variants) — **ARCHIVED/retired** | `97760a31349439243487a99adbcde09e9dabe458` | 🛑 **Do not adopt** (retired 2025; license + 16 KB native alignment burden). |

## 2. Real GitHub Issues studied → lessons for Cutline

| Issue (pinned) | What went wrong | Cutline mitigation |
|---|---|---|
| `androidx/media#921` — Audio sync, mismatched track lengths (Media3 1.2.0) | Audio 3030 ms vs video 3000 ms drifts out of sync; clip-to-shortest helped only partially; fix `b9ec24a` (2024-05-17) covers audio **shorter** than video; audio **longer** than video still open | Clamp every mark to `min(video, audio)` duration; verify exported duration by decoding, not container metadata |
| `androidx/media#3527` — B-frames: frames before clip end dropped (`ClippingMediaPeriod` ends at first sample ≥ endUs **in decode order**) | 4 frames lost before cut on HEVC/H.264 with B-frames; fixed by `9ed7a947` ("Handle out-of-order frames in SampleQueue") in **Media3 1.11.0** | **Require Media3 ≥ 1.11**; regression-test B-frame sources at both cut points |
| `androidx/media#3647` — transmux exports frames **past** `setEndPositionMs` with H.264 B-frames (1.11.1) | Red frames after the cut appear in output (decode-order packets past end) | Verify frame count/timestamps of output; treat `startsAtKeyFrame`/trim-optimization flags carefully; test GOP-heavy inputs |
| `androidx/media#2435` — `FragmentedMp4Muxer` flags AAC samples `Sync="0"` | Audio unusable in ExoPlayer/Google Photos; FFmpeg 7.1+ drops audio track | Use standard `MediaMuxer` path; validate outputs in ≥2 players |
| `a914-gowtham#108` MIT + FFmpeg license violation question; `#112` FFmpeg-kit retired; `#113` deps vanished | License conflict + dead dependency | Never depend on FFmpeg kits; Media3/MediaCodec only |
| `ClipClip` README (author's own words) | (a) audio/video out of sync with subsequent cuts, (b) **foreground service crash on Android 12+** → WorkManager was the fix | WorkManager + properly-typed foreground service for exports; A/V sync verification in test matrix |
| `arthenica/ffmpeg-kit#1005` "Corrupted trim video", `#940` "Problem with -shortest", `#363` "Cannot trim — invalid data" | Stream-copy trims produce corrupt/short outputs on edge inputs | Bounds validation + output probe (duration, streams, decodability) after every export |
| `a914-gowtham` `AccurateCut=false` | "faster, less accuracy (approx. 1–3 s)" | Fast path snaps to keyframes — **UI must say so honestly** (show snapped markers) |

## 3. Decisions for Phase 1 Splitter (spec input)

1. **Stack:** Media3 (Apache-2.0, ≥ 1.11) for preview/clipping; **fast path** = `MediaExtractor → MediaMuxer` stream copy with keyframe snapping; **no FFmpeg, no native code**.
2. **Exact (frame-accurate) re-encode path:** deferred to Phase 2 (per approved roadmap) — Media3 Transformer.
3. **Export scheduling:** WorkManager + typed foreground service (ColorOS/Android 12+ lessons).
4. **Verification:** clamp marks to shortest track → export → probe output (duration within tolerance, A/V sync spot-check, plays in ≥2 players).
5. All new dependencies still require **Ask First** (license + 16 KB alignment check).

## 4. Honest status

- Researched: **Yes** (this document, pinned commits above)
- Code Written: **None yet**
- CI Compiled: n/a · Device Tested: n/a

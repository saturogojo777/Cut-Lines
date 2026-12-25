# Phase 10 — Video to GIF OSS Audit (encoder licensing + approach)

Licenses verified live via the GitHub repositories API (`license.spdx_id`,
2026-12-25). Rule for this phase: Apache-2.0 / MIT / BSD only — never GPL,
AGPL, or unlicensed code, and no new third-party dependency without asking
first (AGENTS.md). GIF encoding has no Android platform API
(`BitmapFactory` only decodes; `Movie` is deprecated; `MediaMuxer` cannot
write GIF), so an encoder is either adopted or written.

## 1. Candidate survey (verified licenses)

| Repo | License (API) | Verdict |
|---|---|---|
| `shaksternano/gif.kt` | MIT | Reference only. Kotlin Multiplatform GIF codec (NeuQuant/Octree quantizers, frame differencing, async API). Adopting it means a new KMP dependency — needs prior approval and is far heavier than this tool needs. Read for structure/behaviour comparison; no code copied. |
| `natario1/GIFCompressor` | Apache-2.0 | Reference only. Android library whose pipeline is built around external encoding tools rather than a self-contained streaming writer; not adopted. |
| `yuroyami/ImageKodec` | Apache-2.0 | Not adopted: 0-star, brand-new, encodes ~10 formats (badly oversized for one tool). |
| `nbadal/android-gif-encoder` (346★) | **NONE** | **Rejected.** The most-starred result is unlicensed (fork of the classic AnimatedGifEncoder lineage). Popularity does not cure a missing license. |
| `vince-styling/GifskiAndroid` | **NONE** | **Rejected.** Unlicensed wrapper; upstream Gifski is GPL-family. Doubly disqualified. |

## 2. Decision

Write our own small encoder in `:core` (`GifStreamWriter`), implemented
from the GIF89a format specification itself:

- Streaming API (`OutputStream`, one frame at a time) so the worker never
  holds more than one source bitmap in memory.
- Per-frame **local color tables via median-cut quantization** (≤256
  colors). A single global palette would smear quality across travelling
  shots; local tables cost 768 bytes/frame worst case and buy real quality.
- Standard GIF **LZW** (min code size from palette size, clear/EOI codes,
  ≤255-byte sub-blocks, dictionary reset at 4096 entries).
- Graphic Control Extension per frame with centisecond delays.
- `NETSCAPE2.0` looping extension only for loop-forever (loop count 0);
  "play once" omits the extension entirely (the GIF default).

Consequences: zero new dependencies (no approval needed), zero native code
(16 KB page-size alignment untouched), pure Kotlin over `IntArray` ARGB
(so the whole encoder is JVM-unit-testable in CI, like every other
planner in `:core`), and a license-clean provenance (our code, spec-driven
format facts).

## 3. Correctness strategy (no device, no local JVM)

GIF LZW's variable-width code packing is the classic interop trap. Before
porting anything to Kotlin, the exact algorithm is prototyped in Python
and verified by decoding with Pillow (libgif): random frames, >256-color
frames (forces quantization), long runs (forces code-size growth), and
enough distinct sequences to force the 4096-entry clear/reset. The Kotlin
port then mirrors the verified algorithm line-for-line and additionally
ships a decoder in its unit tests for index round-trips. Pillow also
validates the container bytes (header, LSD, NETSCAPE, GCE, trailer).

## 4. Frame extraction (Phase 8 lessons reused)

- `MediaMetadataRetriever.getFrameAtTime` with `OPTION_CLOSEST` on
  API 27+ (`Build.VERSION_CODES.O_MR1` guard — the Phase 8 correction),
  `OPTION_CLOSEST_SYNC` below, cross-fallback on null.
- Adaptive rotation guard: retriever rotation behaviour is
  device-dependent (AOSP applies container rotation, some vendors do not);
  correct by aspect class (mismatch only), exactly as Phase 8.
- One bitmap at a time: seek → optional rotate → scale → pixel array →
  recycle, then encode. Never accumulate frames.

## 5. Size honesty

GIF is uncompressed by modern standards: a 20 s × 15 fps × 640 px clip
can reach tens of MB. The planner caps span (20 s), fps (≤15) and width
(≤640) and the UI warns plainly before export and reports the real output
size after. Loop delays are centiseconds (GIF resolution); fps presets
map to 20/12/10/8/7 cs.

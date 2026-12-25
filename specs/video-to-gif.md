# Phase 10 Spec — Video to GIF

Research: `research/gif-oss-audit.md` (Drive folder 01). Own pure-Kotlin
streaming GIF89a encoder in `:core` — zero new dependencies, zero native
code. One trimmed range of one video → one animated GIF. Originals never
touched.

## Scope

- Android: `GifPlanner` + `GifStreamWriter` (core, JVM-tested) +
  `GifExportWorker` (ID 4220) + `VideoToGifScreen` + Home/MainActivity
  wiring.
- Web: `#gif` workspace — local preview, range, pills, frame-count
  readout, zero uploads.
- Out of scope: stickers/text overlays,boomerang/reverse, global-palette
  mode, transparency optimisation, GIF→video.

## A. Core planner (`core/gif/GifPlanner.kt`)

- `enum class Fps(label, value)`: 5, 8, 10, 12, 15.
- `enum class WidthPreset(label, width)`: 320, 480, 640.
- `enum class Loop(label, loopCount)`: INFINITE (0), ONCE (null = omit the
  NETSCAPE2.0 extension).
- `MAX_SPAN_MS = 20_000` (20 s trim cap).
- `frameTimesMs(startMs, endMs, fps)`: timestamps
  `startMs + round(k · 1000 / fps)` for k = 0,1,… while `< endMs`.
- `delayCs(fps) = max(2, round(100 / fps))` → 20/12/10/8/7 cs.
- `resolveSize(displayW, displayH, preset)`: width = min(preset, display
  width) — never upscale; height scaled by aspect, ≥1 px; unusable
  display falls back to 854×480 before scaling.
- `Plan(startMs, endMs, fps, width, height, frameTimesMs, delayCs,
  loopCount)`; `plan(...)` returns null when no frames fit.
- `validate(startMs, endMs, durationMs)`: span > 0, span ≤ 20 s, end not
  beyond duration (+0 tolerance needed: end may equal duration).
- `outputFileName(name)` = `<sanitized>.gif`.

## B. Core encoder (`core/gif/GifStreamWriter.kt`)

```kotlin
class GifStreamWriter(out: OutputStream, width: Int, height: Int, loopCount: Int?) {
    fun writeFrame(argb: IntArray, delayCs: Int)  // argb.size == width*height
    fun finish()                                  // trailer byte + flush
}
```

- Constructor writes `GIF89a` header + Logical Screen Descriptor
  (no global color table, packed `0x70`), then the NETSCAPE2.0 loop
  extension iff `loopCount != null`.
- `writeFrame`: median-cut quantize to ≤256 colors (distinct-color
  shortcut when ≤256; deterministic tie-breaks), palette trimmed to a
  power of two (min 2). Writes GCE (delay cs), Image Descriptor with
  local color table, LZW min code size = max(2, log2(paletteSize)),
  LZW-compressed indices in ≤255-byte sub-blocks, block terminator.
  Pixel→palette via exact-RGB cache + squared-Euclidean nearest color.
- LZW: LSB-first packing; clear code = 1<<mcs, EOI = clear+1; dictionary
  reset (clear) at 4096 entries. Algorithm prototyped in Python and
  verified with Pillow before the Kotlin port (audit §3).
- `finish()` writes `0x3B` trailer and flushes; stream ownership stays
  with the caller.

## C. Worker (`GifExportWorker`, ID 4220)

- Inputs: uri, name, duration_ms (fallback), start_ms, end_ms, fps,
  width, loop keys. Worker re-probes (duration, coded dims + rotation,
  display dims) and re-plans with `GifPlanner`.
- Extracts each planned timestamp via `MediaMetadataRetriever`
  (`OPTION_CLOSEST` API 27+ / `OPTION_CLOSEST_SYNC` below, cross-fallback
  on null — Phase 8 pattern), applies the adaptive rotation guard, scales
  to planned size, reads pixels into an `IntArray`, **recycles the bitmap
  immediately**, streams the frame into the temp `.gif`.
- Progress per frame (permille), cancel between frames, temp cleanup in
  `finally`.
- Validation on the closed file: exists, non-zero, starts with `GIF89a`,
  and a frame count (image separators `0x2C` scan is unreliable inside
  LZW data — instead trust the encoder's own frame count + header check);
  publishes via `ClipExportSupport.publishImage` (`image/gif`) to
  `Pictures/Cutline/<base>/<base>.gif`.
- Success data: firstUri, savePath, frameCount, bytes.

## D. UI (`VideoToGifScreen`, locked B&W, mirrors Frames/Compressor)

- Player preview + synced scrubber (Frames pattern).
- Range: `Set Start` / `Set End` buttons capture the playhead position;
  readout shows `start → end (span)`; planner validation warnings shown
  (span over 20 s, empty range).
- FPS pills (5/8/10/12/15), Width pills (320/480/640), Loop pills
  (Loop / Once).
- Readouts: frame count from the planner; amber size warning ("GIFs can
  be much larger than videos" + the count/width-based risk note).
- CTA "Make GIF"; progress + Cancel; success with real byte size +
  Open Folder; failure with reason + Try again.

## E. Web (`#gif`)

- Open-first workspace: local preview + scrubber, Set Start/Set End,
  FPS/Width/Loop pills, planner-mirroring frame-count readout, honest
  size-warning hint, zero-upload note.
- CTA shows the Android-app note (encoding runs on-device).

## F. Verification gate

- Python prototype + Pillow decode of the exact LZW/container algorithm
  before the Kotlin port (evidence recorded in session output).
- Core JVM tests: planner math (timestamps, delays, caps, never-upscale)
  + encoder structure (header/trailer/NETSCAPE/GCE bytes) + LZW decoder
  round-trip on synthetic frames (incl. >256-color quantization input).
- Web: `node --check`, leak gate, jsdom DOM-simulation (labelled as such).
- Zero new dependencies, zero manifest changes, zero `INTERNET`.
- Merge only when Android + Web CI green; tracker row: CI Compiled = Yes,
  Device Tested = No until the Oppo A96 checklist passes.

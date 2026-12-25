# Phase 8 — Video to Images OSS Audit (MediaMetadataRetriever + MediaStore)

Sources: Android API reference (`MediaMetadataRetriever`), Stack Overflow
`42400718`, GitHub PRs `jonataslaw/VideoCompress#331` and
`koppathachan/vyajena#107` (device-verified frame dumps on Pixel 7 /
Android 15), plus project publish patterns (Phases 1–7).

## 1. Frame-seek accuracy: OPTION_CLOSEST vs OPTION_CLOSEST_SYNC

`MediaMetadataRetriever.getFrameAtTime(timeUs, option)` options:

- `OPTION_CLOSEST_SYNC` — nearest **sync (key) frame** to the timestamp.
  Fast, but the returned frame can be off by up to a full GOP (often 0.5–2 s
  of video). Reports of "only every ~1 second works" trace to this: with
  default `getFrameAtTime(time)` / CLOSEST_SYNC, consecutive requests inside
  one GOP return the same keyframe. A 2026 device-verified write-up
  (`vyajena#107`) shows ±frame-step buttons producing identical images for
  hundreds of frames under CLOSEST_SYNC, fixed by switching to CLOSEST.
- `OPTION_CLOSEST` — nearest actual frame, sync or not; decodes forward from
  the preceding keyframe. Official docs: *"often has larger performance
  overhead compared to the other options if there is no sync frame located
  at timeUs."* Added in **API 27**; app `minSdk = 24`, so 24–26 fall back to
  `OPTION_CLOSEST_SYNC` (best available there).
- `OPTION_PREVIOUS_SYNC` / `OPTION_NEXT_SYNC` — directional keyframes; not
  what a frame-grab tool wants.

Decision: `OPTION_CLOSEST` on API 27+, `OPTION_CLOSEST_SYNC` below; if the
primary call returns null, retry once with the other option before giving up
on that timestamp. Neither option guarantees a frame *at* the exact
microsecond when none exists there — a nearby frame is returned, which is
the documented contract and acceptable for photo extraction.

VFR (variable frame rate) note: CLOSEST decodes by timestamp, so VFR sources
extract by time correctly; the frame returned is simply the closest decoded
frame. No fps math is involved anywhere in extraction.

## 2. Rotation: retriever behaviour is device-dependent — decide adaptively

Conflicting field reports, both credible:

- AOSP `android_media_MediaMetadataRetriever.cpp`
  (`getBitmapFromVideoFrame`) swaps width/height for 90°/270° and rotates
  pixels by `mRotationAngle` — **stock Android applies rotation** (reviewer
  analysis on `VideoCompress#331`).
- Device-verified dumps on Pixel 7 / Android 15 (`vyajena#107`): platform
  returns the frame **already upright**; manually rotating again
  double-rotates into sideways. The fix there is device-adaptive: *"rotate
  only when getFrameAtTime returns a frame still in stored orientation (its
  portrait/landscape class differs from the display dims)."*
- Some vendor retrievers skip rotation entirely, returning raw stored
  orientation (`VideoCompress#331` premise; thumbnails came out sideways).

So neither "always rotate" nor "never rotate" is correct everywhere.
Decision — aspect-class check per extracted bitmap:

1. Probe coded dims + track rotation (MediaExtractor, as in other workers);
   compute display dims via `RotatePlanner.displaySize` (swaps on 90/270).
2. For rotation 90/270: if the bitmap's portrait/landscape class disagrees
   with the display class, rotate the bitmap by the track rotation;
   otherwise leave it (platform already did).
3. Rotation 0: nothing to do. Rotation 180: dims class cannot detect it;
   trust the platform (AOSP rotates; a vendor that skips 180 is rare and
   would need pixel heuristics we decline to fake). Square sources: classes
   are ambiguous — skip correction.
4. Recycle the source bitmap whenever a rotated copy is created.

Oppo A96 (ColorOS) portrait clip is the first device check: extracted frame
upright, not sideways, not double-rotated.

## 3. MediaStore publishing: Pictures/Cutline/<base>/ with zero broad storage

Pattern proven across Phases 1–7 for video (`ClipExportSupport.publish`);
images mirror it exactly:

- **API 29+** (Android 10–13+ and beyond): insert into
  `MediaStore.Images.Media.EXTERNAL_CONTENT_URI` with `DISPLAY_NAME`,
  `MIME_TYPE` (`image/jpeg` / `image/png`), `RELATIVE_PATH =
  "Pictures/Cutline/<base>"`, `IS_PENDING = 1`; stream the compressed frame
  in; flip `IS_PENDING` to 0. Scoped storage: no permission needed for
  media we create ourselves. ColorOS 13 behaves per AOSP here (Phase 1–7
  pattern), device check still applies.
- **API 24–28** (`minSdk = 24`): legacy app-specific
  `getExternalFilesDir(DIRECTORY_PICTURES)/Cutline/<base>/` copy — no
  `WRITE_EXTERNAL_STORAGE` needed, matching `legacySave` for video.
- Insert/stream failure on any single frame → fall back to the legacy path
  for that frame rather than failing the batch (same cascade as video).

## 4. Memory & performance

- Full-size frames can be large (3840×2160 ARGB_8888 ≈ 33 MB). Extract one
  frame at a time: get → (maybe rotate) → compress to temp file → recycle.
  Never retain bitmaps across iterations.
- CLOSEST on long-GOP sources decodes forward from the keyframe — worst
  case a couple of seconds per frame on big files; with the 100-frame cap
  and the shared 180 s stall ethos (progress advances per frame here, so
  the watchdog shape differs: cancellable loop with per-frame progress),
  this stays bounded and honest. UI shows per-frame progress.
- JPEG quality 90 (visually lossless for photos, sane sizes) or PNG
  (lossless, large). No scaling options in Phase 8 — full source resolution.

## 5. Decision summary

| Question | Decision |
|---|---|
| Seek option | `OPTION_CLOSEST` (API 27+), else `OPTION_CLOSEST_SYNC`; cross-fallback on null |
| Rotation | Adaptive aspect-class check (90/270); 180 trusts platform; square skips |
| Modes | Single (scrub position) / Every N Sec / Equal Count, centered spacing |
| Cap | 100 frames; planner flags truncation for honest UI copy |
| Naming | `<base>_frame_001.jpg` (zero-padded 3), `.png` for PNG |
| Publish | `Pictures/Cutline/<base>/` via MediaStore Images (29+) / legacy dir (24–28) |
| Worker | Foreground WorkManager, ID 4218, per-frame progress + cancel |

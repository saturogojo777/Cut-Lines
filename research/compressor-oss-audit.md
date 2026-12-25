# Phase 9 — Compressor OSS Audit (Media3 1.11.1 encoder settings)

All API claims verified against pinned `1.11.1` source in `androidx/media`
(GitHub contents API) plus the repo's issue tracker.

## 1. Encoder-settings API (pinned 1.11.1 source)

Compression = re-encode with a requested bitrate. The supported path:

```kotlin
val videoSettings = VideoEncoderSettings.Builder()
    .setBitrate(videoBps)                                     // Int, bits/sec
    .setBitrateMode(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
    .build()
val audioSettings = AudioEncoderSettings.Builder()
    .setBitrate(audioBps)
    .build()
val factory = DefaultEncoderFactory.Builder(context)
    .setRequestedVideoEncoderSettings(videoSettings)
    .setRequestedAudioEncoderSettings(audioSettings)
    .build()
Transformer.Builder(context).setEncoderFactory(factory) ...
```

Verified facts:

- `Transformer.Builder.setEncoderFactory(Codec.EncoderFactory)` (`:572`);
  default is a plain `DefaultEncoderFactory` (`:152`).
- `DefaultEncoderFactory.Builder` defaults: `enableFallback = true`,
  `enableFormatFallback = true`, `codecPriority = FOREGROUND`
  (`DefaultEncoderFactory.java:65-95`). Fallback stays ON for us.
- `VideoEncoderSettings.Builder`: `setBitrate(Int bps)` (default `NO_VALUE`),
  `setBitrateMode(@BitrateMode int)` — only `BITRATE_MODE_VBR` / `BITRATE_MODE_CBR`
  accepted (`checkArgument`, `:140-142`); default VBR. Profile/level exist but
  are **ignored for H.264** (javadoc) — we never set them.
- `AudioEncoderSettings.Builder.setBitrate(Int)` (`:69`); if unset, audio
  defaults to `128 * 1024` bps (`DEFAULT_AUDIO_BITRATE`, `:58`) — we set it
  explicitly anyway so estimates are honest.
- **The factory clamps and filters** (the Qualcomm safety net): encoders are
  filtered by requested bitrate (`filterEncodersByBitrate`), by bitrate mode,
  then the request is clamped into the picked encoder's supported range:
  `EncoderUtil.getSupportedBitrateRange(...).clamp(requestedBitrate)`
  (`:625-644`). An out-of-range request therefore degrades to the nearest
  supported bitrate instead of crashing — *unless no encoder supports the
  request at all*, which fails the export (surfaced honestly by our worker).
- Javadoc honesty warning: requested settings *"may be ignored to improve
  encoding quality and/or reduce failures"* and there is *"no fallback
  support"* for them — i.e. a requested bitrate is a strong hint, not a
  guarantee. Output size estimates must be labelled approximate.

## 2. Issue scan (androidx/media)

- **#1992 (closed) — "Changing BitRate of a Video does not compress it"**
  (Galaxy M01, Android 12): reporter set `.setBitrate(20)` — twenty *bits*
  per second — and output got **bigger**. Root cause chain: the factory
  clamps absurd requests up to the encoder's minimum supported bitrate, and
  VBR may spend unneeded bits "to improve quality". Maintainer guidance:
  try CBR mode (per #1304). The reporter then hit a Qualcomm
  `OMX.qcom.video.decoder.avc` `IllegalStateException` during export —
  a decoder-side driver crash on that device, reproduced with CBR.
  Takeaways for us: (a) sane planner floors (200 kbps, inside virtually
  every HW encoder's range) instead of user-typed extremes; (b) VBR, the
  universal mode — CBR is *not* supported by all Qualcomm encoders and the
  javadoc warns an unsupported mode fails instantiation outright; (c)
  honest before→after size reporting, including the embarrassing case
  where output > input; (d) Oppo A96 (Snapdragon 680) is exactly the
  mid-range Qualcomm class from these reports → first device check.
- **#2745 (closed) — CodecException when transcoding AVC → AVC**: encoder
  configuration failures on some devices when settings are aggressive.
  Mitigation is the factory's range-clamping + our closed-file validation
  (nothing publishes on failure) + plain-language error surfacing.
- **#3451 (closed) — 144×144 export fails when HW encoder min width is
  larger**: resolution floors exist too. Our minimum cap is 480p and
  Original never shrinks below source dims; planner `evenFloor ≥ 2` guards
  degenerate sizes. Tiny-source edge stays a device-check item.

## 3. H.265/HEVC — investigated, deferred for v1

`Transformer.Builder.setVideoMimeType(MimeTypes.VIDEO_H265)` exists and
`DefaultEncoderFactory` will pick a hardware HEVC encoder when present
(Snapdragon 680 does expose one). Deferred because: (a) with format
fallback enabled the factory may silently substitute H.264 anyway, making
a UI toggle lie; (b) HEVC files play worse in older players/messengers —
the exact audience for a compressor; (c) bitrate savings at our target
sizes are secondary to predictable H.264 compatibility. Revisit only with
a runtime `MediaCodecList` probe + explicit "HEVC may not play everywhere"
disclosure. v1 ships H.264.

## 4. Bitrate math decisions

- **Source bitrate** isn't a MediaExtractor field; estimate from container:
  `fileSizeBytes × 8 / durationSec` (total stream). Video share =
  total − audio estimate (128 kbps when audio present, matching the
  encoder default we request). File size via `OpenableColumns.SIZE`, then
  `AssetFileDescriptor.length`.
- **Quality presets** are fractions of the source *video* bitrate:
  Small 0.40×, Balanced 0.65×, High 0.90× — capped at the source value so a
  preset can never *raise* bitrate by design (encoder clamping can still
  overshoot estimates; disclosed).
- **Target Size**: `totalBps = targetMB × 8,000,000 / durationSec`
  (decimal MB, consistent with Splitter By Size Phase 5);
  `videoBps = totalBps − audioBps`, clamped to `[200_000, sourceVideoBps]`
  when the source is measurable. When the source file already fits the
  target, the plan flags `alreadySmaller` and the UI says so plainly
  instead of pretending to shrink it.
- **Resolution cap** fits display dims inside the box preserving aspect
  (Merger P1080/P720 pattern), never upscales, even dims ≥ 2. Resolution
  reduction is often the bigger size lever — bitrate fractions apply on top.

## 5. Decision summary

| Question | Decision |
|---|---|
| API | `DefaultEncoderFactory` + `VideoEncoderSettings`/`AudioEncoderSettings` via `setEncoderFactory` |
| Bitrate mode | VBR always (CBR not universal on Qualcomm; #1992) |
| Codec | H.264 only in v1 (HEVC deferred, documented above) |
| Quality presets | 0.40× / 0.65× / 0.90× of source video bitrate, capped at source |
| Target size | decimal MB; `video = total − audio`, clamped `[200k, source]` |
| Resolution | Original / 1080p / 720p / 480p fit-box, never upscale |
| Validation | duration preserved (probeClip) + honest before→after sizes, warn if larger |
| Worker | ID 4219, shared Looper + 180 s watchdog |

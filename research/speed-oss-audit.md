# Phase 7 — Speed Changer OSS Audit (Media3 1.11.1)

All API claims verified against pinned `1.11.1` source in `androidx/media`
(via GitHub contents API), plus an open-issue scan of the same repo.

## 1. Speed API surface (pinned 1.11.1 source)

Modern path (use this):

```kotlin
EditedMediaItem.Builder(mediaItem)
    .setSpeed(SpeedParameters(provider, /* shouldMaintainPitch = */ true))
```

- `androidx.media3.common.audio.SpeedProvider` (`@UnstableApi` interface):
  `getSpeed(timeUs: Long): Float` + `getNextSpeedChangeTimeUs(timeUs: Long): Long`.
  A constant-speed provider returns the speed for every timestamp and
  `C.TIME_UNSET` from `getNextSpeedChangeTimeUs`. `SpeedProvider.DEFAULT` = 1x.
- `androidx.media3.common.SpeedParameters(speedProvider, shouldMaintainPitch)`:
  `setSpeed(provider)` convenience overload is defined as
  `SpeedParameters(provider, shouldMaintainPitch = false)` — i.e. **pitch is
  NOT maintained by default** (2x = chipmunk, 0.5x = deep voice). Keep-Pitch
  exports must pass `shouldMaintainPitch = true` explicitly. Verified in
  `EditedMediaItem.java` (`setSpeed(SpeedProvider)`, `:259`) and
  `SpeedParameters.java` (`:35`).
- Transformer internals (`Transformer.java` `maybeAddSpeedChangingEffects`,
  `:1258-1268`): when `speedProvider != DEFAULT`, preprocessing wraps the
  source with `SpeedChangingMediaSource` (scales stream timestamps for video
  **and** audio) and inserts
  `SpeedChangingAudioProcessor(provider, areInputTimestampsAdjusted = true, shouldMaintainPitch)`
  (Sonic-based time-stretch). Because timestamp scaling happens at the media
  source, **video-only inputs work** — no audio track required. This retires
  the old caveat from the deprecated factory (below) about including
  `TRACK_TYPE_AUDIO` for silent inputs.
- Constraint (javadoc): when a `SpeedProvider`/`SpeedParameters` is set,
  speed-changing **effects** are not allowed on the same item. We set speed
  via `setSpeed` only and add no speed effects — compliant.
- Resume-export (`startResumeExport` path) rejects compositions containing
  speed effects (`checkArgument(!compositionContainsSpeedChangingEffects(...))`,
  `:1210`). Irrelevant here: we always start fresh exports.

Deprecated paths (do not use):

- `Effects.createExperimentalSpeedChangingEffect(SpeedProvider)` —
  `@Deprecated`, "Use `EditedMediaItem.Builder#setSpeed` instead"
  (`Effects.java:82-92`). Returns an interlinked
  `Pair<SpeedChangingAudioProcessor, TimestampAdjustment-effect>`; its javadoc
  warns silent inputs need `TRACK_TYPE_AUDIO` in the sequence track types or
  a manual `SpeedChangeEffect`. Superseded by the internal preprocessing above.
- `androidx.media3.effect.SpeedChangeEffect` — also `@Deprecated` in favor of
  `setSpeed` (`SpeedChangeEffect.java`). Video-only GL effect; not needed.

Output frame rate (`EditedMediaItem.Builder.setFrameRate(fps)`, `:198-222`):
acts as a **maximum** frame rate — frames above it are dropped, below it has
no effect. Javadoc explicitly recommends it when speeding up: timestamp
scaling multiplies effective fps (30 fps @2x → 60 fps), and the cap prevents
bloated/oversampled output. Our policy: when speed > 1, cap at the probed
source frame rate (rounded, clamped 15..120; fallback 30 when the container
omits `KEY_FRAME_RATE`). When speed ≤ 1 the cap is a no-op — leave unset.

## 2. Pitch semantics (export == preview)

- Export Keep-Pitch: `shouldMaintainPitch = true` → Sonic time-stretch,
  pitch preserved. Export Natural: `false` → pitch scales with speed.
- Preview (ExoPlayer): `PlaybackParameters(speed)` defaults `pitch = 1f`
  (Keep-Pitch parity); `PlaybackParameters(speed, pitch = speed)` reproduces
  the natural chipmunk/deep preview (`PlaybackParameters.java:47-67`).
  Mute export → preview `volume = 0f` for honest parity.
- Caveat to disclose: pitch-preserved slow-motion (0.25x–0.5x) can sound
  warbly/stretched — inherent to Sonic. UI copy says so for speed < 1.

## 3. Issue scan (androidx/media, speed-related)

- **#3539 (closed)**: `setFrameRate` cap stops working after a slower segment
  of a *variable-speed* `SpeedProvider`. We ship a constant-speed provider
  only → not exposed. Cited here so a future variable-speed feature re-checks.
- **#2283 (open)**: switching to E-AC3 during speed-changed *playback* causes
  A/V async (ExoPlayer playback path). Export re-encodes through
  `SpeedChangingAudioProcessor`, so the export itself is not this path;
  an E-AC3 source preview could drift on device → Oppo A96 check item.
- **#3656 (open)**: offloaded AAC below 1x on Pixel 9 runs at speed² and
  stalls (playback-only, Pixel-specific audio offload). Not our export path;
  noted for the preview device checklist.
- **#3453 (open)**: `CompositionPlayer` resume near item end at 2x. We use a
  plain single-item ExoPlayer preview → not exposed.
- **#602 (open) / #377 (open)**: historic "seamless live speed-change blips"
  and "10x speed doesn't shrink real time 10x" — both predate the current
  `setSpeed` preprocessing; our presets cap at 4x and validation is
  probe-based (see §4), so neither applies.

## 4. Duration math & validation risks

- Expected output duration = `round(effectiveInputMs / speed)` where
  effective input = shortest A/V track (Project rule since Phase 1;
  mitigates #921-style A/V length mismatch from the Merger audit).
- Closed-file validation reuses `ClipExportSupport.probeClip` gate
  (−600 ms / +2 s) against the *scaled* expectation. Sped-up short outputs
  (e.g. 4x of a 5 s clip = 1.25 s) make the −600 ms slack relatively large,
  but the gate is a sanity check, not a trim — acceptable, and the alternative
  (scaling tolerances) risks false failures from encoder priming/edit-list
  rounding. Device check: validate a 0.25x long clip end-to-end.
- Extreme speeds (0.25x / 4x) stress Sonic quality and encoder frame
  duplication/drop paths; both are disclosed in UI copy and covered by the
  device checklist rather than hidden.

## 5. Decision summary

| Question | Decision |
|---|---|
| API | `EditedMediaItem.setSpeed(SpeedParameters(constProvider, maintainPitch))` |
| Keep Pitch | `shouldMaintainPitch = true` (preview `PlaybackParameters(speed, 1f)`) |
| Natural pitch | `false` (preview `PlaybackParameters(speed, speed)`) |
| Mute | sequence track types `{VIDEO}`; preview volume 0 |
| Speed > 1 frame rate | `setFrameRate(round(sourceFps) clamped 15..120, fallback 30)` |
| Presets | 0.25, 0.5, 0.75, 1, 1.5, 2, 3, 4 |
| Output | `Movies/Cutline/<base>/<base>_<speed>x.mp4`, always re-encoded |
| Validation | probe vs `duration/speed`, −600 ms/+2 s gate |

# Spec — Splitter (Phase 1)

**Status:** Draft awaiting approval · **Phase:** 1 (foundation shipped in Phase 0) · **Research:** `research/splitter-oss-audit.md` + Drive `01 — Research & Code Audits`

## Goal

Pick a video (Photo Picker, zero permissions), preview it, place split marks on a filmstrip timeline, and export **N lossless clips** via a keyframe-snapped stream copy (Fast path) — fully offline, no watermark, on Android with a matching `web/` screen.

## UX flow (locked Cutline B&W)

1. **Home → "Choose Video" card** (or Splitter tool card) → system **Photo Picker** opens (no `INTERNET`, no storage permission).
2. **Splitter screen** (dark default, follows system light mode):
   - Top bar: back arrow · centered title `Splitter & Trimmer` · overflow menu.
   - Preview player: video surface, scrub bar, `play / pause`, elapsed `00:12.40 / 02:45:00`, resolution badge (e.g. `1198p`).
   - Big time readout with **red status dot** `#EF4444`: `00:12.40`; below it `Selected: 00:35.00 · 3 Clips` (updates live).
   - Mode toggle: **Fast (No re-encode)** selected by default · `Exact (Frame-by-frame)` disabled in Phase 1 with visible "Phase 2" hint.
   - Filmstrip timeline with frame thumbnails, two+ **scissor markers** (draggable), time ticks (`00:00 … 00:30`).
   - Buttons: `+ Add Split` (adds a mark at the current playhead) · `Clear Marks`.
   - Primary CTA (white on dark / black on light): `Split Video (3 Clips)` — label always shows live clip count.
3. **Export:** progress in a foreground notification (WorkManager); on completion a snackbar `3 clips saved → Movies/Cutline/<name>/` with `Open` action.
4. **Errors** (honest, status colors only): red `#EF4444` toast for failure, amber `#F59E0B` warning when a mark snapped to a keyframe (`Snapped to keyframe — frame-accurate cuts come with Exact mode (Phase 2)`), green `#10B981` only for validated success.

## Behavior rules

- Marks: min clip length **0.5 s**; marks clamp to `min(video duration, audio duration)` (issue #921); max 10 clips (UI hint beyond).
- **Fast export:** `MediaExtractor → MediaMuxer` stream copy; start snaps **to previous sync sample**; duration verified after export (decode probe); output plays in ≥2 players.
- Media3 **≥ 1.11** (B-frame fixes #3527/#3647); pin version; Ask First for the dependency.
- Rotation metadata preserved; HEVC/H.264/VP9 inputs accepted, container `mp4` output.
- Process death mid-export: WorkManager resumes/reports honestly (never fake success).

## Edge cases

No video track · audio longer than video (clamp) · no audio track · video < 1 s · marks dragged together (< 0.5 s) · corrupt/0-byte file · B-frame heavy GOPs · storage full · HEVC-only devices · Android 12+ foreground-service types · ColorOS background kill (test matrix) · orientation change during export · Photo Picker returns null (user cancel = no-op).

## Out of Scope (Phase 1)

- Exact (frame-by-frame) re-encode path → **Phase 2** with Trimmer.
- Trimmer / Merger / Compressor / Crop / Rotate / Audio / Speed / GIF / Images tools.
- Any FFmpeg or new native dependency (Ask First), compression, watermarking, accounts, cloud, `INTERNET` permission.
- Browser-side video export on `web/` (interactive UI only; export honestly marked "on device").

## Verification gate (all required before merge)

1. **Researched** — audit doc with pinned commits/issues filed (done: `research/splitter-oss-audit.md`).
2. **Spec approved** — this document, user sign-off.
3. **Code written** — Android + matching `web/` screen in one PR; `core/` unit tests (mark math, clamp, clip count, timecode).
4. **CI compiled** — lint, unit tests, `assembleDebug`, apksigner, aapt2, 16 KiB alignment, APK size reported; `web/` checks green.
5. **Device tested** — real-device pass (incl. one OEM ColorOS/MIUI device if available) logged honestly in the Master Tracker. Never claim otherwise.

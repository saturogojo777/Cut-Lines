
# Cutline — [AGENTS.md](http://AGENTS.md)

## Product

**Cutline** is a free, offline, privacy-first **10-Tool Android Video Toolkit** (Splitter, Trimmer, Merger, Compressor, Crop & Resize, Rotate & Flip, Audio Extractor, Speed Changer, Video to GIF, Video to Images) with a **matching live website (`web/` on Vercel)** that mirrors the app's screens, animations, and completed tools.

App may be distributed **closed-source on Google Play Store** (not forced open-source).

## Design Lock (Skyline — user-chosen theme 07)

- **Palette:** Background `#EEF5FA`, surface `#FFFFFF`, elevated `#DDEBF4`, border `#C9DCEA`, ink `#0A1C2A`, muted ink `#4E6B7E`, accent `#0369A1` (text `#FFFFFF`), accent-soft `#DDF0FA`, accent-ink `#075E8F`. Every text pair ≥ 4.5:1 contrast (script-verified).

- **Shape/type:** sharp corners — cards 10dp, buttons 8dp, icon tiles 8dp; mono micro-labels (eyebrows, step/meta chips); tool grid gap 7dp. Flow is stepped: Home boxes → Choose video → Settings → Processing → Export complete (Before/After).

- **Status micro-accents ONLY:** `#EF4444` (active time dot / error), `#10B981` (ready/validated), `#F59E0B` (warning). Red is destructive-only.

- **Logo:** Rounded obsidian square with horizontal film frame + centered play triangle sliced by ONE diagonal white cut line (never draw an `X`). Pure black & white — no colour accent in the mark.

- **Layout (every tool):** 3-zone — pinned aspect-fit preview at top (reserved aspect box, never scrolls away or jumps), scrollable controls in the middle, sticky CTA pinned to the bottom above the system navigation bar.

- **Export folder:** user-chosen via the system picker (SAF) with persistable permission only, stored in preferences; exports land in `Video/`, `Audio/`, `Pictures/` subfolders, then one folder per video. Default remains Movies/Music/Pictures Cutline. Zero broad storage permissions.

- **Motion:** 60fps `transform`/`opacity` only, `cubic-bezier(0.22, 1, 0.36, 1)`, respect `prefers-reduced-motion`.

## Always

- Inspect real open-source apps' source code AND GitHub Issues (pinned commits) before implementing any tool or complex feature; learn from their bugs.

- Prefer **Apache-2.0, MIT, BSD** libraries and hardware acceleration (`Media3` / `MediaCodec`) first. Quality & reliability beat tiny APK size.

- Keep `web/` UI, flows, and animations synced with the Android app in every feature PR.

- Keep tasks small (1 tool/slice per PR, clean branch merged to `main`).

- Separate status honestly: *Researched* vs *Code Written* vs *CI Compiled* vs *Device Tested*.

## Ask First

- Adding any new native/third-party dependency (check license + 16 KB alignment first).

- Modifying CI workflows, `AndroidManifest.xml` permissions, or Play Store signing config.

- Changing product scope or deferring a planned tool.

## Never

- Add `INTERNET` permission, ads, watermarks, accounts, paid APIs, or cloud uploads to the Android app.

- Copy GPL/AGPL or unlicensed source code.

- Put personal device names, Git commit hashes, branch/PR names, or internal CI notes on the public `web/` site.

- Skip or delete failing tests, or claim "done" without build/test evidence.

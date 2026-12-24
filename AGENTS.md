
# Cutline — [AGENTS.md](http://AGENTS.md)

## Product

**Cutline** is a free, offline, privacy-first **10-Tool Android Video Toolkit** (Splitter, Trimmer, Merger, Compressor, Crop & Resize, Rotate & Flip, Audio Extractor, Speed Changer, Video to GIF, Video to Images) with a **matching live website (`web/` on Vercel)** that mirrors the app's screens, animations, and completed tools.

App may be distributed **closed-source on Google Play Store** (not forced open-source).

## Design Lock (Cutline Black & White)

- **Dark:** Canvas `#0A0A0A`, Surface `#141414`, Elevated `#1C1C1C`, Border `#262626`, Primary CTA `#FFFFFF` (text `#0A0A0A`).

- **Light:** Canvas `#FFFFFF`, Surface `#F5F5F5`, Elevated `#EBEBEB`, Border `#E5E5E5`, Primary CTA `#0A0A0A` (text `#FFFFFF`).

- **Status micro-accents ONLY:** `#EF4444` (active time dot), `#10B981` (ready/validated), `#F59E0B` (warning).

- **Logo:** Rounded obsidian square with horizontal film frame + centered play triangle sliced by ONE diagonal white cut line + subtle warm-orange spark (never draw an `X`).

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

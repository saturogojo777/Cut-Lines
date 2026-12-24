# Cutline — Master Plan

> Status: **Spec-level only** (no Android/web code yet). Owner rulebook: [`AGENTS.md`](AGENTS.md).
> Honesty legend for every claim: *Researched* → *Code Written* → *CI Compiled* → *Device Tested*.

## 1. Clean repo structure (target)

```
Cut-Lines/
├── AGENTS.md                 # permanent rulebook (merged to main)
├── CUTLINE_MASTER_PLAN.md    # this file
├── README.md                 # short index + links
├── app/                      # Android app module (Kotlin, Jetpack Compose)
├── core/                     # shared Kotlin logic: media pipelines, models, pure tests
├── web/                      # Vercel site mirroring app screens/animations
├── specs/                    # one small spec per tool/slice (approved before code)
├── design-assets/            # B&W logo + Dark/Light UI references (source of truth)
└── .github/workflows/        # CI: lint, unit tests, assemble, web build
```

Rules: 1 tool/slice per PR on a clean branch merged to `main`; `web/` ships in the same PR as its Android slice.

## 2. Phased 10-tool vertical-slice roadmap

**Phase 0 — Foundation (prerequisite):** Gradle/Kotlin skeleton, Compose theme with the Design Lock tokens (dark/light), navigation shell (Home → tool screen), logo animation, CI workflow, `web/` scaffold (Vercel) with matching Home screen. No tool logic.

| Phase | Tool | Why this order |
|---|---|---|
| 1 | Splitter | Simplest cut path; proves pick → preview → export pipeline |
| 2 | Trimmer | Reuses Phase 1 seek/preview core |
| 3 | Rotate & Flip | Simplest full re-encode |
| 4 | Crop & Resize | Re-encode + geometry math |
| 5 | Audio Extractor | MediaExtractor/MediaMuxer, track-only path |
| 6 | Merger | Concat requires uniform-input preflight |
| 7 | Speed Changer | AV-sync + pitch decisions |
| 8 | Video to Images | Frame extraction, low risk |
| 9 | Compressor | Rate-control complexity, highest QA load |
| 10 | Video to GIF | Encoder licensing audit gates it last |

**Per-slice definition of done (verification gate — all must pass, no skipping):**

1. *Researched:* OSS source + GitHub Issues (pinned commits) reviewed; lessons filed in `specs/` and `01 — Research & Code Audits`.
2. *Spec Approved:* `specs/<tool>.md` with goal, UX flow, **explicit Out of Scope list**, edge cases; approved before any code.
3. *Code Written:* Android + matching `web/` UI in ONE PR; unit tests for `core/` logic.
4. *CI Compiled:* GitHub Actions green (lint, tests, assemble / web build).
5. *Device Tested:* real-device pass logged honestly in the Master Tracker (never claim otherwise).

**Every slice is Out of Scope by default for:** other tools, accounts/cloud, ads/watermarks, new native dependencies (Ask First), `INTERNET` permission, redesign of locked colors/motion.

## 3. Android ↔ `web/` parity strategy

- **Same startup:** logo animation (obsidian square + single diagonal cut + orange spark), same tagline, same dark/light defaults.
- **Same screens & transitions:** Home (Choose Video card, feature chips, tool grid, bottom nav) and each tool screen mirror the Android composable tree; screen transitions use the locked easing `cubic-bezier(0.22, 1, 0.36, 1)` at 60fps (`transform`/`opacity` only), honoring `prefers-reduced-motion`.
- **Real working UI:** `web/` interactions are functional (file pick, timeline scrub, mark add/clear, state changes) — not static mockups; where the browser cannot yet do real encoding, the UI runs the full flow with an honest "processing on device" state, never fake success.
- **Zero leaks on the public site:** no personal device names, Git commit hashes, branch/PR names, or internal CI notes (AGENTS.md Never rule). Only product copy ships.
- Parity is checked in the same PR as the Android slice (checklist item in the PR template).

## 4. Play Store & licensing checklist

- [ ] Dependencies: **Apache-2.0 / MIT / BSD only**; no GPL/AGPL source, no unlicensed code; license audit recorded per dependency (Ask First for anything new).
- [ ] Prefer hardware-accelerated **Media3 / MediaCodec**; quality & reliability over APK size.
- [ ] Permissions: **no `INTERNET`**; media access via **Photo Picker / SAF** (no broad storage permissions); manifest changes = Ask First.
- [ ] No ads, watermarks, accounts, paid APIs, cloud uploads.
- [ ] **16 KB page-size alignment** verified for all native libs (AG NDK flag check in CI).
- [ ] App bundle: **signed AAB** readiness — signing config kept out of repo, Play App Signing enrolled; target API level current.
- [ ] Data safety form: "no data collected" (offline app); closed-source distribution is allowed — no forced open-sourcing of app code.
- [ ] Store listing assets use the locked B&W design only.

## 5. Top technical risks & real OSS bug lessons

| Risk | Lesson from real OSS apps/issues | Mitigation |
|---|---|---|
| **Media3 Looper crashes** | Media3/ExoPlayer instances are tied to the creating thread's Looper; background use without a Looper thread throws or deadlocks (seen in multiple Media3 issue threads) | Create players on main or a dedicated `HandlerThread`; document threading in `core/`; pin Media3 version |
| **B-frame / audio-tail hard bounds** | Frame-accurate cuts near B-frames drift when seeking to keyframes; audio extending past the last video frame yields desync/short files (classic trimmer bug reports) | Seek to keyframe + re-encode for exact cuts; clamp marks to media bounds; verify output duration by decoding, not by container metadata |
| **MP3 / GIF encoder licensing** | Popular GIF encoder ports on Maven are GPL/LGPL-derived; MP3 encoding patents/royalties historically restricted | Audit license before adding (Ask First); prefer AAC for audio, permissive GIF encoder or own minimal encoder; record decision in spec |
| **ColorOS/OEM background kills** | Aggressive OEM managers (ColorOS/MIUI) kill background encodes; exports silently die mid-run (frequent OSS issue reports) | Foreground service with progress notification for long tasks; test specifically on Oppo/Realme/ColorOS devices |
| **16 KB alignment regressions** | New native deps can ship unaligned `.so` files and break Play delivery on Android 15+ | CI check on every dependency addition |
| **Scope creep / fake done** | OSS projects claiming "done" without device tests | Honest 4-state status in Master Tracker; no merge without CI evidence |

## 6. Tracking

- Master Tracker (all 10 tools, honest columns): in Drive → `Cutline — Video Toolkit` root.
- Per-tool specs: Drive `02 — Plans & Specs` + repo `specs/`.
- Research notes: Drive `01 — Research & Code Audits`.
- Testing logs & release checks: Drive `04 — Testing & Release`.

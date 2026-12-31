# CutLine — UI Redesign Proposal (Design System v2)

> Status: **Direction locked — Premium Ice** (2026-12-31). The user picked
> variation **2** from the "simple dark + premium" AI concepts
> (`design-concepts/premium-ice.jpg`): deep blue-black canvas, softly
> elevated blue-grey surfaces, ice-blue accent. Implementation runs step
> by step per §10 — Step 1 (theme tokens + Home re-skin) ships first as a
> preview APK; screens then follow one step at a time. The locked
> all-screen mockup pack is indexed in §12.
> The earlier A/B/C concepts below remain as the research record.

## 1. Product snapshot

- **CutLine** — offline Android video toolbox: 10 tools (Trimmer, Splitter,
  Compressor, Rotate, Crop, Speed, Merger, Audio Extractor, Video→GIF,
  Video→Images).
- Flow per tool: **1 Choose → 2 Settings → 3 Export** (stepper header).
- Hard product constraints that design must respect:
  - **Offline-first**: no INTERNET permission, exports happen on-device.
  - **No media permission**: picking uses the system Photo Picker; the app
    never scans the gallery.
  - Exports land in `Movies/Cutline` (and `Pictures/Cutline` for frames).
- Existing components worth keeping: step header, sticky single primary CTA,
  honest status rows (success/warning/error are never faked), monospace
  timecodes/meta, duration badges on thumbnails.

## 2. Research summary (2026)

Sources consulted during this proposal (details in §11):

- **Dark-first for media tools.** Video/photo products design dark as the
  primary theme: dark-grey *surfaces* (never pure black — pure black +
  pure white text causes halation), elevated layers get lighter, accents are
  desaturated so they do not vibrate on dark backgrounds. Light and dark are
  both designed from semantic tokens, not inverted after the fact.
- **Thumb zone is the design.** Primary actions, navigation and CTAs live in
  the bottom two-thirds of the screen; bottom tab bars, floating action
  buttons and bottom sheets are baseline expectations, not decorations.
- **One accent, used sparingly.** The primary colour should appear on at
  most 1–2 elements per screen (the CTA, the active state). If everything is
  coloured, nothing is.
- **Semantic tokens, not hex.** Colour by *role* (`primary/onPrimary`,
  `surface/onSurface`, containers for emphasis) so a theme swap is a token
  swap, not a screen-by-screen repaint. Material 3 rules: always pair
  `onX` content on `X`, use `surfaceContainer*` roles for layering, one
  filled button per area, 48×48dp minimum touch targets, 4dp spacing grid
  (8dp typical step), 16dp screen margins, text in `sp` only.
- **Editor pattern (CapCut-class apps):** dark immersive editor shell,
  preview stage with quality/duration badges, transport controls pinned,
  tool options in a bottom panel/rail with chips, one loud CTA
  (Auto Enhance / Export), progress ring while rendering, success state
  with Share/Open actions. Home screens use gradient-led creation cards and
  a 3-column media grid with duration chips.
- **Loading:** skeleton placeholders shaped like the coming content beat
  spinners for perceived speed; honest short labels ("Reading video…")
  are acceptable for genuinely fast work.
- **Motion with purpose:** micro-interactions only at moments of meaning
  (selection confirmed, export running/done); respect reduced-motion;
  no splash animations on every launch.
- **Accessibility floor:** WCAG AA contrast (4.5:1 body, 3:1 large text/UI),
  48dp targets, screen-reader labels on icon-only controls, layouts survive
  200% font scale.

## 3. Current state audit (v0.12.x)

- **Theme:** Material 3, light scheme primary `#0369A1` (sky blue),
  containers `#DDEBF4/#EEF5FA`, text `#262626` on surfaces, muted `#4E6B7E`;
  dark scheme exists (`#0A1C2A` surfaces). Status colors: success
  `#10B981`, warning `#F59E0B`, error `#EF4444`.
- **Strengths to keep:** step header (Choose/Settings/Export), pinned
  54dp primary CTA with navigation-bar padding, preview-first settings
  layout, honest error/warning rows, monospace micro-labels
  (`RECENT EXPORTS`, tool chips), duration badges.
- **Gaps the redesign closes:** single flat blue everywhere (no depth
  hierarchy), small 8–10dp radii feel sharp dated vs current editor apps,
  tool icons are monochrome chips (tools hard to scan), home screen has no
  hierarchy/sections, no dark-first story despite a dark scheme existing.

## 4. Design principles

1. **Content is the hero.** The video preview/thumbnail is the biggest,
   brightest thing on screen; chrome stays quiet around it.
2. **One loud action per screen.** Exactly one filled primary button; all
   other actions are tonal/outlined/text.
3. **Thumb-first.** CTAs, transport and tool panels live at the bottom;
   the whole page scrolls as one column (preview included) so any swipe
   works — no dead zones.
4. **Honest states.** Loading shows what is loading; errors say what
   failed and what to do; success shows the exact save path. (Matches the
   app's existing "never fake a state" behaviour.)
5. **Tokens over hex.** Screens use `MaterialTheme.colorScheme` roles and
   shared shapes/typography; a concept switch = one theme file change.
6. **Offline pride.** "No uploads. Works offline." is a visible brand
   feature on Home, not fine print.

## 5. Concepts

Each concept is a full token set (background → surface ladder → primary →
text). All three keep the layouts/components in §6–§7; only tokens, radii
and accent usage change.

### Concept A — "Midnight Pro" (dark-first editor) ⭐ recommended for video tools

CapCut-class dark editor feel. Best for long editing sessions and for
making previews pop; OLED-friendly.

| Token | Value |
|---|---|
| background | `#0B0F14` |
| surface | `#131922` |
| surfaceRaised (cards) | `#1B2431` |
| onSurface (text) | `#F2F5F7` |
| onSurfaceVariant (muted) | `#8FA3B5` |
| primary (accent) | `#B9E62E` (electric lime) |
| onPrimary | `#141A05` |
| primaryContainer | `#2A3A12` |
| outlineVariant | `#26313F` |
| success / warning / error | `#34D399` / `#FBBF24` / `#F87171` |

- Signature: lime pill CTAs, glass bottom navigation (blurred dark bar),
  filmstrip-style thumbnail rails, monospace timecodes in lime-tinted chips.
- Type: system sans, titles 17–22sp SemiBold; micro-labels uppercase
  letter-spaced (existing CutLine habit, kept).
- Radii: cards 16dp, buttons full-round pills, thumbs 10dp.
- Light counterpart: derived via M3 tonal roles (primary `#4E7A00`-family)
  if a light option is ever needed — dark remains the shipped default.

### Concept B — "Skyline Light" (evolve current theme)

Safe evolution of today's look: same brand blue, more air and depth.

| Token | Value |
|---|---|
| background | `#F4F7FB` |
| surface | `#FFFFFF` |
| surfaceRaised | `#FFFFFF` + soft shadow |
| onSurface | `#12212E` |
| onSurfaceVariant | `#4E6B7E` |
| primary | `#0369A1` (unchanged brand blue) |
| onPrimary | `#FFFFFF` |
| primaryContainer | `#DDEBF4` |
| outlineVariant | `#D5E2EC` |
| success / warning / error | `#10B981` / `#F59E0B` / `#EF4444` (unchanged) |

- Signature: white cards, 16dp radii, gentle shadows, blue icon chips,
  friendly section headers ("What do you want to create?").
- Lowest implementation risk: mostly radius/shadow/spacing changes on top
  of existing tokens.

### Concept C — "Vibrant Creator" (gradient, playful)

Bold creator-economy look: plum-dark canvas, violet→coral gradient used
only for the header hero and the primary CTA.

| Token | Value |
|---|---|
| background | `#150B24` |
| surface | `#211332` |
| surfaceRaised | `#2C1B45` |
| onSurface | `#F6EFFF` |
| onSurfaceVariant | `#B9A8D9` |
| primary gradient | `#8B5CF6 → #FB7185` (CTA/header only) |
| onPrimary | `#FFFFFF` |
| outlineVariant | `#3A2760` |
| success / warning / error | `#34D399` / `#FBBF24` / `#FB7185` |

- Signature: chunky 20dp radii, per-tool gradient icon tiles, gradient
  hero card on Home ("10 tools in your pocket"), pill bottom-nav with
  gradient active state.
- Loudest brand presence; needs discipline so previews still dominate.

### Concept D — "Premium Ice" ⭐ USER-CHOSEN (2026-12-31, variation 2)

"Simple dark and premium feel" — Concept A's dark shell with a calm
ice-blue accent instead of lime (see `design-concepts/premium-ice.jpg`).
Dark is the shipped (and only) presentation; system light/dark no longer
changes the app's look.

| Token | Value |
|---|---|
| background | `#0A0E13` |
| surface | `#111820` |
| surfaceRaised (`surfaceContainer`) | `#141B24` |
| surfaceElevated (`surfaceContainerHigh`) | `#1A232F` |
| onSurface (text) | `#F2F7FA` |
| onSurfaceVariant (muted) | `#9FB3C8` |
| primary (accent) | `#7AC7F4` |
| onPrimary | `#062231` |
| primaryContainer | `#12344D` |
| onPrimaryContainer | `#BFE9FF` |
| outlineVariant | `#223041` |
| success / warning / error | `#34D399` / `#FBBF24` / `#F87171` |

- Signature: ice accent only on active/selected states, tool icons and
  the one primary CTA; cards 16dp radius on the raised surface; bottom
  bar on the raised surface with an accent-container active pill; the
  B&W logo renders inverted (white square) on dark surfaces.
- Implemented first in `ui/theme/Color.kt` + `Theme.kt` (M3 roles), the
  platform/splash theme XMLs, and the Home re-skin. Choose/tool screens
  re-skin through the same tokens in the following steps.

## 6. Shared layout system (all concepts)

- **Spacing:** 4dp grid; steps 8 / 12 / 16 / 24. Screen side margin 16dp
  (20dp inside tool screens today — unify to 16dp).
- **Touch targets:** ≥48dp everywhere; 8dp minimum gap between targets.
- **Shapes:** buttons full-round (Concept A/C) or 12dp (B); cards
  16dp (A/B) / 20dp (C); thumbnails 10–12dp; chips full-round.
- **Elevation:** tonal surface ladder first (`surface` →
  `surfaceContainer` → `surfaceContainerHigh`), shadow only where
  something floats (bottom bar, dialogs). Max ~2 elevations per screen.
- **Typography (M3 roles):** `titleLarge` 22sp app-bar/screen titles
  (today 17sp SemiBold is fine but unify), `titleMedium` 16sp card titles,
  `bodyMedium` 14sp, `labelLarge` 14sp buttons, monospace 11sp micro/meta
  labels (existing CutLine signature, kept in all concepts).
- **Step header:** keep the Choose→Settings→Export stepper; completed =
  filled accent circle + check, current = filled number, upcoming =
  outlined. (Works in every concept via onPrimary pairing.)
- **Bottom bar pattern:** content scrolls as ONE column (preview
  included — fixed in v0.12.8); CTA pinned in bottom bar with
  `navigationBarsPadding`; exactly one filled CTA (54dp height, 16sp
  SemiBold label, optional trailing → arrow).

## 7. Component specs

- **Primary button:** filled `primary/onPrimary`, 54dp, full-round or
  12dp per concept, label `labelLarge` SemiBold. Disabled state uses
  `surfaceContainer` + 40% on-surface (existing pattern).
- **Secondary:** outlined (Change video, Open folder) / tonal for quiet
  actions. Destructive/cancel = text button in error colour.
- **Tool tile (Home):** icon chip (34dp container) + label; per concept:
  A = raised surface + lime-tinted icon, B = white card + blue chip,
  C = gradient chip. Whole tile tappable, ≥56dp.
- **Mode pills / preset chips:** selected = filled primary (or
  primaryContainer + border), unselected = surface + outlineVariant
  (existing `ModePill` pattern, tokenised).
- **Video thumbnail cell (Choose/Recents):** square crop, duration badge
  bottom-end (black 55% chip, monospace), selected = 2dp primary border +
  check badge top-end. Tap = select (one-tap re-pick).
- **Preview hero:** real video aspect (no forced 16:9 crop), `Fit` on
  black, duration badge bottom-end, "Selected" pill top-end, spinner +
  label while probing, honest "No preview" fallback.
- **Sliders/transport:** accent-coloured active track, ≥48dp touch
  height, time labels monospace (`00:00.00 / 00:05.02`).
- **Status rows:** dot + text; success green, warning amber, error red —
  colours from tokens, never pure red/green text on tinted fills below
  AA contrast.
- **Progress (Export):** linear bar 8dp rounded (4dp track visible) +
  percent label + Cancel text-button; success = `✓ Saved → path` row +
  size delta + Share/Open folder/Done actions.
- **Empty states:** one muted line with a clear next action
  ("Your recent exports will appear here…") — never a blank void.

## 8. Screen specs

1. **Home:** brand header (scissors mark + CutLine + "10 tools · offline"),
   greeting/question line, tool grid (2 columns; C gets gradient hero
   card on top), bottom nav (Home / Projects / Settings) — glass in A,
   white in B, plum pill in C.
2. **Choose:** step header, hero preview card (see §7), filename +
   meta line (resolution · size · duration), Change video (outlined),
   unreadable-video warning when probe fails, Recent exports thumbnail
   grid (3-col, ≤6), sticky Continue + selected caption in bottom bar.
3. **Tool Settings (all 10 tools share the shell):** pinned preview is
   replaced by the one-column scroll (preview scrolls away, CTA stays),
   transport row, segmented mode pills, preset chips/sliders, estimate
   readouts in monospace, pinned CTA (`Compress`, `Trim at exact point`,
   `Join 2 videos into one`, …) with disabled-until-valid logic.
4. **Export:** progress block replaces CTA in the pinned bottom bar
   (bar + %, Cancel). Success swaps to saved-path row + Share/Open/Done.
5. **Projects:** history list from `ExportHistory` — thumbnail-first rows
   (like Choose recents), tool + size + relative time, tap = reuse in
   Choose flow.
6. **Settings:** grouped list rows (theme System/Light/Dark once dark
   ships properly, about, export folder info). ≤15 rows visible, grouped
   under 3–4 headers.

## 9. Motion, accessibility, content rules

- Micro-interactions only at confirmations (selection check pops,
  slider value bubble, export success). Durations 150–300ms;
  honor reduced-motion (no animated transitions, instant state copy).
- Contrast: body text ≥4.5:1, large text/UI ≥3:1 in *both* themes;
  verify muted text and badge chips on thumbnails.
- All icon-only controls get `contentDescription`; selectable tiles
  expose selected state. (Note: haptics/semantics API additions need a
  verified compile on CI before shipping — see implementation notes.)
- Test every screen at 200% font scale: text wraps, nothing clips.

## 10. Implementation roadmap (after direction is picked)

1. **Tokens:** rewrite `ui/theme/Color.kt`/`Theme.kt` to the chosen
   concept (M3 roles incl. both light+dark mappings where applicable);
   shape scale per concept. Screens re-skin automatically where they use
   roles (most do).
2. **Home:** section headers, tool-tile restyle, bottom navigation
   (glass/pill per concept).
3. **Choose:** already redesigned (v0.12.9/10) — re-tokenise only.
4. **Settings shell:** one shared pass (pills, sliders, status rows,
   bottom-bar CTA) lifts all 10 tools at once.
5. **Export/Projects/Settings screens:** restyle to match.
6. **Verify per step:** CI release build (compiles + APK checks) →
   preview release → on-device check on a portrait video (the case that
   exposed the original scroll bug).

## 11. Sources

- UI design trends 2026 (dark-first media, semantic tokens, thumb zone):
  <https://agiletech.vn/blog/ui-design-trends/>
- Mobile UX best practices 2026 (bottom nav, 48dp, progressive disclosure):
  <https://www.thirdrocktechkno.com/blog/mobile-app-ui-ux-design-best-practices/>
- Top mobile UI trends 2026 (purposeful motion, dark systems):
  <https://zealousys.com/blog/top-mobile-app-ui-ux-design-trends/>
- Material 3 guide (roles, type scale, shapes, elevation):
  <https://www.floow.design/blog/material-design-3-guide>
- Android design guidelines short version (4dp grid, roles, contrast):
  <https://appmama.app/blog/android-app-design>
- CapCut-class editor layout reference (dark shell, tool rail, chips):
  <https://github.com/parmtech/TongCut/issues/5>
- Media picker patterns (thumbnail grid, duration badges, selection):
  <https://developer.android.com/training/data-storage/shared/photo-picker>

## 12. Screen design pack — all screens (mockups locked 2026-12-31)

AI mockups for every screen type live in `design-concepts/screens/`
(Home = `design-concepts/premium-ice.jpg`). One token set (§5 Concept D)
drives all of them; the per-tool settings screens share ONE shell
(mockup 02) with tool-specific controls swapped into the same slots —
preview stage, filename/meta, mode pills or slider, mono estimate/status
rows, one pinned ice CTA. Implementation follows these mockups screen by
screen (§10); existing behaviour/flows do not change, only presentation.

| # | Screen | Mockup | Locked design notes |
|---|---|---|---|
| 1 | Home | `premium-ice.jpg` | Dark header + wordmark, tool grid with ice line icons, glass bottom nav (Home active). Search bar shown in concept is optional — only ship if wired to live filtering, never decorative. |
| 2 | Choose video | `screens/01-choose-video.jpg` | Step header (1 active), hero preview with duration badge + Selected pill, filename/meta, outlined Change video, RECENT EXPORTS 3-col grid with badges + selected check, pinned ice Continue. |
| 3 | Tool Settings shell (Compressor pictured; Splitter, Rotate, Crop, Speed, Merger, Audio, GIF, Images share it) | `screens/02-tool-settings-compressor.jpg` | Step 2 active, preview with HD/duration badges, mode pills (selected = ice fill, dark text), ice slider, mono estimate card, pinned 54dp ice CTA. Tool swaps only the middle controls (parts count, rotation buttons, crop handles, speed slider, merge list, format pills, fps/stride…). |
| 4 | Trimmer (specialist) | `screens/03-tool-trimmer.jpg` | Same shell + filmstrip timeline with ice-ranged selection and playhead, mono Start/End timecode chips (`00:00.990` style), −0.1/+0.1 steppers, Set start/end, transport row, CTA "Trim at exact points". |
| 5 | Export — running | `screens/04-export-progress.jpg` | Tool name + percent in the pinned bottom bar, slim ice progress track, mono bytes line, red Cancel text-button. (State lives inside the tool screen's bottom bar, as today.) |
| 6 | Export — success | `screens/05-export-success.jpg` | Green check + "Saved", output card (thumbnail, name, `Movies/Cutline · size`), size-delta pill where relevant, Share (ice) / Open folder (outlined) / Done. |
| 7 | Projects | `screens/06-projects.jpg` | Thumbnail-first history rows (tool · size · relative time), chevron, glass nav with Projects active. Tap reuses the export in Choose. |
| 8 | Settings | `screens/07-settings.jpg` | Grouped cards (EXPORT / ABOUT), mono section labels, ice icons/toggle, glass nav with Settings active. Rows must map to real settings only. |

## 13. Build order from this pack

1. **Step 2 — Choose + shared Settings shell:** 16dp cards/radii, mode
   pills, sliders, status rows and the pinned CTA across all 10 tools in
   one pass (mockups 01–03), preview APK.
2. **Step 3 — Export states:** progress + success restyle inside each
   tool's bottom bar (mockups 04–05), preview APK.
3. **Step 4 — Projects + Settings polish:** rows/groups/nav to match
   (mockups 06–07), preview APK.
4. On-device check per step, portrait video included (scroll case).

---

**Decision (2026-12-31): Premium Ice chosen** — variation 2 ("simple dark
and premium feel"): Concept A's dark shell with ice blue instead of lime
(§5 Concept D). The §10 roadmap runs step by step with a preview APK per
step; Step 1 (tokens + Home) is the first preview.

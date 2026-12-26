# Cutline redesign — think like the user (2026-12-26)

Persona we designed for (the actual user): Pakistani, WhatsApp-first,
low-end phone (Snapdragon 680 class), limited English, one job at a time —
“ye video bara hai, chhota karke bhej do”. Fears: button dabane se pehle
pata nahi kya hoga; quality kharab na ho jaye; original ud na jaye; waqt
zaya na ho.

## What research/discussion says users want

- **One-tap presets & plain choices win.** Reviewers praise “straightforward
  and uncomplicated”, low/medium/high choices and one-tap WhatsApp/Gmail
  presets; they complain when apps “interfere” instead of letting the user
  decide, and when before/after sizes aren’t shown
  (Google Play “Video Compressor - Reduce Size” reviews).
- **Aim under the cap with margin.** WhatsApp’s media ceiling is 16 MB;
  practitioners aim ≈14 MB because estimators differ — a second round trip
  is the #1 frustration. Our compressor now retries measured overshoot and
  the honesty gate refuses non-smaller results.
- **Touch & legibility baselines.** Material/accessibility guidance:
  ≥48dp targets, 4.5:1 contrast for small text. Skyline palette already
  meets contrast; this redesign fixes target sizes/labels.
- **Outdated/cheap-looking UI kills trust** even when function works —
  users judge quality by the first screen.

Sources: Play Store app listing/reviews (google.com/store/apps/details?id=com.arthur.hritik.proton.video.compressor),
Android Developers accessibility guidance (developer.android.com/guide/topics/ui/accessibility),
WhatsApp-limit write-up (blog.tribute.co/compress-whatsapp-video).

## Audit of the old shell as a first-time user

1. Headline “Sharp exports, zero noise.” + “Bento boxes…” — marketing
   copy, zero task guidance. A first-time user doesn’t know where to tap.
2. Tool subtitles were jargon (“Marks · By Size · most used”,
   “Frame & scale”) — meaningless to the persona.
3. Tools ordered by internal phase numbers, not by job frequency;
   Splitter featured as “MOST USED” while real usage is Compressor.
4. Quick strip promised “WhatsApp · 16 MB” / “Status · 60 sec” but opened
   Compressor with defaults — the preset was never applied. Broken promise.
5. Success actions: small 48dp “Share”, English micro-labels
   (“Open Folder”, “Done”, “Change Folder / Reset to Default”) — the one
   moment the user wants a single obvious next step.
6. Splitter/Trimmer mode names “Fast (No re-encode)” / “Exact (Frame cut)”
   are engineer terms; the persona needs outcome language.

## The redesign (Skyline palette kept — it was user-chosen)

Structure/copy/interaction changed, colours/shapes kept (contrast-verified):

- **Home is job-first now.** Headline in the user’s language:
  “Video ka kaam, asaan tareeqe se.” Subtitle sets the mental model:
  “Pehle video chuno — phir jo kaam hai, woh box dabao.”
  Header line promises the two things users check first: offline +
  original safe (“Baghair internet · Original mehfooz”).
- **Compressor featured** (big card, “SAB SE ZYADA USE”) because shrinking
  for WhatsApp is job #1; quick strip under it.
- **Quick presets actually preselect:** WhatsApp → Target Size 16 MB;
  Status → Target 16 MB + 60 s status limit + 720p cap — threaded
  Home → Route.Choose → Route.Compressor → CompressorScreen initial state.
- **Grouped boxes with mono headers** by job:
  KAATO — HISSA NIKALO (Splitter, Trimmer) ·
  BADLO (Rotate, Crop, Speed, GIF) ·
  JODO AUR NIKALO (Merger, Audio, Images).
- **Plain purposes on every box** (CutlineTool subtitles):
  “Video tukron mein kaato”, “Sirf chahiye wala hissa rakho”,
  “Kai videos jod kar ek banao”, “Kinare kaato, frame badlo”, …
- **Success = one obvious next step:** 56dp primary “Share karo”,
  secondary “Folder kholo”, finish “Ho gaya”, links
  “Folder badlo” / “Default par wapas” (shared component — all 10 tools).
- **Outcome labels for modes:** “Jaldi — quality waisi” vs
  “Bilkul sahi jagah — slow” (Splitter marks/size + Trimmer), with the
  trade-off spelled out in the user’s words under the toggle.
- **Compressor CTA says the outcome:** “16 MB tak chhota karo” in target
  mode, “Compress karo” in quality mode, “Video parha ja raha hai…” while
  probing — the button never promises what the settings contradict.

Kept deliberately: Skyline colours/sharp shapes (chosen theme), the
3-step Choose → Settings → Export shell (user’s standing preference),
mono micro-labels, bottom nav (Home/Projects/Settings).

## Known remaining UX debts (documented, not guessed)

- Crop preview shows the rectangle, not the FIT/FILL mapping into the
  preset frame (needs a rendered preview pass to do honestly).
- Settings screens are still per-tool layouts; a shared skeleton
  (preview → “kya hoga” line → options → sticky CTA) is the next pass.
- Choose’s Continue is always enabled; tools re-probe and explain.

## Pass 2 (2026-12-26, "continue")

- **Choose honesty:** when the retriever probe finds nothing (no duration,
  dims or size), the meta line no longer claims "Video ready" — it says
  "Info nahi mil saki", the preview box stops spinning on "Loading…" and
  shows "Preview nahi mila", and an error-toned note explains the tool
  will re-check with its own probe (warn, don’t block — a retriever failure
  does not always mean the extractor will fail).
- **Crop preview tells the truth about layout:** new pure
  `CropPlanner.visibleFractions` (unit-tested) computes the centered
  visible fraction for FILL; the overlay shades the trimmed bands and
  outlines the surviving region in the accent colour, and a plain hint
  under the pills explains FIT/FILL/STRETCH outcomes in the user’s words.
- **Outcome CTA labels on every tool:** “Jaldi kaato” / “Bilkul sahi jagah
  kaato” (Trimmer), “3 tukre banao” (Splitter), “Crop karke save karo”,
  “Theek karke save karo” (Rotate), “Awaaz nikalo”, “Speed badlo”,
  “GIF banao”, “5 photos nikalo”, “4 videos jod kar ek banao” — plus
  “Video parha ja raha hai…” while probing, everywhere. Sticky bottom
  CTA bars already existed on all screens (verified); labels were the gap.

## Language decision (2026-12-26, user instruction)

The user decided the app language stays **English**. PR #24's Roman-Urdu
labels and pass 2's outcome CTAs were translated back to plain English
(v0.12.7): same wording style (outcome-first, honest Fast/Exact labels,
role-named section headers), English words. Layout, grouping, quick
presets, the Crop visible-region preview and the Choose honesty warning
all stay — only the language changed. Tool subtitles are English again
(e.g. “Cut video into pieces”, “Make the file smaller — WhatsApp 16 MB”),
the Home headline is “Video jobs, the easy way.”, CTAs read “Trim
quickly” / “Trim at exact point”, “Shrink to 16 MB”, “Extract audio”,
“Join 4 videos into one”, and success actions are “Share” / “Open
folder” / “Done”. If a Roman-Urdu mode is ever wanted, it belongs in a
proper locale switch, not mixed-language screens.

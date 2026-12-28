# Cutline expanded emulator coverage

- run_id: 52224740864
- date_utc: Mon Dec 28 04:59:29 UTC 2026
- emulator: Android (API 33), x86_64, pixel_4, KVM accelerated
- app: com.cutline.app debug APK (built from emulator-smoke-poc)
- seed_video: cutline-test.mp4 (5s 320x240 via ffmpeg if present, else screenrecord); mediaquery_matches=3

## Coverage (screen | status | notes)
home | PASS | marker found nodes=56 shot=shot-home.png ui=ui-home.xml
projects | PASS | bottom-bar entry (fresh install: empty state expected) marker_empty=0 shot=shot-projects.png
settings-gear | PASS | nodes=23 shot=shot-settings.png
settings-bottombar | PASS | nodes=23 shot=shot-settings-bottom.png
tool-compressor | PASS | marker_ok=1 title_ok=1 title='Compressor' nodes=46 landed_choose=1 shot=shot-tool-compressor.png ui=ui-tool-compressor.xml
func-compressor | FAIL | no new output file in Movies/Music/Pictures Cutline folders (ui_rc=2 no success marker within 180s)
tool-splitter | PASS | marker_ok=1 title_ok=0 title='Splitter' nodes=61 landed_choose=1 shot=shot-tool-splitter.png ui=ui-tool-splitter.xml
func-splitter | PASS | 4 fast parts durations=['2.02', '1.02', '1.02', '1.02'] sum=5.07 elapsed=13s files=4 input_unchanged=1 (see func-report.txt)
tool-trimmer | PASS | marker_ok=1 title_ok=1 title='Trimmer' nodes=64 landed_choose=1 shot=shot-tool-trimmer.png ui=ui-tool-trimmer.xml
func-trimmer | BLOCKED | setup control not found/tappable
tool-rotate | PASS | marker_ok=1 title_ok=1 title='Rotate & Flip' nodes=52 landed_choose=1 shot=shot-tool-rotate.png ui=ui-tool-rotate.xml
func-rotate | PASS | coded 320x240 rotation=-90 (displayed 240x320) dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=59 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | PASS | dims 240x240 dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=54 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | BLOCKED | speed probe never completed: range stayed 00:00.00 -> 00:00.00 and CTA disabled after 60s (see shot-func-speed-before.png)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=60 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | PASS | gif dims=320x240 dur=5.10 nb_frames=51 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | PASS | merged dur=8.00 (order check lines in func-report) elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=51 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | PASS | 10 images 320x240 valid elapsed=13s files=10 input_unchanged=1 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=44 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A/B set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 1461 
blank-screen-scan | PASS | no BLANK-SUSPECT outside transient picker screens (see png-analysis.txt)

## Back navigation + restart
projects: BACK -> Home PASS (BACK pressed only if not already Home)
settings-gear: BACK -> Home PASS (BACK pressed only if not already Home)
settings-bottombar: BACK -> Home PASS (BACK pressed only if not already Home)
tool-compressor: BACK tool (Compressor) -> Choose PASS
tool-compressor: BACK Choose -> Home PASS
tool-splitter: BACK tool (Splitter) -> Choose PASS
tool-splitter: BACK Choose -> Home PASS
tool-trimmer: BACK tool (Trimmer) -> Choose PASS
tool-trimmer: BACK Choose -> Home PASS
tool-rotate: BACK tool (Rotate & Flip) -> Choose PASS
tool-rotate: BACK Choose -> Home PASS
tool-crop: BACK tool (Crop & Resize) -> Choose PASS
tool-crop: BACK Choose -> Home PASS
tool-speed: BACK tool (Speed Changer) -> Choose PASS
tool-speed: BACK Choose -> Home PASS
tool-gif: BACK tool (Video to GIF) -> Choose PASS
tool-gif: BACK Choose -> Home PASS
tool-merger: BACK tool (Merger) -> Choose PASS
tool-merger: BACK Choose -> Home PASS
tool-audio: BACK tool (Audio Extractor) -> Choose PASS
tool-audio: BACK Choose -> Home PASS
tool-images: BACK tool (Video to Images) -> Choose PASS
tool-images: BACK Choose -> Home PASS
tool-compressor-whatsapp: BACK tool (Compressor (WhatsApp preset)) -> Choose PASS
tool-compressor-whatsapp: BACK Choose -> Home PASS
restart: process stopped after force-stop PASS

## Failed navigation
none

## Crash / ANR / logcat
generated_utc: Mon Dec 28 04:59:28 UTC 2026
logcat_lines: 33429
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=185585 | md5=0a62fb5a | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=186586 | md5=9e2f9b2b | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=163243 | md5=2f85dfde | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=183586 | md5=67bba3c7 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=182531 | md5=e7a60409 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=187188 | md5=0e9f425d | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=184652 | md5=7b3481d6 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=179211 | md5=d60ceb58 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-choose-speed.png | size=183256 | md5=26323403 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=174106 | md5=b6fb47e8 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=175374 | md5=49b73306 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-home-projects.png | size=192171 | md5=6d8328bd | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192833 | md5=bc5d610e | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=185127 | md5=e7a3b5c5 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=186597 | md5=8c820c98 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=164463 | md5=ec168003 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=183422 | md5=715cf657 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-gif.png | size=182462 | md5=2f277c3e | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=187163 | md5=3e28be11 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=175257 | md5=6a697eb8 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-choose-speed.png | size=183255 | md5=14cf892e | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=159565 | md5=6fe1e3e8 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=175556 | md5=be33ae00 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=179726 | md5=a3ecff9d | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=176692 | md5=c939b02a | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=209373 | md5=700193d8 | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218539 | md5=d050d46a | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=200392 | md5=6cc2f1e2 | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=217449 | md5=cfd82a28 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=190104 | md5=51178acd | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189516 | md5=0e19f743 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=192884 | md5=8654a8c5 | unique_colors=- (size-heuristic) | nodes=57 texts=17 | verdict=OK
shot-func-images-before.png | size=196035 | md5=fb0a56e3 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=156095 | md5=7a98c672 | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=184090 | md5=15992e93 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=161204 | md5=62db25a0 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=162088 | md5=dc718154 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=203691 | md5=a7807b4a | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=203377 | md5=7552d98b | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=218863 | md5=4eb44612 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192171 | md5=6d8328bd | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=607242 | md5=6c2b8436 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=628246 | md5=9b00ab06 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=197228 | md5=ad89b2bd | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=542587 | md5=a7760fa3 | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-gif.png | size=572505 | md5=fdcce5b9 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=607720 | md5=f3ff428c | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=572783 | md5=63ef61bb | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=502487 | md5=50a1ffd2 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-picker-speed.png | size=571968 | md5=1dc7bbeb | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=195670 | md5=738f42ca | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=502591 | md5=1c672f79 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=79627 | md5=20b4dd4b | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192682 | md5=627fca20 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97260 | md5=6b39a09b | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96687 | md5=8b700d5b | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=176692 | md5=c939b02a | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=218048 | md5=f0141ab7 | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=209891 | md5=d8de370f | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=219480 | md5=961f537f | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189516 | md5=0e19f743 | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=204201 | md5=4b04dd3b | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=159368 | md5=cc73b9ca | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=217270 | md5=72554eaf | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=213729 | md5=792d1294 | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=210832 | md5=01a9553d | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191228 | md5=09832fb6 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|185585|0a62fb5a8a95b5763b79386d5451978e
shot-back-choose-compressor-whatsapp.png|186586|9e2f9b2bf4fc1d3968ea79cd4c361495
shot-back-choose-compressor.png|163243|2f85dfde71f1a85efcfddbabd0ed2e2f
shot-back-choose-crop.png|183586|67bba3c7e62a9cb3c9093fe535d439c1
shot-back-choose-gif.png|182531|e7a60409bd11db7bbc04787b31b67210
shot-back-choose-images.png|187188|0e9f425d2ec872c8c8e3a33c2ded30c4
shot-back-choose-merger.png|184652|7b3481d6243ee1bf42329831c051e5c1
shot-back-choose-rotate.png|179211|d60ceb58bbf0a10d9e4e9336eafc2556
shot-back-choose-speed.png|183256|263234039d882946aa12aa760d09c3e3
shot-back-choose-splitter.png|174106|b6fb47e8ef128ce4e7fa13b1da010ce7
shot-back-choose-trimmer.png|175374|49b733063e5543ec6d810aad7f126a4d
shot-back-home-projects.png|192171|6d8328bd33a95f09dc0f88cd6bac4aae
shot-back-home-settings.png|192833|bc5d610eae076c7d366c9dea52d5a53c
shot-choose-audio.png|185127|e7a3b5c5b2fedc70137267b6141ef331
shot-choose-compressor-whatsapp.png|186597|8c820c980b3e6a2b3b80061043b8e28c
shot-choose-compressor.png|164463|ec168003e752ed5934a95a3aabcebfce
shot-choose-crop.png|183422|715cf657c08fdafc24afc990226963b3
shot-choose-gif.png|182462|2f277c3e9531fd28208d8a814b2f3902
shot-choose-images.png|187163|3e28be1145cfb55c25b5aad518e8fd39
shot-choose-rotate.png|175257|6a697eb8301f630f3a1b1d057f15db8b
shot-choose-speed.png|183255|14cf892ef56237e4695176e1232d202e
shot-choose-splitter.png|159565|6fe1e3e81fa6fcd5ade67020ef5dbae5
shot-choose-trimmer.png|175556|be33ae00728644ff697254414fa32d08
shot-func-audio-after.png|179726|a3ecff9dc1ec6d3ae2bda4e9163f900a
shot-func-audio-before.png|176692|c939b02a1406603757c5f560a1d5b18b
shot-func-compressor-after.png|209373|700193d82c2296269e75c41f3f59a7a0
shot-func-compressor-before.png|218539|d050d46af290d15b4819f8e23add8e0b
shot-func-crop-after.png|200392|6cc2f1e2ae79dc708a73f4a4899b0314
shot-func-crop-before.png|217449|cfd82a28883ce81814e42febb49c1486
shot-func-gif-after.png|190104|51178acdc3486e0e790958b061429e20
shot-func-gif-before.png|189516|0e19f74344912886491e769aa930bf84
shot-func-images-after.png|192884|8654a8c56ffc7de6682cb86fdfb15665
shot-func-images-before.png|196035|fb0a56e362cf5b90cde98266c660a0a6
shot-func-merger-after.png|156095|7a98c672b6ab713213b5262113c38794
shot-func-merger-before.png|184090|15992e93bc3e599d64bdf10f5fb351f1
shot-func-rotate-after.png|161204|62db25a0e5816258a3605c24ef0b606b
shot-func-rotate-before.png|162088|dc718154c2f26e0f710808fd34dc0d15
shot-func-speed-before.png|203691|a7807b4aecfd23cf942bf6725f88ebbd
shot-func-splitter-after.png|203377|7552d98b28131b7dde47942af83a7b0c
shot-func-splitter-before.png|218863|4eb44612256726b0dd931af14d0c0b4e
shot-home.png|192171|6d8328bd33a95f09dc0f88cd6bac4aae
shot-picker-audio.png|607242|6c2b843628c744ce3f9e3f998f01e26d
shot-picker-compressor-whatsapp.png|628246|9b00ab0625f9ad147df409a31ab65b84
shot-picker-compressor.png|197228|ad89b2bdb45021e6acfba927ea7826f3
shot-picker-crop.png|542587|a7760fa309776a00afc3ca4677cb8cd8
shot-picker-gif.png|572505|fdcce5b944834b7234a15d84785fe7d4
shot-picker-images.png|607720|f3ff428ccb490ceae61fc784099e6551
shot-picker-merger.png|572783|63ef61bb8d1d230b6052ced8773bbdee
shot-picker-rotate.png|502487|50a1ffd2689a842502fa9985bdcfb737
shot-picker-speed.png|571968|1dc7bbeb2584b4d968150e85603bd74b
shot-picker-splitter.png|195670|738f42ca74a171cf1b68130215e08e02
shot-picker-trimmer.png|502591|1c672f790829372130164891ac006fd0
shot-projects.png|79627|20b4dd4bfd8817e10bb3e3f9145f6494
shot-restart-home.png|192682|627fca2096a5295fa5b27e5b8e861bd3
shot-settings-bottom.png|97260|6b39a09bc5ffaf5adea72368a65af1c6
shot-settings.png|96687|8b700d5b94ae26f89ca8026b4b8edb09
shot-tool-audio.png|176692|c939b02a1406603757c5f560a1d5b18b
shot-tool-compressor-whatsapp.png|218048|f0141ab73b45e81161d255f5ff03c9d2
shot-tool-compressor.png|209891|d8de370f338c0c864ea5788a952b34c3
shot-tool-crop.png|219480|961f537f36330bd004fa25dc25159b31
shot-tool-gif.png|189516|0e19f74344912886491e769aa930bf84
shot-tool-images.png|204201|4b04dd3b78995633855d9f34b7e786d6
shot-tool-merger.png|159368|cc73b9cacf9e60b4b76536ab7d6f0a4b
shot-tool-rotate.png|217270|72554eafa596b8281639f3edb3dd0b2c
shot-tool-speed.png|213729|792d1294a819cd5d3edf234bfd924004
shot-tool-splitter.png|210832|01a9553d62b101a32c6ee171194e47ec
shot-tool-trimmer.png|191228|09832fb616fef78df6db7d07878abed6

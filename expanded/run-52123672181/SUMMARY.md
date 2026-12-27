# Cutline expanded emulator coverage

- run_id: 52123672181
- date_utc: Sun Dec 27 15:05:06 UTC 2026
- emulator: Android (API 33), x86_64, pixel_4, KVM accelerated
- app: com.cutline.app debug APK (built from emulator-smoke-poc)
- seed_video: cutline-test.mp4 (5s 320x240 via ffmpeg if present, else screenrecord); mediaquery_matches=2

## Coverage (screen | status | notes)
home | PASS | marker found nodes=56 shot=shot-home.png ui=ui-home.xml
projects | PASS | bottom-bar entry (fresh install: empty state expected) marker_empty=0 shot=shot-projects.png
settings-gear | PASS | nodes=23 shot=shot-settings.png
settings-bottombar | PASS | nodes=23 shot=shot-settings-bottom.png
tool-compressor | PASS | marker_ok=1 title_ok=1 title='Compressor' nodes=46 landed_choose=1 shot=shot-tool-compressor.png ui=ui-tool-compressor.xml
func-compressor | FAIL | no new output file in Movies/Music/Pictures Cutline folders (ui_rc=2 no success marker within 180s)
tool-splitter | PASS | marker_ok=1 title_ok=0 title='Splitter' nodes=61 landed_choose=1 shot=shot-tool-splitter.png ui=ui-tool-splitter.xml
func-splitter | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-trimmer | PASS | marker_ok=1 title_ok=1 title='Trimmer' nodes=64 landed_choose=1 shot=shot-tool-trimmer.png ui=ui-tool-trimmer.xml
func-trimmer | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-rotate | PASS | marker_ok=1 title_ok=1 title='Rotate & Flip' nodes=52 landed_choose=1 shot=shot-tool-rotate.png ui=ui-tool-rotate.xml
func-rotate | FAIL | dims=320x240 expected 240x320 elapsed=13s files=1 (see func-report.txt)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=46 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | PASS | dims 240x240 dur=5.02 elapsed=15s files=1 input_unchanged=1 (see func-report.txt)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=53 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | FAIL | no new output file in Movies/Music/Pictures Cutline folders (ui_rc=2 no success marker within 180s)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=51 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | FAIL | dims=240x240 elapsed=14s files=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=49 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | FAIL | 10/10 images invalid or wrong dims elapsed=13s files=10 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=38 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 2121 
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
generated_utc: Sun Dec 27 15:05:05 UTC 2026
logcat_lines: 31670
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=147881 | md5=03ac8dae | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=147108 | md5=54459fb1 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor.png | size=131641 | md5=7a1c7a03 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=145122 | md5=59789bd0 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-gif.png | size=147184 | md5=0f1690fb | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-images.png | size=147076 | md5=4d5081ee | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-merger.png | size=146341 | md5=b27b902d | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-rotate.png | size=148053 | md5=da1313bf | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-back-choose-speed.png | size=147282 | md5=7ed55c28 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-splitter.png | size=126149 | md5=6bae3f61 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-trimmer.png | size=125951 | md5=25d43928 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-home-projects.png | size=193211 | md5=76046d76 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=193211 | md5=76046d76 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=147956 | md5=cf06203e | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor-whatsapp.png | size=147108 | md5=54459fb1 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor.png | size=131574 | md5=ece9759e | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=142299 | md5=4ef3b3c2 | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-choose-gif.png | size=147345 | md5=26959f9b | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-images.png | size=147594 | md5=c58c64cd | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-rotate.png | size=131048 | md5=7109c180 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-speed.png | size=147067 | md5=7bff362c | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-splitter.png | size=126149 | md5=6bae3f61 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=125884 | md5=8ba638ec | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-func-audio-after.png | size=177925 | md5=ed4e62ab | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=175548 | md5=109b9207 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=174239 | md5=ab89977e | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=182673 | md5=dc7c0713 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=211697 | md5=58343581 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-crop-before.png | size=188428 | md5=1c9e9014 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=226008 | md5=1ed3fa39 | unique_colors=- (size-heuristic) | nodes=41 texts=12 | verdict=OK
shot-func-gif-before.png | size=213981 | md5=8a9a0676 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=215982 | md5=9fa95ae7 | unique_colors=- (size-heuristic) | nodes=47 texts=14 | verdict=OK
shot-func-images-before.png | size=223009 | md5=fff1e5a2 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=153876 | md5=86fbc9b4 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=155272 | md5=4a493304 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-after.png | size=219623 | md5=71075f1b | unique_colors=- (size-heuristic) | nodes=53 texts=20 | verdict=OK
shot-func-speed-before.png | size=224825 | md5=d9b7a9d4 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=193169 | md5=8badf8a6 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=271171 | md5=b22d20c6 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor-whatsapp.png | size=291329 | md5=7d231b2d | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor.png | size=198427 | md5=3f9e4431 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-crop.png | size=209266 | md5=70ce5d18 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-gif.png | size=271879 | md5=b7a23f74 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-images.png | size=271793 | md5=c647c89b | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-merger.png | size=271761 | md5=8b1247d8 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-rotate.png | size=198154 | md5=b6396f08 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-speed.png | size=270986 | md5=a784c708 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-splitter.png | size=198020 | md5=cadcf263 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-trimmer.png | size=197701 | md5=c4d48d48 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-projects.png | size=80476 | md5=e055e765 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=193090 | md5=c4013cf5 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97534 | md5=ae3eae5a | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97534 | md5=ae3eae5a | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=175548 | md5=109b9207 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=242320 | md5=7e530aca | unique_colors=- (size-heuristic) | nodes=38 texts=15 | verdict=OK
shot-tool-compressor.png | size=182886 | md5=d38137d4 | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=208917 | md5=e5c8a403 | unique_colors=- (size-heuristic) | nodes=46 texts=15 | verdict=OK
shot-tool-gif.png | size=213981 | md5=8a9a0676 | unique_colors=- (size-heuristic) | nodes=51 texts=14 | verdict=OK
shot-tool-images.png | size=229364 | md5=008baf4b | unique_colors=- (size-heuristic) | nodes=49 texts=17 | verdict=OK
shot-tool-merger.png | size=158550 | md5=63bb80a3 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=206147 | md5=cb6dce02 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=243130 | md5=1ca8f5e1 | unique_colors=- (size-heuristic) | nodes=53 texts=20 | verdict=OK
shot-tool-splitter.png | size=204956 | md5=866a1967 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=177857 | md5=b2ccdbca | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|147881|03ac8dae4b2448db6a95389b21dd6123
shot-back-choose-compressor-whatsapp.png|147108|54459fb1942072743106607a80b0d7e0
shot-back-choose-compressor.png|131641|7a1c7a033545ed20cd39195ee2c69b8a
shot-back-choose-crop.png|145122|59789bd0ce3968ef043847e885f5e12d
shot-back-choose-gif.png|147184|0f1690fb9cedf3d4d68a9b19c7d3020b
shot-back-choose-images.png|147076|4d5081eee68f1d7c78507bf9a909b120
shot-back-choose-merger.png|146341|b27b902d6fd1212853568adf22de57f5
shot-back-choose-rotate.png|148053|da1313bfd40b46bb8e6a298b87620091
shot-back-choose-speed.png|147282|7ed55c2803fedfd59c255b831c86e9e5
shot-back-choose-splitter.png|126149|6bae3f61a153f16301650e79e2e350ad
shot-back-choose-trimmer.png|125951|25d439289ff83651a7f3edf67437475a
shot-back-home-projects.png|193211|76046d765100b12d5c2ea55416d0e5c6
shot-back-home-settings.png|193211|76046d765100b12d5c2ea55416d0e5c6
shot-choose-audio.png|147956|cf06203ee45e9cc0616542a32455c48d
shot-choose-compressor-whatsapp.png|147108|54459fb1942072743106607a80b0d7e0
shot-choose-compressor.png|131574|ece9759e9f066158c3946a1f520d3da8
shot-choose-crop.png|142299|4ef3b3c2def306aa387db376984356c8
shot-choose-gif.png|147345|26959f9ba58958f5fa7c345ba373efe9
shot-choose-images.png|147594|c58c64cdefe03c422abad797392c40e2
shot-choose-rotate.png|131048|7109c18085083d6a672dc85c11ff105c
shot-choose-speed.png|147067|7bff362cf6f58411951117a726b6ccf3
shot-choose-splitter.png|126149|6bae3f61a153f16301650e79e2e350ad
shot-choose-trimmer.png|125884|8ba638ec23bc55edd94c98b2b24fa5ea
shot-func-audio-after.png|177925|ed4e62abef3c34c46b84cd075e998c69
shot-func-audio-before.png|175548|109b9207d80ca3750cb9bb4066073331
shot-func-compressor-after.png|174239|ab89977e17835ea46b0e4099a51a63c1
shot-func-compressor-before.png|182673|dc7c0713201a5c18f77d0d5ceed01444
shot-func-crop-after.png|211697|5834358132dc3701dc0103a583079f33
shot-func-crop-before.png|188428|1c9e9014b6f52c77b7c65b629f6fd42a
shot-func-gif-after.png|226008|1ed3fa39332505c8b7cd275e9919a63f
shot-func-gif-before.png|213981|8a9a067600e1bfbf985a2e5a682c83d4
shot-func-images-after.png|215982|9fa95ae70008e61613f39c63e6037838
shot-func-images-before.png|223009|fff1e5a288ca889f8a9f3e8d24bf7674
shot-func-rotate-after.png|153876|86fbc9b4a8634fac2651ab92b4a3637e
shot-func-rotate-before.png|155272|4a493304e8cf1f3b6f52bca39d01cccd
shot-func-speed-after.png|219623|71075f1be5058a4c60461709a9fca2fe
shot-func-speed-before.png|224825|d9b7a9d4959fed5806dd36f3f098ba6c
shot-home.png|193169|8badf8a62b4cf5d867c53041ca05ddf8
shot-picker-audio.png|271171|b22d20c68e9c01331c23dd7a7291c84f
shot-picker-compressor-whatsapp.png|291329|7d231b2d169a37ea508d4208e37b8bdb
shot-picker-compressor.png|198427|3f9e4431651853dcd62f1e581bdb4876
shot-picker-crop.png|209266|70ce5d18058814b69f6abed2722eb6d5
shot-picker-gif.png|271879|b7a23f7477a32ad59c7b03622aad96b5
shot-picker-images.png|271793|c647c89b90f414bbd9bb6408ca70e904
shot-picker-merger.png|271761|8b1247d8a948c9387bf09327257c21b9
shot-picker-rotate.png|198154|b6396f0891f19cf9b255105329427ee7
shot-picker-speed.png|270986|a784c708edddebadf5cb70e0272ad99f
shot-picker-splitter.png|198020|cadcf263aec19763e87802ea2daec820
shot-picker-trimmer.png|197701|c4d48d488732c153a7570403f43b47c3
shot-projects.png|80476|e055e765b2281f3138c874049fdc2510
shot-restart-home.png|193090|c4013cf540f975ba55f493731a47dada
shot-settings-bottom.png|97534|ae3eae5accab9df034686154649c1063
shot-settings.png|97534|ae3eae5accab9df034686154649c1063
shot-tool-audio.png|175548|109b9207d80ca3750cb9bb4066073331
shot-tool-compressor-whatsapp.png|242320|7e530acac43795efbbf0368805d03215
shot-tool-compressor.png|182886|d38137d43a3fc4442cedb190fa817edf
shot-tool-crop.png|208917|e5c8a403c86be149baaaac086d5143b9
shot-tool-gif.png|213981|8a9a067600e1bfbf985a2e5a682c83d4
shot-tool-images.png|229364|008baf4b1c617e2c1b614ce5dfe2a6ac
shot-tool-merger.png|158550|63bb80a3db4c22b24aa4af64509a99c5
shot-tool-rotate.png|206147|cb6dce028409889b05c6a3b7b8c64d9f
shot-tool-speed.png|243130|1ca8f5e13275394c93e68a7e56ad7a61
shot-tool-splitter.png|204956|866a1967c37b5531f7a815344d951b45
shot-tool-trimmer.png|177857|b2ccdbca80cb505b27ab87a77c1249d9

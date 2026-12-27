# Cutline expanded emulator coverage

- run_id: 52127814360
- date_utc: Sun Dec 27 15:33:43 UTC 2026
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
func-rotate | PASS | coded 320x240 rotation=-90 (displayed 240x320) dur=5.02 elapsed=12s files=1 input_unchanged=1 (see func-report.txt)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=46 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | PASS | dims 240x240 dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=53 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | BLOCKED | speed probe never completed: range stayed 00:00.00 -> 00:00.00 and CTA disabled after 60s (see shot-func-speed-before.png)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=51 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | FAIL | dims=240x240 elapsed=13s files=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=49 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | FAIL | 10/10 images invalid or wrong dims elapsed=13s files=10 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=38 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 1495 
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
generated_utc: Sun Dec 27 15:33:42 UTC 2026
logcat_lines: 29278
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=221398 | md5=b8fadadf | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=219253 | md5=8c0f5906 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor.png | size=163193 | md5=332647aa | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=169220 | md5=6cbd470d | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-gif.png | size=216602 | md5=f36bebee | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-images.png | size=219693 | md5=12dc5f9b | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-merger.png | size=217997 | md5=231e954a | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-rotate.png | size=180292 | md5=3ea2a4f0 | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-back-choose-speed.png | size=219342 | md5=eba4b2d1 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-splitter.png | size=161403 | md5=b4af97b9 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-trimmer.png | size=159214 | md5=30c92bed | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-home-projects.png | size=192479 | md5=7c922abf | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192556 | md5=38f82d7d | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=222033 | md5=9ca82d2b | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor-whatsapp.png | size=219253 | md5=8c0f5906 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor.png | size=162442 | md5=1eef5482 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=166074 | md5=5cf69e98 | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-choose-gif.png | size=216149 | md5=5e056840 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-images.png | size=219283 | md5=43cf8b45 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-rotate.png | size=163391 | md5=c75e5e4e | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-speed.png | size=219084 | md5=468a6143 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-splitter.png | size=161403 | md5=b4af97b9 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=159165 | md5=4cd5b47d | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-func-audio-after.png | size=209069 | md5=3007b05e | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=206171 | md5=78341f0c | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210551 | md5=b1a197ae | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=217868 | md5=c3f9c5ce | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=247073 | md5=011aa893 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-crop-before.png | size=225086 | md5=c5acdb86 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=276237 | md5=df64944e | unique_colors=- (size-heuristic) | nodes=41 texts=12 | verdict=OK
shot-func-gif-before.png | size=265718 | md5=bb8eac1d | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=268500 | md5=abd95cbd | unique_colors=- (size-heuristic) | nodes=47 texts=14 | verdict=OK
shot-func-images-before.png | size=274919 | md5=1791e936 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=165498 | md5=7cbfd3d1 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=168160 | md5=2545166a | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=371855 | md5=f9997b80 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192479 | md5=7c922abf | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=398250 | md5=9ebd7f25 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor-whatsapp.png | size=417712 | md5=54ee3d07 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor.png | size=253077 | md5=8b147925 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-crop.png | size=269193 | md5=97da3d7e | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-gif.png | size=398216 | md5=9027d0b7 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-images.png | size=397566 | md5=3eb221a5 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-merger.png | size=398328 | md5=cf88da3c | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-rotate.png | size=253110 | md5=43ebcdb7 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-speed.png | size=398104 | md5=25ecf149 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-splitter.png | size=253278 | md5=b1512982 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-trimmer.png | size=253555 | md5=4ccf6773 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-projects.png | size=79905 | md5=cb1804de | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=191860 | md5=324f23c8 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97026 | md5=47344915 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97026 | md5=47344915 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=206876 | md5=9371e37e | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=429728 | md5=37603279 | unique_colors=- (size-heuristic) | nodes=38 texts=15 | verdict=OK
shot-tool-compressor.png | size=214131 | md5=3dbcb607 | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=239982 | md5=66cef655 | unique_colors=- (size-heuristic) | nodes=46 texts=15 | verdict=OK
shot-tool-gif.png | size=265718 | md5=bb8eac1d | unique_colors=- (size-heuristic) | nodes=51 texts=14 | verdict=OK
shot-tool-images.png | size=281306 | md5=4492b3c6 | unique_colors=- (size-heuristic) | nodes=49 texts=17 | verdict=OK
shot-tool-merger.png | size=158939 | md5=91b68bb2 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=231778 | md5=6f18fa18 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=280235 | md5=770a762a | unique_colors=- (size-heuristic) | nodes=53 texts=20 | verdict=OK
shot-tool-splitter.png | size=224316 | md5=2c4f3461 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=203064 | md5=ce7f9873 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|221398|b8fadadfa3af74de00cb1fdd2249bbba
shot-back-choose-compressor-whatsapp.png|219253|8c0f5906b1b4248d3f6f3c9a97affbaf
shot-back-choose-compressor.png|163193|332647aab75523b86dfbf3ec129cedd1
shot-back-choose-crop.png|169220|6cbd470d55d2b6c04b2d88f0f3aa47fc
shot-back-choose-gif.png|216602|f36bebee010e13a605f233edd458cc8b
shot-back-choose-images.png|219693|12dc5f9b7d2df6b52ba3e6eb3927d1e0
shot-back-choose-merger.png|217997|231e954ae420d1f2af46b5785bc89842
shot-back-choose-rotate.png|180292|3ea2a4f068e25b9702fe0056363aaf2e
shot-back-choose-speed.png|219342|eba4b2d11c75f1705373639bb7be7092
shot-back-choose-splitter.png|161403|b4af97b9345a44a4bde05589bb07cf0d
shot-back-choose-trimmer.png|159214|30c92bed7689ffb0fa9169841dabbaa1
shot-back-home-projects.png|192479|7c922abfc4d0347b84def99c38644831
shot-back-home-settings.png|192556|38f82d7d0b518f29c97a1ad726c20b7a
shot-choose-audio.png|222033|9ca82d2ba6936201e43b429b01f40ded
shot-choose-compressor-whatsapp.png|219253|8c0f5906b1b4248d3f6f3c9a97affbaf
shot-choose-compressor.png|162442|1eef5482379e685664c1283b369f4bc3
shot-choose-crop.png|166074|5cf69e9842bfdbe8e140f8a6c8711a7a
shot-choose-gif.png|216149|5e0568409a2ebd764c3a8af03b21b431
shot-choose-images.png|219283|43cf8b4503e78015a413545185633399
shot-choose-rotate.png|163391|c75e5e4e868dc04d2da8fa24d28af1b9
shot-choose-speed.png|219084|468a61436f7ca1659cc6707e8274347e
shot-choose-splitter.png|161403|b4af97b9345a44a4bde05589bb07cf0d
shot-choose-trimmer.png|159165|4cd5b47d71fc242b3e76f0df7b940d37
shot-func-audio-after.png|209069|3007b05e751a87d1203899ca310680e7
shot-func-audio-before.png|206171|78341f0c7943523c1f027bd2e355ee4a
shot-func-compressor-after.png|210551|b1a197ae44f99285678651ca78a77d1c
shot-func-compressor-before.png|217868|c3f9c5cefae124f4b68bc1581241e7b6
shot-func-crop-after.png|247073|011aa89316632b8bcef9ec4d8c6c9db2
shot-func-crop-before.png|225086|c5acdb863d8c90c46f370ca6f4b92946
shot-func-gif-after.png|276237|df64944eeb6fcdfe892096a3a2e28e66
shot-func-gif-before.png|265718|bb8eac1daae7cce79b274ec710d4c3d1
shot-func-images-after.png|268500|abd95cbd556658e4a76810bea96db5ec
shot-func-images-before.png|274919|1791e9366f920fa3e29e8b844e1785df
shot-func-rotate-after.png|165498|7cbfd3d1253f0798c18627b5b164b3f6
shot-func-rotate-before.png|168160|2545166a64e7a6078002ea9ea2dca54c
shot-func-speed-before.png|371855|f9997b8007561bd1aa82736fd7ff4c7c
shot-home.png|192479|7c922abfc4d0347b84def99c38644831
shot-picker-audio.png|398250|9ebd7f25837e4da002975fce0d50bae9
shot-picker-compressor-whatsapp.png|417712|54ee3d074adbd8a0cc2fe46144fb1e24
shot-picker-compressor.png|253077|8b147925edb0575c1fc0aa267cc9a944
shot-picker-crop.png|269193|97da3d7e693d485f83739b44448bcf89
shot-picker-gif.png|398216|9027d0b70e53489f9002b6691373d2cf
shot-picker-images.png|397566|3eb221a5ada6f11d1978fd7c3a64f1fa
shot-picker-merger.png|398328|cf88da3c8ec7a733b9fde39818ef6474
shot-picker-rotate.png|253110|43ebcdb760f35a599fcb159a219d0f0b
shot-picker-speed.png|398104|25ecf149228b1f0c1d637d9487a95798
shot-picker-splitter.png|253278|b1512982e3efe9c8a2c0e89fa7cb6273
shot-picker-trimmer.png|253555|4ccf6773470c22c524cad8ebdcf5d030
shot-projects.png|79905|cb1804dec1a28f27af45030d848c767b
shot-restart-home.png|191860|324f23c8b74ae6f2c3cb2e9cced551f9
shot-settings-bottom.png|97026|473449151640947ba86e361b7aa0bc54
shot-settings.png|97026|473449151640947ba86e361b7aa0bc54
shot-tool-audio.png|206876|9371e37e876ad1cb0aa44b6d15d1adcc
shot-tool-compressor-whatsapp.png|429728|3760327985c1add7fd4ff78e23647a9c
shot-tool-compressor.png|214131|3dbcb6074264a0586083d37392410d76
shot-tool-crop.png|239982|66cef655ccc9b669ba273606faed6570
shot-tool-gif.png|265718|bb8eac1daae7cce79b274ec710d4c3d1
shot-tool-images.png|281306|4492b3c676db6204c702d0d3a1650484
shot-tool-merger.png|158939|91b68bb2e018034d3af1c865b6c290a1
shot-tool-rotate.png|231778|6f18fa18c160cbeeb5d515cd59581948
shot-tool-speed.png|280235|770a762a026c5981a5eb4a1d4a4f5e09
shot-tool-splitter.png|224316|2c4f346129a774f097ff22b51ecc75d4
shot-tool-trimmer.png|203064|ce7f9873c9d29d0c5f2b59fa862b6900

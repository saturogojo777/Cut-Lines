# Cutline expanded emulator coverage

- run_id: 52131309833
- date_utc: Sun Dec 27 16:02:00 UTC 2026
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
func-rotate | PASS | coded 320x240 rotation=-90 (displayed 240x320) dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=46 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | PASS | dims 240x240 dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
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
restart-home | PASS | relaunch after force-stop TotalTime: 2106 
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
generated_utc: Sun Dec 27 16:01:59 UTC 2026
logcat_lines: 29359
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=220054 | md5=a1f121ba | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=215659 | md5=565262b0 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor.png | size=161942 | md5=127f44fb | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=168961 | md5=9f63c673 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-gif.png | size=216502 | md5=d3bcd0e7 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-images.png | size=220605 | md5=40cc9847 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-merger.png | size=216645 | md5=45f8f360 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-rotate.png | size=183835 | md5=736d0e3b | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-back-choose-speed.png | size=219620 | md5=7ba86fb8 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-splitter.png | size=162030 | md5=bed5072c | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-trimmer.png | size=162515 | md5=71bb7413 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-home-projects.png | size=192752 | md5=76d8ffd9 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192840 | md5=c0a31522 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=220173 | md5=0f03dddb | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor-whatsapp.png | size=215659 | md5=565262b0 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor.png | size=161604 | md5=3de36638 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=165844 | md5=f0187044 | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-choose-gif.png | size=215774 | md5=39f050ec | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-images.png | size=221526 | md5=fbe37caa | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-rotate.png | size=166757 | md5=42a065f0 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-speed.png | size=219835 | md5=6e656c99 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-splitter.png | size=161548 | md5=2a2b300a | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=162494 | md5=0254f151 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-func-audio-after.png | size=115583 | md5=3e025f14 | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=114332 | md5=0b4d36ec | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210680 | md5=9c8395d2 | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=217865 | md5=d60bceb7 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=224062 | md5=edcadbc8 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-crop-before.png | size=202157 | md5=bd7f5ac4 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=273364 | md5=03fcec54 | unique_colors=- (size-heuristic) | nodes=41 texts=12 | verdict=OK
shot-func-gif-before.png | size=263557 | md5=a29b48ea | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=90913 | md5=397905dd | unique_colors=- (size-heuristic) | nodes=47 texts=14 | verdict=OK
shot-func-images-before.png | size=96232 | md5=3843c5e8 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=163998 | md5=41ae19fc | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=162994 | md5=1f7f5f6c | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=374685 | md5=cd695efa | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192538 | md5=bef3be15 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=397963 | md5=b5bb2b74 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor-whatsapp.png | size=417319 | md5=296963df | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor.png | size=253409 | md5=3d8a306d | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-crop.png | size=269697 | md5=a45e1b3b | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-gif.png | size=397568 | md5=f040207d | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-images.png | size=398310 | md5=acef27f3 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-merger.png | size=398278 | md5=8b98566e | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-rotate.png | size=253492 | md5=4031c12c | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-speed.png | size=398164 | md5=21336429 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-splitter.png | size=253208 | md5=d9dd5111 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-trimmer.png | size=253584 | md5=e9686ea3 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-projects.png | size=80147 | md5=c957eca0 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192125 | md5=847a5fa9 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97282 | md5=257d314d | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97282 | md5=257d314d | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=114465 | md5=bf7260d9 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=420408 | md5=45eb9457 | unique_colors=- (size-heuristic) | nodes=38 texts=15 | verdict=OK
shot-tool-compressor.png | size=215294 | md5=085acfea | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=214691 | md5=1c05129b | unique_colors=- (size-heuristic) | nodes=46 texts=15 | verdict=OK
shot-tool-gif.png | size=263557 | md5=a29b48ea | unique_colors=- (size-heuristic) | nodes=51 texts=14 | verdict=OK
shot-tool-images.png | size=104110 | md5=c84ae3a5 | unique_colors=- (size-heuristic) | nodes=49 texts=17 | verdict=OK
shot-tool-merger.png | size=158337 | md5=79859beb | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=218163 | md5=7a98815f | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=278478 | md5=c582efef | unique_colors=- (size-heuristic) | nodes=53 texts=20 | verdict=OK
shot-tool-splitter.png | size=211229 | md5=eb2a616b | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191776 | md5=f4cabdeb | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|220054|a1f121ba08f5ea06da667b2b7f2e3b8d
shot-back-choose-compressor-whatsapp.png|215659|565262b02742d3fb85bbc0ac114045e6
shot-back-choose-compressor.png|161942|127f44fb41813e90a8a8797e34d91984
shot-back-choose-crop.png|168961|9f63c6736b54d8127b132b0c0a83d1a5
shot-back-choose-gif.png|216502|d3bcd0e733032843b117db526c8afa73
shot-back-choose-images.png|220605|40cc9847b0f937bfe66d1b8a8c2538a5
shot-back-choose-merger.png|216645|45f8f360ebeda2737165894ee3da56e7
shot-back-choose-rotate.png|183835|736d0e3b663895502508cf62fe9544bf
shot-back-choose-speed.png|219620|7ba86fb81c0c8b1e97f00ac83cb48be0
shot-back-choose-splitter.png|162030|bed5072cd73a8f56aebe91b5551ca574
shot-back-choose-trimmer.png|162515|71bb7413eda9046711aa7e100d924ed4
shot-back-home-projects.png|192752|76d8ffd97fae76255431382c29042116
shot-back-home-settings.png|192840|c0a315229f8cb1166276433a23417704
shot-choose-audio.png|220173|0f03dddb2405be9d3b475ad1f85ed3f0
shot-choose-compressor-whatsapp.png|215659|565262b02742d3fb85bbc0ac114045e6
shot-choose-compressor.png|161604|3de3663817d1860bbf3b36fa32dada6e
shot-choose-crop.png|165844|f01870447e2d6686ce83b34f83d59a6a
shot-choose-gif.png|215774|39f050ec6ab49a64d547d21054073d7a
shot-choose-images.png|221526|fbe37caa683064e090450a56a2febd52
shot-choose-rotate.png|166757|42a065f0e45d482126752784dd64c5c7
shot-choose-speed.png|219835|6e656c99e358c7a6137a0faaec000eb3
shot-choose-splitter.png|161548|2a2b300aa24402668f12aa5e930026fe
shot-choose-trimmer.png|162494|0254f15147d6fe7e8c281d2e8d204f78
shot-func-audio-after.png|115583|3e025f14a8a5458c5d65d6dcc8130fee
shot-func-audio-before.png|114332|0b4d36ec5f16bdbb11b403c8406da8f5
shot-func-compressor-after.png|210680|9c8395d2187442ce5a5d3b9359a17529
shot-func-compressor-before.png|217865|d60bceb70ecd6d353153b1ad0200b421
shot-func-crop-after.png|224062|edcadbc87785d46c8f97bb2c88fa841e
shot-func-crop-before.png|202157|bd7f5ac41761b3987175621d4ea96003
shot-func-gif-after.png|273364|03fcec54652af5fedfc603ed5e7889b8
shot-func-gif-before.png|263557|a29b48ea88ed3260dbf30e4c7ef741fe
shot-func-images-after.png|90913|397905dd557d5450bb41ea3aaf898dfb
shot-func-images-before.png|96232|3843c5e85adbe7d78f30983f0ef07dde
shot-func-rotate-after.png|163998|41ae19fc0ff7f8b6788e0a2393cf2e9f
shot-func-rotate-before.png|162994|1f7f5f6c052fd146d496da5ffbfb61d0
shot-func-speed-before.png|374685|cd695efa129166c57531a5cf981db808
shot-home.png|192538|bef3be156a43369e5370e28a9a9d8195
shot-picker-audio.png|397963|b5bb2b74e82cf6cf468f3586188e61cb
shot-picker-compressor-whatsapp.png|417319|296963dfcb2baa795dcb35d111234bd0
shot-picker-compressor.png|253409|3d8a306d00996a555e3ab0270e8e80d2
shot-picker-crop.png|269697|a45e1b3bcb9d2ab6a6d270440c7fbad5
shot-picker-gif.png|397568|f040207d940638173717d8433d4a1bfd
shot-picker-images.png|398310|acef27f3d3cff4d5ed4e831d71338ac8
shot-picker-merger.png|398278|8b98566e30a009f55adb563890304048
shot-picker-rotate.png|253492|4031c12c44c7273d512f02f1278747ff
shot-picker-speed.png|398164|21336429db7c3407bb90df8751a51ac8
shot-picker-splitter.png|253208|d9dd5111b2020cd331fb6ebf06996e92
shot-picker-trimmer.png|253584|e9686ea3423f0fe35bde366e68f80c7c
shot-projects.png|80147|c957eca0b809aef91d4801b7474c16cc
shot-restart-home.png|192125|847a5fa921c42a06c787e6eee1d311f6
shot-settings-bottom.png|97282|257d314d848e7200bf1466501e25ea01
shot-settings.png|97282|257d314d848e7200bf1466501e25ea01
shot-tool-audio.png|114465|bf7260d9cb0f70399e49920b68760e2c
shot-tool-compressor-whatsapp.png|420408|45eb9457eb70695664333279201af51b
shot-tool-compressor.png|215294|085acfeaa797f80f7acde1c38e596f7f
shot-tool-crop.png|214691|1c05129b0790a2984d83ad124a84e537
shot-tool-gif.png|263557|a29b48ea88ed3260dbf30e4c7ef741fe
shot-tool-images.png|104110|c84ae3a587ebf460c104a0902595acb1
shot-tool-merger.png|158337|79859beb54b78c390c8bd5e6d56bb377
shot-tool-rotate.png|218163|7a98815f579f38ebbe38df865cc2ee5d
shot-tool-speed.png|278478|c582efefac4dec9d0cc48594b8c5e0db
shot-tool-splitter.png|211229|eb2a616bf98fe0befe4464a79d43bcca
shot-tool-trimmer.png|191776|f4cabdebfa8583ae052b26de298b8947

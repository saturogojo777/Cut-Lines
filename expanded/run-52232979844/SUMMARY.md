# Cutline expanded emulator coverage

- run_id: 52232979844
- date_utc: Mon Dec 28 06:07:12 UTC 2026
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
func-trimmer | PASS | exact trim 1s->4s dur=3.07 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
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
func-audio | PASS | audio-only aac dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=51 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | PASS | 10 images 320x240 valid elapsed=13s files=10 input_unchanged=1 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=44 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A/B set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 1692 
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
generated_utc: Mon Dec 28 06:07:12 UTC 2026
logcat_lines: 34166
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=184747 | md5=77cfc032 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=183501 | md5=b5b2705c | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=163985 | md5=1233290d | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=184232 | md5=9cd173db | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=184447 | md5=6a1c4b61 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=184913 | md5=c83609ec | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=183396 | md5=1ea66a0d | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=181245 | md5=9b36384a | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-speed.png | size=182540 | md5=db5caca5 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=176039 | md5=dbbe6b72 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=178892 | md5=1d133a8f | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-home-projects.png | size=192610 | md5=c6fd0b9e | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192187 | md5=f0729027 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=184747 | md5=77cfc032 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=183501 | md5=b5b2705c | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=163649 | md5=7544b6b5 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=182383 | md5=f3626fda | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-gif.png | size=184454 | md5=c280f758 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=184624 | md5=b8dcbbf8 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=179458 | md5=4faa7ba3 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-speed.png | size=182495 | md5=601187c6 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=161446 | md5=7ece5702 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=176954 | md5=811430b9 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=180223 | md5=63dbbc22 | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=177643 | md5=bbe5d482 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210337 | md5=27c5428e | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218287 | md5=c109b97e | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=199388 | md5=8e5124fc | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=216982 | md5=a2a2c511 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=190356 | md5=6ee9e8af | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189271 | md5=a008c15e | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=192157 | md5=de77df46 | unique_colors=- (size-heuristic) | nodes=57 texts=17 | verdict=OK
shot-func-images-before.png | size=196987 | md5=fa2cf344 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=154421 | md5=e33632c3 | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=184064 | md5=9148a28d | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=163097 | md5=c3557271 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=162436 | md5=c6714243 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=204125 | md5=a96f63e3 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=204693 | md5=5be6bd4f | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=219713 | md5=df3d0a73 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-trimmer-after.png | size=177393 | md5=e34a1d98 | unique_colors=- (size-heuristic) | nodes=54 texts=18 | verdict=OK
shot-func-trimmer-before.png | size=194600 | md5=86ed7331 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192610 | md5=c6fd0b9e | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=601215 | md5=21537131 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=620797 | md5=7c3dec50 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=196409 | md5=d54bb772 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=582968 | md5=5c1f911f | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-gif.png | size=595004 | md5=32c93d00 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=600954 | md5=721fbf7b | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=595039 | md5=3d805d71 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=539286 | md5=c819883e | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-speed.png | size=595019 | md5=d6030d26 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=196712 | md5=d41a794c | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=503325 | md5=bf465605 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=80032 | md5=24012547 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192782 | md5=a2840d61 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96704 | md5=dc8bb6ca | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97157 | md5=34860dca | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=177643 | md5=bbe5d482 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=214682 | md5=268542dd | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=214463 | md5=d90533d0 | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=218665 | md5=e4f64220 | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189271 | md5=a008c15e | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=205057 | md5=171e4b5d | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=159307 | md5=c96e0b65 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=217616 | md5=7c777d39 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=214792 | md5=5f07a3a8 | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=211624 | md5=8f0777f7 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191306 | md5=d8f933fd | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|184747|77cfc03231ddb6502565d753857227ae
shot-back-choose-compressor-whatsapp.png|183501|b5b2705ce9c7f508eeb82281c9176a3f
shot-back-choose-compressor.png|163985|1233290dffa149cbc10423f4a58acf8e
shot-back-choose-crop.png|184232|9cd173dbf66ef69b1a4e889784c99f5b
shot-back-choose-gif.png|184447|6a1c4b61e5f4237d3a6aa9a9c51522e9
shot-back-choose-images.png|184913|c83609ec2ef1a1df9aac31bf729d70f3
shot-back-choose-merger.png|183396|1ea66a0d9586d203dcfb8e5503a091f0
shot-back-choose-rotate.png|181245|9b36384a6e0cfa627178251d86850b2b
shot-back-choose-speed.png|182540|db5caca5cfb318be26d3cce3c5864205
shot-back-choose-splitter.png|176039|dbbe6b7255e12f02ffd7f3d4883dec0a
shot-back-choose-trimmer.png|178892|1d133a8fb7a75483e7eac0c106589809
shot-back-home-projects.png|192610|c6fd0b9eaf6e6cbf5cd2c4a16cff4b1f
shot-back-home-settings.png|192187|f0729027d8030097872fe349e2b957f5
shot-choose-audio.png|184747|77cfc03231ddb6502565d753857227ae
shot-choose-compressor-whatsapp.png|183501|b5b2705ce9c7f508eeb82281c9176a3f
shot-choose-compressor.png|163649|7544b6b57ec56ddf2d48a75827d7b678
shot-choose-crop.png|182383|f3626fda7cc62c54a21c84a2dd5660c6
shot-choose-gif.png|184454|c280f758bac7366ec6a2a98f2dfb2d93
shot-choose-images.png|184624|b8dcbbf83b4ef4723dcaf8e9da0f4491
shot-choose-rotate.png|179458|4faa7ba34824d420420342fcb8c4569a
shot-choose-speed.png|182495|601187c66cdeca6abf5ae9da33312893
shot-choose-splitter.png|161446|7ece57026c502c9b4d400c5039c4d715
shot-choose-trimmer.png|176954|811430b9d276d1c3d28d33f9e57c3365
shot-func-audio-after.png|180223|63dbbc22659ca99d17f1ce71980a4151
shot-func-audio-before.png|177643|bbe5d482201a1be92954e3e2adb8b837
shot-func-compressor-after.png|210337|27c5428e3a9e44650fd9524b25b2bdc5
shot-func-compressor-before.png|218287|c109b97eeb340ba1f331655ce89e733a
shot-func-crop-after.png|199388|8e5124fcaa6057573cd7b4e3b79608bb
shot-func-crop-before.png|216982|a2a2c511c30640f40977f5bc444dad49
shot-func-gif-after.png|190356|6ee9e8af6d9937e8bd6553530faf1dcc
shot-func-gif-before.png|189271|a008c15e1e585f023a31d42068351b42
shot-func-images-after.png|192157|de77df461500fd5f0b2b8b4506814546
shot-func-images-before.png|196987|fa2cf344214c8f1ae0b0cb8f15c32a3f
shot-func-merger-after.png|154421|e33632c33dc0d37dacce739ea2e4a220
shot-func-merger-before.png|184064|9148a28d82cf37d501fe509e53005f21
shot-func-rotate-after.png|163097|c3557271f8f4f43099243286de9b08dc
shot-func-rotate-before.png|162436|c6714243e1a5cd38f9e0e8078ec7146c
shot-func-speed-before.png|204125|a96f63e336ea04d646359d20d1664e0f
shot-func-splitter-after.png|204693|5be6bd4f75eb1a6e2ae3b4b37d02c0ce
shot-func-splitter-before.png|219713|df3d0a73abb7b78432d0c6fe8ed9f9b5
shot-func-trimmer-after.png|177393|e34a1d98d989e6d8472ec425428433fb
shot-func-trimmer-before.png|194600|86ed733186a9b426d205a571ac5ee855
shot-home.png|192610|c6fd0b9eaf6e6cbf5cd2c4a16cff4b1f
shot-picker-audio.png|601215|2153713124c085eecd63dff47106fd89
shot-picker-compressor-whatsapp.png|620797|7c3dec501d3a32b237542396495aafd3
shot-picker-compressor.png|196409|d54bb77277f97c26db097a03885e6b36
shot-picker-crop.png|582968|5c1f911f50dde7460486ca129ff62a2f
shot-picker-gif.png|595004|32c93d0080d925b5196ab20d65cd6ba2
shot-picker-images.png|600954|721fbf7b64289a0bd486d71ad38e8d54
shot-picker-merger.png|595039|3d805d71a838803d049fc9ab8c47c142
shot-picker-rotate.png|539286|c819883e9367de329b03d0ebe945ff3d
shot-picker-speed.png|595019|d6030d267865bdff37723c2c0769bde6
shot-picker-splitter.png|196712|d41a794c9afcb2476caf1120baf25cbf
shot-picker-trimmer.png|503325|bf4656050c91a57393465d281b4c8b9c
shot-projects.png|80032|2401254701ba3276a844c3333b2b75e7
shot-restart-home.png|192782|a2840d618095a634473cbaef92546aad
shot-settings-bottom.png|96704|dc8bb6ca62581a4cb5fc0a6be87e6dcb
shot-settings.png|97157|34860dcad135108c986bd8006273dbde
shot-tool-audio.png|177643|bbe5d482201a1be92954e3e2adb8b837
shot-tool-compressor-whatsapp.png|214682|268542ddbbff296467ca9c827de832ce
shot-tool-compressor.png|214463|d90533d0e3b87bb45e26adc81fa4c01d
shot-tool-crop.png|218665|e4f64220bd996d008c2a931a03a42f75
shot-tool-gif.png|189271|a008c15e1e585f023a31d42068351b42
shot-tool-images.png|205057|171e4b5dc3b51114651222578273b86c
shot-tool-merger.png|159307|c96e0b65c9ca1299702d80bff8aeef6d
shot-tool-rotate.png|217616|7c777d396fea3fc0b0890a6da21213a9
shot-tool-speed.png|214792|5f07a3a8fa8edc70d515a445601673d5
shot-tool-splitter.png|211624|8f0777f7a238fe4c92fa7087b3d02e2c
shot-tool-trimmer.png|191306|d8f933fd2f6222a198531543586dfb82

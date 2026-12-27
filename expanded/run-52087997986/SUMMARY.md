# Cutline expanded emulator coverage

- run_id: 52087997986
- date_utc: Sun Dec 27 09:42:37 UTC 2026
- emulator: Android (API 33), x86_64, pixel_4, KVM accelerated
- app: com.cutline.app debug APK (built from emulator-smoke-poc)
- seed_video: cutline-test.mp4 (5s 320x240 via ffmpeg if present, else screenrecord); mediaquery_matches=2

## Coverage (screen | status | notes)
home | PASS | marker found nodes=56 shot=shot-home.png ui=ui-home.xml
projects | PASS | bottom-bar entry (fresh install: empty state expected) marker_empty=0 shot=shot-projects.png
settings-gear | PASS | nodes=23 shot=shot-settings.png
settings-bottombar | PASS | nodes=23 shot=shot-settings-bottom.png
tool-compressor | PASS | marker_ok=1 title_ok=1 title='Compressor' nodes=46 landed_choose=1 shot=shot-tool-compressor.png ui=ui-tool-compressor.xml
tool-splitter | PASS | marker_ok=1 title_ok=0 title='Splitter' nodes=61 landed_choose=1 shot=shot-tool-splitter.png ui=ui-tool-splitter.xml
tool-trimmer | PASS | marker_ok=1 title_ok=1 title='Trimmer' nodes=64 landed_choose=1 shot=shot-tool-trimmer.png ui=ui-tool-trimmer.xml
tool-rotate | PASS | marker_ok=1 title_ok=1 title='Rotate & Flip' nodes=52 landed_choose=1 shot=shot-tool-rotate.png ui=ui-tool-rotate.xml
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=59 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=54 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=60 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=51 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=44 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
restart-home | PASS | relaunch after force-stop TotalTime: 1605 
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
generated_utc: Sun Dec 27 09:42:36 UTC 2026
logcat_lines: 15345
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=193421 | md5=b9547b3f | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=190200 | md5=ea7f07c3 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-compressor.png | size=192266 | md5=8d5f86f5 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=195748 | md5=2b1aee1d | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-gif.png | size=190927 | md5=1d0175c0 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-images.png | size=192277 | md5=5e8c4093 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-merger.png | size=191068 | md5=f79a6f17 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-rotate.png | size=193445 | md5=bdb569d8 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-speed.png | size=193520 | md5=afb3ac07 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-splitter.png | size=189766 | md5=82ca21a8 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-trimmer.png | size=188005 | md5=582fad26 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-home-projects.png | size=193147 | md5=85f763dc | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=193220 | md5=a4641345 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=193534 | md5=301624f4 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-compressor-whatsapp.png | size=189629 | md5=281ff8b4 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-compressor.png | size=192266 | md5=8d5f86f5 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=195748 | md5=2b1aee1d | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-gif.png | size=190927 | md5=1d0175c0 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-images.png | size=192870 | md5=b4cbf5c5 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-rotate.png | size=193445 | md5=bdb569d8 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-speed.png | size=193520 | md5=afb3ac07 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-splitter.png | size=189687 | md5=27a5b214 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=188005 | md5=582fad26 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-home.png | size=193147 | md5=85f763dc | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=231747 | md5=d5ee1b6d | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-compressor-whatsapp.png | size=251525 | md5=7d238463 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-compressor.png | size=252378 | md5=b36a1162 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-crop.png | size=252155 | md5=c814c6c3 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-gif.png | size=232179 | md5=f4189936 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-images.png | size=231960 | md5=1cad7b7f | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-merger.png | size=232657 | md5=daa90edd | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-rotate.png | size=251801 | md5=bb7f916e | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-speed.png | size=232482 | md5=92f364e6 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-splitter.png | size=251927 | md5=8f10a138 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-trimmer.png | size=252367 | md5=30a4d690 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-projects.png | size=80463 | md5=dd074cc2 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192713 | md5=27c2fff5 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97555 | md5=1a293641 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97555 | md5=1a293641 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=223580 | md5=a7d4b869 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=310841 | md5=a764a38b | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=307444 | md5=eb549166 | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=281610 | md5=73f56655 | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=251043 | md5=202a9319 | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=265283 | md5=e8b35c45 | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=160016 | md5=19312898 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=282795 | md5=41c99a07 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=300585 | md5=646e34ca | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=258059 | md5=b7e8fb45 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=225522 | md5=9f2d04fd | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|193421|b9547b3fbf60a0252b248a7d7905d347
shot-back-choose-compressor-whatsapp.png|190200|ea7f07c3f134fb091d72f7001b2f2408
shot-back-choose-compressor.png|192266|8d5f86f51bd622d4e00d74561ea09c70
shot-back-choose-crop.png|195748|2b1aee1d387053dfdb4d13daa67e39fb
shot-back-choose-gif.png|190927|1d0175c0816f166c113b68764b86735c
shot-back-choose-images.png|192277|5e8c40935ec671b1aa1975ea2980d3ad
shot-back-choose-merger.png|191068|f79a6f17fab45f7f8951b5a3cec5e0ed
shot-back-choose-rotate.png|193445|bdb569d8247aaaa96a15500f9bba3620
shot-back-choose-speed.png|193520|afb3ac073cb197c14cbe245db34bed1b
shot-back-choose-splitter.png|189766|82ca21a8344b20aef7af7f2ac8f22ab2
shot-back-choose-trimmer.png|188005|582fad26b13630563980bd98906fcbe8
shot-back-home-projects.png|193147|85f763dc07615843e14824714250bb4e
shot-back-home-settings.png|193220|a4641345e435fbcd087484c5b3a3d91e
shot-choose-audio.png|193534|301624f45ba91586c77785243192a1c6
shot-choose-compressor-whatsapp.png|189629|281ff8b4f85bc9fce5c2ba652c1f1b3e
shot-choose-compressor.png|192266|8d5f86f51bd622d4e00d74561ea09c70
shot-choose-crop.png|195748|2b1aee1d387053dfdb4d13daa67e39fb
shot-choose-gif.png|190927|1d0175c0816f166c113b68764b86735c
shot-choose-images.png|192870|b4cbf5c5ae5a182256f93e432a0c659f
shot-choose-rotate.png|193445|bdb569d8247aaaa96a15500f9bba3620
shot-choose-speed.png|193520|afb3ac073cb197c14cbe245db34bed1b
shot-choose-splitter.png|189687|27a5b214511d5f847e6a437637373b19
shot-choose-trimmer.png|188005|582fad26b13630563980bd98906fcbe8
shot-home.png|193147|85f763dc07615843e14824714250bb4e
shot-picker-audio.png|231747|d5ee1b6d97abcd72064b402976c7d844
shot-picker-compressor-whatsapp.png|251525|7d238463071d5c0ad1d21c76c5901f55
shot-picker-compressor.png|252378|b36a11621d8a47d8c21999e5248e23f1
shot-picker-crop.png|252155|c814c6c3fd8ab704be45b79608b451a5
shot-picker-gif.png|232179|f4189936acc8586e7c2f656b36a9d3c8
shot-picker-images.png|231960|1cad7b7f0d55f9a8e36c20a32a14a9c0
shot-picker-merger.png|232657|daa90edd7b45ec7ab39bf3ce2d7f9209
shot-picker-rotate.png|251801|bb7f916eeb2384ed9f86dfe475db756c
shot-picker-speed.png|232482|92f364e642633afa611e6e9f29914eab
shot-picker-splitter.png|251927|8f10a13882089f49fee9350c74145977
shot-picker-trimmer.png|252367|30a4d69050b5a401f66c1d57052547d8
shot-projects.png|80463|dd074cc2610394d5d265d1a2c821f957
shot-restart-home.png|192713|27c2fff56f4849a3e1a5bc87f0834aa9
shot-settings-bottom.png|97555|1a293641ee36a73f50f4b2352df857c1
shot-settings.png|97555|1a293641ee36a73f50f4b2352df857c1
shot-tool-audio.png|223580|a7d4b869af9c27f62032679f02ddf5f7
shot-tool-compressor-whatsapp.png|310841|a764a38b17c7677d7d96021696992664
shot-tool-compressor.png|307444|eb549166f8191b6409cbb11e5430178b
shot-tool-crop.png|281610|73f56655da129337f89789e166443f51
shot-tool-gif.png|251043|202a93197f15c3beb6a286488c467ca8
shot-tool-images.png|265283|e8b35c452f750b7d56fb2eb4cbe4e033
shot-tool-merger.png|160016|1931289882f5533222ac45e21459ce28
shot-tool-rotate.png|282795|41c99a07b5cd0c49eb2d279db1b68f67
shot-tool-speed.png|300585|646e34ca56fa887964a2499f88f07439
shot-tool-splitter.png|258059|b7e8fb45dcc4dd587ce0372101d8fc73
shot-tool-trimmer.png|225522|9f2d04fd01279442104fcb867a9e65fd

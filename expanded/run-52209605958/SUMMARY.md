# Cutline expanded emulator coverage

- run_id: 52209605958
- date_utc: Mon Dec 28 02:54:33 UTC 2026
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
func-crop | PASS | dims 240x240 dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=54 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | BLOCKED | speed probe never completed: range stayed 00:00.00 -> 00:00.00 and CTA disabled after 60s (see shot-func-speed-before.png)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=60 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | PASS | gif dims=320x240 dur=5.10 nb_frames=51 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | PASS | merged dur=8.00 (order check lines in func-report) elapsed=15s files=1 input_unchanged=1 (see func-report.txt)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=51 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | PASS | 10 images 320x240 valid elapsed=13s files=10 input_unchanged=1 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=44 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A/B set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 2157 
blank-screen-scan | PASS | no BLANK-SUSPECT outside transient picker screens (see png-analysis.txt)

## Back navigation + restart
projects: BACK -> Home PASS (BACK pressed only if not already Home)
settings-gear: BACK -> Home PASS (BACK pressed only if not already Home)
settings-bottombar: BACK -> Home PASS (BACK pressed only if not already Home)
tool-compressor: BACK tool (Compressor) -> Choose PASS
tool-compressor: BACK Choose -> Home PASS
tool-splitter: BACK tool (Splitter) -> Choose PASS
tool-splitter: BACK Choose -> Home PASS
tool-trimmer: BACK tool (Trimmer) -> Choose UNEXPECTED (see shot-back-choose-trimmer.png)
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
generated_utc: Mon Dec 28 02:54:32 UTC 2026
logcat_lines: 31842
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=184399 | md5=0a21a582 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=186349 | md5=bdc261fe | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=163166 | md5=bde55203 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=182330 | md5=c77aebe7 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=180771 | md5=95b81555 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=185949 | md5=083f2f14 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=184443 | md5=df5c466a | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=179616 | md5=c7733777 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-choose-speed.png | size=180879 | md5=0463cd14 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=175802 | md5=d75fe74a | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=192593 | md5=5c28365d | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-projects.png | size=193004 | md5=14bd0f86 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192555 | md5=44b2f428 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=184790 | md5=f4805ff3 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=186636 | md5=5f115ce1 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=162826 | md5=578651e5 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=181459 | md5=a83d1d87 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-gif.png | size=180356 | md5=0d0a035c | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=185348 | md5=4053876f | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=175301 | md5=46b4ca83 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-choose-speed.png | size=180393 | md5=bf0ab888 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=161145 | md5=6d80c2fb | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=177529 | md5=070e7762 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=180095 | md5=2845015d | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=177439 | md5=268b0e51 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210697 | md5=1fd588cf | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218085 | md5=a83e1333 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=199363 | md5=1b26fae6 | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=217720 | md5=30fa1d94 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=188394 | md5=48adee6d | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189251 | md5=f0d6e391 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=192109 | md5=f7f38ba4 | unique_colors=- (size-heuristic) | nodes=57 texts=17 | verdict=OK
shot-func-images-before.png | size=195963 | md5=53ddb572 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=155794 | md5=1a0f7646 | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=184794 | md5=14819cf1 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=166685 | md5=d13c0c6a | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=169198 | md5=f063775f | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=203305 | md5=54f50c3e | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=205106 | md5=f4ef40a4 | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=220111 | md5=6d343cc1 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=193004 | md5=14bd0f86 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=607777 | md5=de625bb8 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=628352 | md5=7fff4aa3 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=196851 | md5=b5ce6a78 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=542959 | md5=7e77ae6e | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-gif.png | size=572562 | md5=3a5a5000 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=607381 | md5=10aa1d43 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=572722 | md5=4e8958fa | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=503097 | md5=773ab7fc | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-picker-speed.png | size=572704 | md5=291ee742 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=197618 | md5=8ea2c92e | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=503645 | md5=630adef0 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=80328 | md5=8c598a5f | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192577 | md5=ccb3139a | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97023 | md5=131c1c40 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97023 | md5=131c1c40 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=177439 | md5=268b0e51 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=215812 | md5=d9e53cdd | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=214301 | md5=e3be3eba | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=219177 | md5=306458bc | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189251 | md5=f0d6e391 | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=204128 | md5=93a6c7e9 | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=159571 | md5=9a03f55d | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=221412 | md5=591a897e | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=219119 | md5=e33727b0 | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=212017 | md5=517ec53c | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191536 | md5=a2719b81 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|184399|0a21a582774af6b3977b3822aa7ab86c
shot-back-choose-compressor-whatsapp.png|186349|bdc261fe289cada0d9a9e8a45fb2e508
shot-back-choose-compressor.png|163166|bde55203f9db5492ed332f503e7d1f0d
shot-back-choose-crop.png|182330|c77aebe7a44ad8d24987ec51a46f8024
shot-back-choose-gif.png|180771|95b81555fccb66d7894c7f2a9bdb5454
shot-back-choose-images.png|185949|083f2f145c21f073a5234913883e0b97
shot-back-choose-merger.png|184443|df5c466a3ef13146e068e63885db17bd
shot-back-choose-rotate.png|179616|c77337776e3ee9f662f44c0e06f7b941
shot-back-choose-speed.png|180879|0463cd140d1e2941fd2838d45a8638f5
shot-back-choose-splitter.png|175802|d75fe74ab2f2d16c396e49fb43103b9e
shot-back-choose-trimmer.png|192593|5c28365da3840191b13a030ff5e50f79
shot-back-home-projects.png|193004|14bd0f8634a77e72956f4e19eebbbb09
shot-back-home-settings.png|192555|44b2f42816dba0a192fb9b98bec8ff9f
shot-choose-audio.png|184790|f4805ff38901a930c6b547f529d27cd4
shot-choose-compressor-whatsapp.png|186636|5f115ce1f039a529fa0d21ea04032b39
shot-choose-compressor.png|162826|578651e5f6664002884618ec979dfb96
shot-choose-crop.png|181459|a83d1d87ecde19e3b963a6b4680a89ee
shot-choose-gif.png|180356|0d0a035c795cd0bc992db33a8b4adde5
shot-choose-images.png|185348|4053876fefe20ff059bffd3fe0eb4529
shot-choose-rotate.png|175301|46b4ca83cb0351d71a0985076c5b79b6
shot-choose-speed.png|180393|bf0ab8886968b80d96fd55d317fc3bec
shot-choose-splitter.png|161145|6d80c2fb9e9a200a30ebdd5970c0c614
shot-choose-trimmer.png|177529|070e776207f755cdeb61d6f3848bd373
shot-func-audio-after.png|180095|2845015de9c88879e52e1aac6f455d09
shot-func-audio-before.png|177439|268b0e519f76e487e486997d13116ff6
shot-func-compressor-after.png|210697|1fd588cff3427db56c895c951c464b13
shot-func-compressor-before.png|218085|a83e1333f30af32fd746fc2b9b317ccb
shot-func-crop-after.png|199363|1b26fae67f1684106542868b4357950c
shot-func-crop-before.png|217720|30fa1d94e6725f75a5fc1b75c0f7c515
shot-func-gif-after.png|188394|48adee6d5a52b82c989e95d40e2e6448
shot-func-gif-before.png|189251|f0d6e391f7ab1c53cccd76f1b4732b09
shot-func-images-after.png|192109|f7f38ba4d3a07b16d257d294d1579b81
shot-func-images-before.png|195963|53ddb572766f44f42353697ebc3d15e1
shot-func-merger-after.png|155794|1a0f764667c0199ddd8c66f4d0cb70f2
shot-func-merger-before.png|184794|14819cf14813a8461d711730b907714d
shot-func-rotate-after.png|166685|d13c0c6a3526239c432154b1dd82d593
shot-func-rotate-before.png|169198|f063775fdba6d06226f45f0b4ab0abbc
shot-func-speed-before.png|203305|54f50c3e1bd5dfb98019e6214c6b9c4f
shot-func-splitter-after.png|205106|f4ef40a4fd53447f82254e01bf9aeac0
shot-func-splitter-before.png|220111|6d343cc11a2b106d57d76c0144bc3b9d
shot-home.png|193004|14bd0f8634a77e72956f4e19eebbbb09
shot-picker-audio.png|607777|de625bb8d64eb7ca214198cd56b8fb63
shot-picker-compressor-whatsapp.png|628352|7fff4aa326802025429988e6968f8bf2
shot-picker-compressor.png|196851|b5ce6a7830cbddd348d69c3355bc8a86
shot-picker-crop.png|542959|7e77ae6e0242f271469cc1397c2e353f
shot-picker-gif.png|572562|3a5a5000f5c4c983d20a80e86c7ad3dd
shot-picker-images.png|607381|10aa1d439f1f06f5a3ddd6fd7f436d09
shot-picker-merger.png|572722|4e8958fa3361b662ce443358d5bea858
shot-picker-rotate.png|503097|773ab7fc10ca887e89efe7fa1be529a5
shot-picker-speed.png|572704|291ee74284aa3ade5de3b44b55a4db78
shot-picker-splitter.png|197618|8ea2c92ebe7e8eacf45cb875dfa99508
shot-picker-trimmer.png|503645|630adef0f63297a2db4ea64e20c52269
shot-projects.png|80328|8c598a5f86c29685f841f41f33719e09
shot-restart-home.png|192577|ccb3139a1c7e533033e40ce5d40ba42c
shot-settings-bottom.png|97023|131c1c403d60f373a16ca5181350fd88
shot-settings.png|97023|131c1c403d60f373a16ca5181350fd88
shot-tool-audio.png|177439|268b0e519f76e487e486997d13116ff6
shot-tool-compressor-whatsapp.png|215812|d9e53cdd4380ca7e1d8d564bbb7306fc
shot-tool-compressor.png|214301|e3be3ebafaa6edc8ae1b0a2e68a0bdc8
shot-tool-crop.png|219177|306458bc2c783bc97fde531ab0a553fe
shot-tool-gif.png|189251|f0d6e391f7ab1c53cccd76f1b4732b09
shot-tool-images.png|204128|93a6c7e9a6a0639665c94f41b84b23f7
shot-tool-merger.png|159571|9a03f55dfd1078b9d1595df1cb7941de
shot-tool-rotate.png|221412|591a897ebe48b0740a0fef299835ffde
shot-tool-speed.png|219119|e33727b027740106bb0a836ad75eef4b
shot-tool-splitter.png|212017|517ec53cce72fd4dfcb8e266b4aa8260
shot-tool-trimmer.png|191536|a2719b81455d82bec104efadf332216d

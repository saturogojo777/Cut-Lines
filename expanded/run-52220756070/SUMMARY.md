# Cutline expanded emulator coverage

- run_id: 52220756070
- date_utc: Mon Dec 28 04:30:42 UTC 2026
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
func-gif | PASS | gif dims=320x240 dur=5.10 nb_frames=51 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | PASS | merged dur=8.00 (order check lines in func-report) elapsed=15s files=1 input_unchanged=1 (see func-report.txt)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=51 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | PASS | 10 images 320x240 valid elapsed=13s files=10 input_unchanged=1 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=44 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A/B set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 1954 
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
generated_utc: Mon Dec 28 04:30:41 UTC 2026
logcat_lines: 34047
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=185535 | md5=78954ca1 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=186715 | md5=4f1717e7 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=162031 | md5=cbee817d | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=181684 | md5=738c68bc | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=180844 | md5=054a2fee | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=186648 | md5=f6a8f89a | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=182957 | md5=c29fedcb | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=180549 | md5=b8c9782e | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-choose-speed.png | size=181779 | md5=4e4f1707 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=175657 | md5=a1f540a4 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=175361 | md5=ba098bd4 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-home-projects.png | size=192596 | md5=c5253285 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192680 | md5=441d649b | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=185713 | md5=abb08302 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=186715 | md5=4f1717e7 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=162555 | md5=dc53a610 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=181408 | md5=de10fe6e | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-gif.png | size=181544 | md5=106d4b05 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=186682 | md5=f72dd5c2 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=175865 | md5=1e6ee458 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-choose-speed.png | size=182244 | md5=43418819 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=160925 | md5=bf5fb6d4 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=174571 | md5=28fe1505 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=180086 | md5=e8665417 | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=177193 | md5=3fb978d5 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210078 | md5=6f194b8a | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218382 | md5=d5b2febe | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=198684 | md5=cd93c392 | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=217431 | md5=774720ae | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=188895 | md5=34889926 | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189584 | md5=62b4e0d7 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=192739 | md5=ba6dea7d | unique_colors=- (size-heuristic) | nodes=57 texts=17 | verdict=OK
shot-func-images-before.png | size=196632 | md5=df29dacf | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=154402 | md5=4ad5b360 | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=183459 | md5=26390709 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=161841 | md5=d23c3343 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=161857 | md5=57cf8291 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=204511 | md5=c6d64f10 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=203866 | md5=69825cdd | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=219135 | md5=42eb321b | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192596 | md5=c5253285 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=607663 | md5=59f998b6 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=628150 | md5=6c9f97eb | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=197093 | md5=d7d55c49 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=543274 | md5=a3ecd3c4 | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-gif.png | size=572752 | md5=ac4e4961 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=607468 | md5=d3541a4a | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=571717 | md5=b56111d8 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=502193 | md5=5ba38d69 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-picker-speed.png | size=572518 | md5=55395a12 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=196346 | md5=c5b23409 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=501918 | md5=109ec7fa | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=80013 | md5=cfa20fb4 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192747 | md5=b28a79df | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97143 | md5=2c088b23 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97143 | md5=2c088b23 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=177193 | md5=3fb978d5 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=216788 | md5=2c856b3a | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=210890 | md5=aef37ed4 | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=219512 | md5=6c287d28 | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189584 | md5=62b4e0d7 | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=204717 | md5=15045cb4 | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=158782 | md5=ba7ad6c0 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=217084 | md5=3380fca6 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=208643 | md5=95ecc115 | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=211026 | md5=73deeec1 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=190673 | md5=63a25385 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|185535|78954ca159fe7b4154a45f90ff5c9019
shot-back-choose-compressor-whatsapp.png|186715|4f1717e7a53d00ac6242049e9ae988d2
shot-back-choose-compressor.png|162031|cbee817d1bf722aa745e25833966c78d
shot-back-choose-crop.png|181684|738c68bc403cde196312e881cb67e52b
shot-back-choose-gif.png|180844|054a2feec38d8bf833b5cdcb282f9bab
shot-back-choose-images.png|186648|f6a8f89a25215f8d59e24acae373ae9e
shot-back-choose-merger.png|182957|c29fedcb87854f25c77e3d2731c94c86
shot-back-choose-rotate.png|180549|b8c9782e27566bcba67cc5cad674da65
shot-back-choose-speed.png|181779|4e4f170794152ec51c66ad1339d2ec80
shot-back-choose-splitter.png|175657|a1f540a438b4ade782960bfa55e31584
shot-back-choose-trimmer.png|175361|ba098bd4f2dc26824e3d52063f88ee7b
shot-back-home-projects.png|192596|c5253285f441921bc31e64f7491633a2
shot-back-home-settings.png|192680|441d649b89ae765e02a159ba24865d07
shot-choose-audio.png|185713|abb0830265e628396464ef36efa06503
shot-choose-compressor-whatsapp.png|186715|4f1717e7a53d00ac6242049e9ae988d2
shot-choose-compressor.png|162555|dc53a61016c0090e5095c432e2950abb
shot-choose-crop.png|181408|de10fe6e1a092febe32d334ce507adbb
shot-choose-gif.png|181544|106d4b0572802073d78793ba8ffbad35
shot-choose-images.png|186682|f72dd5c260e7f291d5d095f0f38c8542
shot-choose-rotate.png|175865|1e6ee45868376123b73f550158f418d8
shot-choose-speed.png|182244|4341881909a0573a085b89ddf23d8455
shot-choose-splitter.png|160925|bf5fb6d49588a88df12cf3955f1d2d5c
shot-choose-trimmer.png|174571|28fe15050aebcc8e1d22a384e940172e
shot-func-audio-after.png|180086|e86654174a38b05e4a56de295b91a072
shot-func-audio-before.png|177193|3fb978d508381b10630516ec69082d2f
shot-func-compressor-after.png|210078|6f194b8a86b7c6939c372e58b9978aa5
shot-func-compressor-before.png|218382|d5b2febe32f3c5c25f8f9157b6739171
shot-func-crop-after.png|198684|cd93c39241b90cdd9a1ed5d24cfaa3f0
shot-func-crop-before.png|217431|774720aef30382f433be93b997a341ba
shot-func-gif-after.png|188895|34889926b05d92f0c382deb9ab7d0f5b
shot-func-gif-before.png|189584|62b4e0d7bbdba8c42daa3e3d3d1b4d73
shot-func-images-after.png|192739|ba6dea7df057133a93f53ad2ed98bf5a
shot-func-images-before.png|196632|df29dacf69683c1b1c5f4fe5199c8d6a
shot-func-merger-after.png|154402|4ad5b360248b4d159420d5a75ed7df86
shot-func-merger-before.png|183459|263907098d6b46964757dcef13c37b76
shot-func-rotate-after.png|161841|d23c3343e489892df03822565ed9fbcf
shot-func-rotate-before.png|161857|57cf8291f93de84c0e3a9b87707bfefe
shot-func-speed-before.png|204511|c6d64f10595d042adaf460e1ff9bd51f
shot-func-splitter-after.png|203866|69825cdd6a19d6b70a53060861991dd6
shot-func-splitter-before.png|219135|42eb321b454d88bbe714f38563a00c83
shot-home.png|192596|c5253285f441921bc31e64f7491633a2
shot-picker-audio.png|607663|59f998b6710578ee6a54fa57ee740d34
shot-picker-compressor-whatsapp.png|628150|6c9f97eb3638af1903b12621ef9a1215
shot-picker-compressor.png|197093|d7d55c4993b9a0885660b1f4513f0d9e
shot-picker-crop.png|543274|a3ecd3c49976a0794f1362548dbcfe4c
shot-picker-gif.png|572752|ac4e4961741897f37f340b07835db08c
shot-picker-images.png|607468|d3541a4a95a5117aaa7ab2f7b9288a42
shot-picker-merger.png|571717|b56111d89bd58cb4584db2f7facdbabf
shot-picker-rotate.png|502193|5ba38d69d8206d4f5d18780137564e4c
shot-picker-speed.png|572518|55395a1296d9ce9d76603b9a31a36730
shot-picker-splitter.png|196346|c5b234095351c06d59ce57caddc94837
shot-picker-trimmer.png|501918|109ec7fa89aeaad3817de44c69e5c589
shot-projects.png|80013|cfa20fb49a0db4ad0f45bff3a1470804
shot-restart-home.png|192747|b28a79df11b3f6dfe7c051077f81cdd1
shot-settings-bottom.png|97143|2c088b234faa0d834ccf4106b42754e7
shot-settings.png|97143|2c088b234faa0d834ccf4106b42754e7
shot-tool-audio.png|177193|3fb978d508381b10630516ec69082d2f
shot-tool-compressor-whatsapp.png|216788|2c856b3a58fc4c9d7fcad7db36a14cbe
shot-tool-compressor.png|210890|aef37ed4760e5eff8f4d262bd71e0071
shot-tool-crop.png|219512|6c287d28fef0d558f92316d6758c4f1b
shot-tool-gif.png|189584|62b4e0d7bbdba8c42daa3e3d3d1b4d73
shot-tool-images.png|204717|15045cb453f54b8711e1cb41d14f3bb1
shot-tool-merger.png|158782|ba7ad6c01ead5a941d4ff12b29565a3f
shot-tool-rotate.png|217084|3380fca677b05d725be37deb95abc5b3
shot-tool-speed.png|208643|95ecc1154db45625ba22ba1b2a4f5d8b
shot-tool-splitter.png|211026|73deeec13ca56debadce18a72183a224
shot-tool-trimmer.png|190673|63a25385154db9b5a873a22f481a25d1

# Cutline expanded emulator coverage

- run_id: 52216874890
- date_utc: Mon Dec 28 03:54:57 UTC 2026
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
func-rotate | PASS | coded 320x240 rotation=-90 (displayed 240x320) dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=59 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | PASS | dims 240x240 dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=54 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | BLOCKED | speed probe never completed: range stayed 00:00.00 -> 00:00.00 and CTA disabled after 60s (see shot-func-speed-before.png)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=60 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | PASS | gif dims=320x240 dur=5.10 nb_frames=51 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | PASS | merged dur=8.00 (order check lines in func-report) elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=51 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | PASS | 10 images 320x240 valid elapsed=13s files=10 input_unchanged=1 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=44 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A/B set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 1981 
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
generated_utc: Mon Dec 28 03:54:56 UTC 2026
logcat_lines: 32602
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=186667 | md5=0e24b3d7 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=186558 | md5=125c9c9d | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=163135 | md5=9d7b46c5 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=181918 | md5=822913ca | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=183886 | md5=02b3e501 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=186305 | md5=60b473f1 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=186126 | md5=ba4b2e65 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=181639 | md5=90de2a58 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-choose-speed.png | size=182208 | md5=9fc4ed20 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=175994 | md5=faffffd8 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=177608 | md5=20e061f7 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-home-projects.png | size=192399 | md5=cc8e265d | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=191969 | md5=a36e36b4 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=187175 | md5=eb644550 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=186558 | md5=125c9c9d | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=163288 | md5=872706e3 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=181724 | md5=5910fc35 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-gif.png | size=183399 | md5=0478ca8b | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=186737 | md5=4a9c5846 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=177030 | md5=bdbbb9e1 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-choose-speed.png | size=181719 | md5=72e63ba6 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=161234 | md5=8b577505 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=178132 | md5=477e0ccd | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=180825 | md5=c0c131aa | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=177024 | md5=993502cc | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210155 | md5=2ae8e2c5 | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218038 | md5=e31bcbe1 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=199138 | md5=ad89bda9 | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=217408 | md5=f45ae48b | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=191005 | md5=50a5f0de | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189355 | md5=ab0ebad0 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=192515 | md5=2b4cd7e8 | unique_colors=- (size-heuristic) | nodes=57 texts=17 | verdict=OK
shot-func-images-before.png | size=197034 | md5=1ce04257 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=158480 | md5=c41692d7 | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=186250 | md5=3943450c | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=162871 | md5=353a044c | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=162843 | md5=4ff03430 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=203274 | md5=43d782d8 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=204880 | md5=b7abc033 | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=219424 | md5=7e75200a | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192399 | md5=cc8e265d | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=607939 | md5=582f9bd2 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=627996 | md5=43d0e177 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=196179 | md5=382ca512 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=543695 | md5=eff48db9 | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-gif.png | size=572501 | md5=a43364ba | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=607557 | md5=3db54d4c | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=573094 | md5=40209e42 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=502761 | md5=1f8c37d6 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-picker-speed.png | size=572115 | md5=4d57d0b6 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=197054 | md5=9ac378eb | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=503027 | md5=22e9a35b | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=79871 | md5=c4a0254f | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192830 | md5=8be12895 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96477 | md5=7a2a5aa5 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96477 | md5=7a2a5aa5 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=177112 | md5=6c8f5fe0 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=217833 | md5=66bcbb2e | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=211185 | md5=f6550eeb | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=219440 | md5=2d790b54 | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189355 | md5=ab0ebad0 | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=205115 | md5=718e0141 | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=159843 | md5=fa9fcfe1 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=217529 | md5=71580663 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=207560 | md5=1bde1a6e | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=211319 | md5=b4c90f5d | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191652 | md5=417dc300 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|186667|0e24b3d717a862c77ee7ef43061bed94
shot-back-choose-compressor-whatsapp.png|186558|125c9c9d67a671358ff203435c5e3c15
shot-back-choose-compressor.png|163135|9d7b46c5a64c6c2cf885ef591fc0e471
shot-back-choose-crop.png|181918|822913ca46f24a9242bee953399f9774
shot-back-choose-gif.png|183886|02b3e50177fd93152c380b372ecbeb29
shot-back-choose-images.png|186305|60b473f14989470fd88256dd22501dba
shot-back-choose-merger.png|186126|ba4b2e65aa946067266de18021f307d2
shot-back-choose-rotate.png|181639|90de2a585fff1dadbd9bc2e83d052654
shot-back-choose-speed.png|182208|9fc4ed207513a3a3de780467fbd4a7d7
shot-back-choose-splitter.png|175994|faffffd825a468384ddf43763de0f5f9
shot-back-choose-trimmer.png|177608|20e061f76c32f6f86376ac87f39cbbf8
shot-back-home-projects.png|192399|cc8e265d2d70017409d76f84bfaca401
shot-back-home-settings.png|191969|a36e36b4d19e516c52f579596fda8ed2
shot-choose-audio.png|187175|eb64455063d309ff1b5d17498c064a20
shot-choose-compressor-whatsapp.png|186558|125c9c9d67a671358ff203435c5e3c15
shot-choose-compressor.png|163288|872706e34652f018d428cb6cfcfaa2a8
shot-choose-crop.png|181724|5910fc358e5ce8bfabb4fa193bd31c03
shot-choose-gif.png|183399|0478ca8b399d013caa7208186c9b388d
shot-choose-images.png|186737|4a9c58467e21f65003af47579e14150b
shot-choose-rotate.png|177030|bdbbb9e119ab6ffa10c8a42d2956f649
shot-choose-speed.png|181719|72e63ba60db159f6abf28e0d1e7f3aae
shot-choose-splitter.png|161234|8b577505ef3a6a6c212f730ce9c49deb
shot-choose-trimmer.png|178132|477e0ccd2386048bbcfceee5c9843670
shot-func-audio-after.png|180825|c0c131aafea6d9d8db725139ce4a744f
shot-func-audio-before.png|177024|993502ccdb00b945ff2520208d58ebf3
shot-func-compressor-after.png|210155|2ae8e2c5303c854355e0fc12db2a1983
shot-func-compressor-before.png|218038|e31bcbe1ba0465788f84abe5fc154a17
shot-func-crop-after.png|199138|ad89bda97fac8b2d010f80f3fd4a4aec
shot-func-crop-before.png|217408|f45ae48b8c22d171f16511020f830058
shot-func-gif-after.png|191005|50a5f0dea61bf4211566cdb231af40a5
shot-func-gif-before.png|189355|ab0ebad07dc92bd6309b37b131cec045
shot-func-images-after.png|192515|2b4cd7e8c8d7028cb5a0b0605b247aa0
shot-func-images-before.png|197034|1ce04257a98e13b432f9178d155135f4
shot-func-merger-after.png|158480|c41692d7a1e186b266dda29abccd7a38
shot-func-merger-before.png|186250|3943450cf8333599e8cd4fcbbf4f7c8d
shot-func-rotate-after.png|162871|353a044c9e6c55027d6413dced9d4261
shot-func-rotate-before.png|162843|4ff034305007086c52aadde52c61785f
shot-func-speed-before.png|203274|43d782d8107e125428d1e3761c43876e
shot-func-splitter-after.png|204880|b7abc0335f0df66d03f44c2530c6aa02
shot-func-splitter-before.png|219424|7e75200a5339cfe9269d76e3446c96d2
shot-home.png|192399|cc8e265d2d70017409d76f84bfaca401
shot-picker-audio.png|607939|582f9bd24d99929338ed12674aa7ace7
shot-picker-compressor-whatsapp.png|627996|43d0e1770dc8352d869bb2bd5b09564a
shot-picker-compressor.png|196179|382ca512a4e81d7897f14657bdc04e1b
shot-picker-crop.png|543695|eff48db96af449ccf8b1dbfa0963bbc1
shot-picker-gif.png|572501|a43364ba178b6b97f73bfe4095392fbd
shot-picker-images.png|607557|3db54d4c2506f017f1844d158de7985a
shot-picker-merger.png|573094|40209e42c49c6fe2ae71401965d4a77f
shot-picker-rotate.png|502761|1f8c37d67b15ffd1d4a24fc44478efb0
shot-picker-speed.png|572115|4d57d0b64c3d50c9a9db4689370d1764
shot-picker-splitter.png|197054|9ac378eb6934366771caa641d5d07383
shot-picker-trimmer.png|503027|22e9a35b4c5fd8fbfdc752b403d87c75
shot-projects.png|79871|c4a0254f345d3884d9b076b94b111f10
shot-restart-home.png|192830|8be128950326647aff46fb9fd2b174e5
shot-settings-bottom.png|96477|7a2a5aa50ef6673b4ed2819653b6d13e
shot-settings.png|96477|7a2a5aa50ef6673b4ed2819653b6d13e
shot-tool-audio.png|177112|6c8f5fe01233eae56ebbd3f6421cdc62
shot-tool-compressor-whatsapp.png|217833|66bcbb2e639bdae14af90eaf200e83d2
shot-tool-compressor.png|211185|f6550eeb37927dadc871170b6e79725e
shot-tool-crop.png|219440|2d790b540476dbc37e47d600dac148ec
shot-tool-gif.png|189355|ab0ebad07dc92bd6309b37b131cec045
shot-tool-images.png|205115|718e014106a26535a969996fc1948bc2
shot-tool-merger.png|159843|fa9fcfe1cb381c781a5e4f289cf793a9
shot-tool-rotate.png|217529|715806636e3e75411da5c89cc71633dc
shot-tool-speed.png|207560|1bde1a6e5dca1cc938148090f76b3ad2
shot-tool-splitter.png|211319|b4c90f5dce7ba4cb903af1487c24301c
shot-tool-trimmer.png|191652|417dc3008de63c09580957cbb9988f0c

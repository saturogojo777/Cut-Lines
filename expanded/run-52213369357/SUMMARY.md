# Cutline expanded emulator coverage

- run_id: 52213369357
- date_utc: Mon Dec 28 03:24:59 UTC 2026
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
restart-home | PASS | relaunch after force-stop TotalTime: 2020 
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
generated_utc: Mon Dec 28 03:24:58 UTC 2026
logcat_lines: 32303
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=186060 | md5=e4a04a9f | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=185753 | md5=234fc3a6 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=163518 | md5=ce57e11f | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=182173 | md5=54bf0478 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=181287 | md5=5104263b | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=185216 | md5=85058244 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=185796 | md5=3043e3e1 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=181903 | md5=63f49e55 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-choose-speed.png | size=181868 | md5=6e038341 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=177710 | md5=07821d68 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=191893 | md5=24f343b1 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-projects.png | size=192499 | md5=fead7d87 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=193040 | md5=24e4984e | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=186429 | md5=e388de53 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=185753 | md5=234fc3a6 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=163317 | md5=af1a9a0c | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=181721 | md5=c3db7c2e | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-gif.png | size=180897 | md5=8d938750 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=184942 | md5=db29d856 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=177708 | md5=1e149fb1 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-choose-speed.png | size=182030 | md5=a2b35c32 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=163617 | md5=dd5e966b | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=176093 | md5=6960b45c | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=180325 | md5=37c24aaf | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=176978 | md5=5cc09242 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210971 | md5=a9019117 | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218102 | md5=3701ea4f | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=199401 | md5=922408a3 | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=217217 | md5=d8f49ce8 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=189253 | md5=eec08ecb | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189495 | md5=72b07aba | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=192163 | md5=48fe271d | unique_colors=- (size-heuristic) | nodes=57 texts=17 | verdict=OK
shot-func-images-before.png | size=196106 | md5=844b16a0 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=157692 | md5=1f9882bc | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=185582 | md5=382ad532 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=162992 | md5=e1c5a123 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=162519 | md5=e85e503e | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=204404 | md5=c160becb | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=205645 | md5=fbe53fc3 | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=220027 | md5=64d9b09a | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192499 | md5=fead7d87 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=607918 | md5=24dff80e | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=627993 | md5=86c7c638 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=197393 | md5=5f62f40c | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=542961 | md5=bffa7f19 | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-gif.png | size=572219 | md5=3fca37c8 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=607429 | md5=59844aa2 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=572723 | md5=0a851552 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=502244 | md5=b2fd121f | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-picker-speed.png | size=572185 | md5=4a263c4e | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=197714 | md5=a6e3b447 | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=503038 | md5=3044f2a2 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=79923 | md5=c971ec81 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192720 | md5=32a1d895 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97422 | md5=79b76426 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97040 | md5=479e867e | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=176978 | md5=5cc09242 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=213865 | md5=50443202 | unique_colors=- (size-heuristic) | nodes=44 texts=18 | verdict=OK
shot-tool-compressor.png | size=214340 | md5=7bed1a1b | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=219025 | md5=47f54669 | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189495 | md5=72b07aba | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=204246 | md5=7dc8fbd3 | unique_colors=- (size-heuristic) | nodes=51 texts=19 | verdict=OK
shot-tool-merger.png | size=159468 | md5=c024354f | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=217711 | md5=23a0a5e4 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=214387 | md5=82c9dc41 | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=211934 | md5=40ba92a9 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191503 | md5=74761315 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|186060|e4a04a9fd820a842dceac5d275e1919d
shot-back-choose-compressor-whatsapp.png|185753|234fc3a632c0577cf6482bcf568ecb2e
shot-back-choose-compressor.png|163518|ce57e11fd33a38a09783accbead8b36b
shot-back-choose-crop.png|182173|54bf04786ca98eabc5993afe2e1fb103
shot-back-choose-gif.png|181287|5104263b2d0a45005a93c01f00bc5d9e
shot-back-choose-images.png|185216|850582440de0c2ce0ede6b9bed2e3668
shot-back-choose-merger.png|185796|3043e3e13d81281a4f97b0cabe73d168
shot-back-choose-rotate.png|181903|63f49e5564d2269fce9bcdb4bb6ae9e2
shot-back-choose-speed.png|181868|6e038341728412540a260c25ed5fd8b5
shot-back-choose-splitter.png|177710|07821d68b6fd7af7ed074f234beaa7b5
shot-back-choose-trimmer.png|191893|24f343b1374c1f10673c1eb63e1ff537
shot-back-home-projects.png|192499|fead7d87942cb187954aa3b9f3afff61
shot-back-home-settings.png|193040|24e4984e7a8a9f7c612dd882be55ca39
shot-choose-audio.png|186429|e388de5399e3de85945548e5eb86d45b
shot-choose-compressor-whatsapp.png|185753|234fc3a632c0577cf6482bcf568ecb2e
shot-choose-compressor.png|163317|af1a9a0cb7b93700ec445c5527d7f257
shot-choose-crop.png|181721|c3db7c2e7654ceeb844586c4628440b4
shot-choose-gif.png|180897|8d9387500f2b0b5090ea30530e54aa76
shot-choose-images.png|184942|db29d856fe71ec705dcb4906fb33a1dd
shot-choose-rotate.png|177708|1e149fb1adb585f4a1dbae68122f1673
shot-choose-speed.png|182030|a2b35c32724f8d24d27ff03ce60022ce
shot-choose-splitter.png|163617|dd5e966b3f9f19a3e43206502b3c8e2f
shot-choose-trimmer.png|176093|6960b45c009709916dc22c8517eaf525
shot-func-audio-after.png|180325|37c24aafb1ea09b9a72df59645520475
shot-func-audio-before.png|176978|5cc0924239a3b62055a5be2906399f6d
shot-func-compressor-after.png|210971|a9019117a9ec6b2f82883f1fd0b84b1d
shot-func-compressor-before.png|218102|3701ea4f61d1dace41d5aac7dde99488
shot-func-crop-after.png|199401|922408a3cb54b5a9d6a73ec936efaaf4
shot-func-crop-before.png|217217|d8f49ce8628fd46c739193390dd49359
shot-func-gif-after.png|189253|eec08ecbf12fcbe6841bdef1ea1ed15d
shot-func-gif-before.png|189495|72b07aba96f41a3a4b7fbc76c1fda8db
shot-func-images-after.png|192163|48fe271d106f40ab3f54de3524e97934
shot-func-images-before.png|196106|844b16a02b0f023d3aa336d75afb164a
shot-func-merger-after.png|157692|1f9882bcb71a235530bf79838bed215d
shot-func-merger-before.png|185582|382ad532701402d95c018a6681a97681
shot-func-rotate-after.png|162992|e1c5a123a824bf74e3196032d73c5e5a
shot-func-rotate-before.png|162519|e85e503eaf9a6fb2a67a177d190ca938
shot-func-speed-before.png|204404|c160becb9d9ab714320707734dc21ea5
shot-func-splitter-after.png|205645|fbe53fc3afacd97dc2b11437ce0d5f3e
shot-func-splitter-before.png|220027|64d9b09ad4295fd53daac8724f5e8099
shot-home.png|192499|fead7d87942cb187954aa3b9f3afff61
shot-picker-audio.png|607918|24dff80e71d1b0e41913ec5eba307e80
shot-picker-compressor-whatsapp.png|627993|86c7c6389415e50857c9a216d949a144
shot-picker-compressor.png|197393|5f62f40c5564d2dafbec8572408d0ab5
shot-picker-crop.png|542961|bffa7f1901f78f58fc8fce6da495699f
shot-picker-gif.png|572219|3fca37c878cf775e5c3d943f8e29e0ec
shot-picker-images.png|607429|59844aa2dd641bccc8e0755d562ceac5
shot-picker-merger.png|572723|0a85155280800b2f6ee017ce319d0a95
shot-picker-rotate.png|502244|b2fd121f3859d2027fa07e1e049325f6
shot-picker-speed.png|572185|4a263c4e07792622876e8cb88d42341e
shot-picker-splitter.png|197714|a6e3b447170c03ab28c6e8f314a0d5c8
shot-picker-trimmer.png|503038|3044f2a242514e4bc67d1c0249de90ca
shot-projects.png|79923|c971ec812724015add4a590d2e26783e
shot-restart-home.png|192720|32a1d895051de1ef86333ef8582689b9
shot-settings-bottom.png|97422|79b764267775fb05ad00e8b017e21e50
shot-settings.png|97040|479e867eb3ec7a91140930651a498487
shot-tool-audio.png|176978|5cc0924239a3b62055a5be2906399f6d
shot-tool-compressor-whatsapp.png|213865|50443202f66f03dba43ce6bcb830cda4
shot-tool-compressor.png|214340|7bed1a1bade521ecf567bcf44456210a
shot-tool-crop.png|219025|47f54669116e55b420f01538e659a0d9
shot-tool-gif.png|189495|72b07aba96f41a3a4b7fbc76c1fda8db
shot-tool-images.png|204246|7dc8fbd3cd7ebb6e4d258988e5bd7f1b
shot-tool-merger.png|159468|c024354f692de4dd286ef51de44c3ad5
shot-tool-rotate.png|217711|23a0a5e42cf2431b9534d208c35177ef
shot-tool-speed.png|214387|82c9dc416fcfe3bced3c110b05adb0c8
shot-tool-splitter.png|211934|40ba92a9877095573506ff671a95fc90
shot-tool-trimmer.png|191503|747613157ed0c8583a3eb7f9cc6a4f6b

# Cutline expanded emulator coverage

- run_id: 52116777984
- date_utc: Sun Dec 27 14:31:29 UTC 2026
- emulator: Android (API 33), x86_64, pixel_4, KVM accelerated
- app: com.cutline.app debug APK (built from emulator-smoke-poc)
- seed_video: cutline-test.mp4 (5s 320x240 via ffmpeg if present, else screenrecord); mediaquery_matches=2

## Coverage (screen | status | notes)
home | PASS | marker found nodes=56 shot=shot-home.png ui=ui-home.xml
projects | PASS | bottom-bar entry (fresh install: empty state expected) marker_empty=0 shot=shot-projects.png
settings-gear | PASS | nodes=23 shot=shot-settings.png
settings-bottombar | PASS | nodes=23 shot=shot-settings-bottom.png
tool-compressor | PASS | marker_ok=1 title_ok=1 title='Compressor' nodes=46 landed_choose=1 shot=shot-tool-compressor.png ui=ui-tool-compressor.xml
func-compressor | FAIL | export did not succeed: no success marker within 180s (elapsed=309s, see shot-func-compressor-after.png)
tool-splitter | PASS | marker_ok=1 title_ok=0 title='Splitter' nodes=61 landed_choose=1 shot=shot-tool-splitter.png ui=ui-tool-splitter.xml
func-splitter | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-trimmer | PASS | marker_ok=1 title_ok=1 title='Trimmer' nodes=64 landed_choose=1 shot=shot-tool-trimmer.png ui=ui-tool-trimmer.xml
func-trimmer | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-rotate | PASS | marker_ok=1 title_ok=1 title='Rotate & Flip' nodes=52 landed_choose=1 shot=shot-tool-rotate.png ui=ui-tool-rotate.xml
func-rotate | FAIL | export did not succeed: no success marker within 180s (elapsed=307s, see shot-func-rotate-after.png)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=46 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | FAIL | export did not succeed: no success marker within 180s (elapsed=308s, see shot-func-crop-after.png)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=53 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | FAIL | export did not succeed: no success marker within 180s (elapsed=316s, see shot-func-speed-after.png)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=51 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | FAIL | export did not succeed: no success marker within 180s (elapsed=308s, see shot-func-gif-after.png)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | FAIL | export did not succeed: no success marker within 180s (elapsed=308s, see shot-func-audio-after.png)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=49 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | FAIL | export did not succeed: no success marker within 180s (elapsed=308s, see shot-func-images-after.png)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=38 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 1507 
blank-screen-scan | PASS | no BLANK-SUSPECT outside transient picker screens (see png-analysis.txt)

## Back navigation + restart
projects: BACK -> Home PASS (BACK pressed only if not already Home)
settings-gear: BACK -> Home PASS (BACK pressed only if not already Home)
settings-bottombar: BACK -> Home PASS (BACK pressed only if not already Home)
tool-compressor: BACK tool (Compressor) -> Choose UNEXPECTED (see shot-back-choose-compressor.png)
tool-compressor: BACK Choose -> Home PASS
tool-splitter: BACK tool (Splitter) -> Choose PASS
tool-splitter: BACK Choose -> Home PASS
tool-trimmer: BACK tool (Trimmer) -> Choose PASS
tool-trimmer: BACK Choose -> Home PASS
tool-rotate: BACK tool (Rotate & Flip) -> Choose UNEXPECTED (see shot-back-choose-rotate.png)
tool-rotate: BACK Choose -> Home PASS
tool-crop: BACK tool (Crop & Resize) -> Choose UNEXPECTED (see shot-back-choose-crop.png)
tool-crop: BACK Choose -> Home PASS
tool-speed: BACK tool (Speed Changer) -> Choose PASS
tool-speed: BACK Choose -> Home PASS
tool-gif: BACK tool (Video to GIF) -> Choose UNEXPECTED (see shot-back-choose-gif.png)
tool-gif: BACK Choose -> Home PASS
tool-merger: BACK tool (Merger) -> Choose PASS
tool-merger: BACK Choose -> Home PASS
tool-audio: BACK tool (Audio Extractor) -> Choose UNEXPECTED (see shot-back-choose-audio.png)
tool-audio: BACK Choose -> Home PASS
tool-images: BACK tool (Video to Images) -> Choose UNEXPECTED (see shot-back-choose-images.png)
tool-images: BACK Choose -> Home PASS
tool-compressor-whatsapp: BACK tool (Compressor (WhatsApp preset)) -> Choose PASS
tool-compressor-whatsapp: BACK Choose -> Home PASS
restart: process stopped after force-stop PASS

## Failed navigation
none

## Crash / ANR / logcat
generated_utc: Sun Dec 27 14:31:28 UTC 2026
logcat_lines: 37324
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=213980 | md5=0c78a15b | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=216637 | md5=5f7a0936 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-compressor.png | size=300011 | md5=8bf18ae9 | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-back-choose-crop.png | size=314432 | md5=2a3359d3 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-back-choose-gif.png | size=96631 | md5=ea477d64 | unique_colors=- (size-heuristic) | nodes=41 texts=12 | verdict=OK
shot-back-choose-images.png | size=284084 | md5=ff995471 | unique_colors=- (size-heuristic) | nodes=47 texts=14 | verdict=OK
shot-back-choose-merger.png | size=214476 | md5=8328d689 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-rotate.png | size=231487 | md5=fe540a82 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-back-choose-speed.png | size=220338 | md5=f0eb917a | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-back-choose-splitter.png | size=180588 | md5=fb44bf1f | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-trimmer.png | size=179164 | md5=f899269b | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-home-projects.png | size=191471 | md5=46b344ce | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=191555 | md5=b41a85dd | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=218725 | md5=6be204e2 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor-whatsapp.png | size=217105 | md5=7f1b323c | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-compressor.png | size=179669 | md5=734b01b4 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=188101 | md5=fb209cda | unique_colors=- (size-heuristic) | nodes=44 texts=20 | verdict=OK
shot-choose-gif.png | size=214659 | md5=ad5072dc | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-images.png | size=219453 | md5=f0abbd35 | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-rotate.png | size=181571 | md5=d41d69e4 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-speed.png | size=220380 | md5=2986917b | unique_colors=- (size-heuristic) | nodes=47 texts=22 | verdict=OK
shot-choose-splitter.png | size=180588 | md5=fb44bf1f | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=179164 | md5=f899269b | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-func-audio-after.png | size=158175 | md5=052c54b3 | unique_colors=- (size-heuristic) | nodes=13 texts=3 | verdict=OK
shot-func-audio-before.png | size=211797 | md5=66962bba | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=165899 | md5=e80db4a1 | unique_colors=- (size-heuristic) | nodes=13 texts=3 | verdict=OK
shot-func-compressor-before.png | size=307802 | md5=34c93f35 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=168614 | md5=ecfafe9e | unique_colors=- (size-heuristic) | nodes=13 texts=3 | verdict=OK
shot-func-crop-before.png | size=290482 | md5=5042162e | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=112009 | md5=dbf16247 | unique_colors=- (size-heuristic) | nodes=13 texts=3 | verdict=OK
shot-func-gif-before.png | size=86947 | md5=6c88a97d | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=156591 | md5=ecd173ba | unique_colors=- (size-heuristic) | nodes=13 texts=3 | verdict=OK
shot-func-images-before.png | size=288538 | md5=7eeb9b57 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=137188 | md5=68365b10 | unique_colors=- (size-heuristic) | nodes=13 texts=3 | verdict=OK
shot-func-rotate-before.png | size=231857 | md5=6c6a1ebd | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-after.png | size=407706 | md5=887dab4d | unique_colors=- (size-heuristic) | nodes=53 texts=20 | verdict=OK
shot-func-speed-before.png | size=352724 | md5=f7b821ea | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=191471 | md5=46b344ce | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=400674 | md5=fc61e4e6 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor-whatsapp.png | size=421744 | md5=4acc81ae | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-compressor.png | size=256305 | md5=268682b0 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-crop.png | size=271466 | md5=ad50e6bc | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-gif.png | size=400819 | md5=c2b346c8 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-images.png | size=400858 | md5=ba1ece74 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-merger.png | size=400884 | md5=8fb9dcbd | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-rotate.png | size=256515 | md5=65e5a2bd | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-speed.png | size=401429 | md5=dcec1ec6 | unique_colors=- (size-heuristic) | nodes=59 texts=8 | verdict=OK
shot-picker-splitter.png | size=256518 | md5=1c2382ad | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-picker-trimmer.png | size=256401 | md5=97411198 | unique_colors=- (size-heuristic) | nodes=43 texts=6 | verdict=OK
shot-projects.png | size=78754 | md5=9c0eae78 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192473 | md5=b0e65865 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96672 | md5=a0364021 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96143 | md5=3722d91f | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=211797 | md5=66962bba | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=439142 | md5=8a32f57b | unique_colors=- (size-heuristic) | nodes=38 texts=15 | verdict=OK
shot-tool-compressor.png | size=310936 | md5=f5c63399 | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=308110 | md5=cb1e1231 | unique_colors=- (size-heuristic) | nodes=46 texts=15 | verdict=OK
shot-tool-gif.png | size=86947 | md5=6c88a97d | unique_colors=- (size-heuristic) | nodes=51 texts=14 | verdict=OK
shot-tool-images.png | size=295179 | md5=68836946 | unique_colors=- (size-heuristic) | nodes=49 texts=17 | verdict=OK
shot-tool-merger.png | size=157666 | md5=19d1c75c | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=284041 | md5=f1bc325f | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=372415 | md5=df99a83d | unique_colors=- (size-heuristic) | nodes=53 texts=20 | verdict=OK
shot-tool-splitter.png | size=258643 | md5=3af5cf07 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=237182 | md5=fd2f80a6 | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|213980|0c78a15b47703ef2d85852855ad4388e
shot-back-choose-compressor-whatsapp.png|216637|5f7a09369292941c67fe6ef8c44fec0d
shot-back-choose-compressor.png|300011|8bf18ae947484ec78d705b7c37f05f3b
shot-back-choose-crop.png|314432|2a3359d3bc8c9d388de87945c00e959a
shot-back-choose-gif.png|96631|ea477d648b651f4edba33694d0685f83
shot-back-choose-images.png|284084|ff995471080966863f9b4199a5d7f6f4
shot-back-choose-merger.png|214476|8328d689bde3598f83b645cf7bb1bb84
shot-back-choose-rotate.png|231487|fe540a82f407638eee7923eb606d0d9c
shot-back-choose-speed.png|220338|f0eb917a4e33da0e77a6555af3f4b1d5
shot-back-choose-splitter.png|180588|fb44bf1fe9e415c798ac59a0f6dcb37c
shot-back-choose-trimmer.png|179164|f899269bc51dc8cc2bf393feb4f439e5
shot-back-home-projects.png|191471|46b344ce752bfcd8617965cb910ffaf5
shot-back-home-settings.png|191555|b41a85dda9f74392b44e9987d8573cf3
shot-choose-audio.png|218725|6be204e20eeaf67dffe403ceb632c627
shot-choose-compressor-whatsapp.png|217105|7f1b323c843dfef9bbf6f91800b4c98b
shot-choose-compressor.png|179669|734b01b49621252dd7f54c5d6e42ad5c
shot-choose-crop.png|188101|fb209cdaa085d071d279a600d7a7def2
shot-choose-gif.png|214659|ad5072dc2453ea7c740df68f4c718f61
shot-choose-images.png|219453|f0abbd3582df5b05e180ef517e46f930
shot-choose-rotate.png|181571|d41d69e484bcd67cf052eb94ab1aaf0a
shot-choose-speed.png|220380|2986917b2b9a713188f34939224d3ec8
shot-choose-splitter.png|180588|fb44bf1fe9e415c798ac59a0f6dcb37c
shot-choose-trimmer.png|179164|f899269bc51dc8cc2bf393feb4f439e5
shot-func-audio-after.png|158175|052c54b3e03d40f2a9baa8f71eddfc6e
shot-func-audio-before.png|211797|66962bbaca3a0ae534318cb322ccd51f
shot-func-compressor-after.png|165899|e80db4a150c0a1ad1e927f817b5f0734
shot-func-compressor-before.png|307802|34c93f35fc0023b8b33757bee703c7b9
shot-func-crop-after.png|168614|ecfafe9e63c10c8c359254cca73e0827
shot-func-crop-before.png|290482|5042162ec55c0ffb3b30bb79ea8649b3
shot-func-gif-after.png|112009|dbf16247702c065a5eb6cfd00ac51403
shot-func-gif-before.png|86947|6c88a97dc12661edd0e79f9d40104e2e
shot-func-images-after.png|156591|ecd173baca6830f498ba510d9abb4798
shot-func-images-before.png|288538|7eeb9b57a5ec969bbd22da5fc2828b66
shot-func-rotate-after.png|137188|68365b10939f7738a5c972bd046c069f
shot-func-rotate-before.png|231857|6c6a1ebd16b67fe125507decdfaf39ac
shot-func-speed-after.png|407706|887dab4de645fbf790f844b500639634
shot-func-speed-before.png|352724|f7b821ea2d4bd6fb1c2d5991445424ca
shot-home.png|191471|46b344ce752bfcd8617965cb910ffaf5
shot-picker-audio.png|400674|fc61e4e6c6336c21c8d60b15662bd945
shot-picker-compressor-whatsapp.png|421744|4acc81ae75db8aeed4ea03714f306732
shot-picker-compressor.png|256305|268682b0670481159b2748962b7f9d05
shot-picker-crop.png|271466|ad50e6bcab7c9d400e26c3e8e5de8116
shot-picker-gif.png|400819|c2b346c866ff7bd311f9d9925f4c38d9
shot-picker-images.png|400858|ba1ece743cb5c73b11de75cd6b8e3faf
shot-picker-merger.png|400884|8fb9dcbdfaf1d418fe696d540b0dc1db
shot-picker-rotate.png|256515|65e5a2bdd4a43904210a6b9468d0589e
shot-picker-speed.png|401429|dcec1ec689083899b61167446c1eb8d3
shot-picker-splitter.png|256518|1c2382adc614ad62c81b5c98b27c6dd5
shot-picker-trimmer.png|256401|9741119871fac970fbc421d86f4109ff
shot-projects.png|78754|9c0eae781f74694816ad80e5cac9cf75
shot-restart-home.png|192473|b0e6586522ed777c5b9a6d25996f155d
shot-settings-bottom.png|96672|a0364021a45ba6840a2d269932abe3fe
shot-settings.png|96143|3722d91f29c2fa5cef2079644b21799d
shot-tool-audio.png|211797|66962bbaca3a0ae534318cb322ccd51f
shot-tool-compressor-whatsapp.png|439142|8a32f57bceb4a2c7b3bc168766f472c3
shot-tool-compressor.png|310936|f5c633993f67689bd4f48975939729a2
shot-tool-crop.png|308110|cb1e12318dba4238a5ed55cc5e03c8d8
shot-tool-gif.png|86947|6c88a97dc12661edd0e79f9d40104e2e
shot-tool-images.png|295179|68836946bb69f90922fc0f233bb1f78f
shot-tool-merger.png|157666|19d1c75cff10966dd76595cb3e2ffbec
shot-tool-rotate.png|284041|f1bc325fc5b0cc96a60bb142c975e45e
shot-tool-speed.png|372415|df99a83db77136930c6c6cf89f3493f5
shot-tool-splitter.png|258643|3af5cf07a7a8a955cd9eaca69e6296de
shot-tool-trimmer.png|237182|fd2f80a6f9aeeb83927a120042878297

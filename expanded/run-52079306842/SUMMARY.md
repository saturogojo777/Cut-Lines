# Cutline expanded emulator coverage

- run_id: 52079306842
- date_utc: Sun Dec 27 08:45:28 UTC 2026
- emulator: Android 11 (API 30), x86_64, pixel_4, KVM accelerated
- app: com.cutline.app debug APK (built from emulator-smoke-poc)
- seed_video: cutline-test.mp4 (5s 320x240 via ffmpeg if present, else screenrecord); mediaquery_matches=2

## Coverage (screen | status | notes)
home | PASS | marker found nodes=56 shot=shot-home.png ui=ui-home.xml
projects | PASS | bottom-bar entry (fresh install: empty state expected) marker_empty=0 shot=shot-projects.png
settings-gear | PASS | nodes=23 shot=shot-settings.png
settings-bottombar | PASS | nodes=23 shot=shot-settings-bottom.png
tool-compressor | FAIL-NAV | system picker did not return the seeded video (see shot-picker-compressor.png)
tool-splitter | FAIL-NAV | system picker did not return the seeded video (see shot-picker-splitter.png)
tool-trimmer | FAIL-NAV | system picker did not return the seeded video (see shot-picker-trimmer.png)
tool-rotate | FAIL-NAV | system picker did not return the seeded video (see shot-picker-rotate.png)
tool-crop | FAIL-NAV | system picker did not return the seeded video (see shot-picker-crop.png)
tool-speed | FAIL-NAV | system picker did not return the seeded video (see shot-picker-speed.png)
tool-gif | FAIL-NAV | system picker did not return the seeded video (see shot-picker-gif.png)
tool-merger | FAIL-NAV | system picker did not return the seeded video (see shot-picker-merger.png)
tool-audio | FAIL-NAV | system picker did not return the seeded video (see shot-picker-audio.png)
tool-images | FAIL-NAV | system picker did not return the seeded video (see shot-picker-images.png)
tool-compressor-whatsapp | FAIL-NAV | system picker did not return the seeded video (see shot-picker-compressor-whatsapp.png)
restart-home | PASS | relaunch after force-stop TotalTime: 989 
blank-screen-scan | PASS | no BLANK-SUSPECT outside transient picker screens (see png-analysis.txt)

## Back navigation + restart
projects: BACK -> Home PASS (BACK pressed only if not already Home)
settings-gear: BACK -> Home PASS (BACK pressed only if not already Home)
settings-bottombar: BACK -> Home PASS (BACK pressed only if not already Home)
restart: process stopped after force-stop PASS

## Failed navigation
tool-compressor picker flow failed (all strategies)
tool-splitter picker flow failed (all strategies)
tool-trimmer picker flow failed (all strategies)
tool-rotate picker flow failed (all strategies)
tool-crop picker flow failed (all strategies)
tool-speed picker flow failed (all strategies)
tool-gif picker flow failed (all strategies)
tool-merger picker flow failed (all strategies)
tool-audio picker flow failed (all strategies)
tool-images picker flow failed (all strategies)
tool-compressor-whatsapp picker flow failed (all strategies)

## Crash / ANR / logcat
generated_utc: Sun Dec 27 08:45:27 UTC 2026
logcat_lines: 12817
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-home-projects.png | size=194163 | md5=16cfa778 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=194163 | md5=16cfa778 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=194163 | md5=16cfa778 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio-post2.png | size=77793 | md5=f06a0c9e | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-audio-post3.png | size=141366 | md5=cc00149d | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-audio-search.png | size=182952 | md5=a04ff222 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-audio.png | size=56863 | md5=93e028db | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor-post2.png | size=77789 | md5=6a5d6e97 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-compressor-post3.png | size=141308 | md5=8f948280 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-compressor-search.png | size=196451 | md5=47110654 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-compressor-whatsapp-post2.png | size=77842 | md5=0d05d49c | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-compressor-whatsapp-post3.png | size=140902 | md5=56d5f418 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-compressor-whatsapp-search.png | size=196986 | md5=f7de7972 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-compressor-whatsapp.png | size=56444 | md5=eabda445 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor.png | size=56205 | md5=54e815b4 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop-post2.png | size=77964 | md5=fce06774 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-crop-post3.png | size=141962 | md5=1f591590 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-crop-search.png | size=197302 | md5=bc9ef3c4 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-crop.png | size=56424 | md5=86295f3a | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-gif-post2.png | size=77522 | md5=21c384db | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-gif-post3.png | size=141831 | md5=7ec209c3 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-gif-search.png | size=182774 | md5=931b6e6c | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-gif.png | size=56747 | md5=dd66c2ca | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-images-post2.png | size=77649 | md5=0112705f | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-images-post3.png | size=141065 | md5=cdcf3ca7 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-images-search.png | size=182388 | md5=9ea07c8d | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-images.png | size=56903 | md5=2a1b82e4 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-merger-post2.png | size=77825 | md5=81c09fae | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-merger-post3.png | size=142047 | md5=d3462a20 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-merger-search.png | size=182844 | md5=a057ad27 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-merger.png | size=56285 | md5=ee0866a3 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate-post2.png | size=77290 | md5=2f56142c | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-rotate-post3.png | size=141751 | md5=83828242 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-rotate-search.png | size=197300 | md5=58e7eac0 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-rotate.png | size=56176 | md5=cbe78e68 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed-post2.png | size=77332 | md5=bba3937d | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-speed-post3.png | size=141934 | md5=61ad1c01 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-speed-search.png | size=182781 | md5=6eb04617 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-speed.png | size=56419 | md5=de074c2d | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter-post2.png | size=77570 | md5=9a712747 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-splitter-post3.png | size=141374 | md5=f24d277d | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-splitter-search.png | size=196451 | md5=4bbc42d0 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-splitter.png | size=56277 | md5=1473d49e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer-post2.png | size=77553 | md5=0912a5a5 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-trimmer-post3.png | size=141591 | md5=79a9186a | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-trimmer-search.png | size=197191 | md5=ab3466eb | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-trimmer.png | size=55754 | md5=c675a418 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=79237 | md5=f44c6ca2 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=196986 | md5=f7de7972 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96405 | md5=9f963010 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96405 | md5=9f963010 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-home-projects.png|194163|16cfa778844d410a9eeb67ec1c83eb77
shot-back-home-settings.png|194163|16cfa778844d410a9eeb67ec1c83eb77
shot-home.png|194163|16cfa778844d410a9eeb67ec1c83eb77
shot-picker-audio-post2.png|77793|f06a0c9eeaad342fe0b9e05cf80e6489
shot-picker-audio-post3.png|141366|cc00149d805aae78186aceb43af149c2
shot-picker-audio-search.png|182952|a04ff222df6b45e561c5e0e235c0ea13
shot-picker-audio.png|56863|93e028dbf042ab3bfc8b1984cc5c57e1
shot-picker-compressor-post2.png|77789|6a5d6e9729c82b66ad21aa5399928f5d
shot-picker-compressor-post3.png|141308|8f948280e831c973a3b31660178a3c8e
shot-picker-compressor-search.png|196451|471106542a6a7c303416fc5874849aa1
shot-picker-compressor-whatsapp-post2.png|77842|0d05d49c6e7b1ad5defcc95a738af557
shot-picker-compressor-whatsapp-post3.png|140902|56d5f41818982491c05e6d3585afa435
shot-picker-compressor-whatsapp-search.png|196986|f7de7972570d33cf7051733a3eba61b7
shot-picker-compressor-whatsapp.png|56444|eabda44548a770f68f281ef94c6a5e80
shot-picker-compressor.png|56205|54e815b4d94ce7fe5c9cc02450122e8b
shot-picker-crop-post2.png|77964|fce06774470c672d4810e012c5e1f794
shot-picker-crop-post3.png|141962|1f59159093a48d71c1dc5582bb4a2c39
shot-picker-crop-search.png|197302|bc9ef3c404ccb40fcf4f292e3902dfd1
shot-picker-crop.png|56424|86295f3a472ffbe2c8624cba23741162
shot-picker-gif-post2.png|77522|21c384db27881b493dea4a4300a237ff
shot-picker-gif-post3.png|141831|7ec209c3a751511494f64faf6211a0b6
shot-picker-gif-search.png|182774|931b6e6c74668aeae6cc2ebe0668f3df
shot-picker-gif.png|56747|dd66c2cacf832e0833843c723b82d3c2
shot-picker-images-post2.png|77649|0112705f1601df926ccb8a499ead07c8
shot-picker-images-post3.png|141065|cdcf3ca7d0eca7d4469951f7a1decad4
shot-picker-images-search.png|182388|9ea07c8d943623b5f73b3b6c72fe7c9c
shot-picker-images.png|56903|2a1b82e4bfd1dcacbd878ac57e24c7e6
shot-picker-merger-post2.png|77825|81c09fae231b4539bedd8bb3bbfcc839
shot-picker-merger-post3.png|142047|d3462a20cf8c541346ad6ccadddc5ae9
shot-picker-merger-search.png|182844|a057ad275cfe2a6fef34b11914ec4177
shot-picker-merger.png|56285|ee0866a32a5078cbc7e070a3ea9d135c
shot-picker-rotate-post2.png|77290|2f56142c4b366a5490d83ac3f61d6d45
shot-picker-rotate-post3.png|141751|8382824215acdbe13b2058f2058d05b4
shot-picker-rotate-search.png|197300|58e7eac0daa1fa06eabcb9703edac864
shot-picker-rotate.png|56176|cbe78e685b260fd9ec1184ab506a4c89
shot-picker-speed-post2.png|77332|bba3937d83153d031a23e24a1c8254b3
shot-picker-speed-post3.png|141934|61ad1c01d5352f74ae0b69766ad20698
shot-picker-speed-search.png|182781|6eb04617e0a224fc38e9b348a6098bb5
shot-picker-speed.png|56419|de074c2d4236006f5f000e44c6fdd242
shot-picker-splitter-post2.png|77570|9a71274765e67c4bdce72100b5c979fb
shot-picker-splitter-post3.png|141374|f24d277d0e564abdae9b87c168e52141
shot-picker-splitter-search.png|196451|4bbc42d0daec01d89f32080f41c4a5c7
shot-picker-splitter.png|56277|1473d49eb4d21a4ecf64db331d2158e1
shot-picker-trimmer-post2.png|77553|0912a5a5b70c0fe294afe1e16b6bd67c
shot-picker-trimmer-post3.png|141591|79a9186a5df8b258fff66a5c788e243d
shot-picker-trimmer-search.png|197191|ab3466eba7e2dc8fe01bff3cdd8e1470
shot-picker-trimmer.png|55754|c675a418febc1fc956e34eefad98827b
shot-projects.png|79237|f44c6ca2d7a5336077e8ddc11d43be05
shot-restart-home.png|196986|f7de7972570d33cf7051733a3eba61b7
shot-settings-bottom.png|96405|9f963010e0cda3240463111c2db3e2f8
shot-settings.png|96405|9f963010e0cda3240463111c2db3e2f8

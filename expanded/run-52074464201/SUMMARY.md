# Cutline expanded emulator coverage

- run_id: 52074464201
- date_utc: Sun Dec 27 07:36:01 UTC 2026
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
restart-home | PASS | relaunch after force-stop TotalTime: 890 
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
generated_utc: Sun Dec 27 07:36:00 UTC 2026
logcat_lines: 9704
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-home-projects.png | size=194568 | md5=bf69d090 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=194912 | md5=5323b2d9 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=194568 | md5=bf69d090 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio-post2.png | size=76001 | md5=6c60758a | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-audio.png | size=55879 | md5=9abb1824 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor-post2.png | size=76647 | md5=f1c4766e | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-compressor-whatsapp-post2.png | size=76726 | md5=fea1e3dc | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-compressor-whatsapp.png | size=56397 | md5=31e484de | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor.png | size=56254 | md5=22b98e1e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop-post2.png | size=76638 | md5=3d01140f | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-crop.png | size=56337 | md5=d4160c34 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-gif-post2.png | size=76046 | md5=f32d6428 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-gif.png | size=55922 | md5=65022d0b | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-images-post2.png | size=76351 | md5=f8954c22 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-images.png | size=56142 | md5=5be153c0 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-merger-post2.png | size=76601 | md5=90e13c1a | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-merger.png | size=56308 | md5=2d75a8ce | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate-post2.png | size=76745 | md5=5669b8e4 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-rotate.png | size=56411 | md5=6c787f1f | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed-post2.png | size=76616 | md5=1f00fd0e | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-speed.png | size=56325 | md5=c92dcd61 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter-post2.png | size=75851 | md5=71f6a220 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-splitter.png | size=56334 | md5=8ba07a4f | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer-post2.png | size=76745 | md5=5669b8e4 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-trimmer.png | size=55777 | md5=ce669c5a | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=79707 | md5=7859bbf0 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=195040 | md5=ad707da9 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97044 | md5=8f873464 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97044 | md5=8f873464 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-home-projects.png|194568|bf69d090487d7ddf2418bc923c3f022a
shot-back-home-settings.png|194912|5323b2d940d9e2891bf7c4db1120f3c3
shot-home.png|194568|bf69d090487d7ddf2418bc923c3f022a
shot-picker-audio-post2.png|76001|6c60758a3d5f55cdbbd816c537e9a177
shot-picker-audio.png|55879|9abb18249ee3d573e11dbb5c961c084f
shot-picker-compressor-post2.png|76647|f1c4766e8a345ab7b748f8af83ec7e8e
shot-picker-compressor-whatsapp-post2.png|76726|fea1e3dc96e9c5e4e4df029d83e9ab67
shot-picker-compressor-whatsapp.png|56397|31e484dee04dd8fe7407561f85cdfd51
shot-picker-compressor.png|56254|22b98e1ef4f4bcc809e3aca15e6f39f6
shot-picker-crop-post2.png|76638|3d01140fbe9122301bdee288a8089360
shot-picker-crop.png|56337|d4160c34e390bb24af734aac655a3c0f
shot-picker-gif-post2.png|76046|f32d64288577c538a5fe5094be3aed02
shot-picker-gif.png|55922|65022d0bea3b83f91b83c1a3a2b5e92d
shot-picker-images-post2.png|76351|f8954c22be75ccddfa4511a240f8de5a
shot-picker-images.png|56142|5be153c08d1310a8516af448c49678fb
shot-picker-merger-post2.png|76601|90e13c1a4c305eac95659a698ca665c4
shot-picker-merger.png|56308|2d75a8ce28692c942dab8719e49cff22
shot-picker-rotate-post2.png|76745|5669b8e420f431bd2619b31320729e0f
shot-picker-rotate.png|56411|6c787f1f23742cb153599918240f7658
shot-picker-speed-post2.png|76616|1f00fd0edb96b74ae9f465a257601738
shot-picker-speed.png|56325|c92dcd614967256e269b552e54c3cf97
shot-picker-splitter-post2.png|75851|71f6a22019e39c5f1a19b2365ad8fa57
shot-picker-splitter.png|56334|8ba07a4f7c0ae1e329f301615cdebb99
shot-picker-trimmer-post2.png|76745|5669b8e420f431bd2619b31320729e0f
shot-picker-trimmer.png|55777|ce669c5a9d899fb12c10ba8305944c9b
shot-projects.png|79707|7859bbf0a21c8749a60ef1a5a639c06a
shot-restart-home.png|195040|ad707da9321ec4c7c132145a92d1cebf
shot-settings-bottom.png|97044|8f873464c2f6cdc8e75ce7377d0fbbec
shot-settings.png|97044|8f873464c2f6cdc8e75ce7377d0fbbec

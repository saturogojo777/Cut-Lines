# Cutline expanded emulator coverage

- run_id: 52072891302
- date_utc: Sun Dec 27 07:20:53 UTC 2026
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
restart-home | PASS | relaunch after force-stop TotalTime: 983 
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
generated_utc: Sun Dec 27 07:20:53 UTC 2026
logcat_lines: 9696
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-home-projects.png | size=194929 | md5=8c51ffca | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=194346 | md5=e324a387 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=194929 | md5=8c51ffca | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio-post2.png | size=76513 | md5=a85dcc2f | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-audio.png | size=56031 | md5=f8743eb1 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor-post2.png | size=75480 | md5=854fd702 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-compressor-whatsapp-post2.png | size=76720 | md5=2d2f9b4e | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-compressor-whatsapp.png | size=55970 | md5=f82ec78a | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor.png | size=55851 | md5=46e8b54d | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop-post2.png | size=75914 | md5=6423db6a | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-crop.png | size=55630 | md5=c97382b6 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-gif-post2.png | size=76375 | md5=a843ec2a | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-gif.png | size=55950 | md5=a8e7960b | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-images-post2.png | size=76384 | md5=f9b2b9a6 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-images.png | size=55970 | md5=f82ec78a | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-merger-post2.png | size=75578 | md5=f09401a0 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-merger.png | size=55365 | md5=d5f0a15d | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate-post2.png | size=76332 | md5=65878723 | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-rotate.png | size=55934 | md5=8621f357 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed-post2.png | size=76247 | md5=279a218f | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-speed.png | size=55870 | md5=1a5ff757 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter-post2.png | size=76162 | md5=d82638ad | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-splitter.png | size=55288 | md5=4dac7466 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer-post2.png | size=76162 | md5=d82638ad | unique_colors=- (size-heuristic) | nodes=58 texts=8 | verdict=OK
shot-picker-trimmer.png | size=55823 | md5=6b841290 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=80096 | md5=1eb1073d | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=194819 | md5=c5470dd5 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96583 | md5=b5b67517 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96583 | md5=b5b67517 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-home-projects.png|194929|8c51ffcae8da41b558063939b345103e
shot-back-home-settings.png|194346|e324a387b98861ef1de421dd820effbe
shot-home.png|194929|8c51ffcae8da41b558063939b345103e
shot-picker-audio-post2.png|76513|a85dcc2faf04f68e111a4130091e8e03
shot-picker-audio.png|56031|f8743eb1d77891777f0d05403dd7370c
shot-picker-compressor-post2.png|75480|854fd702de73d858ee01d6d7cf8f3af5
shot-picker-compressor-whatsapp-post2.png|76720|2d2f9b4ec675151e1dedc4ec5ba89eff
shot-picker-compressor-whatsapp.png|55970|f82ec78a71f05918753d3921deed6618
shot-picker-compressor.png|55851|46e8b54d23ede6226027bb380218ad67
shot-picker-crop-post2.png|75914|6423db6abf40305ad4b54f05b0a32a59
shot-picker-crop.png|55630|c97382b6c3d32ac8cc99e279ad1158f2
shot-picker-gif-post2.png|76375|a843ec2a7d2f553fead86a880f369c10
shot-picker-gif.png|55950|a8e7960b9f85d0af8aa48d1475c378fa
shot-picker-images-post2.png|76384|f9b2b9a62f893809b33b2433c111e939
shot-picker-images.png|55970|f82ec78a71f05918753d3921deed6618
shot-picker-merger-post2.png|75578|f09401a0cb9c3bc47cbe6bd7e9656877
shot-picker-merger.png|55365|d5f0a15d19ddafcbe4d011bdf88f8ff8
shot-picker-rotate-post2.png|76332|658787234c6438cba142d22ec6b79c12
shot-picker-rotate.png|55934|8621f357b7f9f46777da877bf6d7f795
shot-picker-speed-post2.png|76247|279a218f746f824c6ecc5a06e7e1d9a3
shot-picker-speed.png|55870|1a5ff757c4e9410b65287a389df278ea
shot-picker-splitter-post2.png|76162|d82638ad63ff54c54d6bd72a7b38d498
shot-picker-splitter.png|55288|4dac74669e1d28774f316fa0e5997ee0
shot-picker-trimmer-post2.png|76162|d82638ad63ff54c54d6bd72a7b38d498
shot-picker-trimmer.png|55823|6b84129096791966b72ed40e846e194f
shot-projects.png|80096|1eb1073d99a7ed25f42e27a82954817d
shot-restart-home.png|194819|c5470dd57a3d2c1265331b2b95ffeb7e
shot-settings-bottom.png|96583|b5b675179a5a4ddadc9f39eb4d0ef150
shot-settings.png|96583|b5b675179a5a4ddadc9f39eb4d0ef150

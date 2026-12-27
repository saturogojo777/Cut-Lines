# Cutline expanded emulator coverage

- run_id: 52066873367
- date_utc: Sun Dec 27 06:21:29 UTC 2026
- emulator: Android 11 (API 30), x86_64, pixel_4, KVM accelerated
- app: com.cutline.app debug APK (built from emulator-smoke-poc)
- seed_video: cutline-test.mp4 (5s 320x240 via ffmpeg if present, else screenrecord); mediaquery_matches=1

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
tool-gif | FAIL-NAV | could not return Home before visit
tool-merger | FAIL-NAV | could not return Home before visit
tool-audio | FAIL-NAV | could not return Home before visit
tool-images | FAIL-NAV | could not return Home before visit
tool-compressor-whatsapp | FAIL-NAV | could not return Home before visit
restart-home | PASS | relaunch after force-stop TotalTime: 1043 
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
tool-gif ensure_home before visit failed
tool-merger ensure_home before visit failed
tool-audio ensure_home before visit failed
tool-images ensure_home before visit failed
tool-compressor-whatsapp ensure_home before visit failed

## Crash / ANR / logcat
generated_utc: Sun Dec 27 06:21:29 UTC 2026
logcat_lines: 8426
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-home-projects.png | size=194063 | md5=eb40ca73 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=194697 | md5=4edd7470 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=194063 | md5=eb40ca73 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-compressor.png | size=56143 | md5=3bd775e0 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop.png | size=55957 | md5=b9d5bdce | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate.png | size=56119 | md5=01d55636 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed.png | size=56348 | md5=1dd7b131 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter.png | size=56235 | md5=47f42af2 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer.png | size=55962 | md5=ca91ab6e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=79106 | md5=a20b7e6c | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=194678 | md5=745f8ca8 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96859 | md5=25eb0a50 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96330 | md5=800e84b8 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-home-projects.png|194063|eb40ca730082b2138d4a3b73be9dd15f
shot-back-home-settings.png|194697|4edd74700c373f2a83c24d811de71c6f
shot-home.png|194063|eb40ca730082b2138d4a3b73be9dd15f
shot-picker-compressor.png|56143|3bd775e04478db31ee93fdaba769373c
shot-picker-crop.png|55957|b9d5bdce417bfe0afd8ecb9a6f2b2bd7
shot-picker-rotate.png|56119|01d556367af9e9cd4e7dd84e06c45161
shot-picker-speed.png|56348|1dd7b131c02b15d9e1252ca183dcc448
shot-picker-splitter.png|56235|47f42af2b4e4d9784f407cabccc54539
shot-picker-trimmer.png|55962|ca91ab6ed55efb52d4ce8af47c7aa02b
shot-projects.png|79106|a20b7e6ce530fb3b34447f269ddb52b4
shot-restart-home.png|194678|745f8ca8cd939341cfb2fcb15c7e94b9
shot-settings-bottom.png|96859|25eb0a502b87f423f272483982a14599
shot-settings.png|96330|800e84b8959ab7023447e05eb512f6ec

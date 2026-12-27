# Cutline expanded emulator coverage

- run_id: 52071094619
- date_utc: Sun Dec 27 07:05:04 UTC 2026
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
tool-speed | PASS | title='Speed Changer' nodes=53 marker_ok=0 landed_choose=0 shot=shot-tool-speed.png ui=ui-tool-speed.xml
tool-gif | PASS | title='Video to GIF' nodes=53 marker_ok=0 landed_choose=0 shot=shot-tool-gif.png ui=ui-tool-gif.xml
tool-merger | PASS | title='Merger' nodes=53 marker_ok=0 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
tool-audio | PASS | title='Audio Extractor' nodes=53 marker_ok=0 landed_choose=0 shot=shot-tool-audio.png ui=ui-tool-audio.xml
tool-images | PASS | title='Video to Images' nodes=53 marker_ok=0 landed_choose=0 shot=shot-tool-images.png ui=ui-tool-images.xml
tool-compressor-whatsapp | FAIL-NAV | system picker did not return the seeded video (see shot-picker-compressor-whatsapp.png)
restart-home | PASS | relaunch after force-stop TotalTime: 1205 
blank-screen-scan | PASS | no BLANK-SUSPECT outside transient picker screens (see png-analysis.txt)

## Back navigation + restart
projects: BACK -> Home PASS (BACK pressed only if not already Home)
settings-gear: BACK -> Home PASS (BACK pressed only if not already Home)
settings-bottombar: BACK -> Home PASS (BACK pressed only if not already Home)
tool-speed: BACK tool (Speed Changer) -> Choose UNEXPECTED (see shot-back-choose-speed.png)
tool-speed: BACK Choose -> Home PASS
tool-gif: BACK tool (Video to GIF) -> Choose UNEXPECTED (see shot-back-choose-gif.png)
tool-gif: BACK Choose -> Home PASS
tool-merger: BACK tool (Merger) -> Choose UNEXPECTED (see shot-back-choose-merger.png)
tool-merger: BACK Choose -> Home PASS
tool-audio: BACK tool (Audio Extractor) -> Choose UNEXPECTED (see shot-back-choose-audio.png)
tool-audio: BACK Choose -> Home PASS
tool-images: BACK tool (Video to Images) -> Choose UNEXPECTED (see shot-back-choose-images.png)
tool-images: BACK Choose -> Home PASS
restart: process stopped after force-stop PASS

## Failed navigation
tool-compressor picker flow failed (all strategies)
tool-splitter picker flow failed (all strategies)
tool-trimmer picker flow failed (all strategies)
tool-rotate picker flow failed (all strategies)
tool-crop picker flow failed (all strategies)
tool-compressor-whatsapp picker flow failed (all strategies)

## Crash / ANR / logcat
generated_utc: Sun Dec 27 07:05:04 UTC 2026
logcat_lines: 11026
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=586504 | md5=ae7a5ff1 | unique_colors=- (size-heuristic) | nodes=26 texts=5 | verdict=OK
shot-back-choose-gif.png | size=586948 | md5=6a9cea35 | unique_colors=- (size-heuristic) | nodes=26 texts=5 | verdict=OK
shot-back-choose-images.png | size=586654 | md5=19277aec | unique_colors=- (size-heuristic) | nodes=26 texts=5 | verdict=OK
shot-back-choose-merger.png | size=585963 | md5=f86c9bc6 | unique_colors=- (size-heuristic) | nodes=26 texts=5 | verdict=OK
shot-back-choose-speed.png | size=586599 | md5=c140334f | unique_colors=- (size-heuristic) | nodes=26 texts=5 | verdict=OK
shot-back-home-projects.png | size=195242 | md5=aa08458b | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=195242 | md5=aa08458b | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=194671 | md5=b2c126fa | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=55839 | md5=663d6faf | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor-whatsapp.png | size=56052 | md5=d562836e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor.png | size=56552 | md5=8bfa7176 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop.png | size=56086 | md5=53e312f0 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-gif.png | size=56768 | md5=bac360f5 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-images.png | size=56231 | md5=88c16804 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-merger.png | size=56668 | md5=ab82a0d6 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate.png | size=56086 | md5=53e312f0 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed.png | size=56057 | md5=d9d07e8e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter.png | size=56695 | md5=126682c2 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer.png | size=56334 | md5=04a071e0 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=80300 | md5=b010a36b | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=194841 | md5=98d345f7 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97288 | md5=e95c848f | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97288 | md5=e95c848f | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=178880 | md5=1886bb59 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-tool-gif.png | size=179337 | md5=b439355f | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-tool-images.png | size=178994 | md5=ba736826 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-tool-merger.png | size=178169 | md5=fc346a7a | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-tool-speed.png | size=179011 | md5=5ff73aff | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|586504|ae7a5ff1e463288b54fc9168c66cb030
shot-back-choose-gif.png|586948|6a9cea351350f66f011d1a6b8e07938e
shot-back-choose-images.png|586654|19277aecb05550282bfd3b41c2747959
shot-back-choose-merger.png|585963|f86c9bc6642b79af615f7322f36c164c
shot-back-choose-speed.png|586599|c140334f1e30a83b8f420435a8fb7383
shot-back-home-projects.png|195242|aa08458ba5336ac016772afe63c4a052
shot-back-home-settings.png|195242|aa08458ba5336ac016772afe63c4a052
shot-home.png|194671|b2c126fa0df5ee87e91a6201ffc26863
shot-picker-audio.png|55839|663d6faf0a8d1b898e4ac1ed65cc0a0b
shot-picker-compressor-whatsapp.png|56052|d562836ebe464e77668a481b30873011
shot-picker-compressor.png|56552|8bfa71761fd181e1e7b01b34bbd2bb92
shot-picker-crop.png|56086|53e312f0bca68c978e7ec71da202be73
shot-picker-gif.png|56768|bac360f5f0046d36944145cc0bcfe6ec
shot-picker-images.png|56231|88c16804d759ea927eb0c36844b85ebe
shot-picker-merger.png|56668|ab82a0d6104f04e3801f665345139a9d
shot-picker-rotate.png|56086|53e312f0bca68c978e7ec71da202be73
shot-picker-speed.png|56057|d9d07e8eb5213e50b50af6d3414d93aa
shot-picker-splitter.png|56695|126682c23e81c243439166b42aa3abb5
shot-picker-trimmer.png|56334|04a071e04e4573be5583682d890a1c42
shot-projects.png|80300|b010a36b48e0cf1c0b18e5fc6f319574
shot-restart-home.png|194841|98d345f7c57fd5ced55aad0d1ce4a1cb
shot-settings-bottom.png|97288|e95c848ff56194141ff0e7e833573034
shot-settings.png|97288|e95c848ff56194141ff0e7e833573034
shot-tool-audio.png|178880|1886bb59fca3a360dd7868d1550c2a7a
shot-tool-gif.png|179337|b439355f6255eeb777164c400197b5b0
shot-tool-images.png|178994|ba736826c17c64893b69a605cbdcc421
shot-tool-merger.png|178169|fc346a7a54c2cd6ef037f2df5782ab5e
shot-tool-speed.png|179011|5ff73aff9ba33f3d4e579575ca361187

# Cutline expanded emulator coverage

- run_id: 52068346598
- date_utc: Sun Dec 27 06:48:15 UTC 2026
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
restart-home | PASS | relaunch after force-stop TotalTime: 908 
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
generated_utc: Sun Dec 27 06:48:15 UTC 2026
logcat_lines: 15509
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-home-projects.png | size=194618 | md5=c5ceb921 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=194618 | md5=c5ceb921 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=195237 | md5=67859bf3 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio-search.png | size=59004 | md5=b3e00736 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-audio.png | size=56376 | md5=d6e5d98e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor-search.png | size=58976 | md5=ab2a396b | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-compressor-whatsapp-search.png | size=58507 | md5=413a7c71 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-compressor-whatsapp.png | size=55886 | md5=986d6ef7 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor.png | size=56072 | md5=f8e514ea | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop-search.png | size=59105 | md5=a825e868 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-crop.png | size=56488 | md5=6223d927 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-gif-search.png | size=59451 | md5=74547562 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-gif.png | size=56861 | md5=a1a04d30 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-images-search.png | size=58473 | md5=7e827524 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-images.png | size=55848 | md5=42f27267 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-merger-search.png | size=58986 | md5=c2138202 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-merger.png | size=56355 | md5=b64cacc2 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate-search.png | size=59270 | md5=71662cf5 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-rotate.png | size=56651 | md5=754b7b7a | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed-search.png | size=58804 | md5=ecbd34ad | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-speed.png | size=56173 | md5=2628676f | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter-search.png | size=59287 | md5=4c74ba7d | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-splitter.png | size=56759 | md5=c71454a8 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer-search.png | size=59262 | md5=0663bffc | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-picker-trimmer.png | size=56641 | md5=d896775c | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=79766 | md5=ad836b77 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=195245 | md5=ea6ec594 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96792 | md5=10bfb835 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96792 | md5=10bfb835 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-home-projects.png|194618|c5ceb921224f06890fc787f2dc60cfd5
shot-back-home-settings.png|194618|c5ceb921224f06890fc787f2dc60cfd5
shot-home.png|195237|67859bf389170d0a6984cc75d3e89d24
shot-picker-audio-search.png|59004|b3e00736a7e58550b985b2e90660f65f
shot-picker-audio.png|56376|d6e5d98e1ee6049a706a7e00df1ff734
shot-picker-compressor-search.png|58976|ab2a396b317b05b7ff675b77f8c6e438
shot-picker-compressor-whatsapp-search.png|58507|413a7c718d154e223ba5ce164c08f477
shot-picker-compressor-whatsapp.png|55886|986d6ef7a20b517ec3479e2b3ebb7e69
shot-picker-compressor.png|56072|f8e514eaa9b6b01ae06d5e3a20fb92d3
shot-picker-crop-search.png|59105|a825e8680d6b68beeac4418d586fb3a4
shot-picker-crop.png|56488|6223d92799be0c9726a1960a012f4b80
shot-picker-gif-search.png|59451|7454756225bdd58f321bf2346e393802
shot-picker-gif.png|56861|a1a04d30c71534488f37f6c8751489f2
shot-picker-images-search.png|58473|7e8275241b2034496d7f5ee90eaa47ac
shot-picker-images.png|55848|42f27267730a9ce477fcc756e1ba80de
shot-picker-merger-search.png|58986|c213820231b96d4e97391ba133c02335
shot-picker-merger.png|56355|b64cacc291350f286449b4b865bfffdf
shot-picker-rotate-search.png|59270|71662cf5ef00070037a448904fc72b96
shot-picker-rotate.png|56651|754b7b7a4557a992d0cc0562d5035298
shot-picker-speed-search.png|58804|ecbd34adda9da48990faf9922076c0bf
shot-picker-speed.png|56173|2628676f6f98c53c57f8338cd5cc8a74
shot-picker-splitter-search.png|59287|4c74ba7dd9a2123e716438cd68067c29
shot-picker-splitter.png|56759|c71454a8a8ab47481e25b6af52fef85c
shot-picker-trimmer-search.png|59262|0663bffcb3e7ef610e3a85dfd349219c
shot-picker-trimmer.png|56641|d896775ce18bad5c2752baa9057bfe3f
shot-projects.png|79766|ad836b77a0fcc718cddb06d06e3f45e7
shot-restart-home.png|195245|ea6ec59448c9a5f3e941688b5914cea9
shot-settings-bottom.png|96792|10bfb83544a1b6ef3b2dc2ce1d052375
shot-settings.png|96792|10bfb83544a1b6ef3b2dc2ce1d052375

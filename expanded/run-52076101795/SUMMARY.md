# Cutline expanded emulator coverage

- run_id: 52076101795
- date_utc: Sun Dec 27 08:07:23 UTC 2026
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
restart-home | PASS | relaunch after force-stop TotalTime: 1023 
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
generated_utc: Sun Dec 27 08:07:23 UTC 2026
logcat_lines: 11702
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-home-projects.png | size=194588 | md5=e7442e14 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=194064 | md5=86d2f6d1 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-home.png | size=194588 | md5=e7442e14 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio-post2.png | size=77586 | md5=344c624b | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-audio-post3.png | size=141147 | md5=3a1bd75d | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-audio-search.png | size=187837 | md5=3faa7e96 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-audio.png | size=56146 | md5=d26a9392 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor-post2.png | size=77615 | md5=f07568e1 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-compressor-post3.png | size=140731 | md5=57776b79 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-compressor-search.png | size=196603 | md5=a7656fb8 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-compressor-whatsapp-post2.png | size=78133 | md5=9df78066 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-compressor-whatsapp-post3.png | size=142069 | md5=c96b7216 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-compressor-whatsapp-search.png | size=196925 | md5=2cccda49 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-compressor-whatsapp.png | size=56666 | md5=30c34dd5 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-compressor.png | size=55613 | md5=62ee338e | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-crop-post2.png | size=77129 | md5=3f219329 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-crop-post3.png | size=141058 | md5=7d7e6951 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-crop-search.png | size=196775 | md5=a39383f0 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-crop.png | size=56242 | md5=92e79d20 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-gif-post2.png | size=77738 | md5=9c5e063b | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-gif-post3.png | size=141172 | md5=52a0882c | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-gif-search.png | size=181457 | md5=84c0fa88 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-gif.png | size=55812 | md5=b002187a | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-images-post2.png | size=78212 | md5=49fcb02a | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-images-post3.png | size=141909 | md5=c307f3ad | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-images-search.png | size=182349 | md5=b5557786 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-images.png | size=56644 | md5=14fb946c | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-merger-post2.png | size=77937 | md5=0f08c518 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-merger-post3.png | size=141411 | md5=9fd09b3d | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-merger-search.png | size=182264 | md5=8f2b8595 | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-merger.png | size=55825 | md5=ee09320c | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-rotate-post2.png | size=77481 | md5=62644bbb | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-rotate-post3.png | size=140931 | md5=cb1aef71 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-rotate-search.png | size=196695 | md5=fedbe6db | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-rotate.png | size=56245 | md5=d34e0930 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-speed-post2.png | size=77826 | md5=256b713b | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-speed-post3.png | size=140963 | md5=af04eecf | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-speed-search.png | size=181403 | md5=85d0beba | unique_colors=- (size-heuristic) | nodes=53 texts=27 | verdict=OK
shot-picker-speed.png | size=56399 | md5=4e8295da | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-splitter-post2.png | size=76784 | md5=3c8e6958 | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-splitter-post3.png | size=141058 | md5=b6991fa1 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-splitter-search.png | size=196487 | md5=0b09da03 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-splitter.png | size=56164 | md5=e49931c6 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-picker-trimmer-post2.png | size=77535 | md5=928d815f | unique_colors=- (size-heuristic) | nodes=55 texts=9 | verdict=OK
shot-picker-trimmer-post3.png | size=140301 | md5=5ce4ed67 | unique_colors=- (size-heuristic) | nodes=167 texts=23 | verdict=OK
shot-picker-trimmer-search.png | size=196711 | md5=92ed6d66 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-trimmer.png | size=56163 | md5=0c321e30 | unique_colors=- (size-heuristic) | nodes=42 texts=5 | verdict=OK
shot-projects.png | size=79717 | md5=b4725f2b | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=196925 | md5=2cccda49 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=96351 | md5=2e0acb08 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=96351 | md5=2e0acb08 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-home-projects.png|194588|e7442e144b67b371aec25627a8673b49
shot-back-home-settings.png|194064|86d2f6d1d7a9dc8c2d74050386573efe
shot-home.png|194588|e7442e144b67b371aec25627a8673b49
shot-picker-audio-post2.png|77586|344c624b2a66ff4979cd9936071e1227
shot-picker-audio-post3.png|141147|3a1bd75d3e05422518e1eba483feddc4
shot-picker-audio-search.png|187837|3faa7e962d7e5b4f0ef19c339653afca
shot-picker-audio.png|56146|d26a93927052c2c0c96da6556689a6a4
shot-picker-compressor-post2.png|77615|f07568e12a50d5c2a26708c434b36818
shot-picker-compressor-post3.png|140731|57776b791f275edc3530ae4cf5fe31c6
shot-picker-compressor-search.png|196603|a7656fb83937baa40e4c0b1e208becd9
shot-picker-compressor-whatsapp-post2.png|78133|9df780666a25ff3088b85b173c3d9eae
shot-picker-compressor-whatsapp-post3.png|142069|c96b7216a57754be96936582b939d3d8
shot-picker-compressor-whatsapp-search.png|196925|2cccda49af8484b681551c7d84baf755
shot-picker-compressor-whatsapp.png|56666|30c34dd504848391de3dd0cac7df19c4
shot-picker-compressor.png|55613|62ee338e9cb026d6b9b119c34ece2934
shot-picker-crop-post2.png|77129|3f2193291fe3be3b4544f9e7f0582587
shot-picker-crop-post3.png|141058|7d7e69510d1a3803b12f4832dbe061f5
shot-picker-crop-search.png|196775|a39383f0c87d03c0918455e7a46d7d15
shot-picker-crop.png|56242|92e79d202423be3d92bf4e33c3e14376
shot-picker-gif-post2.png|77738|9c5e063bf782fbce76610b5507404330
shot-picker-gif-post3.png|141172|52a0882c96db60fddde8ffe2babf6f75
shot-picker-gif-search.png|181457|84c0fa881e48c2cd78efd3746283af55
shot-picker-gif.png|55812|b002187a78d0a514ebb1e1ab9b925d61
shot-picker-images-post2.png|78212|49fcb02abc0f2d7da4fa67c70a73b7f9
shot-picker-images-post3.png|141909|c307f3ad3a5666b70a7e2e7588b0e33c
shot-picker-images-search.png|182349|b5557786aeb4e988b4aab47b4da59b82
shot-picker-images.png|56644|14fb946c6deb4e4654a19c880e4d9623
shot-picker-merger-post2.png|77937|0f08c51855cd526dd5f90528bb06200e
shot-picker-merger-post3.png|141411|9fd09b3dd3f01bb2e0f5b2d2674775bc
shot-picker-merger-search.png|182264|8f2b8595e9ef35e26bd2df0f94e05a57
shot-picker-merger.png|55825|ee09320c76bdeb54274a1a3e421c6889
shot-picker-rotate-post2.png|77481|62644bbb0851d553bbbf2d6199919c44
shot-picker-rotate-post3.png|140931|cb1aef71b5fb30b56061981e370acbbb
shot-picker-rotate-search.png|196695|fedbe6dbb1b61c87fa4954995ac97fcb
shot-picker-rotate.png|56245|d34e093099aa56548176bb869355dd67
shot-picker-speed-post2.png|77826|256b713b665a57dfd61f21c3532e6fe2
shot-picker-speed-post3.png|140963|af04eecf4cd260412991b8fbe5866333
shot-picker-speed-search.png|181403|85d0beba79fcbb6c7bcb2eea8b2625a0
shot-picker-speed.png|56399|4e8295da062f72d1769968a814a7e221
shot-picker-splitter-post2.png|76784|3c8e69584b8163f59c42c1fc6b71721b
shot-picker-splitter-post3.png|141058|b6991fa1ae53c5eddd7b04cdd1aedbbd
shot-picker-splitter-search.png|196487|0b09da033e8f0433a0a20d1fd2be9302
shot-picker-splitter.png|56164|e49931c627b8477f441f37766390f030
shot-picker-trimmer-post2.png|77535|928d815f48f084ee1460adbe56e93aa6
shot-picker-trimmer-post3.png|140301|5ce4ed678639faa5653a62fa2b996da9
shot-picker-trimmer-search.png|196711|92ed6d663c4bc0500efdcbc4c8336122
shot-picker-trimmer.png|56163|0c321e307d36189d216d87e3aad00010
shot-projects.png|79717|b4725f2b47a9c8f6da0d2f6018ad6d1a
shot-restart-home.png|196925|2cccda49af8484b681551c7d84baf755
shot-settings-bottom.png|96351|2e0acb086ce0d0fc25d8ddd0fdad8285
shot-settings.png|96351|2e0acb086ce0d0fc25d8ddd0fdad8285

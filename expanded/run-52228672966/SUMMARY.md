# Cutline expanded emulator coverage

- run_id: 52228672966
- date_utc: Mon Dec 28 05:32:46 UTC 2026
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
func-trimmer | PASS | exact trim 1s->4s dur=3.07 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-rotate | PASS | marker_ok=1 title_ok=1 title='Rotate & Flip' nodes=52 landed_choose=1 shot=shot-tool-rotate.png ui=ui-tool-rotate.xml
func-rotate | PASS | coded 320x240 rotation=-90 (displayed 240x320) dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-crop | PASS | marker_ok=1 title_ok=1 title='Crop & Resize' nodes=59 landed_choose=1 shot=shot-tool-crop.png ui=ui-tool-crop.xml
func-crop | PASS | dims 240x240 dur=5.02 elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-speed | PASS | marker_ok=1 title_ok=1 title='Speed Changer' nodes=54 landed_choose=1 shot=shot-tool-speed.png ui=ui-tool-speed.xml
func-speed | BLOCKED | speed probe never completed: range stayed 00:00.00 -> 00:00.00 and CTA disabled after 60s (see shot-func-speed-before.png)
tool-gif | PASS | marker_ok=1 title_ok=1 title='Video to GIF' nodes=60 landed_choose=1 shot=shot-tool-gif.png ui=ui-tool-gif.xml
func-gif | PASS | gif dims=320x240 dur=5.10 nb_frames=51 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-merger | PASS | marker_ok=1 title_ok=1 title='Merger' nodes=48 landed_choose=0 shot=shot-tool-merger.png ui=ui-tool-merger.xml
func-merger | PASS | merged dur=8.00 (order check lines in func-report) elapsed=14s files=1 input_unchanged=1 (see func-report.txt)
tool-audio | PASS | marker_ok=1 title_ok=1 title='Audio Extractor' nodes=51 landed_choose=1 shot=shot-tool-audio.png ui=ui-tool-audio.xml
func-audio | PASS | audio-only aac dur=5.02 elapsed=13s files=1 input_unchanged=1 (see func-report.txt)
tool-images | PASS | title_ok=1 marker_ok=0 title='Video to Images' nodes=43 landed_choose=1 shot=shot-tool-images.png ui=ui-tool-images.xml
func-images | FAIL | 10/10 images invalid or wrong dims elapsed=13s files=10 (see func-report.txt)
tool-compressor-whatsapp | PASS | marker_ok=1 title_ok=1 title='Compressor (WhatsApp preset)' nodes=29 landed_choose=1 shot=shot-tool-compressor-whatsapp.png ui=ui-tool-compressor-whatsapp.xml
func-compressor-whatsapp | NOT TESTED | slug not in stage A/B set (interactive/variant tools are stage B)
restart-home | PASS | relaunch after force-stop TotalTime: 2073 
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
generated_utc: Mon Dec 28 05:32:46 UTC 2026
logcat_lines: 34372
fatal_exception_hits: 0
anr_hits: 0
process_died_hits: 0
live_pid_missing_events:
verdict: PASS (no FATAL EXCEPTION / ANR / process-death hits for com.cutline.app in session logcat)

## PNG blank-screen analysis
shot-back-choose-audio.png | size=171272 | md5=d601c202 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor-whatsapp.png | size=170295 | md5=4c2c8574 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-compressor.png | size=163158 | md5=894f1c3f | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-back-choose-crop.png | size=182461 | md5=823464f2 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-gif.png | size=183023 | md5=23505b8f | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-images.png | size=170958 | md5=8290afcf | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-merger.png | size=184577 | md5=d0d36249 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-rotate.png | size=184027 | md5=147a04f8 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-speed.png | size=184088 | md5=2a914ae9 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-back-choose-splitter.png | size=175206 | md5=b7ef5ad9 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-back-choose-trimmer.png | size=177987 | md5=5e13e8fa | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-back-home-projects.png | size=192598 | md5=0102b75b | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-back-home-settings.png | size=192685 | md5=e3b34a64 | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-choose-audio.png | size=171235 | md5=ea831806 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor-whatsapp.png | size=170295 | md5=4c2c8574 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-compressor.png | size=163903 | md5=5bd2d28e | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-crop.png | size=180688 | md5=084eabdc | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-gif.png | size=182452 | md5=7c0e81b5 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-images.png | size=171552 | md5=bd2a240f | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-rotate.png | size=181601 | md5=5328c051 | unique_colors=- (size-heuristic) | nodes=52 texts=25 | verdict=OK
shot-choose-speed.png | size=183851 | md5=d6b724a4 | unique_colors=- (size-heuristic) | nodes=53 texts=25 | verdict=OK
shot-choose-splitter.png | size=160784 | md5=ee6a9757 | unique_colors=- (size-heuristic) | nodes=40 texts=17 | verdict=OK
shot-choose-trimmer.png | size=175955 | md5=c37e9a85 | unique_colors=- (size-heuristic) | nodes=51 texts=25 | verdict=OK
shot-func-audio-after.png | size=160498 | md5=9bc5ab8b | unique_colors=- (size-heuristic) | nodes=52 texts=19 | verdict=OK
shot-func-audio-before.png | size=158680 | md5=95277d64 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-compressor-after.png | size=210009 | md5=f246b9d3 | unique_colors=- (size-heuristic) | nodes=34 texts=13 | verdict=OK
shot-func-compressor-before.png | size=218705 | md5=4ea84ee7 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-crop-after.png | size=198313 | md5=b9ba3710 | unique_colors=- (size-heuristic) | nodes=58 texts=20 | verdict=OK
shot-func-crop-before.png | size=217486 | md5=2fb9c2f8 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-gif-after.png | size=189324 | md5=0fa589af | unique_colors=- (size-heuristic) | nodes=52 texts=15 | verdict=OK
shot-func-gif-before.png | size=189192 | md5=acac0377 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-images-after.png | size=205836 | md5=dbb7ae6a | unique_colors=- (size-heuristic) | nodes=39 texts=10 | verdict=OK
shot-func-images-before.png | size=200427 | md5=4ed6d1ab | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-merger-after.png | size=156097 | md5=14c35f31 | unique_colors=- (size-heuristic) | nodes=67 texts=29 | verdict=OK
shot-func-merger-before.png | size=184482 | md5=916232e7 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-rotate-after.png | size=171143 | md5=27e07927 | unique_colors=- (size-heuristic) | nodes=38 texts=10 | verdict=OK
shot-func-rotate-before.png | size=170057 | md5=06e937f2 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-speed-before.png | size=207543 | md5=566870aa | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-splitter-after.png | size=203589 | md5=71b2d4a9 | unique_colors=- (size-heuristic) | nodes=56 texts=18 | verdict=OK
shot-func-splitter-before.png | size=218721 | md5=b7280082 | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-func-trimmer-after.png | size=177524 | md5=89f9852c | unique_colors=- (size-heuristic) | nodes=54 texts=18 | verdict=OK
shot-func-trimmer-before.png | size=194890 | md5=8c9a066d | unique_colors=- (size-heuristic) | nodes=0 texts=0 | verdict=OK
shot-home.png | size=192598 | md5=0102b75b | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-picker-audio.png | size=601379 | md5=8fa3ebb4 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor-whatsapp.png | size=621012 | md5=319bead0 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-compressor.png | size=197573 | md5=8a4c1e2a | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-crop.png | size=583681 | md5=e3ed5875 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-gif.png | size=594985 | md5=83898407 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-images.png | size=601275 | md5=4fd68310 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-merger.png | size=595436 | md5=ecb7896d | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-rotate.png | size=539521 | md5=c0dfbc28 | unique_colors=- (size-heuristic) | nodes=91 texts=12 | verdict=OK
shot-picker-speed.png | size=594870 | md5=806fa932 | unique_colors=- (size-heuristic) | nodes=99 texts=13 | verdict=OK
shot-picker-splitter.png | size=196453 | md5=04a5de0b | unique_colors=- (size-heuristic) | nodes=51 texts=7 | verdict=OK
shot-picker-trimmer.png | size=502959 | md5=c8e489f1 | unique_colors=- (size-heuristic) | nodes=83 texts=11 | verdict=OK
shot-projects.png | size=80017 | md5=c36ef1d9 | unique_colors=- (size-heuristic) | nodes=18 texts=4 | verdict=OK
shot-restart-home.png | size=192997 | md5=1913cead | unique_colors=- (size-heuristic) | nodes=56 texts=27 | verdict=OK
shot-settings-bottom.png | size=97157 | md5=36b887d1 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-settings.png | size=97157 | md5=36b887d1 | unique_colors=- (size-heuristic) | nodes=23 texts=7 | verdict=OK
shot-tool-audio.png | size=158680 | md5=95277d64 | unique_colors=- (size-heuristic) | nodes=51 texts=23 | verdict=OK
shot-tool-compressor-whatsapp.png | size=195444 | md5=1824fc02 | unique_colors=- (size-heuristic) | nodes=29 texts=11 | verdict=OK
shot-tool-compressor.png | size=212775 | md5=0df0038c | unique_colors=- (size-heuristic) | nodes=46 texts=20 | verdict=OK
shot-tool-crop.png | size=219658 | md5=a4b54fac | unique_colors=- (size-heuristic) | nodes=59 texts=21 | verdict=OK
shot-tool-gif.png | size=189192 | md5=acac0377 | unique_colors=- (size-heuristic) | nodes=60 texts=20 | verdict=OK
shot-tool-images.png | size=198810 | md5=008d456d | unique_colors=- (size-heuristic) | nodes=43 texts=13 | verdict=OK
shot-tool-merger.png | size=159622 | md5=047741d4 | unique_colors=- (size-heuristic) | nodes=48 texts=22 | verdict=OK
shot-tool-rotate.png | size=221831 | md5=eb7ee252 | unique_colors=- (size-heuristic) | nodes=52 texts=18 | verdict=OK
shot-tool-speed.png | size=209623 | md5=094709a9 | unique_colors=- (size-heuristic) | nodes=54 texts=21 | verdict=OK
shot-tool-splitter.png | size=210678 | md5=da8fe7e3 | unique_colors=- (size-heuristic) | nodes=61 texts=22 | verdict=OK
shot-tool-trimmer.png | size=191452 | md5=8e11beee | unique_colors=- (size-heuristic) | nodes=64 texts=24 | verdict=OK

## Screenshot inventory (file|bytes|md5)
shot-back-choose-audio.png|171272|d601c202e11780caef243d983e57017d
shot-back-choose-compressor-whatsapp.png|170295|4c2c8574dfdfe1971ce93b9b4cbd37c5
shot-back-choose-compressor.png|163158|894f1c3f3342b0da78b458810c94819a
shot-back-choose-crop.png|182461|823464f2057f96d108f450f4bc1e6f65
shot-back-choose-gif.png|183023|23505b8f1b596d684f224ba964fd14b8
shot-back-choose-images.png|170958|8290afcf38e3a3476055bfb3908ae5f2
shot-back-choose-merger.png|184577|d0d36249e8a3d72044bfbf1148d15407
shot-back-choose-rotate.png|184027|147a04f890af3fd6e248d79ff507f7bd
shot-back-choose-speed.png|184088|2a914ae9ace851358ee353bfcd9b0acb
shot-back-choose-splitter.png|175206|b7ef5ad98546b260111fd96f3033a504
shot-back-choose-trimmer.png|177987|5e13e8fa44c368cfd22dee16e2fb0bff
shot-back-home-projects.png|192598|0102b75ba201be3a842369859ffdd770
shot-back-home-settings.png|192685|e3b34a64ae92a40d38186d6f8b2bce87
shot-choose-audio.png|171235|ea8318060220f577f829ff145a919831
shot-choose-compressor-whatsapp.png|170295|4c2c8574dfdfe1971ce93b9b4cbd37c5
shot-choose-compressor.png|163903|5bd2d28edfe5e1357abb383d2182c7e6
shot-choose-crop.png|180688|084eabdcb4d31cb0a5f95b9f9003de9a
shot-choose-gif.png|182452|7c0e81b5fc4b9af4554e24fbf833d2a9
shot-choose-images.png|171552|bd2a240fd23b732f24c34856691166f4
shot-choose-rotate.png|181601|5328c051dd4208cf83e3597bd1718009
shot-choose-speed.png|183851|d6b724a4974a211bdc4d1f81bd01b883
shot-choose-splitter.png|160784|ee6a9757b987cc9e425272e8d60e7420
shot-choose-trimmer.png|175955|c37e9a85f1f92fb8b0bdcf668ff2a20e
shot-func-audio-after.png|160498|9bc5ab8b48959db8fbafbfe9d2e47494
shot-func-audio-before.png|158680|95277d64e0b1654320076b051629941c
shot-func-compressor-after.png|210009|f246b9d3c87c883eaff6daff8d82993b
shot-func-compressor-before.png|218705|4ea84ee787bad0c1183b90bec5e53438
shot-func-crop-after.png|198313|b9ba3710ed6a8d6afed3717571250d47
shot-func-crop-before.png|217486|2fb9c2f815bbb7c7b6203d708ff92144
shot-func-gif-after.png|189324|0fa589af3ecaa495040e424f4f4c16ab
shot-func-gif-before.png|189192|acac037784fac78e5f9e81453596ee0f
shot-func-images-after.png|205836|dbb7ae6ad6b0893c3b3d4ca5be201b54
shot-func-images-before.png|200427|4ed6d1abd3cb6674da101ceb0eaf2595
shot-func-merger-after.png|156097|14c35f3185a708a28313ca3a821681be
shot-func-merger-before.png|184482|916232e73711eb43185fe43feeba379c
shot-func-rotate-after.png|171143|27e079275d6b1cd6ace7440186475298
shot-func-rotate-before.png|170057|06e937f2f488d17aa1f18a4bd75f554f
shot-func-speed-before.png|207543|566870aa838fb50f1bd50801f0d8137b
shot-func-splitter-after.png|203589|71b2d4a901e317ed3388465f31ed8c9d
shot-func-splitter-before.png|218721|b72800829a2cd07eb053f8edd661527b
shot-func-trimmer-after.png|177524|89f9852c9d20fcfd2f7a8d0bfdad844b
shot-func-trimmer-before.png|194890|8c9a066dc50246b4b012b7a1c56a512f
shot-home.png|192598|0102b75ba201be3a842369859ffdd770
shot-picker-audio.png|601379|8fa3ebb473e22cb20a38a294a37639eb
shot-picker-compressor-whatsapp.png|621012|319bead06b092fa163a70297f315aaba
shot-picker-compressor.png|197573|8a4c1e2a1290df69319acf03bbd0573c
shot-picker-crop.png|583681|e3ed58759b0b355c4474c19389cd8cf2
shot-picker-gif.png|594985|83898407a7288fad8ae3c42d6ede5066
shot-picker-images.png|601275|4fd68310e471a4d3dab9db34ea792ac6
shot-picker-merger.png|595436|ecb7896dedff238596462e2175eebac3
shot-picker-rotate.png|539521|c0dfbc2821097a62cd0e7c3952ec49cb
shot-picker-speed.png|594870|806fa9321d6c0224b9ed8fe1ef87d834
shot-picker-splitter.png|196453|04a5de0b2047ad679ad5d4c1e4c3bcb9
shot-picker-trimmer.png|502959|c8e489f1defb303defd24ad0429586e2
shot-projects.png|80017|c36ef1d93599f56ef06b6b09400f5498
shot-restart-home.png|192997|1913ceadd673e16fb05431418627334c
shot-settings-bottom.png|97157|36b887d162266510edd3d14d7eceec27
shot-settings.png|97157|36b887d162266510edd3d14d7eceec27
shot-tool-audio.png|158680|95277d64e0b1654320076b051629941c
shot-tool-compressor-whatsapp.png|195444|1824fc0206c74e8e2238c75484cb255b
shot-tool-compressor.png|212775|0df0038c37287458657a431afc3852f3
shot-tool-crop.png|219658|a4b54fac5565272a617ad1011b6efb0c
shot-tool-gif.png|189192|acac037784fac78e5f9e81453596ee0f
shot-tool-images.png|198810|008d456d177a81821b955bd9bdf62df3
shot-tool-merger.png|159622|047741d406f4ed20f78710393455dfa1
shot-tool-rotate.png|221831|eb7ee252440a441f061f3aad74cd43da
shot-tool-speed.png|209623|094709a998a66f49ad074c7f03935cde
shot-tool-splitter.png|210678|da8fe7e38a52e275a8e92b2135c3f968
shot-tool-trimmer.png|191452|8e11beee0526fef79a70972e27c60709

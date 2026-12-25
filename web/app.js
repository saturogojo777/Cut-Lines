/* Cutline web — Phase 0 shell + Phase 1 Splitter preview (local-only, zero uploads).
   Rules mirror core/SplitPlanner.kt: min clip 0.5s, max 10 clips, clamped marks. */

(function () {
  "use strict";

  var MIN_CLIP_MS = 500;
  var MAX_MARKS = 9;
  var THUMB_COUNT = 12;

  var reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var splash = document.getElementById("splash");
  var app = document.getElementById("app");
  var splitter = document.getElementById("splitter");

  function reveal() {
    splash.classList.add("gone");
    app.hidden = false;
    window.requestAnimationFrame(function () {
      app.classList.add("visible");
    });
    window.setTimeout(function () {
      splash.style.display = "none";
    }, reducedMotion ? 0 : 500);
  }

  if (reducedMotion) {
    reveal();
  } else {
    window.setTimeout(reveal, 400);
  }

  /* ---- Dark / Light toggle (persisted) ---- */
  var root = document.documentElement;
  var toggle = document.getElementById("themeToggle");

  function applyTheme(theme) {
    root.setAttribute("data-theme", theme);
    toggle.textContent = theme === "dark" ? "Light" : "Dark";
    toggle.setAttribute(
      "aria-label",
      theme === "dark" ? "Switch to light mode" : "Switch to dark mode"
    );
  }

  var stored = null;
  try {
    stored = window.localStorage.getItem("cutline-theme");
  } catch (e) {
    stored = null;
  }
  applyTheme(stored === "light" ? "light" : "dark");

  toggle.addEventListener("click", function () {
    var next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
    applyTheme(next);
    try {
      window.localStorage.setItem("cutline-theme", next);
    } catch (e) {
      /* storage unavailable — toggle still works for this visit */
    }
  });

  /* ---- Shared planning rules (mirror SplitPlanner.kt) ---- */
  function clampMarks(marks, bounds) {
    var seen = {};
    var out = [];
    marks.forEach(function (m) {
      var v = Math.max(0, Math.min(bounds, Math.round(m)));
      if (v > 0 && v < bounds && !seen[v]) {
        seen[v] = true;
        out.push(v);
      }
    });
    out.sort(function (a, b) { return a - b; });
    return out;
  }

  function plan(duration, marks) {
    if (!(duration > 0)) return { ok: false, reason: "Video duration is not available yet" };
    if (duration < MIN_CLIP_MS) return { ok: false, reason: "Video is too short to split" };
    var clean = clampMarks(marks, duration);
    if (clean.length > MAX_MARKS) {
      return { ok: false, reason: "Too many marks — maximum is 10 clips" };
    }
    var bounds = [0].concat(clean, [duration]);
    var clips = [];
    for (var i = 0; i < bounds.length - 1; i++) {
      var start = bounds[i];
      var end = bounds[i + 1];
      if (end - start < MIN_CLIP_MS) {
        return { ok: false, reason: "Clip " + (i + 1) + " is under 0.5s — move the marks apart" };
      }
      clips.push({ index: i, startMs: start, endMs: end });
    }
    return { ok: true, clips: clips, totalMs: duration };
  }

  function intervalMarks(duration, intervalMs) {
    if (!(intervalMs > 0) || !(duration > 0)) return [];
    var marks = [];
    for (var t = intervalMs; t <= duration - MIN_CLIP_MS && marks.length < MAX_MARKS; t += intervalMs) {
      marks.push(t);
    }
    return marks;
  }

  function equalPartsMarks(duration, parts) {
    if (parts < 2 || !(duration > 0)) return [];
    if (Math.floor(duration / parts) < MIN_CLIP_MS) return [];
    var marks = [];
    for (var k = 1; k < parts && marks.length < MAX_MARKS; k++) {
      var m = Math.floor((duration * k) / parts);
      if (m > 0 && m < duration && marks.indexOf(m) === -1) marks.push(m);
    }
    return marks;
  }

  function timecode(ms) {
    var total = Math.max(0, Math.round(ms));
    var minutes = Math.floor(total / 60000);
    var seconds = Math.floor((total % 60000) / 1000);
    var centis = Math.floor((total % 1000) / 10);
    function pad(n) { return (n < 10 ? "0" : "") + n; }
    return pad(minutes) + ":" + pad(seconds) + "." + pad(centis);
  }

  /* ---- Trim planning rules (mirror TrimPlanner.kt) ---- */
  function timecodeMs(ms) {
    var total = Math.max(0, Math.round(ms));
    var minutes = Math.floor(total / 60000);
    var seconds = Math.floor((total % 60000) / 1000);
    var millis = total % 1000;
    function pad2(n) { return (n < 10 ? "0" : "") + n; }
    function pad3(n) { return (n < 10 ? "00" : n < 100 ? "0" : "") + n; }
    return pad2(minutes) + ":" + pad2(seconds) + "." + pad3(millis);
  }

  function planTrim(duration, startMs, endMs) {
    if (!(duration > 0)) return { ok: false, reason: "Video duration is not available yet" };
    if (duration < MIN_CLIP_MS) return { ok: false, reason: "Video is too short to trim" };
    var start = Math.max(0, Math.min(duration, Math.round(startMs)));
    var end = Math.max(0, Math.min(duration, Math.round(endMs)));
    if (end <= start) return { ok: false, reason: "End must be after Start" };
    if (end - start < MIN_CLIP_MS) {
      return { ok: false, reason: "Selection is under 0.5s — widen the range" };
    }
    return { ok: true, startMs: start, endMs: end };
  }

  function moveStart(endMs, newStartMs) {
    var latest = Math.max(0, endMs - MIN_CLIP_MS);
    return Math.max(0, Math.min(latest, Math.round(newStartMs)));
  }

  function moveEnd(startMs, durationMs, newEndMs) {
    var earliest = Math.min(durationMs, startMs + MIN_CLIP_MS);
    var latest = Math.max(durationMs, earliest);
    return Math.max(earliest, Math.min(latest, Math.round(newEndMs)));
  }

  /* Parses MM:SS.mmm / HH:MM:SS.mmm / MM:SS / bare seconds. Returns ms or null. */
  function parseTimecode(text) {
    var cleaned = String(text || "").trim();
    if (!cleaned || cleaned.charAt(0) === "-") return null;
    var parts = cleaned.split(":");
    if (parts.length > 3) return null;
    var last = parts[parts.length - 1];
    var millis = 0;
    var sepIndex = -1;
    for (var s = 0; s < last.length; s++) {
      if (last.charAt(s) === "." || last.charAt(s) === ",") { sepIndex = s; break; }
    }
    if (sepIndex >= 0) {
      var frac = last.slice(sepIndex + 1);
      if (!frac || frac.length > 3 || !/^[0-9]+$/.test(frac)) return null;
      millis = parseInt((frac + "000").slice(0, 3), 10);
      last = last.slice(0, sepIndex);
      if (!last) return null;
    }
    var numbers = [];
    for (var i = 0; i < parts.length - 1; i++) numbers.push(parts[i]);
    numbers.push(last);
    for (var j = 0; j < numbers.length; j++) {
      if (!/^[0-9]+$/.test(numbers[j])) return null;
    }
    var values = numbers.map(function (n) { return parseInt(n, 10); });
    var totalSeconds;
    if (values.length === 1) {
      totalSeconds = values[0];
    } else if (values.length === 2) {
      if (values[1] > 59) return null;
      totalSeconds = values[0] * 60 + values[1];
    } else {
      if (values[1] > 59 || values[2] > 59) return null;
      totalSeconds = values[0] * 3600 + values[1] * 60 + values[2];
    }
    return totalSeconds * 1000 + millis;
  }

  /* ---- Placeholder panel (honest, never fake) ---- */
  var panel = document.getElementById("panel");
  var panelTitle = document.getElementById("panelTitle");
  var panelHeadline = document.getElementById("panelHeadline");
  var panelBody = document.getElementById("panelBody");
  var panelBack = document.getElementById("panelBack");

  function openPanel(title, headline, body) {
    panelTitle.textContent = title;
    panelHeadline.textContent = headline;
    panelBody.textContent = body;
    panel.hidden = false;
    window.requestAnimationFrame(function () {
      panel.classList.add("open");
    });
    panelBack.focus();
  }

  function closePanel() {
    panel.classList.remove("open");
    window.setTimeout(function () {
      panel.hidden = true;
    }, reducedMotion ? 0 : 420);
  }

  panelBack.addEventListener("click", closePanel);
  panel.addEventListener("click", function (event) {
    if (event.target === panel) closePanel();
  });
  document.addEventListener("keydown", function (event) {
    if (event.key === "Escape" && !panel.hidden) closePanel();
    if (event.key === "Escape" && !document.getElementById("trimmer").hidden) closeTrimmer();
    if (event.key === "Escape" && !document.getElementById("rotate").hidden) closeRotateFlip();
    if (event.key === "Escape" && !document.getElementById("splitter").hidden) closeSplitter();
    if (event.key === "Escape" && !document.getElementById("crop").hidden) closeCropResize();
    if (event.key === "Escape" && !document.getElementById("audio").hidden) closeAudioExtractor();
    if (event.key === "Escape" && !document.getElementById("merger").hidden) closeMerger();
    if (event.key === "Escape" && !document.getElementById("speed").hidden) closeSpeedChanger();
    if (event.key === "Escape" && !document.getElementById("frames").hidden) closeFrames();
    if (event.key === "Escape" && !document.getElementById("compressor").hidden) closeCompress();
    if (event.key === "Escape" && !document.getElementById("gif").hidden) closeGif();
    if (event.key === "Escape") setActiveNav("home");
  });

  /* ---- Video to GIF screen (Phase 10 — local preview twin) ---- */
  var gifSection = document.getElementById("gif");
  var gfBack = document.getElementById("gfBack");
  var gfVideo = document.getElementById("gfVideo");
  var gfEmpty = document.getElementById("gfEmpty");
  var gfPlay = document.getElementById("gfPlay");
  var gfScrub = document.getElementById("gfScrub");
  var gfTime = document.getElementById("gfTime");
  var gfSetStart = document.getElementById("gfSetStart");
  var gfSetEnd = document.getElementById("gfSetEnd");
  var gfReadout = document.getElementById("gfReadout");
  var gfRangeNote = document.getElementById("gfRangeNote");
  var gfFpsPills = document.querySelectorAll(".gf-fps-pill");
  var gfWidthPills = document.querySelectorAll(".gf-width-pill");
  var gfLoopInfinite = document.getElementById("gfLoopInfinite");
  var gfLoopOnce = document.getElementById("gfLoopOnce");
  var gfCta = document.getElementById("gfCta");
  var gfNote = document.getElementById("gfNote");

  var GF_MAX_SPAN_MS = 20 * 1000;

  var gf = {
    objectUrl: null, durationMs: 0, scrubbing: false,
    startMs: 0, endOverrideMs: null,
    fps: 10, width: 480, loop: "infinite"
  };

  /* Half-to-even rounding, matching the Android planner's roundToInt. */
  function gfRound(x) {
    var f = Math.floor(x);
    var d = x - f;
    if (d > 0.5) return f + 1;
    if (d < 0.5) return f;
    return f % 2 === 0 ? f : f + 1;
  }

  function gfEndMs() {
    return gf.endOverrideMs !== null ? gf.endOverrideMs : gf.durationMs;
  }

  function gfFrameCount() {
    var endMs = gfEndMs();
    if (gf.durationMs <= 0 || endMs <= gf.startMs) return 0;
    var count = 0;
    for (var k = 0; ; k++) {
      if (gf.startMs + gfRound((k * 1000) / gf.fps) >= endMs) break;
      count++;
    }
    return count;
  }

  function gfProblem() {
    if (gf.durationMs <= 0) return "";
    var endMs = gfEndMs();
    if (endMs <= gf.startMs) return "End must be after the start.";
    if (endMs - gf.startMs > GF_MAX_SPAN_MS) {
      return "Selection is longer than 20 seconds — trim it down.";
    }
    return "";
  }

  function gfApply() {
    gfFpsPills.forEach(function (pill) {
      pill.classList.toggle("selected",
        Number(pill.getAttribute("data-fps")) === gf.fps);
    });
    gfWidthPills.forEach(function (pill) {
      pill.classList.toggle("selected",
        Number(pill.getAttribute("data-width")) === gf.width);
    });
    gfLoopInfinite.classList.toggle("selected", gf.loop === "infinite");
    gfLoopOnce.classList.toggle("selected", gf.loop === "once");

    if (gf.durationMs > 0) {
      var endMs = gfEndMs();
      var spanSec = Math.max(0, endMs - gf.startMs) / 1000;
      var spanText = spanSec.toFixed(1).replace(/\.0$/, "");
      gfReadout.textContent =
        timecode(gf.startMs) + " → " + timecode(endMs) +
        " (" + spanText + " sec · " + gfFrameCount() + " frames)";
      var problem = gfProblem();
      gfRangeNote.hidden = !problem;
      if (problem) gfRangeNote.textContent = problem;
    }
    gfCta.disabled = !(gf.durationMs > 0 && gfProblem() === "" && gfFrameCount() > 0);
  }

  function openGif(file) {
    if (gf.objectUrl) URL.revokeObjectURL(gf.objectUrl);
    gf.objectUrl = URL.createObjectURL(file);
    gf.durationMs = 0;
    gf.startMs = 0;
    gf.endOverrideMs = null;
    gfNote.hidden = true;
    gfEmpty.hidden = true;
    gfCta.disabled = true;
    gfVideo.src = gf.objectUrl;
    app.hidden = true;
    gifSection.hidden = false;
    window.requestAnimationFrame(function () {
      gifSection.classList.add("open");
    });
    gfBack.focus();

    gfVideo.onloadedmetadata = function () {
      gf.durationMs = Math.round((gfVideo.duration || 0) * 1000);
      gfApply();
      var p = gfVideo.play();
      if (p && p.catch) p.catch(function () { /* autoplay may need a press */ });
    };
    gfVideo.onerror = function () {
      gfReadout.textContent = "Can't play this video in the browser";
    };
  }

  function closeGif() {
    gfVideo.pause();
    gifSection.classList.remove("open");
    window.setTimeout(function () {
      gifSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      gfEmpty.hidden = false;
      gfCta.disabled = true;
      gf.durationMs = 0;
      if (gf.objectUrl) {
        URL.revokeObjectURL(gf.objectUrl);
        gf.objectUrl = null;
        gfVideo.removeAttribute("src");
        gfVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeGif — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showGifWorkspace() {
    app.hidden = true;
    gifSection.hidden = false;
    gfEmpty.hidden = !!gf.objectUrl;
    window.requestAnimationFrame(function () {
      gifSection.classList.add("open");
      gfApply();
    });
    gfBack.focus();
  }

  gfPlay.addEventListener("click", function () {
    if (gfVideo.paused) {
      var p = gfVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else gfVideo.pause();
  });
  gfVideo.addEventListener("play", function () { gfPlay.classList.add("playing"); });
  gfVideo.addEventListener("pause", function () { gfPlay.classList.remove("playing"); });
  gfScrub.addEventListener("input", function () {
    gf.scrubbing = true;
    if (gf.durationMs > 0) {
      var ms = (Number(gfScrub.value) / 1000) * gf.durationMs;
      gfTime.textContent = timecode(ms) + " / " + timecode(gf.durationMs);
    }
  });
  gfScrub.addEventListener("change", function () {
    if (gf.durationMs > 0) gfVideo.currentTime = (Number(gfScrub.value) / 1000) * gf.durationMs;
    gf.scrubbing = false;
  });
  (function gfTickLoop() {
    window.requestAnimationFrame(function () {
      if (!gifSection.hidden && gf.durationMs > 0 && !gf.scrubbing) {
        var ms = gfVideo.currentTime * 1000;
        gfScrub.value = String(Math.round((ms / gf.durationMs) * 1000));
        gfTime.textContent = timecode(ms) + " / " + timecode(gf.durationMs);
      }
      gfTickLoop();
    });
  })();

  gfSetStart.addEventListener("click", function () {
    if (!(gf.durationMs > 0)) return;
    gf.startMs = Math.round((gfVideo.currentTime || 0) * 1000);
    gfApply();
  });
  gfSetEnd.addEventListener("click", function () {
    if (!(gf.durationMs > 0)) return;
    gf.endOverrideMs = Math.round((gfVideo.currentTime || 0) * 1000);
    gfApply();
  });
  gfFpsPills.forEach(function (pill) {
    pill.addEventListener("click", function () {
      gf.fps = Number(pill.getAttribute("data-fps")) || 10;
      gfApply();
    });
  });
  gfWidthPills.forEach(function (pill) {
    pill.addEventListener("click", function () {
      gf.width = Number(pill.getAttribute("data-width")) || 480;
      gfApply();
    });
  });
  gfLoopInfinite.addEventListener("click", function () { gf.loop = "infinite"; gfApply(); });
  gfLoopOnce.addEventListener("click", function () { gf.loop = "once"; gfApply(); });

  gfBack.addEventListener("click", closeGif);
  gfCta.addEventListener("click", function () {
    if (!(gf.durationMs > 0)) return;
    gfNote.hidden = false;
    gfNote.textContent =
      "GIF creation runs in the Android app — the clip is grabbed frame by " +
      "frame and encoded on your device. This site previews the plan locally " +
      "and never uploads your video.";
  });

  /* ---- Splitter screen (local <input type=file> preview, zero uploads) ---- */
  var video = document.getElementById("spVideo");
  var spRes = document.getElementById("spRes");
  var spPlay = document.getElementById("spPlay");
  var spScrub = document.getElementById("spScrub");
  var spTime = document.getElementById("spTime");
  var spPos = document.getElementById("spPos");
  var spSelected = document.getElementById("spSelected");
  var spHint = document.getElementById("spHint");
  var spThumbs = document.getElementById("spThumbs");
  var spMarks = document.getElementById("spMarks");
  var spStrip = document.getElementById("spStrip");
  var spCta = document.getElementById("spCta");
  var spExportNote = document.getElementById("spExportNote");
  var spBack = document.getElementById("spBack");
  var spEmpty = document.getElementById("spEmpty");

  var state = {
    bounds: 0,
    marks: [],
    objectUrl: null,
    scrubbing: false,
    hintTimer: 0,
    mode: "fast",
    splitBySize: false,
    budgetMb: 25,
    fileSize: 0
  };

  function showHint(text, isWarning) {
    spHint.hidden = false;
    spHint.textContent = text;
    spHint.classList.toggle("error", !!isWarning);
    window.clearTimeout(state.hintTimer);
    state.hintTimer = window.setTimeout(function () {
      spHint.hidden = true;
    }, 5000);
  }

  function currentPlan() {
    return plan(state.bounds, state.marks);
  }

  function sizePartCount() {
    if (!(state.fileSize > 0) || !(state.budgetMb > 0)) return 0;
    return Math.max(1, Math.ceil(state.fileSize / (state.budgetMb * 1000 * 1000)));
  }

  function refreshReadout() {
    if (state.splitBySize) {
      var parts = sizePartCount();
      spSelected.textContent = state.bounds > 0
        ? "≈" + parts + " parts · ≤" + state.budgetMb + " MB each"
        : "Reading video…";
      spCta.textContent = state.bounds > 0
        ? "Split Video (" + parts + " parts ≤" + state.budgetMb + " MB)"
        : "Reading video…";
      spCta.disabled = !(state.bounds > 0 && state.fileSize > 0);
      renderTicks();
      return;
    }
    var p = currentPlan();
    var count = p.ok ? p.clips.length : 0;
    spSelected.textContent =
      "Selected: " + timecode(p.ok ? p.totalMs : 0) + " · " + count + " Clips";
    spCta.textContent = state.bounds > 0 ? "Split Video (" + count + " Clips)" : "Reading video…";
    spCta.disabled = !p.ok;
    renderTicks();
  }

  function renderTicks() {
    var d = state.bounds;
    var ids = ["tick1", "tick2", "tick3"];
    var values = d > 0 ? [Math.floor(d / 3), Math.floor((d * 2) / 3), d] : [0, 0, 0];
    ids.forEach(function (id, i) {
      document.getElementById(id).textContent = timecode(values[i]);
    });
    document.getElementById("tick0").textContent = timecode(0);
  }

  function renderMarks() {
    spMarks.innerHTML = "";
    if (!(state.bounds > 0)) return;
    state.marks.forEach(function (mark, index) {
      var fraction = mark / state.bounds;
      var line = document.createElement("div");
      line.className = "mark-line";
      line.style.left = (fraction * 100) + "%";
      spMarks.appendChild(line);

      var handle = document.createElement("button");
      handle.type = "button";
      handle.className = "mark-handle";
      handle.setAttribute("aria-label", "Split mark " + (index + 1));
      handle.style.left = (fraction * 100) + "%";
      handle.innerHTML =
        '<svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true">' +
        '<circle cx="4" cy="12.5" r="2.2" fill="none" stroke="#0A0A0A" stroke-width="1.2"/>' +
        '<circle cx="12" cy="12.5" r="2.2" fill="none" stroke="#0A0A0A" stroke-width="1.2"/>' +
        '<line x1="5" y1="10.5" x2="13" y2="2.5" stroke="#0A0A0A" stroke-width="1.2"/>' +
        '<line x1="11" y1="10.5" x2="3" y2="2.5" stroke="#0A0A0A" stroke-width="1.2"/>' +
        "</svg>";
      attachMarkDrag(handle, index);
      spMarks.appendChild(handle);
    });
    refreshReadout();
  }

  function attachMarkDrag(handle, index) {
    var dragging = false;
    handle.addEventListener("pointerdown", function (event) {
      dragging = true;
      handle.setPointerCapture(event.pointerId);
      event.preventDefault();
      event.stopPropagation();
    });
    handle.addEventListener("pointermove", function (event) {
      if (!dragging) return;
      var rect = spStrip.getBoundingClientRect();
      var fraction = (event.clientX - rect.left) / rect.width;
      var target = Math.round(fraction * state.bounds);
      var prev = index > 0 ? state.marks[index - 1] : 0;
      var next = index < state.marks.length - 1 ? state.marks[index + 1] : state.bounds;
      var lower = prev + MIN_CLIP_MS;
      var upper = next - MIN_CLIP_MS;
      if (lower <= upper) {
        state.marks[index] = Math.max(lower, Math.min(upper, target));
        renderMarks();
      }
    });
    function stop(event) {
      if (!dragging) return;
      dragging = false;
      try { handle.releasePointerCapture(event.pointerId); } catch (e) { /* released */ }
    }
    handle.addEventListener("pointerup", stop);
    handle.addEventListener("pointercancel", stop);
  }

  function applyMarks(newMarks) {
    if (newMarks.length === 0) {
      state.marks = [];
      showHint("No valid marks — the video is too short for that preset", true);
    } else {
      state.marks = newMarks.slice();
      spHint.hidden = true;
    }
    renderMarks();
  }

  function addSplit() {
    if (!(state.bounds > 0)) return;
    if (state.marks.length >= MAX_MARKS) {
      showHint("Maximum is 10 clips", true);
      return;
    }
    var at = Math.round(video.currentTime * 1000);
    if (at <= 0 || at >= state.bounds) {
      showHint("Move the playhead inside the video first", true);
      return;
    }
    for (var i = 0; i < state.marks.length; i++) {
      if (Math.abs(state.marks[i] - at) < MIN_CLIP_MS) {
        showHint("Too close to an existing mark — minimum gap is 0.5s", true);
        return;
      }
    }
    state.marks.push(at);
    state.marks.sort(function (a, b) { return a - b; });
    spHint.hidden = true;
    renderMarks();
  }

  function openSplitter(file) {
    if (state.objectUrl) URL.revokeObjectURL(state.objectUrl);
    state.objectUrl = URL.createObjectURL(file);
    state.marks = [];
    state.bounds = 0;
    state.fileSize = file.size || 0;
    spExportNote.hidden = true;
    spHint.hidden = true;
    spEmpty.hidden = true;
    video.src = state.objectUrl;
    app.hidden = true;
    splitter.hidden = false;
    window.requestAnimationFrame(function () {
      splitter.classList.add("open");
    });
    spBack.focus();

    video.onloadedmetadata = function () {
      state.bounds = Math.round(video.duration * 1000);
      if (video.videoHeight > 0) {
        spRes.hidden = false;
        spRes.textContent = video.videoHeight + "p";
      }
      renderTicks();
      refreshReadout();
      if (state.splitBySize) refreshSizeNote();
      renderMarks();
      generateThumbnails();
    };
    video.onerror = function () {
      showHint("Can't play this video in the browser", true);
    };
  }

  function closeSplitter() {
    video.pause();
    splitter.classList.remove("open");
    window.setTimeout(function () {
      splitter.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      spEmpty.hidden = false;
      if (state.objectUrl) {
        URL.revokeObjectURL(state.objectUrl);
        state.objectUrl = null;
        video.removeAttribute("src");
        video.load();
      }
    }, reducedMotion ? 0 : 300);
  }

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showSplitterWorkspace() {
    app.hidden = true;
    splitter.hidden = false;
    spEmpty.hidden = !!state.objectUrl;
    window.requestAnimationFrame(function () {
      splitter.classList.add("open");
      refreshReadout();
    });
    spBack.focus();
  }

  function generateThumbnails() {
    spThumbs.innerHTML = "";
    var duration = video.duration;
    if (!(duration > 0)) return;
    var index = 0;

    function grab() {
      if (index >= THUMB_COUNT) return;
      video.currentTime = Math.min(duration - 0.05, (duration * index) / THUMB_COUNT);
    }

    video.onseeked = function () {
      if (state.bounds <= 0) return;
      try {
        var canvas = document.createElement("canvas");
        canvas.width = 160;
        canvas.height = 90;
        var ctx = canvas.getContext("2d");
        ctx.drawImage(video, 0, 0, 160, 90);
        var img = document.createElement("img");
        img.src = canvas.toDataURL("image/jpeg", 0.7);
        img.alt = "";
        spThumbs.appendChild(img);
      } catch (e) {
        /* tainted or unsupported frame — cell stays empty */
      }
      index += 1;
      if (index < THUMB_COUNT) {
        grab();
      } else {
        video.currentTime = 0;
        video.onseeked = null;
      }
    };
    grab();
  }

  /* transport */
  spPlay.addEventListener("click", function () {
    if (video.paused) {
      var p = video.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else video.pause();
  });

  video.addEventListener("play", function () { spPlay.classList.add("playing"); });
  video.addEventListener("pause", function () { spPlay.classList.remove("playing"); });

  spScrub.addEventListener("input", function () {
    state.scrubbing = true;
    if (state.bounds > 0) {
      var ms = (Number(spScrub.value) / 1000) * state.bounds;
      spPos.textContent = timecode(ms);
      spTime.textContent = timecode(ms) + " / " + timecode(state.bounds);
    }
  });
  spScrub.addEventListener("change", function () {
    if (state.bounds > 0) {
      video.currentTime = (Number(spScrub.value) / 1000) * state.bounds;
    }
    state.scrubbing = false;
  });

  (function tickLoop() {
    window.requestAnimationFrame(function () {
      if (!splitter.hidden && state.bounds > 0 && !state.scrubbing) {
        var ms = video.currentTime * 1000;
        spScrub.value = String(Math.round((ms / state.bounds) * 1000));
        spPos.textContent = timecode(ms);
        spTime.textContent = timecode(ms) + " / " + timecode(state.bounds);
      }
      tickLoop();
    });
  })();

  /* filmstrip tap-to-seek */
  spStrip.addEventListener("pointerdown", function (event) {
    if (event.target.closest(".mark-handle")) return;
    var rect = spStrip.getBoundingClientRect();
    var fraction = (event.clientX - rect.left) / rect.width;
    if (state.bounds > 0) video.currentTime = (fraction * state.bounds) / 1000;
  });

  /* toggle + quick marks + actions */
  var spFastBtn = document.getElementById("spFast");
  var spExactBtn = document.getElementById("spExact");
  function setSplitterMode(mode) {
    if (mode === "exact" && state.splitBySize) {
      showHint("By Size uses Fast stream-copy — no re-encode.", false);
      return;
    }
    state.mode = mode;
    spFastBtn.classList.toggle("selected", mode === "fast");
    spExactBtn.classList.toggle("selected", mode === "exact");
    if (mode === "exact") {
      showHint("Exact re-encodes every clip — slower, but cuts land on the exact frame.", false);
    } else {
      spHint.hidden = true;
    }
  }
  spFastBtn.addEventListener("click", function () { setSplitterMode("fast"); });
  spExactBtn.addEventListener("click", function () { setSplitterMode("exact"); });

  /* ---- By Marks / By Size (Phase 5) ---- */
  var spByMarksBtn = document.getElementById("spByMarks");
  var spBySizeBtn = document.getElementById("spBySize");
  var spSizeBlock = document.getElementById("spSizeBlock");
  var spQuickMarks = document.getElementById("spQuickMarks");
  var spActions = document.getElementById("spActions");
  var spSizeNote = document.getElementById("spSizeNote");
  var spCustomMb = document.getElementById("spCustomMb");
  function refreshSizeNote() {
    var parts = sizePartCount();
    spSizeNote.hidden = false;
    spSizeNote.textContent = state.fileSize > 0
      ? "≈" + parts + " parts of ≤" + state.budgetMb + " MB — in the app, cuts land " +
        "only on keyframes. 16 MB parts fit WhatsApp's limit."
      : "Pick a video to estimate part sizes.";
  }
  function setSplitBySize(on) {
    state.splitBySize = on;
    spByMarksBtn.classList.toggle("selected", !on);
    spBySizeBtn.classList.toggle("selected", on);
    spSizeBlock.hidden = !on;
    spQuickMarks.hidden = on;
    spStrip.hidden = on;
    if (spActions) spActions.hidden = on;
    if (on) {
      if (state.mode === "exact") setSplitterMode("fast");
      refreshSizeNote();
    } else {
      spSizeNote.hidden = true;
      spHint.hidden = true;
    }
    refreshReadout();
  }
  spByMarksBtn.addEventListener("click", function () { setSplitBySize(false); });
  spBySizeBtn.addEventListener("click", function () { setSplitBySize(true); });
  document.querySelectorAll(".size-pill").forEach(function (button) {
    button.addEventListener("click", function () {
      var val = button.getAttribute("data-mb");
      document.querySelectorAll(".size-pill").forEach(function (b) {
        b.classList.toggle("selected", b === button);
      });
      if (val === "custom") {
        spCustomMb.hidden = false;
        var custom = parseInt(spCustomMb.value, 10);
        if (custom > 0) state.budgetMb = custom;
      } else {
        spCustomMb.hidden = true;
        state.budgetMb = Number(val);
      }
      refreshSizeNote();
      refreshReadout();
    });
  });
  spCustomMb.addEventListener("input", function () {
    var custom = parseInt(spCustomMb.value, 10);
    if (custom > 0) {
      state.budgetMb = custom;
      refreshSizeNote();
      refreshReadout();
    }
  });

  document.querySelectorAll(".quick-pill[data-interval]").forEach(function (button) {
    button.addEventListener("click", function () {
      var seconds = Number(button.getAttribute("data-interval"));
      applyMarks(intervalMarks(state.bounds, seconds * 1000));
    });
  });
  document.getElementById("qmCustom").addEventListener("click", function () {
    var answer = window.prompt("Seconds between marks", "30");
    if (answer === null) return;
    var seconds = parseInt(answer.replace(/[^0-9]/g, ""), 10);
    if (!seconds) { showHint("Enter a number of seconds", true); return; }
    applyMarks(intervalMarks(state.bounds, seconds * 1000));
  });
  document.getElementById("qmParts").addEventListener("click", function () {
    var answer = window.prompt("Number of clips", "4");
    if (answer === null) return;
    var parts = parseInt(answer.replace(/[^0-9]/g, ""), 10);
    if (!parts) { showHint("Enter a number of clips", true); return; }
    var marks = equalPartsMarks(state.bounds, parts);
    if (marks.length === 0 && parts >= 2) {
      showHint("No valid marks — the video is too short for that many parts", true);
      return;
    }
    applyMarks(marks);
  });

  document.getElementById("spAdd").addEventListener("click", addSplit);
  document.getElementById("spClear").addEventListener("click", function () {
    state.marks = [];
    spHint.hidden = true;
    renderMarks();
  });
  spBack.addEventListener("click", closeSplitter);

  spCta.addEventListener("click", function () {
    if (state.splitBySize) {
      spExportNote.hidden = false;
      spExportNote.textContent =
        "Size splitting runs in the Android app — parts of about " + state.budgetMb +
        " MB, cut at keyframes with no re-encode, plus an Open Folder button when done. " +
        "This site previews locally and never uploads your video.";
      return;
    }
    var p = currentPlan();
    if (!p.ok) { showHint(p.reason, true); return; }
    spExportNote.hidden = false;
    spExportNote.textContent = state.mode === "exact"
      ? "Exact export runs in the Android app — frame-accurate re-encode. This site previews locally and never uploads your video."
      : "Fast export runs in the Android app — stream copy, no re-encode. This site previews locally and never uploads your video.";
  });

  /* ---- Trimmer screen (Phase 2 — local preview twin of TrimmerScreen.kt) ---- */
  var trimmer = document.getElementById("trimmer");
  var tmVideo = document.getElementById("tmVideo");
  var tmRes = document.getElementById("tmRes");
  var tmPlay = document.getElementById("tmPlay");
  var tmScrub = document.getElementById("tmScrub");
  var tmTime = document.getElementById("tmTime");
  var tmPos = document.getElementById("tmPos");
  var tmDur = document.getElementById("tmDur");
  var tmThumbs = document.getElementById("tmThumbs");
  var tmStrip = document.getElementById("tmStrip");
  var tmDimL = document.getElementById("tmDimL");
  var tmDimR = document.getElementById("tmDimR");
  var tmHandleStart = document.getElementById("tmHandleStart");
  var tmHandleEnd = document.getElementById("tmHandleEnd");
  var tmStartText = document.getElementById("tmStartText");
  var tmEndText = document.getElementById("tmEndText");
  var tmHint = document.getElementById("tmHint");
  var tmModeNote = document.getElementById("tmModeNote");
  var tmCta = document.getElementById("tmCta");
  var tmNote = document.getElementById("tmNote");
  var tmBack = document.getElementById("tmBack");
  var tmEmpty = document.getElementById("tmEmpty");
  var tmFastBtn = document.getElementById("tmFast");
  var tmExactBtn = document.getElementById("tmExact");

  var FRAME_MS = 33; /* ~30fps fallback, mirrors TrimPlanner.DEFAULT_FPS */

  var tm = {
    bounds: 0,
    start: 0,
    end: 0,
    objectUrl: null,
    scrubbing: false,
    hintTimer: 0,
    mode: "fast"
  };

  function showTmHint(text, isWarning) {
    tmHint.hidden = false;
    tmHint.textContent = text;
    tmHint.classList.toggle("error", !!isWarning);
    window.clearTimeout(tm.hintTimer);
    tm.hintTimer = window.setTimeout(function () { tmHint.hidden = true; }, 5000);
  }

  function tmPlan() {
    return planTrim(tm.bounds, tm.start, tm.end);
  }

  function tmRenderTicks() {
    var d = tm.bounds;
    var values = d > 0 ? [0, Math.floor(d / 3), Math.floor((d * 2) / 3), d] : [0, 0, 0, 0];
    ["tmTick0", "tmTick1", "tmTick2", "tmTick3"].forEach(function (id, i) {
      document.getElementById(id).textContent = timecodeMs(values[i]);
    });
  }

  function tmRender() {
    if (tm.bounds > 0) {
      var sf = (tm.start / tm.bounds) * 100;
      var ef = (tm.end / tm.bounds) * 100;
      tmHandleStart.style.left = sf + "%";
      tmHandleEnd.style.left = ef + "%";
      tmDimL.style.width = sf + "%";
      tmDimR.style.left = ef + "%";
      tmDimR.style.width = (100 - ef) + "%";
    }
    tmStartText.value = timecodeMs(tm.start);
    tmEndText.value = timecodeMs(tm.end);
    var p = tmPlan();
    tmDur.textContent = p.ok
      ? "Clip " + timecodeMs(p.endMs - p.startMs) + " of " + timecodeMs(tm.bounds)
      : "Clip 00:00.000";
    tmCta.textContent = tm.bounds > 0 ? "Trim Video" : "Reading video…";
    tmCta.disabled = !p.ok;
    tmRenderTicks();
  }

  function tmSeek(ms) {
    if (tm.bounds > 0) {
      tmVideo.currentTime = Math.max(0, Math.min(tm.bounds, ms)) / 1000;
    }
  }

  function attachTrimDrag(handle, isStart) {
    var dragging = false;
    handle.addEventListener("pointerdown", function (event) {
      dragging = true;
      try { handle.setPointerCapture(event.pointerId); } catch (e) { /* noop */ }
      event.preventDefault();
      event.stopPropagation();
    });
    handle.addEventListener("pointermove", function (event) {
      if (!dragging || !(tm.bounds > 0)) return;
      var rect = tmStrip.getBoundingClientRect();
      var target = Math.round(((event.clientX - rect.left) / rect.width) * tm.bounds);
      if (isStart) {
        tm.start = moveStart(tm.end, target);
      } else {
        tm.end = moveEnd(tm.start, tm.bounds, target);
      }
      tmRender();
    });
    function stop(event) {
      if (!dragging) return;
      dragging = false;
      try { handle.releasePointerCapture(event.pointerId); } catch (e) { /* released */ }
      tmSeek(isStart ? tm.start : tm.end);
    }
    handle.addEventListener("pointerup", stop);
    handle.addEventListener("pointercancel", stop);
  }
  attachTrimDrag(tmHandleStart, true);
  attachTrimDrag(tmHandleEnd, false);

  tmStrip.addEventListener("pointerdown", function (event) {
    if (event.target.closest(".tm-handle")) return;
    var rect = tmStrip.getBoundingClientRect();
    var fraction = (event.clientX - rect.left) / rect.width;
    if (tm.bounds > 0) tmSeek(fraction * tm.bounds);
  });

  tmStartText.addEventListener("change", function () {
    var parsed = parseTimecode(tmStartText.value);
    if (parsed === null) {
      showTmHint("Start: use MM:SS.mmm", true);
      tmStartText.value = timecodeMs(tm.start);
      return;
    }
    tm.start = moveStart(tm.end, parsed);
    tmRender();
    tmSeek(tm.start);
  });
  tmEndText.addEventListener("change", function () {
    var parsed = parseTimecode(tmEndText.value);
    if (parsed === null) {
      showTmHint("End: use MM:SS.mmm", true);
      tmEndText.value = timecodeMs(tm.end);
      return;
    }
    tm.end = moveEnd(tm.start, tm.bounds, parsed);
    tmRender();
    tmSeek(tm.end);
  });

  document.getElementById("tmStartMinus").addEventListener("click", function () {
    tm.start = moveStart(tm.end, tm.start - FRAME_MS);
    tmRender(); tmSeek(tm.start);
  });
  document.getElementById("tmStartPlus").addEventListener("click", function () {
    tm.start = moveStart(tm.end, tm.start + FRAME_MS);
    tmRender(); tmSeek(tm.start);
  });
  document.getElementById("tmEndMinus").addEventListener("click", function () {
    tm.end = moveEnd(tm.start, tm.bounds, tm.end - FRAME_MS);
    tmRender(); tmSeek(tm.end);
  });
  document.getElementById("tmEndPlus").addEventListener("click", function () {
    tm.end = moveEnd(tm.start, tm.bounds, tm.end + FRAME_MS);
    tmRender(); tmSeek(tm.end);
  });

  function setTrimmerMode(mode) {
    tm.mode = mode;
    tmFastBtn.classList.toggle("selected", mode === "fast");
    tmExactBtn.classList.toggle("selected", mode === "exact");
    if (mode === "exact") {
      tmModeNote.hidden = false;
      tmModeNote.textContent =
        "Exact re-encodes the clip — slower, but cuts on the exact frame you picked.";
    } else {
      tmModeNote.hidden = true;
    }
  }
  tmFastBtn.addEventListener("click", function () { setTrimmerMode("fast"); });
  tmExactBtn.addEventListener("click", function () { setTrimmerMode("exact"); });

  function openTrimmer(file) {
    if (tm.objectUrl) URL.revokeObjectURL(tm.objectUrl);
    tm.objectUrl = URL.createObjectURL(file);
    tm.bounds = 0;
    tm.start = 0;
    tm.end = 0;
    tmNote.hidden = true;
    tmHint.hidden = true;
    tmEmpty.hidden = true;
    tmVideo.src = tm.objectUrl;
    app.hidden = true;
    trimmer.hidden = false;
    window.requestAnimationFrame(function () {
      trimmer.classList.add("open");
    });
    tmBack.focus();

    tmVideo.onloadedmetadata = function () {
      tm.bounds = Math.round(tmVideo.duration * 1000);
      tm.start = 0;
      tm.end = tm.bounds;
      if (tmVideo.videoHeight > 0) {
        tmRes.hidden = false;
        tmRes.textContent = tmVideo.videoHeight + "p";
      } else {
        tmRes.hidden = true;
      }
      tmRender();
      generateTmThumbnails();
    };
    tmVideo.onerror = function () {
      showTmHint("Can't play this video in the browser", true);
    };
  }

  function closeTrimmer() {
    tmVideo.pause();
    trimmer.classList.remove("open");
    window.setTimeout(function () {
      trimmer.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      tmEmpty.hidden = false;
      if (tm.objectUrl) {
        URL.revokeObjectURL(tm.objectUrl);
        tm.objectUrl = null;
        tmVideo.removeAttribute("src");
        tmVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeTrimmer — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showTrimmerWorkspace() {
    app.hidden = true;
    trimmer.hidden = false;
    tmEmpty.hidden = !!tm.objectUrl;
    window.requestAnimationFrame(function () {
      trimmer.classList.add("open");
      tmRender();
    });
    tmBack.focus();
  }

  function generateTmThumbnails() {
    tmThumbs.innerHTML = "";
    var duration = tmVideo.duration;
    if (!(duration > 0)) return;
    var index = 0;

    function grab() {
      if (index >= THUMB_COUNT) {
        tmVideo.currentTime = 0;
        return;
      }
      tmVideo.currentTime = Math.min(duration - 0.05, (duration * index) / THUMB_COUNT);
    }
    tmVideo.onseeked = function () {
      var canvas = document.createElement("canvas");
      canvas.width = 160;
      canvas.height = 90;
      var ctx = canvas.getContext("2d");
      try {
        ctx.drawImage(tmVideo, 0, 0, 160, 90);
        var img = document.createElement("img");
        img.src = canvas.toDataURL("image/jpeg", 0.7);
        img.alt = "";
        tmThumbs.appendChild(img);
      } catch (e) { /* tainted canvas — skip thumb */ }
      index++;
      grab();
    };
    grab();
  }

  tmPlay.addEventListener("click", function () {
    if (tmVideo.paused) {
      var p = tmVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else tmVideo.pause();
  });
  tmVideo.addEventListener("play", function () { tmPlay.classList.add("playing"); });
  tmVideo.addEventListener("pause", function () { tmPlay.classList.remove("playing"); });

  tmScrub.addEventListener("input", function () {
    tm.scrubbing = true;
    if (tm.bounds > 0) {
      var ms = (Number(tmScrub.value) / 1000) * tm.bounds;
      tmPos.textContent = timecodeMs(ms);
      tmTime.textContent = timecodeMs(ms) + " / " + timecodeMs(tm.bounds);
    }
  });
  tmScrub.addEventListener("change", function () {
    if (tm.bounds > 0) {
      tmVideo.currentTime = (Number(tmScrub.value) / 1000) * tm.bounds;
    }
    tm.scrubbing = false;
  });

  (function tmTickLoop() {
    window.requestAnimationFrame(function () {
      if (!trimmer.hidden && tm.bounds > 0 && !tm.scrubbing) {
        var ms = tmVideo.currentTime * 1000;
        tmScrub.value = String(Math.round((ms / tm.bounds) * 1000));
        tmPos.textContent = timecodeMs(ms);
        tmTime.textContent = timecodeMs(ms) + " / " + timecodeMs(tm.bounds);
      }
      tmTickLoop();
    });
  })();

  tmBack.addEventListener("click", closeTrimmer);

  tmCta.addEventListener("click", function () {
    var p = tmPlan();
    if (!p.ok) { showTmHint(p.reason, true); return; }
    tmNote.hidden = false;
    tmNote.textContent = tm.mode === "exact"
      ? "Exact export runs in the Android app — frame-accurate re-encode. This site previews locally and never uploads your video."
      : "Fast export runs in the Android app — stream copy, no re-encode. This site previews locally and never uploads your video.";
  });

  /* ---- Rotate & Flip screen (Phase 3 — local preview twin of RotateFlipScreen.kt).
     Canonical order mirrors core RotatePlanner: flip (scale) first, rotate second.
     CSS rotate() is clockwise-positive, matching the UI's clockwise quarters. ---- */
  var rotateSection = document.getElementById("rotate");
  var cropSection = document.getElementById("crop");
  var rfStage = document.getElementById("rfStage");
  var rfVideo = document.getElementById("rfVideo");
  var rfRes = document.getElementById("rfRes");
  var rfPlay = document.getElementById("rfPlay");
  var rfScrub = document.getElementById("rfScrub");
  var rfTime = document.getElementById("rfTime");
  var rfHint = document.getElementById("rfHint");
  var rfDims = document.getElementById("rfDims");
  var rfCta = document.getElementById("rfCta");
  var rfNote = document.getElementById("rfNote");
  var rfBack = document.getElementById("rfBack");
  var rfEmpty = document.getElementById("rfEmpty");
  var rfFlipHBtn = document.getElementById("rfFlipH");
  var rfFlipVBtn = document.getElementById("rfFlipV");
  var rfResetBtn = document.getElementById("rfReset");
  var rfRotBtns = document.querySelectorAll(".rf-rot-btn");

  var rf = {
    quarters: 0,
    flipH: false,
    flipV: false,
    inW: 0,
    inH: 0,
    bounds: 0,
    objectUrl: null,
    scrubbing: false
  };

  function rfEvenFloor(v) { return Math.max(2, v - (v % 2)); }

  function rfEffective(inW, inH, quarters) {
    var odd = quarters % 2 === 1;
    return {
      width: rfEvenFloor(odd ? inH : inW),
      height: rfEvenFloor(odd ? inW : inH)
    };
  }

  function rfDescribe(quarters, flipH, flipV) {
    if (quarters === 0 && !flipH && !flipV) return "Original orientation";
    var parts = [];
    if (quarters !== 0) parts.push((quarters * 90) + "° CW");
    if (flipH) parts.push("Flip H");
    if (flipV) parts.push("Flip V");
    return parts.join(" · ");
  }

  function rfRound4(v) { return Math.round(v * 10000) / 10000; }

  function rfRender() {
    var ready = rf.inW > 0 && rf.inH > 0;
    var eff = ready ? rfEffective(rf.inW, rf.inH, rf.quarters) : null;

    rfRotBtns.forEach(function (button) {
      var q = Number(button.getAttribute("data-quarters"));
      button.classList.toggle("selected", q === rf.quarters);
    });
    rfFlipHBtn.classList.toggle("selected", rf.flipH);
    rfFlipHBtn.setAttribute("aria-pressed", rf.flipH ? "true" : "false");
    rfFlipVBtn.classList.toggle("selected", rf.flipV);
    rfFlipVBtn.setAttribute("aria-pressed", rf.flipV ? "true" : "false");
    rfResetBtn.disabled = rf.quarters === 0 && !rf.flipH && !rf.flipV;

    if (eff) {
      rfStage.style.aspectRatio = eff.width + " / " + eff.height;
    }

    /* Odd turns rotate the element box; compensate so the rotated content
       still fills the stage (contain math against the actual stage box). */
    var k = 1;
    if (ready && rf.quarters % 2 === 1) {
      var stageW = rfStage.clientWidth || 1;
      var stageH = rfStage.clientHeight || 1;
      k = Math.max(stageH / stageW, rf.inH / rf.inW);
    }
    var sx = (rf.flipH ? -1 : 1) * k;
    var sy = (rf.flipV ? -1 : 1) * k;
    rfVideo.style.transform =
      "rotate(" + (rf.quarters * 90) + "deg) scale(" + rfRound4(sx) + ", " + rfRound4(sy) + ")";

    rfDims.textContent = ready
      ? "Input " + rf.inW + "×" + rf.inH + " → Output " + eff.width + "×" + eff.height +
        " · " + rfDescribe(rf.quarters, rf.flipH, rf.flipV)
      : "";
    rfCta.textContent = ready ? "Save Corrected Copy" : "Reading video…";
    rfCta.disabled = !ready;
  }

  function openRotateFlip(file) {
    if (rf.objectUrl) URL.revokeObjectURL(rf.objectUrl);
    rf.objectUrl = URL.createObjectURL(file);
    rf.quarters = 0;
    rf.flipH = false;
    rf.flipV = false;
    rf.inW = 0;
    rf.inH = 0;
    rf.bounds = 0;
    rf.scrubbing = false;
    rfNote.hidden = true;
    rfHint.hidden = true;
    rfEmpty.hidden = true;
    rfScrub.value = "0";
    rfTime.textContent = "00:00.000 / 00:00.000";
    rfStage.style.aspectRatio = "";
    rfVideo.style.transform = "";
    rfVideo.src = rf.objectUrl;
    app.hidden = true;
    rotateSection.hidden = false;
    window.requestAnimationFrame(function () {
      rotateSection.classList.add("open");
      rfRender();
    });
    rfBack.focus();

    rfVideo.onloadedmetadata = function () {
      rf.bounds = Math.round(rfVideo.duration * 1000);
      rf.inW = rfVideo.videoWidth || 0;
      rf.inH = rfVideo.videoHeight || 0;
      if (rf.inH > 0) {
        rfRes.hidden = false;
        rfRes.textContent = rf.inH + "p";
      } else {
        rfRes.hidden = true;
      }
      if (!(rf.inW > 0 && rf.inH > 0)) {
        rfHint.hidden = false;
        rfHint.textContent = "Can't read this video's dimensions — it may be unsupported.";
      }
      rfRender();
    };
    rfVideo.onerror = function () {
      rfHint.hidden = false;
      rfHint.textContent = "Can't play this video in the browser";
    };
  }

  function closeRotateFlip() {
    rfVideo.pause();
    rotateSection.classList.remove("open");
    window.setTimeout(function () {
      rotateSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      rfEmpty.hidden = false;
      if (rf.objectUrl) {
        URL.revokeObjectURL(rf.objectUrl);
        rf.objectUrl = null;
        rfVideo.removeAttribute("src");
        rfVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeRotateFlip — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showRotateWorkspace() {
    app.hidden = true;
    rotateSection.hidden = false;
    rfEmpty.hidden = !!rf.objectUrl;
    window.requestAnimationFrame(function () {
      rotateSection.classList.add("open");
      rfRender();
    });
    rfBack.focus();
  }

  rfRotBtns.forEach(function (button) {
    button.addEventListener("click", function () {
      rf.quarters = Number(button.getAttribute("data-quarters"));
      rfRender();
    });
  });
  rfFlipHBtn.addEventListener("click", function () {
    rf.flipH = !rf.flipH;
    rfRender();
  });
  rfFlipVBtn.addEventListener("click", function () {
    rf.flipV = !rf.flipV;
    rfRender();
  });
  rfResetBtn.addEventListener("click", function () {
    rf.quarters = 0;
    rf.flipH = false;
    rf.flipV = false;
    rfRender();
  });

  rfPlay.addEventListener("click", function () {
    if (rfVideo.paused) {
      var p = rfVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else rfVideo.pause();
  });
  rfVideo.addEventListener("play", function () { rfPlay.classList.add("playing"); });
  rfVideo.addEventListener("pause", function () { rfPlay.classList.remove("playing"); });

  rfScrub.addEventListener("input", function () {
    rf.scrubbing = true;
    if (rf.bounds > 0) {
      var ms = (Number(rfScrub.value) / 1000) * rf.bounds;
      rfTime.textContent = timecodeMs(ms) + " / " + timecodeMs(rf.bounds);
    }
  });
  rfScrub.addEventListener("change", function () {
    if (rf.bounds > 0) {
      rfVideo.currentTime = (Number(rfScrub.value) / 1000) * rf.bounds;
    }
    rf.scrubbing = false;
  });

  window.addEventListener("resize", function () {
    if (!rotateSection.hidden) rfRender();
  });

  (function rfTickLoop() {
    window.requestAnimationFrame(function () {
      if (!rotateSection.hidden && rf.bounds > 0 && !rf.scrubbing) {
        var ms = rfVideo.currentTime * 1000;
        rfScrub.value = String(Math.round((ms / rf.bounds) * 1000));
        rfTime.textContent = timecodeMs(ms) + " / " + timecodeMs(rf.bounds);
      }
      rfTickLoop();
    });
  })();

  rfBack.addEventListener("click", closeRotateFlip);

  rfCta.addEventListener("click", function () {
    if (!(rf.inW > 0 && rf.inH > 0)) return;
    rfNote.hidden = false;
    rfNote.textContent =
      "Corrected copies are saved from the Android app — the new orientation is baked into the pixels there. This site previews locally and never uploads your video.";
  });

  /* ---- Phase 4 Crop & Resize (local preview, zero uploads) ---- */

  var crStage = document.getElementById("crStage");
  var crVideo = document.getElementById("crVideo");
  var crRes = document.getElementById("crRes");
  var crBox = document.getElementById("crBox");
  var crPlay = document.getElementById("crPlay");
  var crScrub = document.getElementById("crScrub");
  var crTime = document.getElementById("crTime");
  var crHint = document.getElementById("crHint");
  var crDims = document.getElementById("crDims");
  var crCta = document.getElementById("crCta");
  var crNote = document.getElementById("crNote");
  var crBack = document.getElementById("crBack");
  var crEmpty = document.getElementById("crEmpty");
  var crResetBtn = document.getElementById("crReset");
  var crAspectBtns = document.querySelectorAll(".cr-aspect-btn");
  var crLayoutBtns = document.querySelectorAll(".cr-layout-btn");
  var crResBtns = document.querySelectorAll(".cr-res-btn");

  var CR_MIN_FRACTION = 0.02;
  var CR_MIN_PX = 16;

  var cr = {
    rect: { left: 0, top: 0, right: 1, bottom: 1 },
    aspect: "free",
    layout: "fit",
    res: "original",
    inW: 0,
    inH: 0,
    bounds: 0,
    objectUrl: null,
    scrubbing: false
  };
  var crDrag = null;

  function crEvenFloor(v) { return Math.max(2, v - (v % 2)); }

  function crClampRect(r) {
    var min = CR_MIN_FRACTION;
    var left = Math.min(1, Math.max(0, r.left));
    var top = Math.min(1, Math.max(0, r.top));
    var right = Math.min(1, Math.max(0, r.right));
    var bottom = Math.min(1, Math.max(0, r.bottom));
    var tmp = 0;
    if (right < left) { tmp = left; left = right; right = tmp; }
    if (bottom < top) { tmp = top; top = bottom; bottom = tmp; }
    if (right - left < min) {
      right = left + min;
      if (right > 1) { right = 1; left = Math.max(0, 1 - min); }
    }
    if (bottom - top < min) {
      bottom = top + min;
      if (bottom > 1) { bottom = 1; top = Math.max(0, 1 - min); }
    }
    return { left: left, top: top, right: right, bottom: bottom };
  }

  function crAspectValue(key) {
    if (key === "9:16") return 9 / 16;
    if (key === "16:9") return 16 / 9;
    if (key === "1:1") return 1;
    if (key === "4:3") return 4 / 3;
    return null;
  }

  function crAspectLabel(key) {
    return key === "free" ? "Free" : key;
  }

  function crLayoutLabel(key) {
    if (key === "fill") return "Fill";
    if (key === "stretch") return "Stretch";
    return "Fit";
  }

  function crResLabel(key) {
    if (key === "1080p") return "1080p";
    if (key === "720p") return "720p";
    if (key === "480p") return "480p";
    return "Original";
  }

  function crFitRectToAspect(rect, aspect) {
    if (!(aspect > 0) || !(cr.inW > 0 && cr.inH > 0)) return crClampRect(rect);
    var target = aspect * cr.inH / cr.inW;
    var cx = (rect.left + rect.right) / 2;
    var cy = (rect.top + rect.bottom) / 2;
    var w = Math.min(1, Math.max(0, rect.right - rect.left));
    var h = Math.min(1, Math.max(0, rect.bottom - rect.top));
    if (w <= 0 || h <= 0) { w = 1; h = 1; }
    if (w / h > target) w = h * target; else h = w / target;
    if (w > 1) { w = 1; h = w / target; }
    if (h > 1) { h = 1; w = h * target; }
    var left = Math.min(Math.max(0, 1 - w), Math.max(0, cx - w / 2));
    var top = Math.min(Math.max(0, 1 - h), Math.max(0, cy - h / 2));
    return { left: left, top: top, right: left + w, bottom: top + h };
  }

  function crOutputSize(cropW, cropH) {
    if (cr.res === "original") {
      return { width: crEvenFloor(cropW), height: crEvenFloor(cropH) };
    }
    var box = cr.res === "1080p" ? [1920, 1080]
      : cr.res === "720p" ? [1280, 720]
      : [854, 480];
    var portrait = cropH > cropW;
    var boxW = portrait ? box[1] : box[0];
    var boxH = portrait ? box[0] : box[1];
    var cropLong = Math.max(cropW, cropH);
    var boxLong = Math.max(boxW, boxH);
    var scale = boxLong > 0 ? Math.min(1, cropLong / boxLong) : 1;
    return {
      width: crEvenFloor(Math.round(boxW * scale)),
      height: crEvenFloor(Math.round(boxH * scale))
    };
  }

  function crPlan() {
    if (!(cr.inW > 0 && cr.inH > 0)) return null;
    var rect = crClampRect(cr.rect);
    var cropW = Math.round((rect.right - rect.left) * cr.inW);
    var cropH = Math.round((rect.bottom - rect.top) * cr.inH);
    if (cropW < CR_MIN_PX || cropH < CR_MIN_PX) {
      return { error: "Crop is too small — minimum 16×16 px. Make the selection bigger." };
    }
    return { rect: rect, output: crOutputSize(cropW, cropH) };
  }

  function crIsDefault() {
    var r = cr.rect;
    return cr.aspect === "free" && cr.layout === "fit" && cr.res === "original" &&
      r.left <= 0.001 && r.top <= 0.001 && r.right >= 0.999 && r.bottom >= 0.999;
  }

  function crRender() {
    var ready = cr.inW > 0 && cr.inH > 0;
    var plan = crPlan();

    crAspectBtns.forEach(function (button) {
      button.classList.toggle("selected", button.getAttribute("data-aspect") === cr.aspect);
    });
    crLayoutBtns.forEach(function (button) {
      button.classList.toggle("selected", button.getAttribute("data-layout") === cr.layout);
    });
    crResBtns.forEach(function (button) {
      button.classList.toggle("selected", button.getAttribute("data-res") === cr.res);
    });
    crResetBtn.disabled = !ready || crIsDefault();

    if (ready) {
      crStage.style.aspectRatio = cr.inW + " / " + cr.inH;
    }
    var r = cr.rect;
    crBox.style.left = (r.left * 100) + "%";
    crBox.style.top = (r.top * 100) + "%";
    crBox.style.width = ((r.right - r.left) * 100) + "%";
    crBox.style.height = ((r.bottom - r.top) * 100) + "%";

    if (plan && plan.output) {
      crDims.textContent =
        "Input " + cr.inW + "×" + cr.inH + " → Output " +
        plan.output.width + "×" + plan.output.height + " · " +
        crAspectLabel(cr.aspect) + " · " + crLayoutLabel(cr.layout) + " · " + crResLabel(cr.res);
    } else if (plan && plan.error) {
      crDims.textContent = plan.error;
    } else {
      crDims.textContent = "";
    }
    crCta.textContent = ready ? "Save Cropped Copy" : "Reading video…";
    crCta.disabled = !(plan && plan.output);
  }

  function crAfterRectEdit() {
    var target = crAspectValue(cr.aspect);
    if (target !== null && cr.inW > 0 && cr.inH > 0) {
      cr.rect = crClampRect(crFitRectToAspect(cr.rect, target));
    } else {
      cr.rect = crClampRect(cr.rect);
    }
    crRender();
  }

  function crHitTest(clientX, clientY) {
    var stage = crStage.getBoundingClientRect();
    if (stage.width <= 0 || stage.height <= 0) return "none";
    var x = clientX - stage.left;
    var y = clientY - stage.top;
    var r = cr.rect;
    var l = r.left * stage.width;
    var t = r.top * stage.height;
    var rr = r.right * stage.width;
    var b = r.bottom * stage.height;
    var cornerPx = 30;
    var edgePx = 18;
    var nearL = Math.abs(x - l) <= edgePx;
    var nearR = Math.abs(x - rr) <= edgePx;
    var nearT = Math.abs(y - t) <= edgePx;
    var nearB = Math.abs(y - b) <= edgePx;
    if (nearL && nearT && Math.abs(x - l) <= cornerPx && Math.abs(y - t) <= cornerPx) return "tl";
    if (nearR && nearT && Math.abs(x - rr) <= cornerPx && Math.abs(y - t) <= cornerPx) return "tr";
    if (nearL && nearB && Math.abs(x - l) <= cornerPx && Math.abs(y - b) <= cornerPx) return "bl";
    if (nearR && nearB && Math.abs(x - rr) <= cornerPx && Math.abs(y - b) <= cornerPx) return "br";
    if (nearL && y >= t - edgePx && y <= b + edgePx) return "l";
    if (nearR && y >= t - edgePx && y <= b + edgePx) return "r";
    if (nearT && x >= l - edgePx && x <= rr + edgePx) return "t";
    if (nearB && x >= l - edgePx && x <= rr + edgePx) return "b";
    if (x >= l && x <= rr && y >= t && y <= b) return "move";
    return "none";
  }

  function crCursorFor(mode) {
    if (mode === "tl" || mode === "br") return "nwse-resize";
    if (mode === "tr" || mode === "bl") return "nesw-resize";
    if (mode === "l" || mode === "r") return "ew-resize";
    if (mode === "t" || mode === "b") return "ns-resize";
    if (mode === "move") return "move";
    return "";
  }

  function crApplyDrag(start, mode, dx, dy) {
    var left = start.left;
    var top = start.top;
    var right = start.right;
    var bottom = start.bottom;
    if (mode === "move") {
      var sx = Math.min(Math.max(dx, -start.left), 1 - start.right);
      var sy = Math.min(Math.max(dy, -start.top), 1 - start.bottom);
      return { left: left + sx, top: top + sy, right: right + sx, bottom: bottom + sy };
    }
    if (mode === "l" || mode === "tl" || mode === "bl") left = start.left + dx;
    if (mode === "r" || mode === "tr" || mode === "br") right = start.right + dx;
    if (mode === "t" || mode === "tl" || mode === "tr") top = start.top + dy;
    if (mode === "b" || mode === "bl" || mode === "br") bottom = start.bottom + dy;
    return { left: left, top: top, right: right, bottom: bottom };
  }

  crStage.addEventListener("pointerdown", function (event) {
    if (!(cr.inW > 0 && cr.inH > 0)) return;
    var mode = crHitTest(event.clientX, event.clientY);
    if (mode === "none") return;
    crDrag = {
      mode: mode,
      x: event.clientX,
      y: event.clientY,
      rect: { left: cr.rect.left, top: cr.rect.top, right: cr.rect.right, bottom: cr.rect.bottom }
    };
    if (crStage.setPointerCapture) {
      try { crStage.setPointerCapture(event.pointerId); } catch (err) { /* ignore */ }
    }
    crStage.style.cursor = crCursorFor(mode);
    event.preventDefault();
  });

  crStage.addEventListener("pointermove", function (event) {
    if (crDrag) {
      var stage = crStage.getBoundingClientRect();
      if (stage.width > 0 && stage.height > 0) {
        var dx = (event.clientX - crDrag.x) / stage.width;
        var dy = (event.clientY - crDrag.y) / stage.height;
        cr.rect = crApplyDrag(crDrag.rect, crDrag.mode, dx, dy);
        crAfterRectEdit();
      }
    } else if (cr.inW > 0) {
      crStage.style.cursor = crCursorFor(crHitTest(event.clientX, event.clientY));
    }
  });

  function crEndDrag() {
    crDrag = null;
    crStage.style.cursor = "";
  }
  crStage.addEventListener("pointerup", crEndDrag);
  crStage.addEventListener("pointercancel", crEndDrag);

  function openCropResize(file) {
    if (cr.objectUrl) URL.revokeObjectURL(cr.objectUrl);
    cr.objectUrl = URL.createObjectURL(file);
    cr.rect = { left: 0, top: 0, right: 1, bottom: 1 };
    cr.aspect = "free";
    cr.layout = "fit";
    cr.res = "original";
    cr.inW = 0;
    cr.inH = 0;
    cr.bounds = 0;
    cr.scrubbing = false;
    crDrag = null;
    crNote.hidden = true;
    crHint.hidden = true;
    crEmpty.hidden = true;
    crScrub.value = "0";
    crTime.textContent = "00:00.000 / 00:00.000";
    crStage.style.aspectRatio = "";
    crVideo.src = cr.objectUrl;
    app.hidden = true;
    cropSection.hidden = false;
    window.requestAnimationFrame(function () {
      cropSection.classList.add("open");
      crRender();
    });
    crBack.focus();

    crVideo.onloadedmetadata = function () {
      cr.bounds = Math.round(crVideo.duration * 1000);
      cr.inW = crVideo.videoWidth || 0;
      cr.inH = crVideo.videoHeight || 0;
      if (cr.inH > 0) {
        crRes.hidden = false;
        crRes.textContent = cr.inH + "p";
      } else {
        crRes.hidden = true;
      }
      if (!(cr.inW > 0 && cr.inH > 0)) {
        crHint.hidden = false;
        crHint.textContent = "Can't read this video's dimensions — it may be unsupported.";
      }
      crRender();
    };
    crVideo.onerror = function () {
      crHint.hidden = false;
      crHint.textContent = "Can't play this video in the browser";
    };
  }

  function closeCropResize() {
    crVideo.pause();
    cropSection.classList.remove("open");
    window.setTimeout(function () {
      cropSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      crEmpty.hidden = false;
      if (cr.objectUrl) {
        URL.revokeObjectURL(cr.objectUrl);
        cr.objectUrl = null;
        crVideo.removeAttribute("src");
        crVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeCropResize — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showCropWorkspace() {
    app.hidden = true;
    cropSection.hidden = false;
    crEmpty.hidden = !!cr.objectUrl;
    window.requestAnimationFrame(function () {
      cropSection.classList.add("open");
      crRender();
    });
    crBack.focus();
  }

  crAspectBtns.forEach(function (button) {
    button.addEventListener("click", function () {
      cr.aspect = button.getAttribute("data-aspect");
      var target = crAspectValue(cr.aspect);
      if (target !== null && cr.inW > 0 && cr.inH > 0) {
        cr.rect = crClampRect(crFitRectToAspect(cr.rect, target));
      }
      crRender();
    });
  });
  crLayoutBtns.forEach(function (button) {
    button.addEventListener("click", function () {
      cr.layout = button.getAttribute("data-layout");
      crRender();
    });
  });
  crResBtns.forEach(function (button) {
    button.addEventListener("click", function () {
      cr.res = button.getAttribute("data-res");
      crRender();
    });
  });
  crResetBtn.addEventListener("click", function () {
    cr.rect = { left: 0, top: 0, right: 1, bottom: 1 };
    cr.aspect = "free";
    cr.layout = "fit";
    cr.res = "original";
    crRender();
  });

  crPlay.addEventListener("click", function () {
    if (crVideo.paused) {
      var p = crVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else crVideo.pause();
  });
  crVideo.addEventListener("play", function () { crPlay.classList.add("playing"); });
  crVideo.addEventListener("pause", function () { crPlay.classList.remove("playing"); });

  crScrub.addEventListener("input", function () {
    cr.scrubbing = true;
    if (cr.bounds > 0) {
      var ms = (Number(crScrub.value) / 1000) * cr.bounds;
      crTime.textContent = timecodeMs(ms) + " / " + timecodeMs(cr.bounds);
    }
  });
  crScrub.addEventListener("change", function () {
    if (cr.bounds > 0) {
      crVideo.currentTime = (Number(crScrub.value) / 1000) * cr.bounds;
    }
    cr.scrubbing = false;
  });

  window.addEventListener("resize", function () {
    if (!cropSection.hidden) crRender();
  });

  (function crTickLoop() {
    window.requestAnimationFrame(function () {
      if (!cropSection.hidden && cr.bounds > 0 && !cr.scrubbing) {
        var ms = crVideo.currentTime * 1000;
        crScrub.value = String(Math.round((ms / cr.bounds) * 1000));
        crTime.textContent = timecodeMs(ms) + " / " + timecodeMs(cr.bounds);
      }
      crTickLoop();
    });
  })();

  crBack.addEventListener("click", closeCropResize);

  crCta.addEventListener("click", function () {
    var plan = crPlan();
    if (!plan || !plan.output) return;
    crNote.hidden = false;
    crNote.textContent =
      "Cropped copies are saved from the Android app — this site previews locally and never uploads your video.";
  });

  /* ---- Audio Extractor screen (Phase 5 — local preview twin) ---- */
  var audioSection = document.getElementById("audio");
  var auVideo = document.getElementById("auVideo");
  var auRes = document.getElementById("auRes");
  var auPlay = document.getElementById("auPlay");
  var auScrub = document.getElementById("auScrub");
  var auTime = document.getElementById("auTime");
  var auInfo = document.getElementById("auInfo");
  var auEmpty = document.getElementById("auEmpty");
  var auBack = document.getElementById("auBack");
  var auCta = document.getElementById("auCta");
  var auNote = document.getElementById("auNote");
  var auHint = document.getElementById("auHint");
  var auFormatNote = document.getElementById("auFormatNote");
  var auFull = document.getElementById("auFull");
  var auRange = document.getElementById("auRange");
  var auStart = document.getElementById("auStart");
  var auEnd = document.getElementById("auEnd");

  var au = {
    bounds: 0,
    objectUrl: null,
    scrubbing: false,
    format: "m4a",
    fileSize: 0,
    rangeValid: true,
    hintTimer: 0
  };

  function auSizeLabel(bytes) {
    return (bytes / 1000 / 1000).toFixed(1) + " MB";
  }

  function showAuHint(text, isError) {
    auHint.hidden = false;
    auHint.textContent = text;
    auHint.classList.toggle("error", !!isError);
    window.clearTimeout(au.hintTimer);
    au.hintTimer = window.setTimeout(function () { auHint.hidden = true; }, 5000);
  }

  function parseClockMs(text) {
    var trimmed = String(text || "").trim();
    if (!trimmed) return null;
    var parts = trimmed.split(":");
    if (parts.length > 2) return null;
    var total = 0;
    for (var i = 0; i < parts.length; i++) {
      if (!/^\d+$/.test(parts[i])) return null;
      total = total * 60 + Number(parts[i]);
    }
    return total * 1000;
  }

  function auRefreshCta() {
    auCta.disabled = !(au.bounds > 0 && au.rangeValid);
  }

  function auValidateRange() {
    au.rangeValid = true;
    if (auFull.checked) {
      auHint.hidden = true;
    } else {
      var start = parseClockMs(auStart.value);
      var endText = auEnd.value.trim();
      var end = endText ? parseClockMs(endText) : au.bounds;
      if (start === null || end === null) {
        au.rangeValid = false;
        showAuHint("Use MM:SS times, like 1:30", true);
      } else if (end <= start) {
        au.rangeValid = false;
        showAuHint("End must be after Start", true);
      } else if (end - start < 500) {
        au.rangeValid = false;
        showAuHint("Selection is under 0.5s — widen the range", true);
      } else if (au.bounds > 0 && end > au.bounds) {
        au.rangeValid = false;
        showAuHint("End is past the end of the video", true);
      } else {
        auHint.hidden = true;
      }
    }
    auRefreshCta();
  }

  function auRefreshInfo() {
    if (au.bounds > 0) {
      auInfo.textContent = "Duration " + timecode(au.bounds) +
        (au.fileSize > 0 ? " · " + auSizeLabel(au.fileSize) : "") +
        " · soundtrack ready to extract";
    } else {
      auInfo.textContent = "Pick a video to see its audio track";
    }
  }

  function openAudioExtractor(file) {
    if (au.objectUrl) URL.revokeObjectURL(au.objectUrl);
    au.objectUrl = URL.createObjectURL(file);
    au.fileSize = file.size || 0;
    au.bounds = 0;
    auNote.hidden = true;
    auHint.hidden = true;
    auEmpty.hidden = true;
    auVideo.src = au.objectUrl;
    app.hidden = true;
    audioSection.hidden = false;
    window.requestAnimationFrame(function () {
      audioSection.classList.add("open");
    });
    auBack.focus();

    auVideo.onloadedmetadata = function () {
      au.bounds = Math.round(auVideo.duration * 1000) || 0;
      if (auVideo.videoHeight > 0) {
        auRes.hidden = false;
        auRes.textContent = auVideo.videoHeight + "p";
      } else {
        auRes.hidden = true;
      }
      auRefreshInfo();
      auValidateRange();
    };
    auVideo.onerror = function () {
      showAuHint("Can't play this video in the browser", true);
    };
  }

  function closeAudioExtractor() {
    auVideo.pause();
    audioSection.classList.remove("open");
    window.setTimeout(function () {
      audioSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      auEmpty.hidden = false;
      if (au.objectUrl) {
        URL.revokeObjectURL(au.objectUrl);
        au.objectUrl = null;
        auVideo.removeAttribute("src");
        auVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeAudioExtractor — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showAudioWorkspace() {
    app.hidden = true;
    audioSection.hidden = false;
    auEmpty.hidden = !!au.objectUrl;
    window.requestAnimationFrame(function () {
      audioSection.classList.add("open");
      auRefreshInfo();
    });
    auBack.focus();
  }

  auPlay.addEventListener("click", function () {
    if (auVideo.paused) {
      var p = auVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else auVideo.pause();
  });
  auVideo.addEventListener("play", function () { auPlay.classList.add("playing"); });
  auVideo.addEventListener("pause", function () { auPlay.classList.remove("playing"); });
  auScrub.addEventListener("input", function () {
    au.scrubbing = true;
    if (au.bounds > 0) {
      var ms = (Number(auScrub.value) / 1000) * au.bounds;
      auTime.textContent = timecode(ms) + " / " + timecode(au.bounds);
    }
  });
  auScrub.addEventListener("change", function () {
    if (au.bounds > 0) auVideo.currentTime = (Number(auScrub.value) / 1000) * au.bounds;
    au.scrubbing = false;
  });
  (function auTickLoop() {
    window.requestAnimationFrame(function () {
      if (!audioSection.hidden && au.bounds > 0 && !au.scrubbing) {
        var ms = auVideo.currentTime * 1000;
        auScrub.value = String(Math.round((ms / au.bounds) * 1000));
        auTime.textContent = timecode(ms) + " / " + timecode(au.bounds);
      }
      auTickLoop();
    });
  })();

  var auM4aBtn = document.getElementById("auM4a");
  var auWavBtn = document.getElementById("auWav");
  var auMp3Btn = document.getElementById("auMp3");
  function setAuFormat(format) {
    au.format = format;
    auM4aBtn.classList.toggle("selected", format === "m4a");
    auWavBtn.classList.toggle("selected", format === "wav");
    auFormatNote.hidden = false;
    auFormatNote.textContent = format === "m4a"
      ? ".m4a copies the audio with no quality loss — the fast path in the app."
      : ".wav converts the audio — works with every codec, larger file.";
  }
  auM4aBtn.addEventListener("click", function () { setAuFormat("m4a"); });
  auWavBtn.addEventListener("click", function () { setAuFormat("wav"); });
  auMp3Btn.addEventListener("click", function () {
    auFormatNote.hidden = false;
    auFormatNote.textContent =
      "MP3 needs an extra encoder under the hood — it arrives in a dedicated update. .m4a and .wav are ready in the app now.";
  });
  auFull.addEventListener("change", function () {
    auRange.hidden = auFull.checked;
    auValidateRange();
  });
  auStart.addEventListener("input", auValidateRange);
  auEnd.addEventListener("input", auValidateRange);
  auBack.addEventListener("click", closeAudioExtractor);
  auCta.addEventListener("click", function () {
    if (!(au.bounds > 0) || !au.rangeValid) return;
    auNote.hidden = false;
    auNote.textContent = au.format === "wav"
      ? "Extraction runs in the Android app — .wav converts the soundtrack. This site previews locally and never uploads your video."
      : "Extraction runs in the Android app — .m4a copies the soundtrack with no quality loss. This site previews locally and never uploads your video.";
  });

  /* ---- Merger screen (Phase 6 — local preview twin) ---- */
  var mergerSection = document.getElementById("merger");
  var mgBack = document.getElementById("mgBack");
  var mgEmpty = document.getElementById("mgEmpty");
  var mgList = document.getElementById("mgList");
  var mgInput = document.getElementById("mgInput");
  var mgAdd = document.getElementById("mgAdd");
  var mgReadout = document.getElementById("mgReadout");
  var mgCta = document.getElementById("mgCta");
  var mgNote = document.getElementById("mgNote");
  var mgPresetBtns = {
    match: document.getElementById("mgMatch"),
    p1080: document.getElementById("mg1080"),
    p720: document.getElementById("mg720")
  };

  var mg = { clips: [], preset: "match" };

  function mgEven(v) { return Math.max(2, v - (v % 2)); }

  function mgCanvas() {
    var first = mg.clips[0];
    if (!first || !(first.w > 0)) return { w: 1280, h: 720 };
    if (mg.preset === "match") return { w: mgEven(first.w), h: mgEven(first.h) };
    var box = mg.preset === "p1080" ? [1920, 1080] : [1280, 720];
    var s = Math.min(1, box[0] / first.w, box[1] / first.h);
    return { w: mgEven(Math.floor(first.w * s)), h: mgEven(Math.floor(first.h * s)) };
  }

  function mgTotal() {
    var t = 0;
    mg.clips.forEach(function (c) { t += c.durationMs || 0; });
    return t;
  }

  function mgRender() {
    mgList.innerHTML = "";
    mg.clips.forEach(function (clip, index) {
      var li = document.createElement("li");
      li.className = "mg-row";
      var name = document.createElement("div");
      name.className = "mg-row-name";
      name.textContent = (index + 1) + ". " + clip.name;
      var facts = document.createElement("div");
      facts.className = "mg-row-facts";
      facts.textContent = timecode(clip.durationMs || 0) +
        (clip.w > 0 ? " · " + clip.w + "×" + clip.h : "");
      var actions = document.createElement("div");
      actions.className = "mg-row-actions";
      function mgBtn(label, enabled, fn) {
        var b = document.createElement("button");
        b.type = "button";
        b.className = "quick-pill";
        b.textContent = label;
        b.disabled = !enabled;
        b.addEventListener("click", fn);
        return b;
      }
      actions.appendChild(mgBtn("Move up", index > 0, function () {
        var item = mg.clips.splice(index, 1)[0];
        mg.clips.splice(index - 1, 0, item);
        mgRender();
      }));
      actions.appendChild(mgBtn("Move down", index < mg.clips.length - 1, function () {
        var item = mg.clips.splice(index, 1)[0];
        mg.clips.splice(index + 1, 0, item);
        mgRender();
      }));
      actions.appendChild(mgBtn("Remove", true, function () {
        URL.revokeObjectURL(clip.url);
        mg.clips.splice(index, 1);
        mgRender();
      }));
      li.appendChild(name);
      li.appendChild(facts);
      li.appendChild(actions);
      mgList.appendChild(li);
    });
    mgEmpty.hidden = mg.clips.length > 0;
    var canvas = mgCanvas();
    mgReadout.textContent = mg.clips.length === 0
      ? "Add at least 2 videos"
      : mg.clips.length + " clip" + (mg.clips.length === 1 ? "" : "s") +
        " · total " + timecode(mgTotal()) +
        " · output " + canvas.w + "×" + canvas.h;
    mgCta.disabled = mg.clips.length < 2;
    mgCta.textContent = mg.clips.length >= 2
      ? "Combine Video (" + mg.clips.length + " clips)"
      : "Combine Video";
    mgAdd.disabled = mg.clips.length >= 10;
  }

  function mgProbe(clip) {
    var probe = document.createElement("video");
    probe.preload = "metadata";
    probe.onloadedmetadata = function () {
      clip.durationMs = Math.round((probe.duration || 0) * 1000);
      clip.w = probe.videoWidth || 0;
      clip.h = probe.videoHeight || 0;
      mgRender();
    };
    probe.src = clip.url;
  }

  mgInput.addEventListener("change", function () {
    var files = mgInput.files;
    if (!files) return;
    for (var i = 0; i < files.length && mg.clips.length < 10; i++) {
      var file = files[i];
      var clip = {
        name: file.name,
        url: URL.createObjectURL(file),
        durationMs: 0,
        w: 0,
        h: 0
      };
      mg.clips.push(clip);
      mgProbe(clip);
    }
    mgRender();
    mgInput.value = "";
  });
  mgAdd.addEventListener("click", function () { mgInput.click(); });

  Object.keys(mgPresetBtns).forEach(function (key) {
    mgPresetBtns[key].addEventListener("click", function () {
      mg.preset = key;
      Object.keys(mgPresetBtns).forEach(function (k) {
        mgPresetBtns[k].classList.toggle("selected", k === key);
      });
      mgRender();
    });
  });

  function closeMerger() {
    mergerSection.classList.remove("open");
    window.setTimeout(function () {
      mergerSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeMerger — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for videos. */
  function showMergerWorkspace() {
    app.hidden = true;
    mergerSection.hidden = false;
    window.requestAnimationFrame(function () {
      mergerSection.classList.add("open");
      mgRender();
    });
    mgBack.focus();
  }

  mgBack.addEventListener("click", closeMerger);
  mgCta.addEventListener("click", function () {
    if (mg.clips.length < 2) return;
    mgNote.hidden = false;
    mgNote.textContent =
      "Combining runs in the Android app — the clips are re-encoded together into one video. " +
      "This site previews locally and never uploads your videos.";
  });

  /* ---- Speed Changer screen (Phase 7 — local preview twin) ---- */
  var speedSection = document.getElementById("speed");
  var sdBack = document.getElementById("sdBack");
  var sdVideo = document.getElementById("sdVideo");
  var sdEmpty = document.getElementById("sdEmpty");
  var sdPlay = document.getElementById("sdPlay");
  var sdScrub = document.getElementById("sdScrub");
  var sdTime = document.getElementById("sdTime");
  var sdReadout = document.getElementById("sdReadout");
  var sdStretchNote = document.getElementById("sdStretchNote");
  var sdCta = document.getElementById("sdCta");
  var sdNote = document.getElementById("sdNote");
  var sdModeKeep = document.getElementById("sdModeKeep");
  var sdModeNatural = document.getElementById("sdModeNatural");
  var sdModeMute = document.getElementById("sdModeMute");
  var sdSpeedPills = document.querySelectorAll(".sd-speed-pill");

  var sd = { objectUrl: null, speed: 2, mode: "keep", durationMs: 0, scrubbing: false };

  function sdLabel(v) {
    return (v % 1 === 0 ? String(Math.round(v)) : String(v)) + "×";
  }

  function sdApply() {
    sdVideo.playbackRate = sd.speed;
    sdVideo.preservesPitch = sd.mode === "keep";
    sdVideo.muted = sd.mode === "mute";
    sdSpeedPills.forEach(function (pill) {
      pill.classList.toggle("selected",
        Number(pill.getAttribute("data-speed")) === sd.speed);
    });
    sdModeKeep.classList.toggle("selected", sd.mode === "keep");
    sdModeNatural.classList.toggle("selected", sd.mode === "natural");
    sdModeMute.classList.toggle("selected", sd.mode === "mute");
    sdStretchNote.hidden = !(sd.speed < 1 && sd.mode === "keep");
    if (sd.durationMs > 0) {
      var outMs = Math.round(sd.durationMs / sd.speed);
      sdReadout.textContent = timecode(sd.durationMs) + " → " + timecode(outMs) +
        " at " + sdLabel(sd.speed);
    }
  }

  function openSpeedChanger(file) {
    if (sd.objectUrl) URL.revokeObjectURL(sd.objectUrl);
    sd.objectUrl = URL.createObjectURL(file);
    sd.durationMs = 0;
    sdNote.hidden = true;
    sdEmpty.hidden = true;
    sdCta.disabled = true;
    sdVideo.src = sd.objectUrl;
    app.hidden = true;
    speedSection.hidden = false;
    window.requestAnimationFrame(function () {
      speedSection.classList.add("open");
    });
    sdBack.focus();

    sdVideo.onloadedmetadata = function () {
      sd.durationMs = Math.round((sdVideo.duration || 0) * 1000);
      sdCta.disabled = !(sd.durationMs > 0);
      sdApply();
      var p = sdVideo.play();
      if (p && p.catch) p.catch(function () { /* autoplay may need a press */ });
    };
    sdVideo.onerror = function () {
      sdReadout.textContent = "Can't play this video in the browser";
    };
  }

  function closeSpeedChanger() {
    sdVideo.pause();
    speedSection.classList.remove("open");
    window.setTimeout(function () {
      speedSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      sdEmpty.hidden = false;
      sdCta.disabled = true;
      sd.durationMs = 0;
      if (sd.objectUrl) {
        URL.revokeObjectURL(sd.objectUrl);
        sd.objectUrl = null;
        sdVideo.removeAttribute("src");
        sdVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeSpeedChanger — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showSpeedWorkspace() {
    app.hidden = true;
    speedSection.hidden = false;
    sdEmpty.hidden = !!sd.objectUrl;
    window.requestAnimationFrame(function () {
      speedSection.classList.add("open");
      sdApply();
    });
    sdBack.focus();
  }

  sdPlay.addEventListener("click", function () {
    if (sdVideo.paused) {
      var p = sdVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else sdVideo.pause();
  });
  sdVideo.addEventListener("play", function () { sdPlay.classList.add("playing"); });
  sdVideo.addEventListener("pause", function () { sdPlay.classList.remove("playing"); });
  sdScrub.addEventListener("input", function () {
    sd.scrubbing = true;
    if (sd.durationMs > 0) {
      var ms = (Number(sdScrub.value) / 1000) * sd.durationMs;
      sdTime.textContent = timecode(ms) + " / " + timecode(sd.durationMs);
    }
  });
  sdScrub.addEventListener("change", function () {
    if (sd.durationMs > 0) sdVideo.currentTime = (Number(sdScrub.value) / 1000) * sd.durationMs;
    sd.scrubbing = false;
  });
  (function sdTickLoop() {
    window.requestAnimationFrame(function () {
      if (!speedSection.hidden && sd.durationMs > 0 && !sd.scrubbing) {
        var ms = sdVideo.currentTime * 1000;
        sdScrub.value = String(Math.round((ms / sd.durationMs) * 1000));
        sdTime.textContent = timecode(ms) + " / " + timecode(sd.durationMs);
      }
      sdTickLoop();
    });
  })();

  sdSpeedPills.forEach(function (pill) {
    pill.addEventListener("click", function () {
      sd.speed = Number(pill.getAttribute("data-speed")) || 1;
      sdApply();
    });
  });
  sdModeKeep.addEventListener("click", function () { sd.mode = "keep"; sdApply(); });
  sdModeNatural.addEventListener("click", function () { sd.mode = "natural"; sdApply(); });
  sdModeMute.addEventListener("click", function () { sd.mode = "mute"; sdApply(); });

  sdBack.addEventListener("click", closeSpeedChanger);
  sdCta.addEventListener("click", function () {
    if (!(sd.durationMs > 0)) return;
    sdNote.hidden = false;
    sdNote.textContent =
      "The speed change runs in the Android app — the video is re-encoded at " +
      sdLabel(sd.speed) + ". This site previews locally and never uploads your video.";
  });

  /* ---- Video to Images screen (Phase 8 — local preview twin) ---- */
  var framesSection = document.getElementById("frames");
  var fxBack = document.getElementById("fxBack");
  var fxVideo = document.getElementById("fxVideo");
  var fxEmpty = document.getElementById("fxEmpty");
  var fxPlay = document.getElementById("fxPlay");
  var fxScrub = document.getElementById("fxScrub");
  var fxTime = document.getElementById("fxTime");
  var fxReadout = document.getElementById("fxReadout");
  var fxCapNote = document.getElementById("fxCapNote");
  var fxModeSingle = document.getElementById("fxModeSingle");
  var fxModeEvery = document.getElementById("fxModeEvery");
  var fxModeEqual = document.getElementById("fxModeEqual");
  var fxEveryRow = document.getElementById("fxEveryRow");
  var fxCountRow = document.getElementById("fxCountRow");
  var fxInterval = document.getElementById("fxInterval");
  var fxCount = document.getElementById("fxCount");
  var fxFmtJpeg = document.getElementById("fxFmtJpeg");
  var fxFmtPng = document.getElementById("fxFmtPng");
  var fxCta = document.getElementById("fxCta");
  var fxThumbs = document.getElementById("fxThumbs");
  var fxNote = document.getElementById("fxNote");

  var fx = {
    objectUrl: null, mode: "single", format: "jpg",
    durationMs: 0, scrubbing: false, baseName: "video", capturing: false
  };
  var fxCaptureToken = 0;

  function fxSanitize(name) {
    var dot = name.lastIndexOf(".");
    var stem = dot > 0 ? name.slice(0, dot) : name;
    stem = stem.replace(/[^A-Za-z0-9._-]/g, "_").replace(/^_+|_+$/g, "");
    if (!stem) stem = "video";
    return stem.slice(0, 64);
  }

  function fxPad(n) {
    var t = String(n);
    while (t.length < 3) t = "0" + t;
    return t;
  }

  function fxClampMs(t, dur) {
    if (!(dur > 0)) return 0;
    return Math.min(Math.max(0, t), dur - 1);
  }

  function fxPlan() {
    var dur = fx.durationMs;
    if (!(dur > 0)) return { stamps: [], capped: false };
    if (fx.mode === "single") {
      return { stamps: [fxClampMs(Math.round(fxVideo.currentTime * 1000), dur)], capped: false };
    }
    if (fx.mode === "every") {
      var secs = Math.min(3600, Math.max(1, parseInt(fxInterval.value, 10) || 5));
      var step = secs * 1000;
      var total = 0;
      for (var t = 0; t < dur; t += step) total++;
      var stamps = [];
      for (var u = 0; u < dur && stamps.length < 100; u += step) {
        stamps.push(fxClampMs(u, dur));
      }
      return { stamps: stamps, capped: total > 100 };
    }
    var n = Math.min(100, Math.max(1, parseInt(fxCount.value, 10) || 10));
    var out = [];
    for (var i = 0; i < n; i++) {
      out.push(fxClampMs(Math.floor((2 * i + 1) * dur / (2 * n)), dur));
    }
    return { stamps: out, capped: false };
  }

  function fxRefresh() {
    fxModeSingle.classList.toggle("selected", fx.mode === "single");
    fxModeEvery.classList.toggle("selected", fx.mode === "every");
    fxModeEqual.classList.toggle("selected", fx.mode === "equal");
    fxEveryRow.hidden = fx.mode !== "every";
    fxCountRow.hidden = fx.mode !== "equal";
    fxFmtJpeg.classList.toggle("selected", fx.format === "jpg");
    fxFmtPng.classList.toggle("selected", fx.format === "png");
    var plan = fxPlan();
    fxCapNote.hidden = !plan.capped;
    if (!(fx.durationMs > 0)) {
      fxReadout.textContent = "Pick a video to grab frames from it";
      fxCta.disabled = true;
      fxCta.textContent = "Extract 1 Frame";
      return;
    }
    var fmtLabel = fx.format === "png" ? "PNG" : "JPEG";
    fxReadout.textContent = plan.stamps.length === 1
      ? "1 frame at " + timecode(plan.stamps[0]) + " · " + fmtLabel
      : plan.stamps.length + " frames · " + fmtLabel;
    fxCta.disabled = fx.capturing || plan.stamps.length === 0;
    fxCta.textContent = plan.stamps.length === 1
      ? "Extract 1 Frame"
      : "Extract " + plan.stamps.length + " Frames";
  }

  function fxCaptureAll() {
    var plan = fxPlan();
    if (!plan.stamps.length || fx.capturing) return;
    fxThumbs.innerHTML = "";
    fxNote.hidden = true;
    fx.capturing = true;
    fxCaptureToken++;
    var token = fxCaptureToken;
    var stamps = plan.stamps;
    var index = 0;
    var canvas = document.createElement("canvas");

    function drawCurrent() {
      var mime = fx.format === "png" ? "image/png" : "image/jpeg";
      canvas.width = fxVideo.videoWidth || 320;
      canvas.height = fxVideo.videoHeight || 180;
      var ctx = canvas.getContext ? canvas.getContext("2d") : null;
      if (!ctx) {
        fxNote.hidden = false;
        fxNote.textContent = "This browser can't grab frames here — the Android app saves them as files.";
        return false;
      }
      ctx.drawImage(fxVideo, 0, 0, canvas.width, canvas.height);
      var url;
      try {
        url = canvas.toDataURL(mime, 0.9);
      } catch (e) {
        fxNote.hidden = false;
        fxNote.textContent = "This browser blocked the frame grab — the Android app saves them as files.";
        return false;
      }
      var ext = fx.format === "png" ? "png" : "jpg";
      var name = fx.baseName + "_frame_" + fxPad(index + 1) + "." + ext;
      var link = document.createElement("a");
      link.href = url;
      link.download = name;
      link.className = "fx-thumb-link";
      var img = document.createElement("img");
      img.src = url;
      img.alt = name;
      link.appendChild(img);
      fxThumbs.appendChild(link);
      return true;
    }

    function finish() {
      fxVideo.onseeked = null;
      fx.capturing = false;
      if (token === fxCaptureToken) {
        fxNote.hidden = false;
        fxNote.textContent = "Grabbed " + index + " frame" + (index === 1 ? "" : "s") +
          " — tap one to download it. The Android app saves them into Pictures.";
        fxRefresh();
      }
    }

    function step() {
      if (token !== fxCaptureToken) return;
      if (index >= stamps.length) { finish(); return; }
      var target = stamps[index] / 1000;
      if (Math.abs(fxVideo.currentTime - target) * 1000 < 1) {
        if (drawCurrent()) index++;
        step();
      } else {
        fxVideo.currentTime = target;
      }
    }

    fxVideo.onseeked = function () {
      if (token !== fxCaptureToken) return;
      if (index < stamps.length && drawCurrent()) index++;
      step();
    };
    step();
  }

  function openFrames(file) {
    if (fx.objectUrl) URL.revokeObjectURL(fx.objectUrl);
    fx.objectUrl = URL.createObjectURL(file);
    fx.baseName = fxSanitize(file.name || "video");
    fx.durationMs = 0;
    fxCaptureToken++;
    fx.capturing = false;
    fxVideo.onseeked = null;
    fxThumbs.innerHTML = "";
    fxNote.hidden = true;
    fxEmpty.hidden = true;
    fxVideo.src = fx.objectUrl;
    app.hidden = true;
    framesSection.hidden = false;
    window.requestAnimationFrame(function () {
      framesSection.classList.add("open");
      fxRefresh();
    });
    fxBack.focus();

    fxVideo.onloadedmetadata = function () {
      fx.durationMs = Math.round((fxVideo.duration || 0) * 1000);
      fxRefresh();
    };
    fxVideo.onerror = function () {
      fxReadout.textContent = "Can't play this video in the browser";
    };
  }

  function closeFrames() {
    fxCaptureToken++;
    fx.capturing = false;
    fxVideo.onseeked = null;
    fxVideo.pause();
    framesSection.classList.remove("open");
    window.setTimeout(function () {
      framesSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      fxEmpty.hidden = false;
      fx.durationMs = 0;
      fxThumbs.innerHTML = "";
      if (fx.objectUrl) {
        URL.revokeObjectURL(fx.objectUrl);
        fx.objectUrl = null;
        fxVideo.removeAttribute("src");
        fxVideo.load();
      }
      fxRefresh();
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeFrames — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showFramesWorkspace() {
    app.hidden = true;
    framesSection.hidden = false;
    fxEmpty.hidden = !!fx.objectUrl;
    window.requestAnimationFrame(function () {
      framesSection.classList.add("open");
      fxRefresh();
    });
    fxBack.focus();
  }

  fxPlay.addEventListener("click", function () {
    if (fxVideo.paused) {
      var p = fxVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else fxVideo.pause();
  });
  fxVideo.addEventListener("play", function () { fxPlay.classList.add("playing"); });
  fxVideo.addEventListener("pause", function () { fxPlay.classList.remove("playing"); });
  fxScrub.addEventListener("input", function () {
    fx.scrubbing = true;
    if (fx.durationMs > 0) {
      var ms = (Number(fxScrub.value) / 1000) * fx.durationMs;
      fxTime.textContent = timecode(ms) + " / " + timecode(fx.durationMs);
      if (fx.mode === "single") fxRefresh();
    }
  });
  fxScrub.addEventListener("change", function () {
    if (fx.durationMs > 0) fxVideo.currentTime = (Number(fxScrub.value) / 1000) * fx.durationMs;
    fx.scrubbing = false;
    fxRefresh();
  });
  (function fxTickLoop() {
    window.requestAnimationFrame(function () {
      if (!framesSection.hidden && fx.durationMs > 0 && !fx.scrubbing) {
        var ms = fxVideo.currentTime * 1000;
        fxScrub.value = String(Math.round((ms / fx.durationMs) * 1000));
        fxTime.textContent = timecode(ms) + " / " + timecode(fx.durationMs);
        if (fx.mode === "single" && !fx.capturing) fxRefresh();
      }
      fxTickLoop();
    });
  })();

  fxModeSingle.addEventListener("click", function () { fx.mode = "single"; fxRefresh(); });
  fxModeEvery.addEventListener("click", function () { fx.mode = "every"; fxRefresh(); });
  fxModeEqual.addEventListener("click", function () { fx.mode = "equal"; fxRefresh(); });
  fxInterval.addEventListener("input", fxRefresh);
  fxCount.addEventListener("input", fxRefresh);
  fxFmtJpeg.addEventListener("click", function () { fx.format = "jpg"; fxRefresh(); });
  fxFmtPng.addEventListener("click", function () { fx.format = "png"; fxRefresh(); });

  fxBack.addEventListener("click", closeFrames);
  fxCta.addEventListener("click", fxCaptureAll);

  /* ---- Compressor screen (Phase 9 — local preview twin) ---- */
  var compressSection = document.getElementById("compressor");
  var cpBack = document.getElementById("cpBack");
  var cpVideo = document.getElementById("cpVideo");
  var cpEmpty = document.getElementById("cpEmpty");
  var cpPlay = document.getElementById("cpPlay");
  var cpScrub = document.getElementById("cpScrub");
  var cpTime = document.getElementById("cpTime");
  var cpReadout = document.getElementById("cpReadout");
  var cpModeQuality = document.getElementById("cpModeQuality");
  var cpModeTarget = document.getElementById("cpModeTarget");
  var cpQualityRow = document.getElementById("cpQualityRow");
  var cpTargetRow = document.getElementById("cpTargetRow");
  var cpQSmall = document.getElementById("cpQSmall");
  var cpQBalanced = document.getElementById("cpQBalanced");
  var cpQHigh = document.getElementById("cpQHigh");
  var cpTargetPills = document.querySelectorAll(".cp-target-pill");
  var cpTargetCustom = document.getElementById("cpTargetCustom");
  var cpCustomRow = document.getElementById("cpCustomRow");
  var cpCustomMb = document.getElementById("cpCustomMb");
  var cpCapPills = document.querySelectorAll(".cp-cap-pill");
  var cpEstimate = document.getElementById("cpEstimate");
  var cpEstimateText = document.getElementById("cpEstimateText");
  var cpSmallerNote = document.getElementById("cpSmallerNote");
  var cpCta = document.getElementById("cpCta");
  var cpNote = document.getElementById("cpNote");

  var CP_MIN_BPS = 200 * 1000;
  var CP_AUDIO_BPS = 128 * 1000;
  var CP_FRACTIONS = { small: 0.4, balanced: 0.65, high: 0.9 };

  var cp = {
    objectUrl: null, durationMs: 0, fileSizeBytes: 0,
    width: 0, height: 0, scrubbing: false,
    mode: "quality", quality: "balanced",
    targetMb: 25, custom: false, cap: "original", statusSec: 0
  };

  function cpFormatBytes(bytes) {
    if (bytes < 1024) return bytes + " B";
    var units = ["KB", "MB", "GB", "TB"];
    var value = bytes;
    var unit = -1;
    while (value >= 1024 && unit < units.length - 1) {
      value /= 1024;
      unit++;
    }
    var text = value.toFixed(1);
    if (text.slice(-2) === ".0") text = text.slice(0, -2);
    return text + " " + units[unit];
  }

  function cpSourceBps() {
    if (cp.fileSizeBytes <= 0 || cp.durationMs <= 0) return 0;
    return Math.floor((cp.fileSizeBytes * 8 * 1000) / cp.durationMs);
  }

  /* Mirrors the Android planner: request clamped to [floor, source]. */
  function cpPlan() {
    if (cp.durationMs <= 0) return null;
    var durationSec = cp.durationMs / 1000;
    var audioBps = CP_AUDIO_BPS;
    var total = cpSourceBps();
    var sourceVideo = total > 0 ? Math.max(0, total - audioBps) : 0;
    var alreadySmaller = false;
    var videoBps;
    if (cp.mode === "quality") {
      if (sourceVideo <= 0) return null;
      var requested = Math.round(sourceVideo * CP_FRACTIONS[cp.quality]);
      videoBps = Math.min(Math.max(requested, CP_MIN_BPS), Math.max(CP_MIN_BPS, sourceVideo));
    } else {
      var targetBytes = cp.targetMb * 1000 * 1000;
      if (cp.fileSizeBytes > 0 && cp.fileSizeBytes <= targetBytes) alreadySmaller = true;
      var totalBps = Math.round((cp.targetMb * 8 * 1000 * 1000) / durationSec);
      var wanted = totalBps - audioBps;
      videoBps = sourceVideo > 0
        ? Math.min(Math.max(wanted, CP_MIN_BPS), Math.max(CP_MIN_BPS, sourceVideo))
        : Math.max(wanted, CP_MIN_BPS);
    }
    return {
      videoBps: videoBps,
      alreadySmaller: alreadySmaller,
      estimatedBytes: Math.floor(((videoBps + audioBps) * cp.durationMs) / 8000)
    };
  }

  function cpApply() {
    cpModeQuality.classList.toggle("selected", cp.mode === "quality");
    cpModeTarget.classList.toggle("selected", cp.mode === "target");
    cpQualityRow.hidden = cp.mode !== "quality";
    cpTargetRow.hidden = cp.mode !== "target";
    cpQSmall.classList.toggle("selected", cp.quality === "small");
    cpQBalanced.classList.toggle("selected", cp.quality === "balanced");
    cpQHigh.classList.toggle("selected", cp.quality === "high");
    cpTargetPills.forEach(function (pill) {
      pill.classList.toggle("selected",
        !cp.custom && Number(pill.getAttribute("data-mb")) === cp.targetMb &&
        (!pill.getAttribute("data-status") ||
          Number(pill.getAttribute("data-status")) === cp.statusSec));
    });
    cpTargetCustom.classList.toggle("selected", cp.custom);
    cpCustomRow.hidden = !(cp.mode === "target" && cp.custom);
    cpCapPills.forEach(function (pill) {
      pill.classList.toggle("selected", pill.getAttribute("data-cap") === cp.cap);
    });

    if (cp.durationMs > 0) {
      var bps = cpSourceBps();
      var rate = bps <= 0 ? "bitrate unknown"
        : bps >= 1000 * 1000 ? (bps / (1000 * 1000)).toFixed(1) + " Mbps"
        : Math.round(bps / 1000) + " kbps";
      cpReadout.textContent =
        cpFormatBytes(cp.fileSizeBytes) + " · " + cp.width + " × " + cp.height +
        " · ≈ " + rate + " · " + timecode(cp.durationMs);
      var plan = cpPlan();
      if (plan) {
        cpEstimate.hidden = false;
        cpEstimateText.textContent =
          "Estimated size ≈ " + cpFormatBytes(plan.estimatedBytes) +
          " (from " + cpFormatBytes(cp.fileSizeBytes) + ")";
        cpSmallerNote.hidden = !plan.alreadySmaller;
      } else {
        cpEstimate.hidden = true;
        cpSmallerNote.hidden = true;
      }
    }
    cpCta.disabled = !(cp.durationMs > 0);
  }

  function openCompress(file) {
    if (cp.objectUrl) URL.revokeObjectURL(cp.objectUrl);
    cp.objectUrl = URL.createObjectURL(file);
    cp.durationMs = 0;
    cp.fileSizeBytes = file.size || 0;
    cpNote.hidden = true;
    cpEmpty.hidden = true;
    cpCta.disabled = true;
    cpVideo.src = cp.objectUrl;
    app.hidden = true;
    compressSection.hidden = false;
    window.requestAnimationFrame(function () {
      compressSection.classList.add("open");
    });
    cpBack.focus();

    cpVideo.onloadedmetadata = function () {
      cp.durationMs = Math.round((cpVideo.duration || 0) * 1000);
      cp.width = cpVideo.videoWidth || 0;
      cp.height = cpVideo.videoHeight || 0;
      cpApply();
      var p = cpVideo.play();
      if (p && p.catch) p.catch(function () { /* autoplay may need a press */ });
    };
    cpVideo.onerror = function () {
      cpReadout.textContent = "Can't play this video in the browser";
    };
  }

  function closeCompress() {
    cpVideo.pause();
    compressSection.classList.remove("open");
    window.setTimeout(function () {
      compressSection.hidden = true;
      app.hidden = false;
      app.classList.add("visible");
      cpEmpty.hidden = false;
      cpCta.disabled = true;
      cp.durationMs = 0;
      if (cp.objectUrl) {
        URL.revokeObjectURL(cp.objectUrl);
        cp.objectUrl = null;
        cpVideo.removeAttribute("src");
        cpVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeCompress — hoisted function. */

  /* Opens the workspace immediately; the empty state prompts for a video. */
  function showCompressWorkspace() {
    app.hidden = true;
    compressSection.hidden = false;
    cpEmpty.hidden = !!cp.objectUrl;
    window.requestAnimationFrame(function () {
      compressSection.classList.add("open");
      cpApply();
    });
    cpBack.focus();
  }

  cpPlay.addEventListener("click", function () {
    if (cpVideo.paused) {
      var p = cpVideo.play();
      if (p && p.catch) p.catch(function () { /* no playable source yet */ });
    } else cpVideo.pause();
  });
  cpVideo.addEventListener("play", function () { cpPlay.classList.add("playing"); });
  cpVideo.addEventListener("pause", function () { cpPlay.classList.remove("playing"); });
  cpScrub.addEventListener("input", function () {
    cp.scrubbing = true;
    if (cp.durationMs > 0) {
      var ms = (Number(cpScrub.value) / 1000) * cp.durationMs;
      cpTime.textContent = timecode(ms) + " / " + timecode(cp.durationMs);
    }
  });
  cpScrub.addEventListener("change", function () {
    if (cp.durationMs > 0) cpVideo.currentTime = (Number(cpScrub.value) / 1000) * cp.durationMs;
    cp.scrubbing = false;
  });
  (function cpTickLoop() {
    window.requestAnimationFrame(function () {
      if (!compressSection.hidden && cp.durationMs > 0 && !cp.scrubbing) {
        var ms = cpVideo.currentTime * 1000;
        cpScrub.value = String(Math.round((ms / cp.durationMs) * 1000));
        cpTime.textContent = timecode(ms) + " / " + timecode(cp.durationMs);
      }
      cpTickLoop();
    });
  })();

  cpModeQuality.addEventListener("click", function () { cp.mode = "quality"; cpApply(); });
  cpModeTarget.addEventListener("click", function () { cp.mode = "target"; cpApply(); });
  cpQSmall.addEventListener("click", function () { cp.quality = "small"; cpApply(); });
  cpQBalanced.addEventListener("click", function () { cp.quality = "balanced"; cpApply(); });
  cpQHigh.addEventListener("click", function () { cp.quality = "high"; cpApply(); });
  cpTargetPills.forEach(function (pill) {
    pill.addEventListener("click", function () {
      cp.custom = false;
      cp.targetMb = Number(pill.getAttribute("data-mb")) || 25;
      cp.statusSec = Number(pill.getAttribute("data-status")) || 0;
      if (cp.statusSec > 0) cp.cap = "p720";
      cpApply();
    });
  });
  cpTargetCustom.addEventListener("click", function () { cp.custom = true; cp.statusSec = 0; cpApply(); });
  cpCustomMb.addEventListener("input", function () {
    var v = Number(cpCustomMb.value);
    if (v > 0) {
      cp.targetMb = Math.min(Math.max(v, 1), 1000);
      cpApply();
    }
  });
  cpCapPills.forEach(function (pill) {
    pill.addEventListener("click", function () {
      cp.cap = pill.getAttribute("data-cap") || "original";
      cpApply();
    });
  });

  cpBack.addEventListener("click", closeCompress);
  cpCta.addEventListener("click", function () {
    if (!(cp.durationMs > 0)) return;
    cpNote.hidden = false;
    cpNote.textContent =
      "Compression runs in the Android app — the video is re-encoded at a " +
      "smaller bitrate on your device. This site shows the size math locally " +
      "and never uploads your video.";
  });


  /* ---- file picking (shared by Choose Video + tool tiles) ---- */
  var chooseCard = document.getElementById("chooseCard");
  var fileInput = document.getElementById("fileInput");

  var pickerTarget = "splitter";
  function openPicker() {
    pickerTarget = "splitter";
    fileInput.click();
  }
  function openTrimmerPicker() {
    pickerTarget = "trimmer";
    fileInput.click();
  }
  function openRotatePicker() {
    pickerTarget = "rotate";
    fileInput.click();
  }
  function openCropPicker() {
    pickerTarget = "crop";
    fileInput.click();
  }
  function openAudioPicker() {
    pickerTarget = "audio";
    fileInput.click();
  }
  chooseCard.addEventListener("click", openPicker);
  chooseCard.addEventListener("keydown", function (event) {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      openPicker();
    }
  });

  fileInput.addEventListener("change", function () {
    var file = fileInput.files && fileInput.files[0];
    if (!file) return;
    if (pickerTarget === "trimmer") openTrimmer(file);
    else if (pickerTarget === "rotate") openRotateFlip(file);
    else if (pickerTarget === "crop") openCropResize(file);
    else if (pickerTarget === "audio") openAudioExtractor(file);
    else if (pickerTarget === "speed") openSpeedChanger(file);
    else if (pickerTarget === "frames") openFrames(file);
    else if (pickerTarget === "compressor") openCompress(file);
    else if (pickerTarget === "gif") openGif(file);
    else openSplitter(file);
    fileInput.value = "";
  });

  /* In-tool "Choose Video" buttons (empty states) use the same local picker. */
  document.querySelectorAll(".tool-pick-btn").forEach(function (button) {
    button.addEventListener("click", function () {
      pickerTarget = button.getAttribute("data-pick");
      fileInput.click();
    });
  });

  /* ---- tool grid: implemented tools open their workspace right away;
     planned tools get an honest Coming soon sheet ---- */
  var grid = document.getElementById("grid");
  grid.addEventListener("click", function (event) {
    var button = event.target.closest ? event.target.closest(".tool") : null;
    if (!button) return;
    var tool = button.getAttribute("data-tool");
    if (tool === "Splitter") {
      showSplitterWorkspace();
      return;
    }
    if (tool === "Trimmer") {
      showTrimmerWorkspace();
      return;
    }
    if (tool === "Rotate & Flip") {
      showRotateWorkspace();
      return;
    }
    if (tool === "Crop & Resize") {
      showCropWorkspace();
      return;
    }
    if (tool === "Audio Extractor") {
      showAudioWorkspace();
      return;
    }
    if (tool === "Merger") {
      showMergerWorkspace();
      return;
    }
    if (tool === "Speed Changer") {
      showSpeedWorkspace();
      return;
    }
    if (tool === "Video to Images") {
      showFramesWorkspace();
      return;
    }
    if (tool === "Compressor") {
      showCompressWorkspace();
      return;
    }
    if (tool === "Video to GIF") {
      showGifWorkspace();
      return;
    }
    openPanel(
      tool,
      "Coming soon",
      tool + " is still on the workbench. Splitter, Trimmer, Rotate & Flip, Crop & Resize, Audio Extractor, Merger, Speed Changer, Compressor and Video to Images already work — pick a video and try them."
    );
  });

  /* ---- bottom nav + header icon buttons ---- */
  var nav = document.querySelector(".bottomnav");
  var navItems = document.querySelectorAll(".nav-item");

  function setActiveNav(section) {
    navItems.forEach(function (item) {
      item.classList.toggle("active", item.getAttribute("data-nav") === section);
    });
  }

  function goHome() {
    closePanel();
    if (!splitter.hidden) closeSplitter();
    if (!trimmer.hidden) closeTrimmer();
    if (!rotateSection.hidden) closeRotateFlip();
    if (!cropSection.hidden) closeCropResize();
    if (!audioSection.hidden) closeAudioExtractor();
    if (!mergerSection.hidden) closeMerger();
    if (!speedSection.hidden) closeSpeedChanger();
    if (!framesSection.hidden) closeFrames();
    if (!compressSection.hidden) closeCompress();
    if (!gifSection.hidden) closeGif();
    setActiveNav("home");
  }

  nav.addEventListener("click", function (event) {
    var button = event.target.closest ? event.target.closest(".nav-item") : null;
    if (!button) return;
    var section = button.getAttribute("data-nav");
    if (section === "home") {
      goHome();
      return;
    }
    if (section === "projects") {
      setActiveNav("projects");
      openPanel(
        "Projects",
        "Projects",
        "Your recent exports appear here with their tool, size and date. " +
        "Open or share any of them again with one tap, straight from the app \u2014 no sign-in, nothing leaves this device unless you choose to share it."
      );
    } else if (section === "settings") {
      setActiveNav("settings");
      openPanel(
        "Settings",
        "Settings",
        "Export folder: Default folders. In the app you can choose any folder once " +
        "with the system picker \u2014 exports then save into its Video, Audio and Pictures " +
        "subfolders, and you can reset to the defaults anytime. No broad storage access is ever requested."
      );
    }
  });

  var settingsBtn = document.getElementById("settingsBtn");
  if (settingsBtn) {
    settingsBtn.addEventListener("click", function () {
      setActiveNav("settings");
      openPanel(
        "Settings",
        "Settings",
        "Export folder: Default folders. In the app you can choose any folder once " +
        "with the system picker \u2014 exports then save into its Video, Audio and Pictures " +
        "subfolders, and you can reset to the defaults anytime. No broad storage access is ever requested."
      );
    });
  }
  var profileBtn = document.getElementById("profileBtn");
  if (profileBtn) {
    profileBtn.addEventListener("click", function () {
      openPanel(
        "Profile",
        "Coming soon",
        "Profiles arrive in a later phase. Everything here works without an account — your videos never leave this device."
      );
    });
  }
})();

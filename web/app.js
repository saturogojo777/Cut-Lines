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
    window.setTimeout(reveal, 1600);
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
  document.addEventListener("keydown", function (event) {
    if (event.key === "Escape" && !panel.hidden) closePanel();
    if (event.key === "Escape" && !document.getElementById("trimmer").hidden) closeTrimmer();
    if (event.key === "Escape" && !document.getElementById("rotate").hidden) closeRotateFlip();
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

  var state = {
    bounds: 0,
    marks: [],
    objectUrl: null,
    scrubbing: false,
    hintTimer: 0,
    mode: "fast"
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

  function refreshReadout() {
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
    spExportNote.hidden = true;
    spHint.hidden = true;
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
      if (state.objectUrl) {
        URL.revokeObjectURL(state.objectUrl);
        state.objectUrl = null;
        video.removeAttribute("src");
        video.load();
      }
    }, reducedMotion ? 0 : 300);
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
    if (video.paused) video.play();
    else video.pause();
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
      if (tm.objectUrl) {
        URL.revokeObjectURL(tm.objectUrl);
        tm.objectUrl = null;
        tmVideo.removeAttribute("src");
        tmVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeTrimmer — hoisted function. */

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
    if (tmVideo.paused) tmVideo.play();
    else tmVideo.pause();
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
      if (rf.objectUrl) {
        URL.revokeObjectURL(rf.objectUrl);
        rf.objectUrl = null;
        rfVideo.removeAttribute("src");
        rfVideo.load();
      }
    }, reducedMotion ? 0 : 300);
  }
  /* Escape handler (registered earlier) calls closeRotateFlip — hoisted function. */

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
    if (rfVideo.paused) rfVideo.play();
    else rfVideo.pause();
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
    else openSplitter(file);
    fileInput.value = "";
  });

  /* ---- tool grid: Splitter/Trimmer open the picker; the rest are honest placeholders ---- */
  var grid = document.getElementById("grid");
  grid.addEventListener("click", function (event) {
    var button = event.target.closest(".tool");
    if (!button) return;
    var tool = button.getAttribute("data-tool");
    if (tool === "Splitter") {
      openPicker();
      return;
    }
    if (tool === "Trimmer") {
      openTrimmerPicker();
      return;
    }
    if (tool === "Rotate & Flip") {
      openRotatePicker();
      return;
    }
    openPanel(
      tool,
      "Phase " + button.getAttribute("data-phase"),
      tool + " (" + button.getAttribute("data-sub") +
        ") is not implemented yet — no fake UI. Honest status lives in the Master Tracker."
    );
  });

  /* ---- bottom nav ---- */
  var nav = document.querySelector(".bottomnav");
  nav.addEventListener("click", function (event) {
    var button = event.target.closest(".nav-item");
    if (!button) return;
    var section = button.getAttribute("data-nav");
    if (section === "home") {
      closePanel();
      return;
    }
    if (section === "projects") {
      openPanel(
        "Projects",
        "Projects",
        "Export history arrives in a later phase — see the Master Plan roadmap."
      );
    } else if (section === "settings") {
      openPanel(
        "Settings",
        "Settings",
        "Settings arrive in a later phase. Theme already follows your system (dark / light)."
      );
    }
  });
})();

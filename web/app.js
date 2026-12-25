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
    hintTimer: 0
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
  document.getElementById("spFast").addEventListener("click", function () {
    spHint.hidden = true;
  });
  document.getElementById("spExact").addEventListener("click", function () {
    showHint("Exact frame cuts arrive with Phase 2", false);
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
    var p = currentPlan();
    if (!p.ok) { showHint(p.reason, true); return; }
    spExportNote.hidden = false;
    spExportNote.textContent =
      "Export runs in the Android app — this site previews locally and never uploads your video (Phase 1).";
  });

  /* ---- file picking (shared by Choose Video + Splitter tool) ---- */
  var chooseCard = document.getElementById("chooseCard");
  var fileInput = document.getElementById("fileInput");

  function openPicker() { fileInput.click(); }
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
    openSplitter(file);
    fileInput.value = "";
  });

  /* ---- tool grid: Splitter opens the picker; the rest are honest placeholders ---- */
  var grid = document.getElementById("grid");
  grid.addEventListener("click", function (event) {
    var button = event.target.closest(".tool");
    if (!button) return;
    var tool = button.getAttribute("data-tool");
    if (tool === "Splitter") {
      openPicker();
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

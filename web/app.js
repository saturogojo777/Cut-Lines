/* Cutline web scaffold — honest interactive shell (Phase 0).
   No external requests, no trackers, no personal or internal data. */

(function () {
  "use strict";

  var reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var splash = document.getElementById("splash");
  var app = document.getElementById("app");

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

  /* ---- Choose Video: local file pick only (export arrives with Phase 1) ---- */
  var chooseCard = document.getElementById("chooseCard");
  var fileInput = document.getElementById("fileInput");
  var picked = document.getElementById("picked");

  function openPicker() {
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
    if (!file) {
      return;
    }
    picked.hidden = false;
    picked.textContent =
      "Selected: " + file.name + " — export runs on device in Phase 1.";
  });

  /* ---- Honest placeholder panel (never fake functionality) ---- */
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
    if (event.key === "Escape" && !panel.hidden) {
      closePanel();
    }
  });

  var grid = document.getElementById("grid");
  grid.addEventListener("click", function (event) {
    var button = event.target.closest(".tool");
    if (!button) {
      return;
    }
    openPanel(
      button.getAttribute("data-tool"),
      "Phase " + button.getAttribute("data-phase"),
      button.getAttribute("data-tool") +
        " (" +
        button.getAttribute("data-sub") +
        ") is not implemented yet — no fake UI. Honest status lives in the Master Tracker."
    );
  });

  /* ---- Bottom nav ---- */
  var nav = document.querySelector(".bottomnav");
  nav.addEventListener("click", function (event) {
    var button = event.target.closest(".nav-item");
    if (!button) {
      return;
    }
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

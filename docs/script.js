// Our Cloud Storage site: theme preview, dark-mode toggle, phone tab HUD.
(function () {
  var root = document.documentElement;

  // Restore saved choices
  try {
    var savedTheme = localStorage.getItem("ocs-theme");
    if (savedTheme) root.setAttribute("data-theme", savedTheme);
    var savedMode = localStorage.getItem("ocs-mode");
    if (savedMode) root.setAttribute("data-mode", savedMode);
  } catch (e) { /* private mode: defaults apply */ }

  // Theme picker (recolors page + phone mockup via CSS variables)
  var cards = document.querySelectorAll("[data-theme-pick]");
  function syncCards() {
    cards.forEach(function (card) {
      card.setAttribute("aria-checked",
        card.getAttribute("data-theme-pick") === root.getAttribute("data-theme") ? "true" : "false");
    });
  }
  cards.forEach(function (card) {
    card.addEventListener("click", function () {
      root.setAttribute("data-theme", card.getAttribute("data-theme-pick"));
      try { localStorage.setItem("ocs-theme", root.getAttribute("data-theme")); } catch (e) {}
      syncCards();
    });
  });
  syncCards();

  // Dark / light toggle (defaults to system preference)
  var toggle = document.getElementById("mode-toggle");
  function isDark() {
    var mode = root.getAttribute("data-mode");
    if (mode) return mode === "dark";
    return window.matchMedia("(prefers-color-scheme: dark)").matches;
  }
  if (toggle) {
    toggle.addEventListener("click", function () {
      var next = isDark() ? "light" : "dark";
      root.setAttribute("data-mode", next);
      try { localStorage.setItem("ocs-mode", next); } catch (e) {}
    });
  }

  // Phone mockup tab bar: sliding segment follows the tapped tab,
  // like the app's HUD.
  var tabs = document.querySelectorAll(".ph-tab");
  var segment = document.querySelector(".ph-segment");
  tabs.forEach(function (tab, i) {
    tab.addEventListener("click", function () {
      tabs.forEach(function (t) { t.classList.remove("is-active"); });
      tab.classList.add("is-active");
      if (segment) segment.style.transform = "translateX(" + i * 100 + "%)";
    });
  });
})();

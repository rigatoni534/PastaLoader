(function () {
  "use strict";

  /* ---------- Saved preferences (best effort: storage can be unavailable) ---------- */
  function load(key) { try { return localStorage.getItem(key); } catch (e) { return null; } }
  function save(key, value) { try { localStorage.setItem(key, value); } catch (e) { /* ignore */ } }

  /* ---------- Theme: light / dark / system ---------- */
  var themeIcons = { auto: "brightness_auto", light: "light_mode", dark: "dark_mode" };
  var themeGroup = document.getElementById("theme-group");
  var themeToggleIcon = document.getElementById("theme-toggle-icon");

  function applyTheme(theme) {
    if (!themeIcons[theme]) theme = "auto";
    if (window.mdui) mdui.setTheme(theme);
    themeToggleIcon.textContent = themeIcons[theme];
    if (themeGroup && themeGroup.value !== theme) themeGroup.value = theme;
    save("pastaloader-theme", theme);
    updateThemeColorMeta();
  }
  document.getElementById("theme-toggle").addEventListener("click", function () {
    var order = ["auto", "light", "dark"];
    var current = (window.mdui && mdui.getTheme()) || "auto";
    applyTheme(order[(order.indexOf(current) + 1) % order.length]);
  });
  if (themeGroup) themeGroup.addEventListener("change", function () { applyTheme(themeGroup.value); });

  /* ---------- Colors: the apps' seed colors ---------- */
  var seeds = [
    ["#6750A4", "Violet"], ["#4A6CF7", "Blue"], ["#00897B", "Teal"], ["#4CAF50", "Green"],
    ["#F9A825", "Amber"], ["#FF7043", "Orange"], ["#E53935", "Red"], ["#EC407A", "Pink"],
    ["#8D6E63", "Brown"], ["#607D8B", "Slate"]
  ];
  var swatchBox = document.getElementById("swatches");

  function applySeed(hex) {
    if (window.mdui) mdui.setColorScheme(hex);
    var buttons = swatchBox.querySelectorAll(".swatch");
    for (var i = 0; i < buttons.length; i++) {
      var on = buttons[i].getAttribute("data-color") === hex;
      buttons[i].setAttribute("aria-checked", on ? "true" : "false");
      buttons[i].tabIndex = on ? 0 : -1;
    }
    save("pastaloader-seed", hex);
    updateThemeColorMeta();
  }
  seeds.forEach(function (seed, i) {
    var b = document.createElement("button");
    b.type = "button";
    b.className = "swatch";
    b.style.background = seed[0];
    b.setAttribute("role", "radio");
    b.setAttribute("aria-label", seed[1]);
    b.setAttribute("data-color", seed[0]);
    b.innerHTML = '<span class="msr fill">check</span>';
    b.addEventListener("click", function () { applySeed(seed[0]); });
    b.addEventListener("keydown", function (e) {
      var step = e.key === "ArrowRight" || e.key === "ArrowDown" ? 1 : e.key === "ArrowLeft" || e.key === "ArrowUp" ? -1 : 0;
      if (!step) return;
      e.preventDefault();
      var next = seeds[(i + step + seeds.length) % seeds.length][0];
      applySeed(next);
      swatchBox.querySelector('[data-color="' + next + '"]').focus();
    });
    swatchBox.appendChild(b);
  });

  /* Keep the browser's address bar color in step with the page surface. */
  function updateThemeColorMeta() {
    requestAnimationFrame(function () {
      var rgb = getComputedStyle(document.documentElement).getPropertyValue("--mdui-color-surface").trim();
      if (!rgb) return;
      var metas = document.querySelectorAll('meta[name="theme-color"]');
      for (var i = 0; i < metas.length; i++) metas[i].setAttribute("content", "rgb(" + rgb + ")");
    });
  }
  var savedSeed = load("pastaloader-seed");
  applySeed(seeds.some(function (s) { return s[0] === savedSeed; }) ? savedSeed : seeds[0][0]);
  applyTheme(load("pastaloader-theme") || "auto");

  /* ---------- Which PastaLoader fits this phone? ---------- */
  (function detect() {
    var modern = document.getElementById("card-modern");
    var legacy = document.getElementById("card-legacy");
    var text = document.getElementById("detect-text");
    var heroBtn = document.getElementById("hero-download");
    var heroLabel = document.getElementById("hero-download-label");
    var m = /Android\s+(\d+)(?:\.(\d+))?/i.exec(navigator.userAgent || "");
    if (!m) {
      if (text) text.textContent = "This isn't an Android phone. Download on your phone, or copy the link of the APK you want and open it there.";
      return;
    }
    var major = parseInt(m[1], 10);
    // Chrome on Android freezes the version it reports at 10 ("Android 10; K"), so a 10 could be anything newer.
    var frozen = major === 10 && !m[2];
    var useModern = major >= 12 || frozen;
    var card = useModern ? modern : legacy;
    card.classList.add("recommended");
    card.querySelector(".badge").hidden = false;
    if (heroBtn) heroBtn.setAttribute("href", card.querySelector("mdui-button").getAttribute("href"));
    if (heroLabel) heroLabel.textContent = useModern ? "Download Modern" : "Download Older";
    if (text) {
      text.textContent = frozen
        ? "Your browser doesn't say which Android you have. If it's Android 12 or newer, Modern is right; if not, use Older."
        : useModern ? "You're on Android " + major + ": take Modern."
        : "You're on Android " + major + ": take Older, it runs on Android 5 and up.";
    }
  })();

  /* ---------- Latest version, from the newest GitHub release ---------- */
  (function version() {
    if (!window.fetch) return;
    fetch("https://api.github.com/repos/rigatoni534/PastaLoader/releases/latest", { headers: { Accept: "application/vnd.github+json" } })
      .then(function (r) { return r.ok ? r.json() : null; })
      .then(function (rel) {
        if (!rel || !rel.tag_name) return;
        var v = rel.tag_name.replace(/^v/i, "");
        var nodes = document.querySelectorAll("[data-version]");
        for (var i = 0; i < nodes.length; i++) nodes[i].textContent = v;
      })
      .catch(function () { /* offline or rate limited: the links still work */ });
  })();

  /* ---------- Demo: tap Update and watch it go ---------- */
  (function demo() {
    var cards = Array.prototype.slice.call(document.querySelectorAll(".demo-card"));
    var sub = document.getElementById("demo-sub");
    var all = document.getElementById("demo-all");
    var reduce = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;

    function pending() { return cards.filter(function (c) { return c.classList.contains("has-update"); }).length; }
    function refresh() {
      var n = pending();
      sub.textContent = n ? (n === 1 ? "1 update ready" : n + " updates ready") : "All up to date";
      all.style.display = n ? "" : "none";
    }
    cards.forEach(function (c) {
      if (!c.classList.contains("done")) c.classList.add("has-update");
      var btn = c.querySelector(".demo-btn");
      var status = c.querySelector(".demo-status");
      var bar = c.querySelector(".demo-bar i");
      c.run = function (after) {
        if (!c.classList.contains("has-update") || c.classList.contains("busy")) { if (after) after(); return; }
        c.classList.add("busy");
        btn.disabled = true;
        var p = 0;
        (function tick() {
          p += reduce ? 100 : 3 + Math.random() * 6;
          if (p >= 100) {
            c.classList.remove("busy", "has-update");
            c.classList.add("done");
            status.textContent = "Up to date · " + c.getAttribute("data-to");
            btn.textContent = "Open";
            bar.style.width = "0";
            refresh();
            if (after) after();
            return;
          }
          status.textContent = "Downloading " + Math.floor(p) + "%";
          bar.style.width = p + "%";
          setTimeout(tick, 60);
        })();
      };
      btn.addEventListener("click", function () { if (c.classList.contains("has-update")) c.run(); });
    });
    all.addEventListener("click", function () {
      var todo = cards.filter(function (c) { return c.classList.contains("has-update"); });
      (function next() { var c = todo.shift(); if (c) c.run(next); })();
    });
    refresh();
  })();

  /* ---------- The jelly: Pastaboard's bouncing shapes ---------- */
  (function jelly() {
    var canvas = document.getElementById("jelly");
    if (!canvas || !canvas.getContext) return;
    var ctx = canvas.getContext("2d");
    var reduce = window.matchMedia && matchMedia("(prefers-reduced-motion: reduce)").matches;
    var dpr = Math.min(window.devicePixelRatio || 1, 2);
    var W = 0, H = 0;

    /* Twelve blobs: [points, inner ratio, rounding]. Drawn as smooth closed curves. */
    var kinds = [[9, 0.8], [4, 0.35], [8, 0.72], [10, 0.78], [5, 0.5], [6, 0.8], [5, 0.9], [7, 0.62], [4, 0.85], [6, 0.9], [8, 0.55], [12, 0.8]];
    function blob(n, inner) {
      var pts = [];
      for (var i = 0; i < n * 2; i++) {
        var a = Math.PI * i / n - Math.PI / 2, r = i % 2 === 0 ? 0.5 : 0.5 * inner;
        pts.push([0.5 + r * Math.cos(a), 0.5 + r * Math.sin(a)]);
      }
      var p = new Path2D(), len = pts.length;
      function mid(i) { var a = pts[i % len], b = pts[(i + 1) % len]; return [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2]; }
      var s = mid(len - 1);
      p.moveTo(s[0], s[1]);
      for (var j = 0; j < len; j++) { var m = mid(j); p.quadraticCurveTo(pts[j][0], pts[j][1], m[0], m[1]); }
      p.closePath();
      return p;
    }
    var paths = kinds.map(function (k) { return blob(k[0], k[1]); });

    /* Seeded random, so the first frame is always the same. */
    var seed = 7;
    function rnd() { seed = (seed * 16807) % 2147483647; return (seed - 1) / 2147483646; }

    function Floater(size, shape, color, cruise, fast) {
      this.size = size; this.shape = shape; this.color = color; this.cruise = cruise; this.fast = fast;
      var dir = rnd() * Math.PI * 2;
      this.x = 0; this.y = 0;
      this.vx = Math.cos(dir) * cruise; this.vy = Math.sin(dir) * cruise;
      this.angle = rnd() * 360; this.spin = (rnd() - 0.5) * (fast ? 160 : 24);
      this.squash = 0;
    }
    Floater.prototype = { get radius() { return this.size * 0.42; }, get mass() { return this.size * this.size * 0.1764; } };

    var floaters = [], i;
    for (i = 0; i < 7; i++) floaters.push(new Floater(90 + rnd() * 110, i % 8, i % 3, 28 + rnd() * 26, false));
    for (i = 0; i < 4; i++) floaters.push(new Floater(34 + rnd() * 26, 8 + i % 4, 3 + i % 2, 150 + rnd() * 80, true));
    var placed = false;

    function place() {
      var r = 11;
      function rr() { r = (r * 16807) % 2147483647; return (r - 1) / 2147483646; }
      floaters.forEach(function (f, idx) {
        var tries = 0;
        do { f.x = rr() * W; f.y = rr() * H; tries++; }
        while (tries < 30 && floaters.slice(0, idx).some(function (o) { return Math.hypot(o.x - f.x, o.y - f.y) < o.radius + f.radius; }));
      });
      placed = true;
    }

    function resize() {
      W = canvas.clientWidth;
      H = Math.min(Math.max(window.innerHeight * 0.95, 520), 900);
      canvas.style.height = H + "px";
      canvas.width = Math.round(W * dpr);
      canvas.height = Math.round(H * dpr);
      if (!placed || floaters.some(function (f) { return f.x > W + f.radius || f.y > H + f.radius; })) place();
    }
    resize();
    window.addEventListener("resize", resize);

    function step(dt) {
      var f, k, a, b;
      for (k = 0; k < floaters.length; k++) {
        f = floaters[k];
        f.x += f.vx * dt; f.y += f.vy * dt;
        var slack = f.fast ? -f.radius : f.radius * 0.4;
        if ((f.x < -slack && f.vx < 0) || (f.x > W + slack && f.vx > 0)) { f.vx = -f.vx; f.squash = 0.6; }
        if ((f.y < -slack && f.vy < 0) || (f.y > H + slack && f.vy > 0)) { f.vy = -f.vy; f.squash = 0.6; }
        f.angle += f.spin * dt;
        var rest = f.fast ? 90 : 10;
        if (Math.abs(f.spin) > rest) f.spin -= (f.spin - rest * Math.sign(f.spin)) * (1 - Math.exp(-0.8 * dt));
        f.squash = Math.max(0, f.squash - dt * 3.5);
        var v = Math.hypot(f.vx, f.vy);
        if (v > 1e-3) {
          var target = v + (f.cruise - v) * (1 - Math.exp(-0.7 * dt));
          f.vx *= target / v; f.vy *= target / v;
        }
      }
      for (var i2 = 0; i2 < floaters.length; i2++) for (var j2 = i2 + 1; j2 < floaters.length; j2++) {
        a = floaters[i2]; b = floaters[j2];
        var dx = b.x - a.x, dy = b.y - a.y, dist = Math.hypot(dx, dy), minDist = a.radius + b.radius;
        if (dist >= minDist || dist < 1e-3) continue;
        var nx = dx / dist, ny = dy / dist, overlap = minDist - dist, total = a.mass + b.mass;
        a.x -= nx * overlap * (b.mass / total); a.y -= ny * overlap * (b.mass / total);
        b.x += nx * overlap * (a.mass / total); b.y += ny * overlap * (a.mass / total);
        var rel = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny;
        if (rel <= 0) continue;
        var impulse = (1 + 0.95) * rel / total;
        a.vx -= impulse * b.mass * nx; a.vy -= impulse * b.mass * ny;
        b.vx += impulse * a.mass * nx; b.vy += impulse * a.mass * ny;
        var tangent = (a.vx - b.vx) * -ny + (a.vy - b.vy) * nx;
        a.spin += tangent * 0.08 * (b.mass / total); b.spin -= tangent * 0.08 * (a.mass / total);
        a.squash = Math.min(1, a.squash + 0.5 * b.mass / total + 0.2);
        b.squash = Math.min(1, b.squash + 0.5 * a.mass / total + 0.2);
      }
    }

    /* Poke: shapes near a click or tap get pushed away, like a jar of jelly. */
    function poke(px, py) {
      var reach = 220;
      floaters.forEach(function (f) {
        var dx = f.x - px, dy = f.y - py, d = Math.max(1, Math.hypot(dx, dy));
        if (d > reach) return;
        var force = (1 - d / reach) * 900 * (f.fast ? 1.4 : 1);
        f.vx += dx / d * force; f.vy += dy / d * force;
        f.spin += (dx > 0 ? 1 : -1) * force * 0.15;
        if (d < f.radius) f.squash = 1;
      });
    }
    window.addEventListener("pointerdown", function (e) {
      if (e.target.closest && e.target.closest("mdui-button, mdui-card, mdui-segmented-button-group, button, a, mdui-top-app-bar, .demo")) return;
      var rect = canvas.getBoundingClientRect();
      if (e.clientY >= rect.top && e.clientY <= rect.bottom) poke(e.clientX - rect.left, e.clientY - rect.top);
    });

    var palette = [], tick = 0;
    function readColors() {
      var cs = getComputedStyle(document.documentElement);
      function c(name) { return cs.getPropertyValue(name).trim().replace(/\s+/g, ",").replace(/,+/g, ","); }
      palette = [c("--mdui-color-primary-container"), c("--mdui-color-tertiary-container"), c("--mdui-color-secondary-container"), c("--mdui-color-primary"), c("--mdui-color-tertiary")];
    }

    var last = 0;
    function frame(now) {
      requestAnimationFrame(frame);
      if (document.hidden) { last = 0; return; }
      var dt = last ? Math.min((now - last) / 1000, 0.05) : 0;
      last = now;
      if (tick++ % 30 === 0) readColors();
      if (!palette[0] || !W) return;
      step(dt);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, W, H);
      var fadeStart = H * 0.35, fadeLen = H * 0.6;
      floaters.forEach(function (f) {
        var below = Math.min(1, Math.max(0, (f.y - fadeStart) / fadeLen));
        var eased = below * below * (3 - 2 * below);
        var alpha = (f.fast ? 0.5 : 0.55) * (1 - 0.95 * eased);
        ctx.save();
        ctx.translate(f.x, f.y);
        ctx.rotate(f.angle * Math.PI / 180);
        ctx.scale(1 + f.squash * 0.18, 1 - f.squash * 0.18);
        ctx.scale(f.size, f.size);
        ctx.translate(-0.5, -0.5);
        ctx.fillStyle = "rgba(" + palette[f.color] + "," + alpha + ")";
        ctx.fill(paths[f.shape]);
        ctx.restore();
      });
    }
    if (reduce) { readColors(); step(0); }
    requestAnimationFrame(frame);
  })();
})();

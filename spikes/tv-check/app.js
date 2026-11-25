/*
 * TV check spike (F-01). Throwaway diagnostics page, not production code.
 * Written in ES5 on purpose: old TV browsers must be able to parse it,
 * otherwise the whole script fails silently and nothing is learned.
 */
(function () {
  'use strict';

  var STORE_KEY = 'tvcheck.v1';
  var FILES = {
    jpeg: 'media/test.jpg',
    png: 'media/test.png',
    portrait: 'media/test-portrait.jpg',
    large: 'media/test-large.jpg',
    video: 'media/test.mp4',
    videoBaseline: 'media/test-baseline.mp4'
  };
  var CLOSE_KEYS = [13, 8, 27, 461, 10009]; // OK, Backspace, Esc, LG Back, Samsung Back

  var startedAt = Date.now();
  var rotation = 0;
  var stageOpen = false;
  var lastFocused = null;
  var lsWorks = false;
  var state;

  function $(id) { return document.getElementById(id); }

  function pad(n) { return n < 10 ? '0' + n : String(n); }

  function hms(t) {
    var d = new Date(t);
    return pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
  }

  function duration(ms) {
    var s = Math.round(ms / 1000);
    if (s < 120) { return s + ' s'; }
    var m = Math.floor(s / 60);
    if (m < 120) { return m + ' min ' + (s % 60) + ' s'; }
    return Math.floor(m / 60) + ' h ' + (m % 60) + ' min';
  }

  function once(fn) {
    var done = false;
    return function () {
      if (done) { return; }
      done = true;
      fn.apply(null, arguments);
    };
  }

  // ---------- persisted state (power cycle and screensaver checks) ----------

  function readState() {
    try {
      var raw = window.localStorage.getItem(STORE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch (e) {
      return null;
    }
  }

  function saveState() {
    if (!lsWorks) { return; }
    try {
      window.localStorage.setItem(STORE_KEY, JSON.stringify(state));
    } catch (e) { /* storage full or blocked; the diagnostics row shows it */ }
  }

  // ---------- log and diagnostics table ----------

  function log(msg, cls, persist) {
    var li = document.createElement('li');
    li.className = cls || 'info';
    li.appendChild(document.createTextNode(hms(Date.now()) + '  ' + msg));
    var list = $('log');
    list.insertBefore(li, list.firstChild);
    while (list.childNodes.length > 80) { list.removeChild(list.lastChild); }
    if (persist !== false && state) {
      state.events.push({ t: Date.now(), m: msg, c: cls || 'info' });
      if (state.events.length > 60) { state.events.shift(); }
      saveState();
    }
  }

  function row(id, label, value, cls) {
    var tr = $('row-' + id);
    if (!tr) {
      tr = document.createElement('tr');
      tr.id = 'row-' + id;
      var l = document.createElement('td');
      l.className = 'label';
      l.appendChild(document.createTextNode(label));
      tr.appendChild(l);
      tr.appendChild(document.createElement('td'));
      $('diag').appendChild(tr);
    }
    var v = tr.childNodes[1];
    v.className = cls || 'info';
    v.innerHTML = '';
    v.appendChild(document.createTextNode(String(value)));
  }

  function yesNo(flag) { return flag ? 'yes' : 'no'; }
  function okFail(flag) { return flag ? 'ok' : 'fail'; }

  function canEval(src) {
    try {
      /* jshint evil:true */
      new Function(src);
      return true;
    } catch (e) {
      return false;
    }
  }

  // ---------- static diagnostics ----------

  function staticDiagnostics() {
    var nav = window.navigator;
    row('ua', 'User agent', nav.userAgent);
    row('screen', 'Screen', screen.width + ' x ' + screen.height);
    row('viewport', 'Viewport (CSS px)', window.innerWidth + ' x ' + window.innerHeight);
    row('dpr', 'Device pixel ratio', window.devicePixelRatio || 'n/a');

    var tz = 'n/a';
    try { tz = Intl.DateTimeFormat().resolvedOptions().timeZone || 'n/a'; } catch (e) { /* no Intl */ }
    row('tz', 'Time zone', tz + ' (UTC offset ' + (-new Date().getTimezoneOffset() / 60) + ' h)');
    row('loadTime', 'TV time at load', new Date(startedAt).toString());

    var conn = nav.connection || nav.mozConnection || nav.webkitConnection;
    var connText = conn ? ((conn.type || '?') + ' / ' + (conn.effectiveType || '?')) : 'API not available';
    row('online', 'Online / connection', yesNo(nav.onLine) + ' \u00B7 ' + connText);
    row('https', 'Loaded over HTTPS', yesNo(location.protocol === 'https:'), okFail(location.protocol === 'https:'));

    var hasFetch = typeof window.fetch === 'function';
    var hasPromise = typeof window.Promise === 'function';
    var hasArrow = canEval('var f = () => 1;');
    var hasAsync = canEval('async function f() { await 1; }');
    var hasClass = canEval('class A {}');
    row('fetch', 'fetch', yesNo(hasFetch), okFail(hasFetch));
    row('promise', 'Promise', yesNo(hasPromise), okFail(hasPromise));
    row('es2015', 'Arrow functions / classes', yesNo(hasArrow) + ' / ' + yesNo(hasClass), okFail(hasArrow && hasClass));
    row('async', 'async / await', yesNo(hasAsync), hasAsync ? 'ok' : 'warn');
    row('esm', 'ES modules', 'checking...');

    var style = document.documentElement.style;
    var hasTransform = 'transform' in style || 'webkitTransform' in style;
    var hasAnim = 'animation' in style || 'webkitAnimation' in style;
    row('css', 'CSS transform / animation / object-fit',
      yesNo(hasTransform) + ' / ' + yesNo(hasAnim) + ' / ' + yesNo('objectFit' in style),
      hasTransform ? 'ok' : 'fail');

    var de = document.documentElement;
    var fsApi = de.requestFullscreen ? 'standard' : de.webkitRequestFullscreen ? 'webkit' :
      de.mozRequestFullScreen ? 'moz' : de.msRequestFullscreen ? 'ms' : 'none';
    row('fsApi', 'Fullscreen API', fsApi, fsApi === 'none' ? 'warn' : 'ok');

    var hasSw = 'serviceWorker' in nav;
    var controlled = hasSw && !!nav.serviceWorker.controller;
    row('sw', 'Service worker', hasSw ? ('supported \u00B7 page controlled: ' + yesNo(controlled)) : 'not supported',
      hasSw ? 'ok' : 'fail');
    row('caches', 'Cache API', yesNo('caches' in window), okFail('caches' in window));
    row('idb', 'IndexedDB', yesNo('indexedDB' in window), okFail('indexedDB' in window));
    row('visibility', 'Page Visibility API', yesNo(typeof document.hidden !== 'undefined'));

    try {
      window.localStorage.setItem('tvcheck.probe', 'x');
      lsWorks = window.localStorage.getItem('tvcheck.probe') === 'x';
      window.localStorage.removeItem('tvcheck.probe');
    } catch (e) {
      lsWorks = false;
    }
    row('ls', 'localStorage write/read', lsWorks ? 'ok' : 'fail', okFail(lsWorks));

    var v = document.createElement('video');
    var canPlay = function (type) { return v.canPlayType ? (v.canPlayType(type) || 'no') : 'n/a'; };
    row('mp4', 'canPlayType H.264 base / main / high + AAC',
      canPlay('video/mp4; codecs="avc1.42E01E, mp4a.40.2"') + ' / ' +
      canPlay('video/mp4; codecs="avc1.4D401F, mp4a.40.2"') + ' / ' +
      canPlay('video/mp4; codecs="avc1.640028, mp4a.40.2"'));
  }

  function storageEstimate() {
    var st = window.navigator.storage;
    if (!st || typeof st.estimate !== 'function') {
      row('estimate', 'Storage quota (estimate)', 'API not available', 'warn');
      return;
    }
    st.estimate().then(function (est) {
      var quotaMb = Math.round((est.quota || 0) / 1048576);
      var usedMb = Math.round((est.usage || 0) / 1048576 * 10) / 10;
      row('estimate', 'Storage quota (estimate)', quotaMb + ' MB quota \u00B7 ' + usedMb + ' MB used',
        quotaMb >= 200 ? 'ok' : 'warn');
    }, function (err) {
      row('estimate', 'Storage quota (estimate)', 'error: ' + err, 'fail');
    });
    if (typeof st.persisted === 'function') {
      st.persisted().then(function (p) { row('persisted', 'Persistent storage granted', yesNo(p)); });
    }
  }

  // ---------- previous session (power cycle / screensaver) ----------

  function initState() {
    var prev = readState() || { loads: 0, events: [] };
    state = {
      loads: (prev.loads || 0) + 1,
      sessionStart: startedAt,
      lastBeat: startedAt,
      events: []
    };
    $('loadNo').innerHTML = String(state.loads);

    if (prev.sessionStart) {
      var alive = prev.lastBeat - prev.sessionStart;
      row('prev', 'Previous session',
        'started ' + new Date(prev.sessionStart).toString() + ' \u00B7 alive about ' + duration(alive) +
        ' \u00B7 last heartbeat ' + duration(startedAt - prev.lastBeat) + ' before this load');
      var events = prev.events || [];
      for (var i = 0; i < events.length; i++) {
        log('[prev] ' + hms(events[i].t) + ' ' + events[i].m, events[i].c, false);
      }
    } else {
      row('prev', 'Previous session', 'none recorded (first load or storage cleared)');
    }
    saveState();
    log('Page loaded (load #' + state.loads + ')', 'ok');
  }

  // ---------- ticking clock, uptime, heartbeat ----------

  function tick() {
    var now = Date.now();
    $('clock').innerHTML = hms(now);
    $('uptime').innerHTML = duration(now - startedAt);
  }

  function heartbeat() {
    state.lastBeat = Date.now();
    saveState();
  }

  // ---------- clock offset against the server's Date header ----------

  function measureClock() {
    var xhr = new XMLHttpRequest();
    var t0 = Date.now();
    xhr.open('HEAD', 'index.html?clock=' + t0, true);
    xhr.onreadystatechange = function () {
      if (xhr.readyState !== 4) { return; }
      var t1 = Date.now();
      var header = xhr.getResponseHeader('Date');
      if (!header) {
        row('clockOffset', 'Clock offset vs server', 'no Date header (status ' + xhr.status + ')', 'warn');
        return;
      }
      // Date header has 1 s resolution; +500 ms centers the error.
      var server = Date.parse(header) + 500;
      var offsetMs = server - (t0 + t1) / 2;
      var secs = Math.round(offsetMs / 100) / 10;
      var text = (secs >= 0 ? 'TV is ' + secs + ' s behind' : 'TV is ' + (-secs) + ' s ahead') +
        ' (\u00B11 s, round trip ' + (t1 - t0) + ' ms)';
      row('clockOffset', 'Clock offset vs server', text, Math.abs(secs) <= 5 ? 'ok' : 'warn');
      log('Clock: ' + text);
    };
    xhr.send();
  }

  // ---------- test file presence ----------

  function checkFiles() {
    var missing = [];
    var keys = [];
    for (var k in FILES) { if (FILES.hasOwnProperty(k)) { keys.push(k); } }
    var pending = keys.length;
    var finish = function () {
      pending--;
      if (pending > 0) { return; }
      row('files', 'Test media files', missing.length ? 'missing: ' + missing.join(', ') : 'all present',
        missing.length ? 'warn' : 'ok');
    };
    for (var i = 0; i < keys.length; i++) {
      (function (path) {
        var xhr = new XMLHttpRequest();
        xhr.open('HEAD', path, true);
        xhr.onreadystatechange = function () {
          if (xhr.readyState !== 4) { return; }
          if (xhr.status < 200 || xhr.status >= 300) { missing.push(path); }
          finish();
        };
        xhr.send();
      })(FILES[keys[i]]);
    }
  }

  // ---------- autoplay without interaction ----------

  function tryAutoplay(muted, done) {
    var label = muted ? 'muted' : 'with sound';
    var v = document.createElement('video');
    v.setAttribute('playsinline', '');
    v.setAttribute('webkit-playsinline', '');
    v.muted = muted;
    if (muted) { v.setAttribute('muted', ''); }
    v.style.cssText = 'position:fixed;right:0;bottom:0;width:8px;height:8px;';
    var finish = once(function (result, detail, cls) {
      try { v.pause(); } catch (e) { /* ignore */ }
      if (v.parentNode) { v.parentNode.removeChild(v); }
      row('autoplay' + (muted ? 'Muted' : 'Sound'), 'Autoplay ' + label + ' (no interaction)',
        result + (detail ? ': ' + detail : ''), cls);
      done();
    });
    v.addEventListener('error', function () {
      finish('error', 'file missing or unsupported (code ' + (v.error ? v.error.code : '?') + ')', 'warn');
    });
    v.addEventListener('playing', function () { finish('plays', '', 'ok'); });
    v.src = FILES.video;
    document.body.appendChild(v);
    var p;
    try {
      p = v.play();
    } catch (e) {
      finish('blocked', e.message, 'fail');
      return;
    }
    if (p && typeof p.then === 'function') {
      p.then(function () { finish('plays', '', 'ok'); }, function (err) {
        finish('blocked', err && err.name ? err.name : String(err), muted ? 'fail' : 'warn');
      });
    }
    setTimeout(function () { finish('no result after 8 s', '', 'warn'); }, 8000);
  }

  // ---------- stage (fullscreen media view) ----------

  function applyRotation() {
    var inner = $('stageInner');
    var w = window.innerWidth;
    var h = window.innerHeight;
    var sideways = rotation === 90 || rotation === 270;
    var iw = sideways ? h : w;
    var ih = sideways ? w : h;
    inner.style.width = iw + 'px';
    inner.style.height = ih + 'px';
    inner.style.left = ((w - iw) / 2) + 'px';
    inner.style.top = ((h - ih) / 2) + 'px';
    var t = 'rotate(' + rotation + 'deg)';
    inner.style.webkitTransform = t;
    inner.style.transform = t;
  }

  function openStage(node, title) {
    lastFocused = document.activeElement;
    var content = $('stageContent');
    content.innerHTML = '';
    content.appendChild(node);
    $('stageHint').innerHTML = '';
    $('stageHint').appendChild(document.createTextNode(title + ' \u00B7 rotation ' + rotation + '\u00B0 \u00B7 OK / Back closes'));
    $('stage').className = '';
    stageOpen = true;
    applyRotation();
  }

  function closeStage() {
    var content = $('stageContent');
    var videos = content.getElementsByTagName('video');
    for (var i = 0; i < videos.length; i++) {
      try { videos[i].pause(); } catch (e) { /* ignore */ }
      videos[i].removeAttribute('src');
    }
    content.innerHTML = '';
    $('stage').className = 'hidden';
    stageOpen = false;
    if (lastFocused && lastFocused.focus) { lastFocused.focus(); }
  }

  function showImage(key) {
    var img = document.createElement('img');
    var path = FILES[key];
    var t0 = Date.now();
    img.onload = function () {
      log('Image ' + path + ' decoded ' + img.naturalWidth + 'x' + img.naturalHeight + ' in ' + (Date.now() - t0) + ' ms', 'ok');
    };
    img.onerror = function () { log('Image ' + path + ' failed to load or decode', 'fail'); };
    img.src = path;
    openStage(img, path);
  }

  function showVideo(muted, fileKey) {
    var v = document.createElement('video');
    v.setAttribute('playsinline', '');
    v.setAttribute('webkit-playsinline', '');
    v.loop = true;
    v.muted = muted;
    if (muted) { v.setAttribute('muted', ''); }
    var path = FILES[fileKey || 'video'];
    var label = 'Video ' + path + ' ' + (muted ? 'muted' : 'with sound');
    v.addEventListener('playing', function () {
      log(label + ' playing (' + v.videoWidth + 'x' + v.videoHeight + ')', 'ok');
    });
    v.addEventListener('error', function () {
      log(label + ' error, code ' + (v.error ? v.error.code : '?'), 'fail');
    });
    v.addEventListener('stalled', function () { log(label + ' stalled', 'warn'); });
    v.src = path;
    openStage(v, label);
    var p;
    try {
      p = v.play();
    } catch (e) {
      log(label + ' play() threw: ' + e.message, 'fail');
      return;
    }
    if (p && typeof p.then === 'function') {
      p.then(null, function (err) { log(label + ' play() rejected: ' + (err && err.name), 'fail'); });
    }
  }

  // ---------- actions ----------

  function requestFullscreen() {
    var de = document.documentElement;
    var fn = de.requestFullscreen || de.webkitRequestFullscreen || de.mozRequestFullScreen || de.msRequestFullscreen;
    if (!fn) {
      log('Fullscreen API not available', 'fail');
      return;
    }
    try {
      var p = fn.call(de);
      if (p && typeof p.then === 'function') {
        p.then(null, function (err) { log('Fullscreen rejected: ' + (err && err.name), 'fail'); });
      }
    } catch (e) {
      log('Fullscreen threw: ' + e.message, 'fail');
    }
  }

  function registerServiceWorker() {
    if (!('serviceWorker' in navigator)) {
      log('Service worker not supported', 'fail');
      return;
    }
    navigator.serviceWorker.register('sw.js').then(function (reg) {
      log('Service worker registered, scope ' + reg.scope + '. Reload, then try offline.', 'ok');
    }, function (err) {
      log('Service worker registration failed: ' + err, 'fail');
    });
  }

  function probeLocalStorage() {
    if (!lsWorks) {
      log('localStorage not usable', 'fail');
      return;
    }
    var chunk = new Array(102401).join('x'); // 100 K characters
    var count = 0;
    try {
      for (; count < 300; count++) {
        window.localStorage.setItem('tvcheck.fill.' + count, chunk);
      }
    } catch (e) { /* quota reached */ }
    for (var i = 0; i <= count; i++) { window.localStorage.removeItem('tvcheck.fill.' + i); }
    var text = 'about ' + (count * 100) + ' K characters' + (count >= 300 ? ' or more (probe stopped at 30 M)' : '');
    row('lsSize', 'localStorage size', text, count >= 20 ? 'ok' : 'warn');
    log('localStorage holds ' + text);
  }

  var actions = {
    fullscreen: requestFullscreen,
    jpeg: function () { showImage('jpeg'); },
    png: function () { showImage('png'); },
    portrait: function () { showImage('portrait'); },
    large: function () { showImage('large'); },
    videoMuted: function () { showVideo(true); },
    videoSound: function () { showVideo(false); },
    videoBaseline: function () { showVideo(true, 'videoBaseline'); },
    rotate: function () {
      rotation = (rotation + 90) % 360;
      $('rotateBtn').innerHTML = 'Rotation: ' + rotation + '\u00B0';
      log('Rotation set to ' + rotation + '\u00B0; open an image or video to see it');
    },
    sw: registerServiceWorker,
    clock: measureClock,
    lsProbe: probeLocalStorage,
    reload: function () { window.location.reload(); },
    clear: function () {
      try { window.localStorage.removeItem(STORE_KEY); } catch (e) { /* ignore */ }
      state.events = [];
      log('Saved data cleared', 'ok', false);
    }
  };

  // ---------- remote control navigation ----------

  function focusables() {
    var list = [];
    var buttons = $('buttons').getElementsByTagName('button');
    for (var i = 0; i < buttons.length; i++) { list.push(buttons[i]); }
    list.push($('code'));
    return list;
  }

  function onKeyDown(e) {
    var code = e.keyCode || e.which;
    $('lastKey').innerHTML = code + (e.key ? ' / ' + e.key : '');

    if (stageOpen) {
      for (var i = 0; i < CLOSE_KEYS.length; i++) {
        if (code === CLOSE_KEYS[i]) {
          if (e.preventDefault) { e.preventDefault(); }
          closeStage();
          return;
        }
      }
      return;
    }

    if (code < 37 || code > 40) { return; }
    var target = e.target || e.srcElement;
    if (target && target.id === 'code' && (code === 37 || code === 39)) { return; }

    var list = focusables();
    var idx = -1;
    for (var j = 0; j < list.length; j++) {
      if (list[j] === document.activeElement) { idx = j; }
    }
    var next = (code === 37 || code === 38) ? idx - 1 : idx + 1;
    if (next < 0) { next = list.length - 1; }
    if (next >= list.length) { next = 0; }
    list[next].focus();
    if (e.preventDefault) { e.preventDefault(); }
  }

  // ---------- wiring ----------

  function wire() {
    $('buttons').addEventListener('click', function (e) {
      var target = e.target || e.srcElement;
      var name = target && target.getAttribute ? target.getAttribute('data-action') : null;
      if (name && actions[name]) {
        try {
          actions[name]();
        } catch (err) {
          log('Action ' + name + ' threw: ' + err.message, 'fail');
        }
      }
    }, false);

    document.addEventListener('keydown', onKeyDown, true);

    $('code').addEventListener('input', function () {
      var val = $('code').value.toUpperCase();
      $('codeEcho').innerHTML = '';
      $('codeEcho').appendChild(document.createTextNode(val.length + '/6' + (val.length === 6 ? ' \u00B7 complete' : '')));
      $('codeEcho').className = val.length === 6 ? 'ok' : 'info';
      if (val.length === 6) { log('Remote input: 6 characters typed', 'ok'); }
    }, false);

    document.addEventListener('visibilitychange', function () {
      log('Visibility: ' + (document.hidden ? 'hidden' : 'visible'), document.hidden ? 'warn' : 'ok');
    }, false);
    window.addEventListener('pagehide', function () { log('pagehide', 'warn'); }, false);
    window.addEventListener('blur', function () { log('Window lost focus', 'warn'); }, false);
    window.addEventListener('focus', function () { log('Window got focus'); }, false);
    window.addEventListener('online', function () { log('Network online', 'ok'); }, false);
    window.addEventListener('offline', function () { log('Network offline', 'warn'); }, false);
    window.addEventListener('resize', function () {
      row('viewport', 'Viewport (CSS px)', window.innerWidth + ' x ' + window.innerHeight);
      if (stageOpen) { applyRotation(); }
    }, false);

    var fsEvents = ['fullscreenchange', 'webkitfullscreenchange', 'mozfullscreenchange', 'MSFullscreenChange'];
    for (var i = 0; i < fsEvents.length; i++) {
      document.addEventListener(fsEvents[i], function () {
        var el = document.fullscreenElement || document.webkitFullscreenElement ||
          document.mozFullScreenElement || document.msFullscreenElement;
        log('Fullscreen ' + (el ? 'entered' : 'exited'), el ? 'ok' : 'info');
      }, false);
    }

    window.addEventListener('unhandledrejection', function (e) {
      log('Unhandled promise rejection: ' + (e.reason && e.reason.message ? e.reason.message : e.reason), 'fail');
    }, false);

    window.addEventListener('load', function () {
      var esm = window.__tvEsm === true;
      row('esm', 'ES modules', esm ? 'yes' : (window.__tvNoModule ? 'no (nomodule ran)' : 'no'), esm ? 'ok' : 'warn');
      tryAutoplay(true, function () { tryAutoplay(false, function () {}); });
    }, false);
  }

  window.onerror = function (msg, src, line) {
    try { log('JS error: ' + msg + ' (line ' + line + ')', 'fail'); } catch (e) { /* ignore */ }
  };

  staticDiagnostics();
  initState();
  wire();
  tick();
  setInterval(tick, 1000);
  setInterval(heartbeat, 10000);
  storageEstimate();
  measureClock();
  checkFiles();
  var first = focusables()[0];
  if (first) { first.focus(); }
})();

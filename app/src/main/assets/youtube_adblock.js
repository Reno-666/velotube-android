(function () {
  if (window.__velotubeAdblockInit) return;
  window.__velotubeAdblockInit = true;

  window.__velotubeCfg = window.__velotubeCfg || {
    adBlock: true,
    backgroundPlay: true,
    speed: 1.0,
    quality: 'hd1080',
    aspectRatio: 'fit'
  };

  function notifyBlocked(count) {
    try {
      if (window.VeloBridge && typeof window.VeloBridge.onJsAdBlocked === 'function') {
        window.VeloBridge.onJsAdBlocked(count || 1);
      }
    } catch (_) {}
  }

  // ---------------------------------------------------------------------------
  // 1. uBlock Origin / AdGuard style JSON Pruner (DOCUMENT_START)
  //    Strictly scoped to player/watch/next/reel endpoints for fast feed scroll.
  // ---------------------------------------------------------------------------
  var AD_KEYS = {
    adPlacements: true,
    playerAds: true,
    adSlots: true,
    adBreakParams: true,
    adBreakHeartbeatParams: true
  };

  var FEED_AD_KEYS = [
    'adSlotRenderer',
    'promotedSparklesWebRenderer',
    'promotedSparklesTextSearchRenderer',
    'promotedVideoRenderer',
    'compactPromotedVideoRenderer',
    'displayAdRenderer',
    'inFeedAdLayoutRenderer'
  ];

  function isFeedAdItem(item) {
    if (!item || typeof item !== 'object') return false;
    for (var i = 0; i < FEED_AD_KEYS.length; i++) {
      if (FEED_AD_KEYS[i] in item) return true;
    }
    if (item.richItemRenderer && item.richItemRenderer.content) {
      for (var j = 0; j < FEED_AD_KEYS.length; j++) {
        if (FEED_AD_KEYS[j] in item.richItemRenderer.content) return true;
      }
    }
    return false;
  }

  function pruneAds(obj, depth) {
    if (!obj || typeof obj !== 'object' || depth > 12) return 0;
    var removed = 0;

    if (Array.isArray(obj)) {
      for (var i = obj.length - 1; i >= 0; i--) {
        var el = obj[i];
        if (isFeedAdItem(el)) {
          obj.splice(i, 1);
          removed++;
        } else if (el && typeof el === 'object') {
          if (el.command && el.command.reelWatchEndpoint && el.command.reelWatchEndpoint.adClientParams) {
            obj.splice(i, 1);
            removed++;
          } else {
            removed += pruneAds(el, depth + 1);
          }
        }
      }
      return removed;
    }

    var keys = Object.keys(obj);
    for (var k = 0; k < keys.length; k++) {
      var key = keys[k];
      if (AD_KEYS[key]) {
        delete obj[key];
        removed++;
      } else {
        var val = obj[key];
        if (val && typeof val === 'object') {
          removed += pruneAds(val, depth + 1);
        }
      }
    }
    return removed;
  }

  function trapGlobalResponse(propName) {
    var internalVal;
    try {
      Object.defineProperty(window, propName, {
        configurable: true,
        get: function () {
          return internalVal;
        },
        set: function (val) {
          if (window.__velotubeCfg.adBlock && val && typeof val === 'object') {
            var count = pruneAds(val, 0);
            if (count > 0) notifyBlocked(count);
          }
          internalVal = val;
        }
      });
    } catch (_) {}
  }

  trapGlobalResponse('ytInitialPlayerResponse');
  trapGlobalResponse('ytInitialData');

  var YOUTUBE_PLAYER_API_RE = /\/youtubei\/v1\/(player|get_watch|next|reel\/reel_watch_sequence)/;

  if (typeof window.fetch === 'function') {
    var origFetch = window.fetch;
    window.fetch = function (input, init) {
      var url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
      if (!window.__velotubeCfg.adBlock || !YOUTUBE_PLAYER_API_RE.test(url)) {
        return origFetch.apply(this, arguments);
      }
      return origFetch.apply(this, arguments).then(function (resp) {
        if (!resp || !resp.ok) return resp;
        var ct = resp.headers ? (resp.headers.get('content-type') || '') : '';
        if (ct.indexOf('json') === -1) return resp;

        return resp.clone().text().then(function (text) {
          if (
            text.indexOf('adPlacements') === -1 &&
            text.indexOf('playerAds') === -1 &&
            text.indexOf('adSlots') === -1 &&
            text.indexOf('adSlotRenderer') === -1 &&
            text.indexOf('adClientParams') === -1
          ) {
            return resp;
          }
          try {
            var parsed = JSON.parse(text);
            var count = pruneAds(parsed, 0);
            if (count > 0) {
              notifyBlocked(count);
              return new Response(JSON.stringify(parsed), {
                status: resp.status,
                statusText: resp.statusText,
                headers: resp.headers
              });
            }
          } catch (_) {}
          return resp;
        }).catch(function () {
          return resp;
        });
      });
    };
  }

  var origXhrOpen = XMLHttpRequest.prototype.open;
  XMLHttpRequest.prototype.open = function (method, url) {
    this.__vtUrl = typeof url === 'string' ? url : '';
    return origXhrOpen.apply(this, arguments);
  };

  var respTextDesc = Object.getOwnPropertyDescriptor(XMLHttpRequest.prototype, 'responseText');
  if (respTextDesc && respTextDesc.get) {
    Object.defineProperty(XMLHttpRequest.prototype, 'responseText', {
      configurable: true,
      get: function () {
        var raw = respTextDesc.get.call(this);
        if (!window.__velotubeCfg.adBlock || !this.__vtUrl || !YOUTUBE_PLAYER_API_RE.test(this.__vtUrl)) {
          return raw;
        }
        if (this.__vtCleanedRaw === raw) return this.__vtCleanedOut;
        if (
          typeof raw === 'string' &&
          (raw.indexOf('adPlacements') !== -1 ||
            raw.indexOf('playerAds') !== -1 ||
            raw.indexOf('adSlots') !== -1 ||
            raw.indexOf('adSlotRenderer') !== -1)
        ) {
          try {
            var parsed = JSON.parse(raw);
            var count = pruneAds(parsed, 0);
            if (count > 0) {
              notifyBlocked(count);
              this.__vtCleanedRaw = raw;
              this.__vtCleanedOut = JSON.stringify(parsed);
              return this.__vtCleanedOut;
            }
          } catch (_) {}
        }
        return raw;
      }
    });
  }

  // ---------------------------------------------------------------------------
  // 2. Background Playback Page Visibility Shim
  // ---------------------------------------------------------------------------
  try {
    var origDocHidden = Object.getOwnPropertyDescriptor(Document.prototype, 'hidden');
    var origVisState = Object.getOwnPropertyDescriptor(Document.prototype, 'visibilityState');

    Object.defineProperty(document, 'hidden', {
      configurable: true,
      get: function () {
        if (window.__velotubeCfg.backgroundPlay) return false;
        return origDocHidden && origDocHidden.get ? origDocHidden.get.call(document) : false;
      }
    });

    Object.defineProperty(document, 'visibilityState', {
      configurable: true,
      get: function () {
        if (window.__velotubeCfg.backgroundPlay) return 'visible';
        return origVisState && origVisState.get ? origVisState.get.call(document) : 'visible';
      }
    });

    var blockVisEvent = function (e) {
      if (window.__velotubeCfg.backgroundPlay) {
        e.stopImmediatePropagation();
      }
    };
    window.addEventListener('visibilitychange', blockVisEvent, true);
    document.addEventListener('visibilitychange', blockVisEvent, true);
    document.addEventListener('webkitvisibilitychange', blockVisEvent, true);
    window.addEventListener('pagehide', blockVisEvent, true);
  } catch (_) {}

  // ---------------------------------------------------------------------------
  // 3. Forced Video Quality Enforcer (Watch + Shorts — fixes blurry 480p Shorts)
  // ---------------------------------------------------------------------------
  var QUALITY_RANK = ['highres', 'hd2160', 'hd1440', 'hd1080', 'hd720', 'large', 'medium', 'small', 'tiny'];
  var QUALITY_HEIGHT = {
    best: 2160,
    hd2160: 2160,
    hd1440: 1440,
    hd1080: 1080,
    hd720: 720,
    large: 480,
    medium: 360
  };

  function persistLocalQualityPref(pref) {
    try {
      if (!pref || pref === 'auto') {
        localStorage.removeItem('yt-player-quality');
        sessionStorage.removeItem('yt-player-quality');
        return;
      }
      var px = QUALITY_HEIGHT[pref] || 1080;
      var now = Date.now();
      var payload = JSON.stringify({
        data: JSON.stringify({ quality: px, previousQuality: px }),
        expiration: now + 2592000000,
        creation: now
      });
      localStorage.setItem('yt-player-quality', payload);
      sessionStorage.setItem('yt-player-quality', payload);
    } catch (_) {}
  }

  function pickTargetQuality(available, pref) {
    if (!available || !available.length) return null;
    var concrete = available.filter(function (q) { return q && q !== 'auto'; });
    if (!concrete.length) return null;
    if (pref === 'best') return concrete[0];
    if (concrete.indexOf(pref) !== -1) return pref;

    var prefIdx = QUALITY_RANK.indexOf(pref);
    if (prefIdx < 0) return concrete[0];
    // Pick highest available level at or below requested quality; else lowest higher level
    for (var i = prefIdx; i < QUALITY_RANK.length; i++) {
      if (concrete.indexOf(QUALITY_RANK[i]) !== -1) return QUALITY_RANK[i];
    }
    return concrete[concrete.length - 1];
  }

  function enforceQualityOnPlayers() {
    var pref = window.__velotubeCfg.quality || 'hd1080';
    persistLocalQualityPref(pref);
    if (pref === 'auto') return;

    var players = document.querySelectorAll('#movie_player, #shorts-player, .html5-video-player');
    for (var i = 0; i < players.length; i++) {
      var p = players[i];
      if (!p || typeof p.getAvailableQualityLevels !== 'function') continue;
      try {
        var levels = p.getAvailableQualityLevels();
        var target = pickTargetQuality(levels, pref);
        if (!target) continue;
        var current = typeof p.getPlaybackQuality === 'function' ? p.getPlaybackQuality() : null;
        if (current !== target) {
          if (typeof p.setPlaybackQualityRange === 'function') {
            p.setPlaybackQualityRange(target, target);
          }
          if (typeof p.setPlaybackQuality === 'function') {
            p.setPlaybackQuality(target);
          }
        }
      } catch (_) {}
    }
  }

  // Write quality preference immediately at DOCUMENT_START so initial Shorts/video buffer starts sharp
  persistLocalQualityPref(window.__velotubeCfg.quality);

  // ---------------------------------------------------------------------------
  // 4. Player-Scoped Ad-Skipper + Speed Lock + Aspect Ratio + Native Bridge
  // ---------------------------------------------------------------------------
  var wasMutedBeforeAd = null;
  var lastReportedTitle = '';
  var lastReportedPlaying = null;
  var lastReportedWatch = null;
  var observedPlayerEl = null;
  var playerClassObserver = null;
  var observedControlsEl = null;
  var controlsObserver = null;
  var lastControlsVisible = null;

  function getMainVideo() {
    return document.querySelector('video.html5-main-video') || document.querySelector('video');
  }

  function isAdPlaying() {
    var player = document.querySelector('#movie_player, .html5-video-player');
    if (!player) return false;
    return player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting');
  }

  function enforcePlayerState() {
    var video = getMainVideo();
    if (!video) return;

    if (window.__velotubeCfg.adBlock && isAdPlaying()) {
      if (wasMutedBeforeAd === null) {
        wasMutedBeforeAd = video.muted;
      }
      video.muted = true;
      if (isFinite(video.duration) && video.duration > 0 && video.currentTime < video.duration - 0.15) {
        video.currentTime = video.duration - 0.1;
      } else {
        video.playbackRate = 16;
      }
      var skipBtn = document.querySelector(
        '.ytp-skip-ad-button, .ytp-ad-skip-button-modern, .ytp-ad-skip-button, button[class*="skip-button"]'
      );
      if (skipBtn) {
        skipBtn.click();
        notifyBlocked(1);
      }
    } else {
      if (wasMutedBeforeAd !== null) {
        video.muted = wasMutedBeforeAd;
        wasMutedBeforeAd = null;
      }
      var targetSpeed = Number(window.__velotubeCfg.speed) || 1.0;
      if (Math.abs(video.playbackRate - targetSpeed) > 0.01) {
        video.playbackRate = targetSpeed;
      }
      enforceQualityOnPlayers();
    }
  }

  function applyAspectRatio(mode, isFullscreen) {
    window.__velotubeCfg.aspectRatio = mode || 'fit';
    var styleId = 'velotube-aspect-style';
    var root = document.head || document.documentElement;
    if (!root) return;
    var existing = document.getElementById(styleId);
    if (!isFullscreen || mode === 'fit' || !mode) {
      if (existing) existing.remove();
      return;
    }
    var fitRule = mode === 'stretch' ? 'fill' : 'cover';
    var css = [
      'video.html5-main-video, video.video-stream {',
      '  width: 100vw !important;',
      '  height: 100vh !important;',
      '  left: 0 !important;',
      '  top: 0 !important;',
      '  object-fit: ' + fitRule + ' !important;',
      '}'
    ].join('\n');
    if (!existing) {
      existing = document.createElement('style');
      existing.id = styleId;
      root.appendChild(existing);
    }
    if (existing.textContent !== css) {
      existing.textContent = css;
    }
  }

  function syncMediaStateToNative() {
    try {
      if (!window.VeloBridge || typeof window.VeloBridge.onMediaStateChanged !== 'function') return;
      var video = getMainVideo();
      var playing = !!(video && !video.paused && !video.ended && video.readyState > 1);
      var isWatch = location.pathname.indexOf('/watch') === 0 || location.pathname.indexOf('/shorts') === 0;
      var titleEl = document.querySelector('h2.slim-video-information-title, .slim-video-metadata-header h2, h1.title');
      var title = (titleEl && titleEl.textContent ? titleEl.textContent.trim() : '') ||
        (document.title || 'YouTube').replace(/\s*-\s*YouTube\s*$/, '').trim();

      if (playing !== lastReportedPlaying || title !== lastReportedTitle || isWatch !== lastReportedWatch) {
        lastReportedPlaying = playing;
        lastReportedTitle = title;
        lastReportedWatch = isWatch;
        window.VeloBridge.onMediaStateChanged(playing, title, isWatch);
      }
    } catch (_) {}
  }

  function checkAndSyncControlsVisibility() {
    try {
      if (!window.VeloBridge || typeof window.VeloBridge.onControlsVisibilityChanged !== 'function') return;
      var overlay = document.querySelector('#player-control-overlay');
      var player = document.querySelector('#movie_player, .html5-video-player');
      var visible = false;
      if (overlay) {
        var cs = window.getComputedStyle ? window.getComputedStyle(overlay) : null;
        var displayOk = !cs || (cs.display !== 'none' && cs.visibility !== 'hidden');
        var ariaHidden = overlay.getAttribute('aria-hidden') === 'true';
        visible = overlay.classList.contains('fadein') && !overlay.classList.contains('fadeout') && displayOk && !ariaHidden;
      } else if (player) {
        visible = !player.classList.contains('ytp-autohide') && !player.classList.contains('ytp-autohide-active');
      }
      if (visible !== lastControlsVisible) {
        lastControlsVisible = visible;
        window.VeloBridge.onControlsVisibilityChanged(visible);
      }
    } catch (_) {}
  }

  function attachPlayerObserver() {
    var player = document.querySelector('#movie_player, #shorts-player, .html5-video-player');
    if (player && player !== observedPlayerEl) {
      if (playerClassObserver) playerClassObserver.disconnect();
      observedPlayerEl = player;
      playerClassObserver = new MutationObserver(function () {
        enforcePlayerState();
        checkAndSyncControlsVisibility();
      });
      playerClassObserver.observe(player, { attributes: true, attributeFilter: ['class'] });
    }
    var overlay = document.querySelector('#player-control-overlay');
    if (overlay && overlay !== observedControlsEl) {
      if (controlsObserver) controlsObserver.disconnect();
      observedControlsEl = overlay;
      controlsObserver = new MutationObserver(function () {
        checkAndSyncControlsVisibility();
      });
      controlsObserver.observe(overlay, { attributes: true, attributeFilter: ['class', 'style', 'aria-hidden'] });
    }
    checkAndSyncControlsVisibility();
  }

  window.__velotubeUpdateCfg = function (adBlock, backgroundPlay, speed, quality) {
    window.__velotubeCfg.adBlock = !!adBlock;
    window.__velotubeCfg.backgroundPlay = !!backgroundPlay;
    window.__velotubeCfg.speed = Number(speed) || 1.0;
    if (quality) {
      window.__velotubeCfg.quality = String(quality);
    }
    enforcePlayerState();
  };

  window.__velotubeSetAspectRatio = applyAspectRatio;

  window.__velotubeTogglePlay = function () {
    var video = getMainVideo();
    if (!video) return;
    if (video.paused) {
      video.play().catch(function () {});
    } else {
      video.pause();
    }
    setTimeout(syncMediaStateToNative, 80);
  };

  window.__velotubePause = function () {
    var video = getMainVideo();
    if (video && !video.paused) video.pause();
    setTimeout(syncMediaStateToNative, 80);
  };

  // Capture-phase media events fire for BOTH Watch & Shorts <video> elements (zero scroll overhead)
  ['play', 'pause', 'loadedmetadata', 'loadeddata', 'canplay', 'ratechange'].forEach(function (evName) {
    document.addEventListener(evName, function (e) {
      if (e.target && e.target.tagName === 'VIDEO') {
        attachPlayerObserver();
        enforcePlayerState();
        syncMediaStateToNative();
      }
    }, true);
  });

  document.addEventListener('ended', function (e) {
    if (e.target && e.target.tagName === 'VIDEO' && !isAdPlaying()) {
      syncMediaStateToNative();
      try {
        if (window.VeloBridge && typeof window.VeloBridge.onVideoEnded === 'function') {
          window.VeloBridge.onVideoEnded();
        }
      } catch (_) {}
    }
  }, true);

  function onSpaNavigate() {
    attachPlayerObserver();
    enforcePlayerState();
    syncMediaStateToNative();
    setTimeout(enforceQualityOnPlayers, 250);
  }
  window.addEventListener('state-navigateend', onSpaNavigate);
  window.addEventListener('yt-navigate-finish', onSpaNavigate);
  window.addEventListener('popstate', onSpaNavigate);

  document.addEventListener('touchend', function (e) {
    if (e.target && e.target.closest && e.target.closest('#movie_player, #shorts-player, .html5-video-player, #player-control-overlay')) {
      setTimeout(attachPlayerObserver, 80);
    }
  }, { passive: true, capture: true });

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      attachPlayerObserver();
      enforcePlayerState();
      syncMediaStateToNative();
    }, { once: true });
  } else {
    attachPlayerObserver();
    enforcePlayerState();
    syncMediaStateToNative();
  }
})();

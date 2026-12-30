(function () {
  var BASE_STYLE_ID = 'velotube-base-style';
  var STYLE_ID = 'velotube-custom-style';
  var COSMETIC_STYLE_ID = 'velotube-cosmetic-style';

  function upsertStyle(id, cssText) {
    var root = document.head || document.documentElement;
    if (!root) return;
    var el = document.getElementById(id);
    if (!cssText) {
      if (el) el.remove();
      return;
    }
    if (!el) {
      el = document.createElement('style');
      el.id = id;
      root.appendChild(el);
    }
    if (el.textContent !== cssText) {
      el.textContent = cssText;
    }
  }

  // Always-on structural layout fixes:
  // 1) Hide YouTube's duplicate bottom pivot bar (replaced by VeloTube's single native glass dock)
  // 2) Prevent stale horizontal safe-area-inset-left after exiting landscape fullscreen on punch-hole phones
  // 3) Full-bleed Picture-in-Picture player mode
  var BASE_LAYOUT_CSS = [
    ':root { --ytm-pivot-bar-height: 0px !important; }',
    'ytm-pivot-bar-renderer { display: none !important; height: 0 !important; }',
    'html, body { overflow-x: hidden !important; max-width: 100vw !important; padding-bottom: 0 !important; }',
    'ytm-app, .page-container { padding-bottom: 0 !important; margin-bottom: 0 !important; }',
    '@media (orientation: portrait) {',
    '  html, body, #app, ytm-app, ytm-browse, ytm-watch, ytm-search, .page-container {',
    '    padding-left: 0px !important;',
    '    padding-right: 0px !important;',
    '    margin-left: 0px !important;',
    '    margin-right: 0px !important;',
    '  }',
    '}',
    '/* Clean Picture-in-Picture full-bleed player mode */',
    'html.velotube-pip-mode, html.velotube-pip-mode body {',
    '  overflow: hidden !important;',
    '  background: #000000 !important;',
    '}',
    'html.velotube-pip-mode #movie_player, html.velotube-pip-mode .html5-video-player {',
    '  position: fixed !important;',
    '  inset: 0 !important;',
    '  width: 100vw !important;',
    '  height: 100vh !important;',
    '  z-index: 2147483647 !important;',
    '  background: #000000 !important;',
    '}',
    'html.velotube-pip-mode video.html5-main-video {',
    '  position: fixed !important;',
    '  inset: 0 !important;',
    '  width: 100vw !important;',
    '  height: 100vh !important;',
    '  object-fit: contain !important;',
    '}',
    'html.velotube-pip-mode:has(#movie_player) ytm-mobile-topbar-renderer,',
    'html.velotube-pip-mode .ytp-chrome-top,',
    'html.velotube-pip-mode .ytp-chrome-bottom {',
    '  display: none !important;',
    '}'
  ].join('\n');

  var GLASS_CINEMATIC_CSS = [
    ':root, html, body, ytm-app, ytm-browse, ytm-watch, ytm-search, .page-container {',
    '  background-color: #000000 !important;',
    '  color: #F8FAFC !important;',
    '}',
    'ytm-mobile-topbar-renderer {',
    '  background: rgba(8, 8, 12, 0.78) !important;',
    '  backdrop-filter: blur(20px) saturate(160%) !important;',
    '  -webkit-backdrop-filter: blur(20px) saturate(160%) !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.08) !important;',
    '  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.45) !important;',
    '}',
    'ytm-feed-filter-chip-bar-renderer, .chip-bar-container {',
    '  background: rgba(8, 8, 12, 0.74) !important;',
    '  backdrop-filter: blur(18px) !important;',
    '  -webkit-backdrop-filter: blur(18px) !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.06) !important;',
    '}',
    'ytm-chip-cloud-chip-renderer .chip-container {',
    '  background: rgba(255, 255, 255, 0.07) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.10) !important;',
    '  border-radius: 999px !important;',
    '  color: #E2E8F0 !important;',
    '}',
    'ytm-chip-cloud-chip-renderer[aria-selected="true"] .chip-container,',
    'ytm-chip-cloud-chip-renderer .chip-container.selected {',
    '  background: #E11D48 !important;',
    '  border-color: #FB7185 !important;',
    '  color: #FFFFFF !important;',
    '}',
    'ytm-video-with-context-renderer, ytm-rich-item-renderer, ytm-compact-video-renderer {',
    '  background: transparent !important;',
    '}',
    'ytm-thumbnail-cover, .video-thumbnail-container-large, .video-thumbnail-container-compact {',
    '  border-radius: 14px !important;',
    '  overflow: hidden !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.07) !important;',
    '}',
    '.ytp-play-progress, .ytp-swatch-background-color {',
    '  background: linear-gradient(90deg, #E11D48, #FB7185) !important;',
    '}',
    '.ytp-scrubber-button {',
    '  background: #F43F5E !important;',
    '  box-shadow: 0 0 10px rgba(225, 29, 72, 0.7) !important;',
    '}',
    'ytm-slim-video-action-bar-renderer, .slim-video-action-bar-actions button {',
    '  border-radius: 999px !important;',
    '}',
    '.ytm-bottom-sheet-container, ytm-menu-renderer {',
    '  background: rgba(14, 14, 20, 0.94) !important;',
    '  backdrop-filter: blur(24px) !important;',
    '  -webkit-backdrop-filter: blur(24px) !important;',
    '  border-top: 1px solid rgba(255, 255, 255, 0.12) !important;',
    '}'
  ].join('\n');

  var HIDE_SHORTS_CSS = [
    'ytm-reel-shelf-renderer,',
    'ytm-shorts-lockup-view-model,',
    'ytm-rich-section-renderer:has(ytm-reel-shelf-renderer),',
    'ytm-rich-section-renderer:has(a[href*="/shorts/"]),',
    'grid-shelf-view-model:has(a[href*="/shorts/"]),',
    'ytm-video-with-context-renderer:has(a[href*="/shorts/"]),',
    'ytm-compact-video-renderer:has(a[href*="/shorts/"]) {',
    '  display: none !important;',
    '}'
  ].join('\n');

  var HIDE_BANNERS_CSS = [
    'ytm-app-banner-renderer,',
    'ytm-mealbar-promo-renderer,',
    'ytm-statement-banner-renderer,',
    'ytm-promoted-sparkles-text-search-renderer,',
    'ytm-merch-shelf-renderer,',
    'ytm-clarification-renderer,',
    '.mobile-topbar-header-endpoint[href*="redirect"],',
    '.upsell-dialog-renderer,',
    'tp-yt-paper-dialog:has(ytm-mealbar-promo-renderer),',
    'ytm-open-app-button-renderer,',
    'ytm-mobile-topbar-renderer a[href*="open_app"],',
    'ytm-mobile-topbar-renderer a[href*="redirect_app_store"],',
    'ytm-mobile-topbar-renderer a[href^="intent:"],',
    'ytm-mobile-topbar-renderer button-view-model:has(a[href*="open_app"]),',
    'ytm-mobile-topbar-renderer button-view-model:has(a[href^="intent:"]) {',
    '  display: none !important;',
    '}'
  ].join('\n');

  var OPEN_APP_LABELS = [
    'open app',
    'use app',
    'get app',
    'mở ứng dụng',
    'mở trong ứng dụng',
    'tải ứng dụng'
  ];

  var hideBannersEnabled = true;

  function cleanTopbarOpenApp() {
    var topbar = document.querySelector('ytm-mobile-topbar-renderer');
    if (!topbar) return;
    var candidates = topbar.querySelectorAll('button, a, ytm-button-renderer, button-view-model');
    for (var i = 0; i < candidates.length; i++) {
      var el = candidates[i];
      var text = (el.textContent || '').trim().toLowerCase();
      var aria = (el.getAttribute('aria-label') || '').trim().toLowerCase();
      var href = (el.getAttribute('href') || '').toLowerCase();
      var isOpenApp =
        OPEN_APP_LABELS.indexOf(text) !== -1 ||
        OPEN_APP_LABELS.indexOf(aria) !== -1 ||
        href.indexOf('open_app') !== -1 ||
        href.indexOf('redirect_app_store') !== -1 ||
        href.indexOf('intent:') === 0;
      if (isOpenApp) {
        if (hideBannersEnabled) {
          el.style.setProperty('display', 'none', 'important');
          el.dataset.vtHiddenOpenApp = '1';
        } else if (el.dataset.vtHiddenOpenApp === '1') {
          el.style.removeProperty('display');
          delete el.dataset.vtHiddenOpenApp;
        }
      }
    }
  }

  window.__velotubeApplyVisuals = function (glassTheme, hideShorts, hideBanners, cosmeticCss) {
    hideBannersEnabled = !!hideBanners;
    upsertStyle(BASE_STYLE_ID, BASE_LAYOUT_CSS);

    var parts = [];
    if (glassTheme) parts.push(GLASS_CINEMATIC_CSS);
    if (hideShorts) parts.push(HIDE_SHORTS_CSS);
    if (hideBanners) parts.push(HIDE_BANNERS_CSS);
    upsertStyle(STYLE_ID, parts.join('\n'));
    upsertStyle(COSMETIC_STYLE_ID, cosmeticCss || '');

    cleanTopbarOpenApp();
  };

  window.__velotubeResetViewport = function () {
    ['html', 'body', '#app', 'ytm-app', 'ytm-browse', 'ytm-watch', '.page-container'].forEach(function (sel) {
      var el = document.querySelector(sel);
      if (el && el.style) {
        el.style.removeProperty('padding-left');
        el.style.removeProperty('margin-left');
      }
    });
    window.dispatchEvent(new Event('resize'));
    cleanTopbarOpenApp();
  };

  window.__velotubeSetPipMode = function (inPip) {
    if (!document.documentElement) return;
    if (inPip) {
      document.documentElement.classList.add('velotube-pip-mode');
    } else {
      document.documentElement.classList.remove('velotube-pip-mode');
    }
  };

  // Keep Open App pill hidden across YouTube SPA header re-renders
  if (!window.__velotubeTopbarObs && document.documentElement) {
    var topbarTimer = null;
    window.__velotubeTopbarObs = new MutationObserver(function () {
      if (topbarTimer) return;
      topbarTimer = setTimeout(function () {
        topbarTimer = null;
        cleanTopbarOpenApp();
      }, 250);
    });
    window.__velotubeTopbarObs.observe(document.documentElement, { childList: true, subtree: true });
  }
})();

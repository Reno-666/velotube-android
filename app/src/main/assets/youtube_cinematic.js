(function () {
  if (window.__velotubeCinematicInit) return;
  window.__velotubeCinematicInit = true;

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

  function syncShortsPageClass() {
    if (!document.documentElement) return;
    var isShorts = location.pathname.indexOf('/shorts') === 0;
    if (isShorts) {
      document.documentElement.classList.add('velotube-shorts-page');
    } else {
      document.documentElement.classList.remove('velotube-shorts-page');
    }
  }

  // Keep ytm-pivot-bar-renderer alive off-screen (0px, no pointer events) instead of display:none
  // so YouTube keeps its exact SPA tab handlers mounted for instant zero-reload tab switching.
  var BASE_LAYOUT_CSS = [
    ':root { --ytm-pivot-bar-height: 0px !important; }',
    'ytm-pivot-bar-renderer {',
    '  position: fixed !important;',
    '  bottom: -240px !important;',
    '  left: 0 !important;',
    '  height: 0px !important;',
    '  max-height: 0px !important;',
    '  overflow: hidden !important;',
    '  opacity: 0 !important;',
    '  pointer-events: none !important;',
    '}',
    'html, body { overflow-x: hidden !important; max-width: 100vw !important; padding-bottom: 0 !important; }',
    'ytm-app, .page-container { padding-bottom: 0 !important; margin-bottom: 0 !important; }',
    '@media (orientation: portrait) {',
    '  html, body, #app, ytm-app, ytm-browse, ytm-watch, ytm-search, .page-container {',
    '    padding-left: 0px !important;',
    '    padding-right: 0px !important;',
    '    margin-left: 0px !important;',
    '    margin-right: 0px !important;',
    '  }',
    '}'
  ].join('\n');

  // Signature "VeloTube Cinema" OLED Obsidian + Crisp White Readability
  // GPU-optimized for 90-120fps scrolling: NO backdrop-filter blur on scrolling cards/badges.
  var GLASS_CINEMATIC_CSS = [
    ':root, html, body, ytm-app, ytm-browse, ytm-watch, ytm-search, .page-container {',
    '  background-color: #030307 !important;',
    '  color: #F8FAFC !important;',
    '  color-scheme: dark !important;',
    '}',

    '/* Single top header uses lightweight frosted glass (non-Shorts only) */',
    'html:not(.velotube-shorts-page) ytm-mobile-topbar-renderer,',
    'html:not(.velotube-shorts-page) .mobile-topbar-header {',
    '  background: rgba(8, 8, 14, 0.92) !important;',
    '  backdrop-filter: blur(14px) !important;',
    '  -webkit-backdrop-filter: blur(14px) !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.08) !important;',
    '}',

    '/* Shorts page: transparent top bar so top video is never clipped */',
    'html.velotube-shorts-page ytm-mobile-topbar-renderer,',
    'html.velotube-shorts-page .mobile-topbar-header {',
    '  background: linear-gradient(180deg, rgba(0, 0, 0, 0.42) 0%, transparent 100%) !important;',
    '  backdrop-filter: none !important;',
    '  -webkit-backdrop-filter: none !important;',
    '  border-bottom: none !important;',
    '  box-shadow: none !important;',
    '}',
    'html.velotube-shorts-page ytm-app { padding-top: 0 !important; }',
    'html.velotube-shorts-page .reel-player-overlay-actions button,',
    'html.velotube-shorts-page ytm-reel-player-overlay-renderer button.yt-spec-button-shape-next--icon-button {',
    '  background: rgba(10, 10, 18, 0.64) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.16) !important;',
    '  border-radius: 999px !important;',
    '}',

    '/* ===================================================================== */',
    '/* 1. Unified Search UI (crisp white text, muted Xóa, zero gray strips)  */',
    '/* ===================================================================== */',
    '.ytSearchboxComponentMweb .ytSearchboxComponentInputBox,',
    '.ytSearchboxComponentInputBox,',
    '.ytSearchboxComponentInputBoxDark,',
    '.ytSearchboxComponentInputBoxUnified,',
    '.ytSearchboxComponentInputContainerIsFocused.ytSearchboxComponentInputContainerUnified {',
    '  background-color: rgba(255, 255, 255, 0.08) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.18) !important;',
    '  border-right: 0 !important;',
    '  color: #F8FAFC !important;',
    '  box-shadow: none !important;',
    '}',
    '.ytSearchboxComponentMweb .ytSearchboxComponentSearchButton,',
    '.ytSearchboxComponentSearchButton,',
    '.ytSearchboxComponentSearchButtonDark {',
    '  background-color: rgba(255, 255, 255, 0.08) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.18) !important;',
    '  border-left: 0 !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSearchboxComponentInput {',
    '  color: #F8FAFC !important;',
    '  caret-color: #FB7185 !important;',
    '}',
    '.ytSearchboxComponentInput::placeholder {',
    '  color: #94A3B8 !important;',
    '}',
    '.ytSearchboxComponentMweb .ytSearchboxComponentSuggestionsContainer,',
    '.ytSearchboxComponentSuggestionsContainer,',
    '.ytSearchboxComponentSuggestionsContainerUnified,',
    '.ytSearchboxComponentSuggestionsContainerDark {',
    '  background: #06060B !important;',
    '  background-color: #06060B !important;',
    '  border: none !important;',
    '  box-shadow: none !important;',
    '}',
    '.ytSuggestionComponentMweb,',
    '.ytSuggestionComponentSuggestion {',
    '  background: #0A0A11 !important;',
    '  background-color: #0A0A11 !important;',
    '  color: #F8FAFC !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.06) !important;',
    '}',
    '.ytSuggestionComponentSuggestionHover:hover,',
    '.ytSuggestionComponentHighlighted {',
    '  background: rgba(255, 255, 255, 0.07) !important;',
    '  background-color: rgba(255, 255, 255, 0.07) !important;',
    '}',
    '.ytSuggestionComponentQueryBuilderButton,',
    '.ytSearchboxComponentQueryBuilderButton {',
    '  background: transparent !important;',
    '  background-color: transparent !important;',
    '  color: #94A3B8 !important;',
    '}',
    '/* Crisp readable white history text; subtle slate for Remove button */',
    '.ytSuggestionComponentMweb.ytSuggestionComponentPersonalizedSuggestion,',
    '.ytSuggestionComponentPersonalizedSuggestion {',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSuggestionComponentMweb .ytSuggestionComponentRemoveLink,',
    '.ytSuggestionComponentRemoveLink,',
    '.ytSuggestionComponentRemoveLinkDark {',
    '  color: #94A3B8 !important;',
    '}',
    '.ytSuggestionComponentAskHistorySubtitle,',
    '.ytSuggestionComponentEntitySubtitle {',
    '  color: #94A3B8 !important;',
    '}',

    '/* ===================================================================== */',
    '/* 2. Unified Bottom Sheets, Share Sheet, Comments Panel & Dialogs       */',
    '/* ===================================================================== */',
    'c3-overlay.bottom-sheet-overlay, .ytWebScrimHostBottomSheet {',
    '  background: rgba(2, 2, 6, 0.72) !important;',
    '}',
    '.ytSpecBottomSheetLayoutContainer,',
    '.YtmBottomSheetOverlayRendererContainer,',
    '.ytSpecDialogLayoutHost,',
    '.dialog,',
    '.dialog.modern-dialog-layout,',
    'ytm-bottom-sheet-renderer,',
    '.ytm-bottom-sheet-container,',
    'ytm-menu-renderer {',
    '  background: #0D0D15 !important;',
    '  background-color: #0D0D15 !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.11) !important;',
    '  border-radius: 24px !important;',
    '  box-shadow: 0 -8px 28px rgba(0, 0, 0, 0.72) !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSpecBottomSheetLayoutHeaderWrapper {',
    '  background: transparent !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.07) !important;',
    '}',
    '.ytSpecBottomSheetLayoutTitle, .ytSpecDialogLayoutTitle {',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSpecBottomSheetLayoutSubtitle {',
    '  color: #94A3B8 !important;',
    '}',
    '.ytSpecBottomSheetLayoutDragLine,',
    '.engagement-panel-drag-line,',
    '.YtmBottomSheetOverlayRendererDragHandle {',
    '  background: rgba(255, 255, 255, 0.28) !important;',
    '  opacity: 1 !important;',
    '}',
    '.ytSpecBottomSheetLayoutBottomSheetContent a,',
    '.dialog-body a, .dialog-header a {',
    '  color: #E2E8F0 !important;',
    '}',
    '.ytSpecBottomSheetLayoutBottomSheetContent button,',
    '.ytSpecBottomSheetLayoutBottomSheetContent [role="button"],',
    'ytm-menu-item .menu-item-button {',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSpecBottomSheetLayoutBottomSheetContent > div > div,',
    '.ytSpecBottomSheetLayoutBottomSheetContent .copy-link-container,',
    '.ytSpecBottomSheetLayoutBottomSheetContent [class*="copy"],',
    '.ytSpecBottomSheetLayoutBottomSheetContent [class*="Copy"],',
    '.ytSpecBottomSheetLayoutBottomSheetContent [class*="url"],',
    '.ytSpecBottomSheetLayoutBottomSheetContent [class*="Url"] {',
    '  background-color: transparent !important;',
    '}',
    'ytm-menu-item .menu-item-button:active, ytm-menu-item .menu-item-button:hover {',
    '  background-color: rgba(255, 255, 255, 0.07) !important;',
    '}',

    '/* Comments & Engagement Panels */',
    '.engagement-panel-container,',
    '.engagement-panel-content-wrapper,',
    '.engagement-panel-content-wrapper.seamless-header,',
    'ytm-engagement-panel-section-list-renderer {',
    '  background: #090910 !important;',
    '  background-color: #090910 !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.engagement-panel-container {',
    '  border-top: 1px solid rgba(255, 255, 255, 0.11) !important;',
    '  border-radius: 24px 24px 0 0 !important;',
    '  overflow: hidden !important;',
    '}',
    '.engagement-panel-section-list-header {',
    '  background: #0F0F18 !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.07) !important;',
    '}',
    '.engagement-panel-container input,',
    '.engagement-panel-container textarea,',
    '.engagement-panel-container .comment-simplebox-placeholder {',
    '  background: rgba(255, 255, 255, 0.06) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.12) !important;',
    '  border-radius: 16px !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.engagement-panel-container a {',
    '  color: #E2E8F0 !important;',
    '}',

    '/* ===================================================================== */',
    '/* 3. Fast 120fps Chips, Seamless Obsidian Cards & Watch Page Polish     */',
    '/* ===================================================================== */',
    'ytm-feed-filter-chip-bar-renderer, .chip-bar-container {',
    '  background: #07070D !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.06) !important;',
    '  padding-top: 5px !important;',
    '  padding-bottom: 5px !important;',
    '}',
    'ytm-chip-cloud-chip-renderer .chip-container {',
    '  background: rgba(255, 255, 255, 0.06) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.10) !important;',
    '  border-radius: 999px !important;',
    '  color: #E2E8F0 !important;',
    '  font-weight: 500 !important;',
    '}',
    'ytm-chip-cloud-chip-renderer[aria-selected="true"] .chip-container,',
    'ytm-chip-cloud-chip-renderer .chip-container.selected {',
    '  background: #E11D48 !important;',
    '  border-color: rgba(251, 113, 133, 0.78) !important;',
    '  color: #FFFFFF !important;',
    '}',
    '/* Solid GPU-fast seamless obsidian cards (no expensive per-card blur/shadow) */',
    'ytm-rich-item-renderer, ytm-browse ytm-video-with-context-renderer, ytm-search ytm-video-with-context-renderer {',
    '  display: block !important;',
    '  box-sizing: border-box !important;',
    '  width: calc(100% - 20px) !important;',
    '  max-width: calc(100vw - 20px) !important;',
    '  margin: 11px auto !important;',
    '  padding: 0 !important;',
    '  border-radius: 20px !important;',
    '  background: #0D0D14 !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.08) !important;',
    '  overflow: hidden !important;',
    '  contain: layout style !important;',
    '}',
    'ytm-rich-item-renderer ytm-video-with-context-renderer,',
    'ytm-rich-item-renderer ytm-media-item,',
    'ytm-video-with-context-renderer .details,',
    'ytm-video-with-context-renderer .media-item-info {',
    '  width: 100% !important;',
    '  max-width: 100% !important;',
    '  margin: 0 !important;',
    '  border: none !important;',
    '  border-radius: 0 !important;',
    '  background: transparent !important;',
    '  background-color: transparent !important;',
    '  box-shadow: none !important;',
    '}',
    'ytm-video-with-context-renderer .details {',
    '  padding: 12px 12px 14px 12px !important;',
    '  box-sizing: border-box !important;',
    '}',
    'ytm-item-section-renderer, ytm-rich-section-renderer {',
    '  border-bottom: none !important;',
    '  background: transparent !important;',
    '}',
    'ytm-rich-item-renderer .media-item-thumbnail-container,',
    'ytm-browse ytm-video-with-context-renderer .media-item-thumbnail-container {',
    '  box-sizing: border-box !important;',
    '  max-width: 100% !important;',
    '  margin: 0 !important;',
    '}',
    'ytm-thumbnail-cover, .video-thumbnail-container-large {',
    '  border-radius: 19px 19px 10px 10px !important;',
    '  overflow: hidden !important;',
    '  border: none !important;',
    '}',
    '.video-thumbnail-container-compact {',
    '  border-radius: 12px !important;',
    '  overflow: hidden !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.08) !important;',
    '}',
    '.inline-player-overlay button, ytm-mute-button button, .ytm-mute-button-renderer {',
    '  background: rgba(8, 8, 16, 0.80) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.16) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-thumbnail-overlay-time-status-renderer, .badge-shape-wiz--thumbnail-default {',
    '  background: rgba(8, 8, 16, 0.86) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.16) !important;',
    '  border-radius: 8px !important;',
    '  color: #F8FAFC !important;',
    '  font-variant-numeric: tabular-nums !important;',
    '}',
    '.media-item-headline, h3.media-item-headline, .slim-video-information-title {',
    '  letter-spacing: -0.015em !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.media-item-metadata, .ytm-badge-and-byline-renderer {',
    '  color: #94A3B8 !important;',
    '}',
    'ytm-profile-icon.channel-thumbnail-icon, .yt-spec-avatar-shape img {',
    '  border: 1.5px solid rgba(244, 63, 94, 0.40) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-subscribe-button-renderer button.yt-spec-button-shape-next--filled {',
    '  background: #E11D48 !important;',
    '  color: #FFFFFF !important;',
    '  border: 1px solid rgba(251, 113, 133, 0.5) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-slim-video-information-renderer, ytm-slim-owner-renderer, ytm-comments-entry-point-header-renderer {',
    '  box-sizing: border-box !important;',
    '  width: calc(100% - 20px) !important;',
    '  background: #0D0D14 !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.08) !important;',
    '  border-radius: 18px !important;',
    '  margin: 8px auto !important;',
    '}',
    'ytm-slim-video-action-bar-renderer button, .slim-video-action-bar-actions button {',
    '  background: rgba(255, 255, 255, 0.07) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.10) !important;',
    '  border-radius: 999px !important;',
    '}',
    '.ytp-play-progress, .ytp-swatch-background-color {',
    '  background: linear-gradient(90deg, #E11D48, #FB7185) !important;',
    '}',
    '.ytp-scrubber-button {',
    '  background: #F43F5E !important;',
    '  box-shadow: 0 0 10px rgba(225, 29, 72, 0.75) !important;',
    '}'
  ].join('\n');

  var HIDE_SHORTS_CSS = [
    'ytm-reel-shelf-renderer,',
    'ytm-shorts-lockup-view-model {',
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
    'ytm-open-app-button-renderer,',
    'ytm-mobile-topbar-renderer a[href*="open_app"],',
    'ytm-mobile-topbar-renderer a[href*="redirect_app_store"],',
    'ytm-mobile-topbar-renderer a[href^="intent:"] {',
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
  var observedTopbar = null;
  var topbarObserver = null;

  function cleanTopbarOpenApp() {
    var topbar = document.querySelector('ytm-mobile-topbar-renderer');
    if (!topbar) return;
    attachTopbarObserver(topbar);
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

  function attachTopbarObserver(topbar) {
    if (topbar === observedTopbar) return;
    if (topbarObserver) topbarObserver.disconnect();
    observedTopbar = topbar;
    topbarObserver = new MutationObserver(function () {
      cleanTopbarOpenApp();
    });
    topbarObserver.observe(topbar, { childList: true, subtree: true });
  }

  // Instant SPA tab switcher (zero page reload):
  // 1) Clicks real live div.pivot-bar-item-tab[role="tab"] by targetId class or title/avatar
  // 2) On Watch/Search pages (no pivot bar mounted), uses YouTube's home logo or built-in popstate SPA router
  var TAB_CLASS_MATCHERS = {
    home: ['.pivot-bar-item-tab.w2w', '.pivot-bar-item-tab.pivot-w2w'],
    shorts: ['.pivot-bar-item-tab.shorts', '.pivot-bar-item-tab.pivot-shorts'],
    subs: ['.pivot-bar-item-tab.subscriptions', '.pivot-bar-item-tab.pivot-subs'],
    you: ['.pivot-bar-item-tab.library', '.pivot-bar-item-tab.pivot-library', '.pivot-bar-item-tab.you', '.pivot-bar-item-tab.pivot-you']
  };

  var TAB_TEXT_MATCHERS = {
    home: ['trang chủ', 'home'],
    shorts: ['shorts'],
    subs: ['kênh đăng ký', 'đăng ký', 'subscriptions'],
    you: ['bạn', 'you', 'thư viện', 'library']
  };

  var TAB_PATHS = {
    home: '/',
    shorts: '/shorts',
    subs: '/feed/subscriptions',
    you: '/feed/library'
  };

  function findLivePivotTab(tabKey) {
    var selectors = TAB_CLASS_MATCHERS[tabKey] || [];
    for (var i = 0; i < selectors.length; i++) {
      var found = document.querySelector(selectors[i]);
      if (found) return found;
    }

    var items = document.querySelectorAll('ytm-pivot-bar-item-renderer .pivot-bar-item-tab[role="tab"]');
    var labels = TAB_TEXT_MATCHERS[tabKey] || [];
    for (var j = 0; j < items.length; j++) {
      var tab = items[j];
      var cls = (tab.className || '').toLowerCase();
      if (tabKey === 'you' && (tab.querySelector('img') || cls.indexOf('you') !== -1 || cls.indexOf('library') !== -1)) {
        return tab;
      }
      var titleText = (tab.textContent || '').trim().toLowerCase();
      if (labels.indexOf(titleText) !== -1) {
        return tab;
      }
    }
    return null;
  }

  window.__velotubeNavTab = function (tabKey) {
    if (!/youtube\.com$/i.test(location.hostname)) return false;

    // 1. Direct live pivot tab click (instant ~30ms YouTube SPA transition, preserves tab cache)
    var liveTab = findLivePivotTab(tabKey);
    if (liveTab) {
      liveTab.click();
      return true;
    }

    // 2. From Watch / Search pages: Home logo click or YouTube's built-in popstate SPA router
    if (tabKey === 'home') {
      var homeBtn = document.querySelector('a#home-icon, ytm-home-logo a, a.mobile-topbar-header-endpoint[href="/"]');
      if (homeBtn) {
        homeBtn.click();
        return true;
      }
    }

    var targetPath = TAB_PATHS[tabKey];
    if (targetPath) {
      try {
        if (location.pathname !== targetPath) {
          history.pushState({}, '', targetPath);
          window.dispatchEvent(new PopStateEvent('popstate'));
        }
        return true;
      } catch (_) {}
    }
    return false;
  };

  window.__velotubeApplyVisuals = function (glassTheme, hideShorts, hideBanners, cosmeticCss) {
    hideBannersEnabled = !!hideBanners;
    syncShortsPageClass();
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
    syncShortsPageClass();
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

  // m.youtube.com fires 'state-navigateend' on every SPA navigation (plus keep yt-navigate-finish fallback)
  function onRouteChanged() {
    syncShortsPageClass();
    cleanTopbarOpenApp();
  }
  window.addEventListener('state-navigateend', onRouteChanged);
  window.addEventListener('yt-navigate-finish', onRouteChanged);
  window.addEventListener('popstate', onRouteChanged);
})();

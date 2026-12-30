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

  function syncShortsPageClass() {
    if (!document.documentElement) return;
    var isShorts = location.pathname.indexOf('/shorts') === 0;
    if (isShorts) {
      document.documentElement.classList.add('velotube-shorts-page');
    } else {
      document.documentElement.classList.remove('velotube-shorts-page');
    }
  }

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
    '}'
  ].join('\n');

  // Signature "VeloTube Cinema" Obsidian + Liquid Glass + Crimson identity
  // Targets live 2026 m.youtube.com semantic classes (ytSearchboxComponent*, ytSuggestionComponent*,
  // ytSpecBottomSheetLayout*, engagement-panel-*, YtmBottomSheetOverlayRenderer*, etc.)
  var GLASS_CINEMATIC_CSS = [
    ':root, html, body, ytm-app, ytm-browse, ytm-watch, ytm-search, .page-container {',
    '  background-color: #030307 !important;',
    '  color: #F8FAFC !important;',
    '  color-scheme: dark !important;',
    '}',

    '/* Frosted obsidian top bar with subtle crimson ambient radiance (non-Shorts only) */',
    'html:not(.velotube-shorts-page) ytm-mobile-topbar-renderer,',
    'html:not(.velotube-shorts-page) .mobile-topbar-header {',
    '  background: linear-gradient(180deg, rgba(225, 29, 72, 0.11) 0%, rgba(6, 6, 12, 0.90) 100%) !important;',
    '  backdrop-filter: blur(22px) saturate(165%) !important;',
    '  -webkit-backdrop-filter: blur(22px) saturate(165%) !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.08) !important;',
    '  box-shadow: 0 1px 0 rgba(225, 29, 72, 0.25) !important;',
    '}',

    '/* Shorts page: transparent top bar + frosted glass action buttons */',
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
    '  background: rgba(10, 10, 18, 0.54) !important;',
    '  backdrop-filter: blur(12px) !important;',
    '  -webkit-backdrop-filter: blur(12px) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.16) !important;',
    '  border-radius: 999px !important;',
    '}',

    '/* ===================================================================== */',
    '/* 1. Unified Search Box & Suggestions (exact 2026 ytSearchboxComponent) */',
    '/* ===================================================================== */',
    '.ytSearchboxComponentMweb .ytSearchboxComponentInputBox,',
    '.ytSearchboxComponentInputBox,',
    '.ytSearchboxComponentInputBoxDark,',
    '.ytSearchboxComponentInputBoxUnified,',
    '.ytSearchboxComponentInputContainerIsFocused.ytSearchboxComponentInputContainerUnified {',
    '  background-color: rgba(255, 255, 255, 0.08) !important;',
    '  border: 1px solid rgba(251, 113, 133, 0.34) !important;',
    '  border-right: 0 !important;',
    '  color: #F8FAFC !important;',
    '  box-shadow: none !important;',
    '}',
    '.ytSearchboxComponentMweb .ytSearchboxComponentSearchButton,',
    '.ytSearchboxComponentSearchButton,',
    '.ytSearchboxComponentSearchButtonDark {',
    '  background-color: rgba(255, 255, 255, 0.08) !important;',
    '  border: 1px solid rgba(251, 113, 133, 0.34) !important;',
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
    '  background: #06060C !important;',
    '  background-color: #06060C !important;',
    '  border: none !important;',
    '  box-shadow: none !important;',
    '}',
    '.ytSuggestionComponentMweb,',
    '.ytSuggestionComponentSuggestion {',
    '  background: #0B0B13 !important;',
    '  background-color: #0B0B13 !important;',
    '  color: #F8FAFC !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.06) !important;',
    '}',
    '.ytSuggestionComponentSuggestionHover:hover,',
    '.ytSuggestionComponentHighlighted {',
    '  background: rgba(225, 29, 72, 0.16) !important;',
    '  background-color: rgba(225, 29, 72, 0.16) !important;',
    '}',
    '/* Remove muddy gray vertical strip behind query-builder arrow buttons */',
    '.ytSuggestionComponentQueryBuilderButton,',
    '.ytSearchboxComponentQueryBuilderButton {',
    '  background: transparent !important;',
    '  background-color: transparent !important;',
    '  color: #94A3B8 !important;',
    '}',
    '/* Replace jarring blue history & Remove link with cohesive rose accent */',
    '.ytSuggestionComponentMweb.ytSuggestionComponentPersonalizedSuggestion,',
    '.ytSuggestionComponentPersonalizedSuggestion,',
    '.ytSuggestionComponentMweb .ytSuggestionComponentRemoveLink,',
    '.ytSuggestionComponentRemoveLink,',
    '.ytSuggestionComponentRemoveLinkDark {',
    '  color: #FB7185 !important;',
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
    '  backdrop-filter: blur(6px) !important;',
    '  -webkit-backdrop-filter: blur(6px) !important;',
    '}',
    '.ytSpecBottomSheetLayoutContainer,',
    '.YtmBottomSheetOverlayRendererContainer,',
    '.ytSpecDialogLayoutHost,',
    '.dialog,',
    '.dialog.modern-dialog-layout,',
    'ytm-bottom-sheet-renderer,',
    '.ytm-bottom-sheet-container,',
    'ytm-menu-renderer {',
    '  background: linear-gradient(180deg, #13131E 0%, #090910 100%) !important;',
    '  background-color: #0C0C14 !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.11) !important;',
    '  border-radius: 24px !important;',
    '  box-shadow: 0 -8px 32px rgba(0, 0, 0, 0.78), inset 0 1px 0 rgba(255, 255, 255, 0.10) !important;',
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
    '  background: rgba(251, 113, 133, 0.55) !important;',
    '  opacity: 1 !important;',
    '}',
    '/* Share Sheet copy-link pill & links: obsidian glass + rose link instead of gray + blue */',
    '.ytSpecBottomSheetLayoutBottomSheetContent a,',
    '.dialog-body a, .dialog-header a {',
    '  color: #FB7185 !important;',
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
    '  background-color: rgba(225, 29, 72, 0.14) !important;',
    '}',

    '/* Comments & Engagement Panels (Shorts + Watch) */',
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
    '  background: rgba(15, 15, 24, 0.94) !important;',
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
    '  color: #FB7185 !important;',
    '}',

    '/* ===================================================================== */',
    '/* 3. Chips, Seamless Obsidian Cinema Cards & Watch Page Polish          */',
    '/* ===================================================================== */',
    'ytm-feed-filter-chip-bar-renderer, .chip-bar-container {',
    '  background: rgba(6, 6, 12, 0.80) !important;',
    '  backdrop-filter: blur(18px) !important;',
    '  -webkit-backdrop-filter: blur(18px) !important;',
    '  border-bottom: 1px solid rgba(255, 255, 255, 0.06) !important;',
    '  padding-top: 5px !important;',
    '  padding-bottom: 5px !important;',
    '}',
    'ytm-chip-cloud-chip-renderer .chip-container {',
    '  background: rgba(255, 255, 255, 0.06) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.10) !important;',
    '  border-radius: 999px !important;',
    '  color: #CBD5E1 !important;',
    '  font-weight: 500 !important;',
    '}',
    'ytm-chip-cloud-chip-renderer[aria-selected="true"] .chip-container,',
    'ytm-chip-cloud-chip-renderer .chip-container.selected {',
    '  background: linear-gradient(135deg, #E11D48, #BE123C) !important;',
    '  border-color: rgba(251, 113, 133, 0.78) !important;',
    '  color: #FFFFFF !important;',
    '  box-shadow: 0 2px 14px rgba(225, 29, 72, 0.42) !important;',
    '}',
    'ytm-rich-item-renderer, ytm-browse ytm-video-with-context-renderer, ytm-search ytm-video-with-context-renderer {',
    '  display: block !important;',
    '  box-sizing: border-box !important;',
    '  width: calc(100% - 20px) !important;',
    '  max-width: calc(100vw - 20px) !important;',
    '  margin: 12px auto !important;',
    '  padding: 0 !important;',
    '  border-radius: 20px !important;',
    '  background: linear-gradient(180deg, #12121A 0%, #0A0A10 100%) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.09) !important;',
    '  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08) !important;',
    '  overflow: hidden !important;',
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
    '  background: rgba(8, 8, 16, 0.66) !important;',
    '  backdrop-filter: blur(12px) !important;',
    '  -webkit-backdrop-filter: blur(12px) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.16) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-thumbnail-overlay-time-status-renderer, .badge-shape-wiz--thumbnail-default {',
    '  background: rgba(8, 8, 16, 0.78) !important;',
    '  backdrop-filter: blur(10px) !important;',
    '  -webkit-backdrop-filter: blur(10px) !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.18) !important;',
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
    '  border: 1.5px solid rgba(244, 63, 94, 0.42) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-subscribe-button-renderer button.yt-spec-button-shape-next--filled {',
    '  background: linear-gradient(135deg, #E11D48, #BE123C) !important;',
    '  color: #FFFFFF !important;',
    '  border: 1px solid rgba(251, 113, 133, 0.5) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-slim-video-information-renderer, ytm-slim-owner-renderer, ytm-comments-entry-point-header-renderer {',
    '  box-sizing: border-box !important;',
    '  width: calc(100% - 20px) !important;',
    '  background: linear-gradient(180deg, #111119 0%, #0A0A10 100%) !important;',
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
    '  box-shadow: 0 0 12px rgba(225, 29, 72, 0.80) !important;',
    '}'
  ].join('\n');

  var HIDE_SHORTS_CSS = [
    'ytm-reel-shelf-renderer,',
    'ytm-shorts-lockup-view-model,',
    'ytm-pivot-bar-item-renderer[aria-label*="Shorts"] {',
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

  window.addEventListener('yt-navigate-finish', function () {
    syncShortsPageClass();
    cleanTopbarOpenApp();
  });
})();

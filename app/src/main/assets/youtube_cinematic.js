(function () {
  if (window.__velotubeCinematicInit) return;
  window.__velotubeCinematicInit = true;

  var BASE_STYLE_ID = 'velotube-base-style';
  var THEME_VARS_ID = 'velotube-theme-vars';
  var STYLE_ID = 'velotube-custom-style';
  var COSMETIC_STYLE_ID = 'velotube-cosmetic-style';

  var currentGlassEnabled = true;
  var currentThemePreset = 'aurora';
  var hideBannersEnabled = true;
  var observedTopbar = null;
  var topbarObserver = null;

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

  function syncPageClasses() {
    if (!document.documentElement) return;
    var isShorts = location.pathname.indexOf('/shorts') === 0;
    document.documentElement.classList.toggle('velotube-shorts-page', isShorts);
    document.documentElement.classList.toggle('velotube-cinema-on', currentGlassEnabled);
  }

  var THEME_PRESETS = {
    aurora: [
      ':root {',
      '  --vt-bg: #060711;',
      '  --vt-bg-glow: radial-gradient(ellipse 90% 240px at 50% -30px, rgba(139, 92, 246, 0.24) 0%, rgba(236, 72, 153, 0.10) 46%, rgba(6, 7, 17, 0) 80%);',
      '  --vt-header-bg: rgba(9, 11, 24, 0.88);',
      '  --vt-header-border: rgba(167, 139, 250, 0.22);',
      '  --vt-surface: #0D1020;',
      '  --vt-surface-sheet: #101326;',
      '  --vt-card-bg: linear-gradient(180deg, #141830 0%, #0C0E1D 100%);',
      '  --vt-card-border: rgba(167, 139, 250, 0.20);',
      '  --vt-chip-bg: rgba(139, 92, 246, 0.12);',
      '  --vt-chip-border: rgba(167, 139, 250, 0.22);',
      '  --vt-border: rgba(255, 255, 255, 0.11);',
      '  --vt-border-strong: rgba(244, 114, 182, 0.34);',
      '  --vt-accent-1: #EC4899;',
      '  --vt-accent-2: #8B5CF6;',
      '  --vt-accent-hi: #F472B6;',
      '  --vt-accent-grad: linear-gradient(135deg, #EC4899 0%, #8B5CF6 100%);',
      '  --vt-accent-glow: rgba(139, 92, 246, 0.42);',
      '  --vt-ring: rgba(244, 114, 182, 0.72);',
      '  --vt-text-muted: #A5B4CF;',
      '}'
    ].join('\n'),
    crimson: [
      ':root {',
      '  --vt-bg: #030307;',
      '  --vt-bg-glow: radial-gradient(ellipse 90% 240px at 50% -30px, rgba(225, 29, 72, 0.22) 0%, rgba(249, 115, 22, 0.08) 48%, rgba(3, 3, 7, 0) 80%);',
      '  --vt-header-bg: rgba(8, 8, 14, 0.90);',
      '  --vt-header-border: rgba(251, 113, 133, 0.22);',
      '  --vt-surface: #0B0B12;',
      '  --vt-surface-sheet: #0E0E17;',
      '  --vt-card-bg: linear-gradient(180deg, #15121B 0%, #0A0A11 100%);',
      '  --vt-card-border: rgba(251, 113, 133, 0.18);',
      '  --vt-chip-bg: rgba(255, 255, 255, 0.07);',
      '  --vt-chip-border: rgba(251, 113, 133, 0.20);',
      '  --vt-border: rgba(255, 255, 255, 0.10);',
      '  --vt-border-strong: rgba(251, 113, 133, 0.34);',
      '  --vt-accent-1: #E11D48;',
      '  --vt-accent-2: #F97316;',
      '  --vt-accent-hi: #FB7185;',
      '  --vt-accent-grad: linear-gradient(135deg, #E11D48 0%, #F97316 100%);',
      '  --vt-accent-glow: rgba(225, 29, 72, 0.42);',
      '  --vt-ring: rgba(251, 113, 133, 0.72);',
      '  --vt-text-muted: #9CA3B8;',
      '}'
    ].join('\n'),
    ocean: [
      ':root {',
      '  --vt-bg: #040912;',
      '  --vt-bg-glow: radial-gradient(ellipse 90% 240px at 50% -30px, rgba(6, 182, 212, 0.24) 0%, rgba(2, 132, 199, 0.10) 48%, rgba(4, 9, 18, 0) 80%);',
      '  --vt-header-bg: rgba(6, 14, 26, 0.90);',
      '  --vt-header-border: rgba(56, 189, 248, 0.24);',
      '  --vt-surface: #0A1424;',
      '  --vt-surface-sheet: #0D182B;',
      '  --vt-card-bg: linear-gradient(180deg, #102038 0%, #081120 100%);',
      '  --vt-card-border: rgba(56, 189, 248, 0.22);',
      '  --vt-chip-bg: rgba(56, 189, 248, 0.10);',
      '  --vt-chip-border: rgba(56, 189, 248, 0.24);',
      '  --vt-border: rgba(147, 197, 253, 0.14);',
      '  --vt-border-strong: rgba(56, 189, 248, 0.38);',
      '  --vt-accent-1: #0284C7;',
      '  --vt-accent-2: #06B6D4;',
      '  --vt-accent-hi: #38BDF8;',
      '  --vt-accent-grad: linear-gradient(135deg, #0284C7 0%, #06B6D4 100%);',
      '  --vt-accent-glow: rgba(6, 182, 212, 0.42);',
      '  --vt-ring: rgba(56, 189, 248, 0.72);',
      '  --vt-text-muted: #93B4D4;',
      '}'
    ].join('\n')
  };

  // Always-on layout + GIF comments styles (independent of Cinema theme toggle)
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
    '}',
    '/* Animated GIF Comment Renderer */',
    '.vt-gif-box {',
    '  position: relative !important;',
    '  display: inline-flex !important;',
    '  align-items: center !important;',
    '  justify-content: center !important;',
    '  margin-top: 8px !important;',
    '  max-width: 100% !important;',
    '  border-radius: 16px !important;',
    '  overflow: hidden !important;',
    '  background: var(--vt-surface, rgba(24, 27, 46, 0.85)) !important;',
    '  border: 1px solid var(--vt-card-border, rgba(255, 255, 255, 0.16)) !important;',
    '  transition: width 180ms ease, max-height 180ms ease !important;',
    '  cursor: pointer !important;',
    '}',
    '.vt-gif-box.vt-gif-loaded {',
    '  background: transparent !important;',
    '}',
    '.vt-gif-img {',
    '  display: block !important;',
    '  width: 100% !important;',
    '  height: 100% !important;',
    '  object-fit: contain !important;',
    '  border-radius: 15px !important;',
    '}',
    '.vt-gif-loading-label {',
    '  font-size: 12px !important;',
    '  font-weight: 500 !important;',
    '  color: var(--vt-text-muted, #94A3B8) !important;',
    '  padding: 10px 14px !important;',
    '}',
    '.vt-gif-retry {',
    '  display: inline-block !important;',
    '  margin-top: 8px !important;',
    '  padding: 6px 12px !important;',
    '  border-radius: 999px !important;',
    '  background: rgba(255, 255, 255, 0.08) !important;',
    '  border: 1px solid var(--vt-border, rgba(255, 255, 255, 0.14)) !important;',
    '  color: var(--vt-accent-hi, #F472B6) !important;',
    '  font-size: 12px !important;',
    '  font-weight: 500 !important;',
    '  cursor: pointer !important;',
    '}'
  ].join('\n');

  // Bespoke VeloTube Studio UI — distinct from stock YouTube while maintaining 90-120fps scrolling.
  var GLASS_CINEMATIC_CSS = [
    ':root, html, body, ytm-app, ytm-browse, ytm-watch, ytm-search, .page-container {',
    '  background-color: var(--vt-bg) !important;',
    '  color: #F8FAFC !important;',
    '  color-scheme: dark !important;',
    '}',
    'html:not(.velotube-shorts-page) body, html:not(.velotube-shorts-page) ytm-app {',
    '  background-image: var(--vt-bg-glow) !important;',
    '  background-repeat: no-repeat !important;',
    '  background-attachment: scroll !important;',
    '}',

    '/* ===================================================================== */',
    '/* 1. Bespoke VeloTube Top Header & Custom Wordmark (replaces YT look)   */',
    '/* ===================================================================== */',
    'html:not(.velotube-shorts-page) ytm-mobile-topbar-renderer,',
    'html:not(.velotube-shorts-page) .mobile-topbar-header {',
    '  background: var(--vt-header-bg) !important;',
    '  backdrop-filter: blur(18px) saturate(140%) !important;',
    '  -webkit-backdrop-filter: blur(18px) saturate(140%) !important;',
    '  border-bottom: 1px solid var(--vt-header-border) !important;',
    '  box-shadow: 0 6px 24px rgba(0, 0, 0, 0.42) !important;',
    '}',
    '.vt-brand-wrap {',
    '  display: inline-flex !important;',
    '  align-items: center !important;',
    '  gap: 9px !important;',
    '  padding: 4px 2px !important;',
    '  pointer-events: none !important;',
    '  user-select: none !important;',
    '}',
    '.vt-brand-badge {',
    '  width: 28px !important;',
    '  height: 28px !important;',
    '  border-radius: 9px !important;',
    '  background: var(--vt-accent-grad) !important;',
    '  box-shadow: 0 4px 14px var(--vt-accent-glow), inset 0 1px 0 rgba(255, 255, 255, 0.35) !important;',
    '  display: inline-flex !important;',
    '  align-items: center !important;',
    '  justify-content: center !important;',
    '  flex-shrink: 0 !important;',
    '}',
    '.vt-brand-text {',
    '  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif !important;',
    '  font-size: 18px !important;',
    '  font-weight: 800 !important;',
    '  letter-spacing: -0.03em !important;',
    '  line-height: 1 !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.vt-brand-accent {',
    '  background: var(--vt-accent-grad) !important;',
    '  -webkit-background-clip: text !important;',
    '  background-clip: text !important;',
    '  -webkit-text-fill-color: transparent !important;',
    '  color: var(--vt-accent-hi) !important;',
    '}',
    'html.velotube-cinema-on .vt-logo-host > :not(.vt-brand-wrap) {',
    '  display: none !important;',
    '}',
    'html:not(.velotube-shorts-page) ytm-mobile-topbar-renderer .mobile-topbar-header-content button.icon-button {',
    '  background: var(--vt-chip-bg) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-radius: 999px !important;',
    '  width: 38px !important;',
    '  height: 38px !important;',
    '  margin-left: 6px !important;',
    '  color: #F8FAFC !important;',
    '}',

    '/* Shorts page: pure edge-to-edge transparent top bar */',
    'html.velotube-shorts-page ytm-mobile-topbar-renderer,',
    'html.velotube-shorts-page .mobile-topbar-header {',
    '  background: linear-gradient(180deg, rgba(0, 0, 0, 0.45) 0%, transparent 100%) !important;',
    '  backdrop-filter: none !important;',
    '  -webkit-backdrop-filter: none !important;',
    '  border-bottom: none !important;',
    '  box-shadow: none !important;',
    '}',
    'html.velotube-shorts-page ytm-app { padding-top: 0 !important; }',
    'html.velotube-shorts-page .reel-player-overlay-actions button,',
    'html.velotube-shorts-page ytm-reel-player-overlay-renderer button.yt-spec-button-shape-next--icon-button {',
    '  background: rgba(10, 12, 24, 0.68) !important;',
    '  border: 1px solid var(--vt-card-border) !important;',
    '  border-radius: 999px !important;',
    '}',

    '/* ===================================================================== */',
    '/* 2. Frosted Pill Search UI                                             */',
    '/* ===================================================================== */',
    '.ytSearchboxComponentMweb .ytSearchboxComponentInputBox,',
    '.ytSearchboxComponentInputBox,',
    '.ytSearchboxComponentInputBoxDark,',
    '.ytSearchboxComponentInputBoxUnified,',
    '.ytSearchboxComponentInputContainerIsFocused.ytSearchboxComponentInputContainerUnified {',
    '  background-color: var(--vt-chip-bg) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-right: 0 !important;',
    '  border-radius: 999px 0 0 999px !important;',
    '  color: #F8FAFC !important;',
    '  box-shadow: none !important;',
    '}',
    '.ytSearchboxComponentMweb .ytSearchboxComponentSearchButton,',
    '.ytSearchboxComponentSearchButton,',
    '.ytSearchboxComponentSearchButtonDark {',
    '  background-color: var(--vt-chip-bg) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-left: 0 !important;',
    '  border-radius: 0 999px 999px 0 !important;',
    '  color: var(--vt-accent-hi) !important;',
    '}',
    '.ytSearchboxComponentInput {',
    '  color: #F8FAFC !important;',
    '  caret-color: var(--vt-accent-hi) !important;',
    '}',
    '.ytSearchboxComponentInput::placeholder {',
    '  color: var(--vt-text-muted) !important;',
    '}',
    '.ytSearchboxComponentMweb .ytSearchboxComponentSuggestionsContainer,',
    '.ytSearchboxComponentSuggestionsContainer,',
    '.ytSearchboxComponentSuggestionsContainerUnified,',
    '.ytSearchboxComponentSuggestionsContainerDark {',
    '  background: var(--vt-bg) !important;',
    '  background-color: var(--vt-bg) !important;',
    '  border: none !important;',
    '  box-shadow: none !important;',
    '}',
    '.ytSuggestionComponentMweb,',
    '.ytSuggestionComponentSuggestion {',
    '  background: var(--vt-surface) !important;',
    '  background-color: var(--vt-surface) !important;',
    '  color: #F8FAFC !important;',
    '  border-bottom: 1px solid var(--vt-border) !important;',
    '}',
    '.ytSuggestionComponentSuggestionHover:hover,',
    '.ytSuggestionComponentHighlighted {',
    '  background: var(--vt-chip-bg) !important;',
    '  background-color: var(--vt-chip-bg) !important;',
    '}',
    '.ytSuggestionComponentQueryBuilderButton,',
    '.ytSearchboxComponentQueryBuilderButton {',
    '  background: transparent !important;',
    '  background-color: transparent !important;',
    '  color: var(--vt-text-muted) !important;',
    '}',
    '.ytSuggestionComponentMweb.ytSuggestionComponentPersonalizedSuggestion,',
    '.ytSuggestionComponentPersonalizedSuggestion {',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSuggestionComponentMweb .ytSuggestionComponentRemoveLink,',
    '.ytSuggestionComponentRemoveLink,',
    '.ytSuggestionComponentRemoveLinkDark,',
    '.ytSuggestionComponentAskHistorySubtitle,',
    '.ytSuggestionComponentEntitySubtitle {',
    '  color: var(--vt-text-muted) !important;',
    '}',

    '/* ===================================================================== */',
    '/* 3. Cohesive Bottom Sheets, Dialogs & Comment Panels                   */',
    '/* ===================================================================== */',
    'c3-overlay.bottom-sheet-overlay, .ytWebScrimHostBottomSheet {',
    '  background: rgba(3, 4, 12, 0.74) !important;',
    '}',
    '.ytSpecBottomSheetLayoutContainer,',
    '.YtmBottomSheetOverlayRendererContainer,',
    '.ytSpecDialogLayoutHost,',
    '.dialog,',
    '.dialog.modern-dialog-layout,',
    'ytm-bottom-sheet-renderer,',
    '.ytm-bottom-sheet-container,',
    'ytm-menu-renderer {',
    '  background: var(--vt-surface-sheet) !important;',
    '  background-color: var(--vt-surface-sheet) !important;',
    '  border: 1px solid var(--vt-card-border) !important;',
    '  border-radius: 26px !important;',
    '  box-shadow: 0 -10px 32px rgba(0, 0, 0, 0.75) !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSpecBottomSheetLayoutHeaderWrapper {',
    '  background: transparent !important;',
    '  border-bottom: 1px solid var(--vt-border) !important;',
    '}',
    '.ytSpecBottomSheetLayoutTitle, .ytSpecDialogLayoutTitle {',
    '  color: #F8FAFC !important;',
    '}',
    '.ytSpecBottomSheetLayoutSubtitle {',
    '  color: var(--vt-text-muted) !important;',
    '}',
    '.ytSpecBottomSheetLayoutDragLine,',
    '.engagement-panel-drag-line,',
    '.YtmBottomSheetOverlayRendererDragHandle {',
    '  background: var(--vt-accent-grad) !important;',
    '  opacity: 0.75 !important;',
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
    '  background-color: var(--vt-chip-bg) !important;',
    '}',

    '/* Comments & Engagement Panels */',
    '.engagement-panel-container,',
    '.engagement-panel-content-wrapper,',
    '.engagement-panel-content-wrapper.seamless-header,',
    'ytm-engagement-panel-section-list-renderer {',
    '  background: var(--vt-surface) !important;',
    '  background-color: var(--vt-surface) !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.engagement-panel-container {',
    '  border-top: 1px solid var(--vt-card-border) !important;',
    '  border-radius: 26px 26px 0 0 !important;',
    '  overflow: hidden !important;',
    '}',
    '.engagement-panel-section-list-header {',
    '  background: var(--vt-surface-sheet) !important;',
    '  border-bottom: 1px solid var(--vt-border) !important;',
    '}',
    '.engagement-panel-container input,',
    '.engagement-panel-container textarea,',
    '.engagement-panel-container .comment-simplebox-placeholder {',
    '  background: var(--vt-chip-bg) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-radius: 999px !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.engagement-panel-container a {',
    '  color: var(--vt-accent-hi) !important;',
    '}',

    '/* ===================================================================== */',
    '/* 4. Gradient Pill Chips & Sculpted Inset-Frame Studio Video Cards      */',
    '/* ===================================================================== */',
    'ytm-feed-filter-chip-bar-renderer, .chip-bar-container {',
    '  background: transparent !important;',
    '  border-bottom: none !important;',
    '  padding: 8px 6px 6px 6px !important;',
    '}',
    'ytm-chip-cloud-chip-renderer .chip-container {',
    '  background: var(--vt-chip-bg) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-radius: 999px !important;',
    '  color: #E2E8F0 !important;',
    '  font-weight: 500 !important;',
    '  padding-left: 14px !important;',
    '  padding-right: 14px !important;',
    '}',
    'ytm-chip-cloud-chip-renderer[aria-selected="true"] .chip-container,',
    'ytm-chip-cloud-chip-renderer .chip-container.selected {',
    '  background: var(--vt-accent-grad) !important;',
    '  border-color: rgba(255, 255, 255, 0.30) !important;',
    '  color: #FFFFFF !important;',
    '  font-weight: 600 !important;',
    '  box-shadow: 0 4px 14px var(--vt-accent-glow) !important;',
    '}',

    '/* Elevated Twilight Studio Cards with INSET framed thumbnails (GPU-fast 120fps) */',
    'ytm-rich-item-renderer, ytm-browse ytm-video-with-context-renderer, ytm-search ytm-video-with-context-renderer {',
    '  display: block !important;',
    '  box-sizing: border-box !important;',
    '  width: calc(100% - 24px) !important;',
    '  max-width: calc(100vw - 24px) !important;',
    '  margin: 14px auto !important;',
    '  padding: 0 !important;',
    '  border-radius: 24px !important;',
    '  background: var(--vt-card-bg) !important;',
    '  border: 1px solid var(--vt-card-border) !important;',
    '  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.09) !important;',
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
    '/* Inset frame around feed thumbnails -> unmistakable bespoke studio silhouette */',
    'ytm-rich-item-renderer .media-item-thumbnail-container,',
    'ytm-browse ytm-video-with-context-renderer .media-item-thumbnail-container,',
    'ytm-search ytm-video-with-context-renderer .media-item-thumbnail-container {',
    '  box-sizing: border-box !important;',
    '  max-width: 100% !important;',
    '  margin: 0 !important;',
    '  padding: 10px 10px 0 10px !important;',
    '}',
    'ytm-rich-item-renderer ytm-thumbnail-cover,',
    'ytm-rich-item-renderer .video-thumbnail-container-large,',
    'ytm-browse ytm-video-with-context-renderer .video-thumbnail-container-large,',
    'ytm-search ytm-video-with-context-renderer .video-thumbnail-container-large {',
    '  border-radius: 16px !important;',
    '  overflow: hidden !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.11) !important;',
    '}',
    'ytm-video-with-context-renderer .details {',
    '  padding: 12px 14px 15px 14px !important;',
    '  box-sizing: border-box !important;',
    '}',
    'ytm-item-section-renderer, ytm-rich-section-renderer {',
    '  border-bottom: none !important;',
    '  background: transparent !important;',
    '}',
    'ytm-reel-shelf-renderer {',
    '  margin: 12px !important;',
    '  padding: 12px 8px !important;',
    '  border-radius: 22px !important;',
    '  background: var(--vt-card-bg) !important;',
    '  border: 1px solid var(--vt-card-border) !important;',
    '}',
    'ytm-shorts-lockup-view-model .shortsLockupViewModelHostThumbnailContainer {',
    '  border-radius: 16px !important;',
    '  overflow: hidden !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.12) !important;',
    '}',
    '.video-thumbnail-container-compact {',
    '  border-radius: 14px !important;',
    '  overflow: hidden !important;',
    '  border: 1px solid var(--vt-card-border) !important;',
    '}',
    '.inline-player-overlay button, ytm-mute-button button, .ytm-mute-button-renderer {',
    '  background: rgba(6, 7, 17, 0.82) !important;',
    '  border: 1px solid var(--vt-border-strong) !important;',
    '  border-radius: 999px !important;',
    '}',
    'ytm-thumbnail-overlay-time-status-renderer, .badge-shape-wiz--thumbnail-default {',
    '  background: rgba(6, 7, 17, 0.86) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-radius: 999px !important;',
    '  padding: 2px 7px !important;',
    '  color: #F8FAFC !important;',
    '  font-weight: 600 !important;',
    '  font-variant-numeric: tabular-nums !important;',
    '}',
    '.media-item-headline, h3.media-item-headline, .slim-video-information-title {',
    '  letter-spacing: -0.015em !important;',
    '  font-weight: 600 !important;',
    '  line-height: 1.32 !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.media-item-metadata, .ytm-badge-and-byline-renderer {',
    '  color: var(--vt-text-muted) !important;',
    '}',
    'ytm-profile-icon.channel-thumbnail-icon, .yt-spec-avatar-shape img {',
    '  border: 2px solid var(--vt-ring) !important;',
    '  border-radius: 999px !important;',
    '  box-sizing: border-box !important;',
    '}',
    'ytm-subscribe-button-renderer button.yt-spec-button-shape-next--filled {',
    '  background: var(--vt-accent-grad) !important;',
    '  color: #FFFFFF !important;',
    '  border: 1px solid rgba(255, 255, 255, 0.25) !important;',
    '  border-radius: 999px !important;',
    '  box-shadow: 0 4px 14px var(--vt-accent-glow) !important;',
    '}',
    'ytm-slim-video-information-renderer, ytm-slim-owner-renderer, ytm-comments-entry-point-header-renderer {',
    '  box-sizing: border-box !important;',
    '  width: calc(100% - 24px) !important;',
    '  background: var(--vt-card-bg) !important;',
    '  border: 1px solid var(--vt-card-border) !important;',
    '  border-radius: 20px !important;',
    '  margin: 10px auto !important;',
    '  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08) !important;',
    '}',
    'ytm-slim-video-action-bar-renderer button, .slim-video-action-bar-actions button {',
    '  background: var(--vt-chip-bg) !important;',
    '  border: 1px solid var(--vt-chip-border) !important;',
    '  border-radius: 999px !important;',
    '  color: #F8FAFC !important;',
    '}',
    '.ytp-play-progress, .ytp-swatch-background-color {',
    '  background: var(--vt-accent-grad) !important;',
    '}',
    '.ytp-scrubber-button {',
    '  background: var(--vt-accent-hi) !important;',
    '  box-shadow: 0 0 12px var(--vt-accent-glow) !important;',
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

  // Replace stock YouTube topbar wordmark with bespoke VeloTube prism emblem
  // while preserving the real anchor/button click navigation underneath.
  function buildVeloBrandNode() {
    var wrap = document.createElement('span');
    wrap.className = 'vt-brand-wrap';
    wrap.setAttribute('aria-hidden', 'true');

    var badge = document.createElement('span');
    badge.className = 'vt-brand-badge';
    badge.innerHTML =
      '<svg width="15" height="15" viewBox="0 0 24 24" fill="none">' +
      '<path d="M7 5.5L19.5 12L7 18.5V5.5Z" fill="#FFFFFF" stroke="#FFFFFF" stroke-width="1.6" stroke-linejoin="round"/>' +
      '</svg>';

    var text = document.createElement('span');
    text.className = 'vt-brand-text';
    text.appendChild(document.createTextNode('Velo'));

    var accent = document.createElement('span');
    accent.className = 'vt-brand-accent';
    accent.textContent = 'Tube';
    text.appendChild(accent);

    wrap.appendChild(badge);
    wrap.appendChild(text);
    return wrap;
  }

  function decorateTopbarBranding(topbar) {
    var hosts = topbar.querySelectorAll('ytm-home-logo, a#home-icon, button#home-icon, .mobile-topbar-header-endpoint[href="/"]');
    var target = null;
    for (var i = 0; i < hosts.length; i++) {
      var candidate = hosts[i];
      // Prefer the clickable link/button inside ytm-home-logo if present
      if (candidate.tagName === 'YTM-HOME-LOGO') {
        target = candidate.querySelector('a, button') || candidate;
        break;
      }
      if (!target) target = candidate;
    }
    if (!target) return;

    var existing = target.querySelector('.vt-brand-wrap');
    if (currentGlassEnabled && location.pathname.indexOf('/shorts') !== 0) {
      target.classList.add('vt-logo-host');
      if (!existing) {
        target.appendChild(buildVeloBrandNode());
      }
    } else {
      target.classList.remove('vt-logo-host');
      if (existing) existing.remove();
    }
  }

  function cleanTopbar() {
    var topbar = document.querySelector('ytm-mobile-topbar-renderer');
    if (!topbar) return;
    attachTopbarObserver(topbar);
    decorateTopbarBranding(topbar);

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
      cleanTopbar();
    });
    topbarObserver.observe(topbar, { childList: true, subtree: true });
  }

  // Instant SPA tab switcher (zero page reload)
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

    var liveTab = findLivePivotTab(tabKey);
    if (liveTab) {
      liveTab.click();
      return true;
    }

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

  window.__velotubeApplyVisuals = function (glassTheme, hideShorts, hideBanners, cosmeticCss, themePreset) {
    currentGlassEnabled = !!glassTheme;
    hideBannersEnabled = !!hideBanners;
    if (themePreset && THEME_PRESETS[themePreset]) {
      currentThemePreset = themePreset;
    }

    syncPageClasses();
    upsertStyle(BASE_STYLE_ID, BASE_LAYOUT_CSS);
    upsertStyle(THEME_VARS_ID, THEME_PRESETS[currentThemePreset] || THEME_PRESETS.aurora);

    var parts = [];
    if (currentGlassEnabled) parts.push(GLASS_CINEMATIC_CSS);
    if (hideShorts) parts.push(HIDE_SHORTS_CSS);
    if (hideBanners) parts.push(HIDE_BANNERS_CSS);
    upsertStyle(STYLE_ID, parts.join('\n'));
    upsertStyle(COSMETIC_STYLE_ID, cosmeticCss || '');

    cleanTopbar();
  };

  window.__velotubeResetViewport = function () {
    syncPageClasses();
    ['html', 'body', '#app', 'ytm-app', 'ytm-browse', 'ytm-watch', '.page-container'].forEach(function (sel) {
      var el = document.querySelector(sel);
      if (el && el.style) {
        el.style.removeProperty('padding-left');
        el.style.removeProperty('margin-left');
      }
    });
    window.dispatchEvent(new Event('resize'));
    cleanTopbar();
  };

  function onRouteChanged() {
    syncPageClasses();
    cleanTopbar();
  }
  window.addEventListener('state-navigateend', onRouteChanged);
  window.addEventListener('yt-navigate-finish', onRouteChanged);
  window.addEventListener('popstate', onRouteChanged);

  // Apply base layout & default theme vars early to eliminate any white/stock flash
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      syncPageClasses();
      upsertStyle(BASE_STYLE_ID, BASE_LAYOUT_CSS);
      upsertStyle(THEME_VARS_ID, THEME_PRESETS[currentThemePreset] || THEME_PRESETS.aurora);
      cleanTopbar();
    }, { once: true });
  } else {
    syncPageClasses();
    upsertStyle(BASE_STYLE_ID, BASE_LAYOUT_CSS);
    upsertStyle(THEME_VARS_ID, THEME_PRESETS[currentThemePreset] || THEME_PRESETS.aurora);
    cleanTopbar();
  }
})();

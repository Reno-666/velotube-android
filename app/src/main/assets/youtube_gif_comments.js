(function () {
  if (window.__velotubeGifCommentsInit) return;
  window.__velotubeGifCommentsInit = true;

  var API_RE = /\/youtubei\/v1\/(browse|next)(\?|$)/;
  var MARK_RE = /\[vtgif:([\w-]+)\]/;
  var origFetch = window.fetch;
  if (typeof origFetch !== 'function') return;

  // externalImageId -> { state: 'pending' }
  //                  | { state: 'ok', url, width, height, batch, refreshed }
  //                  | { state: 'failed', error, batch }
  var gifs = new Map();
  var NORMAL_MAX_HEIGHT = 210;

  function walk(node, fn) {
    if (Array.isArray(node)) {
      for (var i = 0; i < node.length; i++) walk(node[i], fn);
    } else if (node && typeof node === 'object') {
      fn(node);
      var keys = Object.keys(node);
      for (var k = 0; k < keys.length; k++) walk(node[keys[k]], fn);
    }
  }

  function captureRequest(input, init) {
    try {
      if (input instanceof Request) {
        var copy = input.clone();
        return {
          headers: new Headers(copy.headers),
          read: function () { return copy.arrayBuffer(); }
        };
      }
      var body = init && init.body;
      if (body == null || (typeof ReadableStream !== 'undefined' && body instanceof ReadableStream)) {
        return null;
      }
      return {
        headers: new Headers((init && init.headers) || {}),
        read: function () { return new Response(body).arrayBuffer(); }
      };
    } catch (_) {
      return null;
    }
  }

  async function readCaptured(cap) {
    var buf = await cap.read();
    if ((cap.headers.get('content-encoding') || '').toLowerCase() !== 'gzip') {
      return new TextDecoder().decode(buf);
    }
    if (typeof DecompressionStream !== 'function') {
      throw new Error('gzip unsupported');
    }
    var stream = new Blob([buf]).stream().pipeThrough(new DecompressionStream('gzip'));
    return new Response(stream).text();
  }

  function imageInfo(att) {
    var sources = (att.image && att.image.sources) || [];
    if (!sources.length) return null;
    var best = sources[0];
    for (var i = 1; i < sources.length; i++) {
      if ((sources[i].width || 0) > (best.width || 0)) best = sources[i];
    }
    if (!best || !best.url) return null;
    return {
      url: best.url,
      width: att.width || best.width || 0,
      height: att.height || best.height || 0
    };
  }

  // ---------------------------------------------------------------------------
  // Protobuf continuation rewriter: swaps ..._mweb_... -> ..._web_... and
  // recalculates enclosing varint lengths so YouTube returns desktop GIF URLs.
  // ---------------------------------------------------------------------------
  function readVarint(buf, pos) {
    var v = 0;
    var mul = 1;
    var b;
    do {
      if (pos >= buf.length) throw new Error('eof');
      b = buf[pos++];
      v += (b & 0x7f) * mul;
      mul *= 128;
    } while (b & 0x80);
    return [v, pos];
  }

  function writeVarint(v) {
    var out = [];
    while (v > 127) {
      out.push((v & 0x7f) | 0x80);
      v = Math.floor(v / 128);
    }
    out.push(v);
    return out;
  }

  function bytesToBase64(bytes) {
    var chars = new Array(bytes.length);
    for (var i = 0; i < bytes.length; i++) {
      chars[i] = String.fromCharCode(bytes[i]);
    }
    return btoa(chars.join(''));
  }

  function rewriteProtobufMweb(buf) {
    var pos = 0;
    var chunks = [];
    var changed = false;

    while (pos < buf.length) {
      var tagStart = pos;
      var tv = readVarint(buf, pos);
      var tag = tv[0];
      pos = tv[1];
      var wireType = tag & 7;
      var tagBytes = buf.slice(tagStart, pos);

      if (wireType === 0) {
        var valStart = pos;
        var vv = readVarint(buf, pos);
        pos = vv[1];
        chunks.push(tagBytes, buf.slice(valStart, pos));
      } else if (wireType === 1) {
        if (pos + 8 > buf.length) throw new Error('bad 64');
        chunks.push(tagBytes, buf.slice(pos, pos + 8));
        pos += 8;
      } else if (wireType === 2) {
        var lv = readVarint(buf, pos);
        var len = lv[0];
        pos = lv[1];
        if (len < 0 || pos + len > buf.length) throw new Error('bad len');
        var sub = buf.slice(pos, pos + len);
        pos += len;

        var replaced = null;
        try {
          var nested = rewriteProtobufMweb(sub);
          if (nested.changed) replaced = nested.bytes;
        } catch (_) {
          // Leaf string/bytes field rather than nested message
        }

        if (!replaced) {
          var text = new TextDecoder().decode(sub);
          if (text.indexOf('_mweb_') !== -1) {
            replaced = new TextEncoder().encode(text.replace(/_mweb_/g, '_web_'));
          }
        }

        if (replaced) {
          changed = true;
          chunks.push(tagBytes, new Uint8Array(writeVarint(replaced.length)), replaced);
        } else {
          chunks.push(tagBytes, new Uint8Array(writeVarint(sub.length)), sub);
        }
      } else if (wireType === 5) {
        if (pos + 4 > buf.length) throw new Error('bad 32');
        chunks.push(tagBytes, buf.slice(pos, pos + 4));
        pos += 4;
      } else {
        throw new Error('unsupported wire ' + wireType);
      }
    }

    if (!changed) return { changed: false, bytes: buf };

    var total = 0;
    for (var i = 0; i < chunks.length; i++) total += chunks[i].length;
    var merged = new Uint8Array(total);
    var offset = 0;
    for (var j = 0; j < chunks.length; j++) {
      merged.set(chunks[j], offset);
      offset += chunks[j].length;
    }
    return { changed: true, bytes: merged };
  }

  function desktopToken(tok) {
    try {
      var raw = decodeURIComponent(tok);
      var urlSafe = !/[+/]/.test(raw);
      var stdB64 = raw.replace(/-/g, '+').replace(/_/g, '/');
      while (stdB64.length % 4 !== 0) stdB64 += '=';
      var bin = atob(stdB64);
      var bytes = new Uint8Array(bin.length);
      for (var i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);

      var rewritten = rewriteProtobufMweb(bytes);
      if (!rewritten.changed) return null;

      var b64 = bytesToBase64(rewritten.bytes);
      if (urlSafe) b64 = b64.replace(/\+/g, '-').replace(/\//g, '_');
      if (raw.indexOf('=') === -1) b64 = b64.replace(/=+$/, '');
      return tok.indexOf('%') !== -1 ? encodeURIComponent(b64) : b64;
    } catch (_) {
      return null;
    }
  }

  // ---------------------------------------------------------------------------
  // Fetch desktop comment batch only when GIF placeholders are actually present
  // ---------------------------------------------------------------------------
  async function desktopRequest(batch) {
    if (batch.text == null) {
      if (!batch.cap) throw new Error('missing request body');
      batch.text = await readCaptured(batch.cap);
    }
    var body = JSON.parse(batch.text);
    if (!body.context || !body.context.client) throw new Error('no client context');
    body.context.client.clientName = 'WEB';

    if (typeof body.continuation === 'string') {
      var rewrittenTok = desktopToken(body.continuation);
      if (rewrittenTok) body.continuation = rewrittenTok;
    }

    var headers = new Headers(batch.cap.headers);
    headers.delete('content-encoding');
    headers.delete('content-length');
    return origFetch.call(window, batch.url, {
      method: 'POST',
      headers: headers,
      body: JSON.stringify(body)
    });
  }

  async function fetchDesktop(batch) {
    for (var attempt = 1; ; attempt++) {
      try {
        var res = await desktopRequest(batch);
        if (res.ok || res.status < 500 || attempt === 2) return res;
      } catch (e) {
        if (attempt === 2) throw e;
      }
      await new Promise(function (r) { setTimeout(r, 1200); });
    }
  }

  async function resolveBatch(batch, refreshed) {
    var todo = batch.ids.filter(function (id) {
      var s = gifs.get(id);
      return !s || s.state === 'failed';
    });
    if (!todo.length) return;

    var wanted = new Set(todo);
    for (var i = 0; i < todo.length; i++) {
      gifs.set(todo[i], { state: 'pending' });
      refreshDom(todo[i]);
    }

    var errMsg = 'not in desktop reply';
    try {
      var res = await fetchDesktop(batch);
      if (!res.ok) throw new Error('HTTP ' + res.status);
      var desktopJson = await res.json();
      walk(desktopJson, function (o) {
        if (typeof o.externalImageId !== 'string' || !wanted.has(o.externalImageId)) return;
        var info = imageInfo(o);
        if (info) {
          gifs.set(o.externalImageId, {
            state: 'ok',
            url: info.url,
            width: info.width,
            height: info.height,
            batch: batch,
            refreshed: !!refreshed
          });
        }
      });
    } catch (e) {
      errMsg = e && e.message ? e.message : 'network error';
    }

    for (var j = 0; j < todo.length; j++) {
      var id = todo[j];
      var cur = gifs.get(id);
      if (!cur || cur.state !== 'ok') {
        gifs.set(id, { state: 'failed', error: errMsg, batch: batch });
      }
      refreshDom(id);
    }
  }

  // ---------------------------------------------------------------------------
  // Intercept /youtubei/v1/(browse|next) responses containing unsupported GIFs
  // ---------------------------------------------------------------------------
  function markPlaceholders(json) {
    var ids = [];
    walk(json, function (o) {
      if (typeof o.externalImageId === 'string' && typeof o.unsupportedText === 'string') {
        ids.push(o.externalImageId);
        o.unsupportedText = '[vtgif:' + o.externalImageId + ']';
      }
    });
    return ids;
  }

  window.fetch = async function (input, init) {
    var url = '';
    try {
      url = input instanceof Request ? input.url : String(input);
    } catch (_) {}

    if (!API_RE.test(url)) {
      return origFetch.apply(this, arguments);
    }

    var cap = captureRequest(input, init);
    var res = await origFetch.apply(this, arguments);
    if (!res || !res.ok) return res;

    try {
      var ct = res.headers ? (res.headers.get('content-type') || '') : '';
      if (ct && ct.indexOf('json') === -1) return res;

      var text = await res.clone().text();
      if (text.indexOf('externalImageId') === -1) return res;

      var json = JSON.parse(text);
      var ids = markPlaceholders(json);
      if (!ids.length) return res;

      ensureObserver();
      var batch = { url: url, ids: ids, cap: cap, text: null };
      resolveBatch(batch, false);

      return new Response(JSON.stringify(json), {
        status: res.status,
        statusText: res.statusText,
        headers: res.headers
      });
    } catch (_) {
      return res;
    }
  };

  // ---------------------------------------------------------------------------
  // Render animated GIFs cleanly in comments (tap to enlarge / shrink in-place)
  // ---------------------------------------------------------------------------
  function applySize(el, info) {
    var known = Boolean(info && info.width && info.height);
    var big = known && el.dataset.big === '1';
    var w = Math.round(NORMAL_MAX_HEIGHT * 0.85);
    if (big) {
      w = Math.round(info.width * 2);
    } else if (known) {
      w = Math.round(info.width * Math.min(1, NORMAL_MAX_HEIGHT / info.height));
    }
    el.style.width = w + 'px';
    el.style.maxHeight = big ? '76vh' : '';
    el.style.aspectRatio = known ? info.width + ' / ' + info.height : '1';
  }

  function renderGifNode(el, id) {
    var s = gifs.get(id) || { state: 'pending' };
    var key = s.state + '|' + (s.url || '');
    if (el.dataset.shown === key) return;
    el.dataset.shown = key;

    el.textContent = '';
    el.onclick = null;
    el.removeAttribute('role');
    el.removeAttribute('aria-label');

    if (s.state === 'failed') {
      el.className = 'vt-gif-retry';
      el.removeAttribute('style');
      el.textContent = 'Không tải được ảnh GIF • Chạm để thử lại';
      if (s.batch) {
        el.setAttribute('role', 'button');
        el.setAttribute('aria-label', 'Thử tải lại ảnh GIF');
        el.onclick = function (e) {
          e.preventDefault();
          e.stopPropagation();
          resolveBatch(s.batch, false);
        };
      }
      return;
    }

    el.className = s.state === 'ok' ? 'vt-gif-box vt-gif-ready' : 'vt-gif-box vt-gif-loading';
    el.removeAttribute('style');
    applySize(el, s.state === 'ok' ? s : null);

    if (s.state === 'pending') {
      var badge = document.createElement('span');
      badge.className = 'vt-gif-loading-label';
      badge.textContent = 'Đang tải GIF...';
      el.appendChild(badge);
      return;
    }

    var img = document.createElement('img');
    img.className = 'vt-gif-img';
    img.alt = 'Ảnh GIF';
    img.loading = 'lazy';
    img.decoding = 'async';
    img.onload = function () {
      el.classList.add('vt-gif-loaded');
    };
    img.onerror = function () {
      var cur = gifs.get(id);
      if (!cur || cur.url !== s.url) return;
      gifs.set(id, { state: 'failed', error: 'image load failed', batch: s.batch });
      if (s.refreshed) {
        refreshDom(id);
      } else {
        resolveBatch(s.batch, true);
      }
    };
    img.src = s.url;
    el.appendChild(img);

    el.setAttribute('role', 'button');
    el.setAttribute('aria-label', 'Phóng to ảnh GIF');
    el.onclick = function (e) {
      e.preventDefault();
      e.stopPropagation();
      el.dataset.big = el.dataset.big === '1' ? '' : '1';
      applySize(el, s);
      el.setAttribute('aria-label', el.dataset.big === '1' ? 'Thu nhỏ ảnh GIF' : 'Phóng to ảnh GIF');
    };
  }

  function refreshDom(id) {
    var escaped = typeof CSS !== 'undefined' && CSS.escape ? CSS.escape(id) : id.replace(/"/g, '\\"');
    var nodes = document.querySelectorAll('[data-vtgif="' + escaped + '"]');
    for (var i = 0; i < nodes.length; i++) {
      renderGifNode(nodes[i], id);
    }
  }

  function handleTextNode(textNode) {
    if (!textNode || !textNode.nodeValue) return;
    var match = textNode.nodeValue.match(MARK_RE);
    if (!match || !textNode.parentNode) return;
    var id = match[1];
    textNode.nodeValue = '';
    var el = textNode.nextSibling;
    if (!(el && el.dataset && el.dataset.vtgif === id)) {
      el = document.createElement('span');
      el.dataset.vtgif = id;
      textNode.after(el);
    }
    renderGifNode(el, id);
  }

  function scanNode(node) {
    if (!node) return;
    if (node.nodeType === 3) {
      handleTextNode(node);
      return;
    }
    if (node.nodeType !== 1) return;
    var walker = document.createTreeWalker(node, NodeFilter.SHOW_TEXT);
    var hits = [];
    while (walker.nextNode()) {
      if (walker.currentNode.nodeValue && walker.currentNode.nodeValue.indexOf('[vtgif:') !== -1) {
        hits.push(walker.currentNode);
      }
    }
    for (var i = 0; i < hits.length; i++) handleTextNode(hits[i]);
  }

  var observer = null;
  function ensureObserver() {
    if (observer || !document.documentElement) return;
    observer = new MutationObserver(function (mutations) {
      for (var i = 0; i < mutations.length; i++) {
        var m = mutations[i];
        if (m.type === 'characterData') {
          scanNode(m.target);
        } else if (m.addedNodes && m.addedNodes.length) {
          for (var j = 0; j < m.addedNodes.length; j++) {
            scanNode(m.addedNodes[j]);
          }
        }
      }
    });
    observer.observe(document.documentElement, {
      childList: true,
      subtree: true,
      characterData: true
    });
    scanNode(document.documentElement);
  }
})();

package com.velotube.app

import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

/**
 * Lightweight ABP / AdGuard / uBlock Origin filter engine for Android WebView.
 * Pure JVM (no Android framework types) so it runs lock-free on WebView IO threads
 * and is directly unit-testable.
 */
class AdblockEngine {

    data class UrlPatternRule(
        val hostSuffix: String?,
        val requiredFragments: List<String>
    )

    data class Snapshot(
        val blockedHosts: Set<String> = emptySet(),
        val allowedHosts: Set<String> = emptySet(),
        val urlRules: List<UrlPatternRule> = emptyList(),
        val cosmeticSelectors: List<String> = emptyList()
    ) {
        val totalRuleCount: Int
            get() = blockedHosts.size + urlRules.size + cosmeticSelectors.size

        val cosmeticCss: String by lazy {
            if (cosmeticSelectors.isEmpty()) ""
            else cosmeticSelectors.joinToString(",\n") + " { display: none !important; visibility: hidden !important; }"
        }
    }

    private val snapshotRef = AtomicReference(Snapshot())

    val currentSnapshot: Snapshot
        get() = snapshotRef.get()

    fun loadFromStreams(streams: List<InputStream>): Snapshot {
        val blockedHosts = HashSet<String>(8192)
        val allowedHosts = HashSet<String>(256)
        val urlRules = ArrayList<UrlPatternRule>(256)
        val urlRuleDedup = HashSet<String>(256)
        val cosmeticSelectors = LinkedHashSet<String>(256)

        for (stream in streams) {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                parseLines(
                    lines = reader.lineSequence(),
                    blockedHosts = blockedHosts,
                    allowedHosts = allowedHosts,
                    urlRules = urlRules,
                    urlRuleDedup = urlRuleDedup,
                    cosmeticSelectors = cosmeticSelectors
                )
            }
        }

        val snapshot = Snapshot(
            blockedHosts = blockedHosts,
            allowedHosts = allowedHosts,
            urlRules = urlRules,
            cosmeticSelectors = cosmeticSelectors.toList()
        )
        snapshotRef.set(snapshot)
        return snapshot
    }

    fun loadFromStrings(vararg rawLists: String): Snapshot {
        val streams = rawLists.map { it.byteInputStream(Charsets.UTF_8) }
        return loadFromStreams(streams)
    }

    /**
     * Downloads fresh filter lists for [source], caches filtered lines to [cacheFile]
     * to keep disk/memory footprint tiny, and atomically swaps the live snapshot.
     */
    fun refreshFromNetwork(
        source: FilterSource,
        builtinStreamProvider: () -> InputStream,
        cacheFile: File
    ): Result<Snapshot> = runCatching {
        val keptLines = ArrayList<String>(4096)
        var fetchedAny = false

        for (listUrl in source.urls) {
            val conn = (URL(listUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "VeloTube/1.0")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode} from $listUrl")
                }
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    reader.lineSequence().forEach { line ->
                        if (isRelevantFilterLine(line)) {
                            keptLines.add(line)
                        }
                    }
                }
                fetchedAny = true
            } finally {
                conn.disconnect()
            }
        }

        check(fetchedAny && keptLines.isNotEmpty()) { "No valid filter rules downloaded" }

        cacheFile.parentFile?.mkdirs()
        val tmpFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
        tmpFile.bufferedWriter(Charsets.UTF_8).use { writer ->
            for (line in keptLines) {
                writer.write(line)
                writer.newLine()
            }
        }
        tmpFile.renameTo(cacheFile)

        // Always layer built-in YouTube baseline + downloaded rules
        loadFromStreams(listOf(builtinStreamProvider(), cacheFile.inputStream()))
    }

    fun shouldBlock(urlString: String): Boolean {
        val snapshot = snapshotRef.get()
        if (snapshot.totalRuleCount == 0) return false

        val host = extractHostFast(urlString) ?: return false
        if (host.isEmpty()) return false

        // Fast-path: never block Google Sign-In, thumbnails, fonts, or static core scripts
        if (matchesHostSet(host, PROTECTED_HOSTS)) return false
        if (matchesHostSet(host, snapshot.allowedHosts)) return false

        // Never domain-block YouTube core domains wholesale; only match specific ad paths below
        val isCoreYoutubeHost = matchesHostSet(host, CORE_YOUTUBE_HOSTS)
        if (!isCoreYoutubeHost && matchesHostSet(host, snapshot.blockedHosts)) {
            return true
        }

        // Fast-path: skip scanning URL path rules when host isn't YouTube/Google ad infra
        if (!isCoreYoutubeHost &&
            !hostMatchesSuffix(host, "doubleclick.net") &&
            !hostMatchesSuffix(host, "googlesyndication.com") &&
            !hostMatchesSuffix(host, "googleadservices.com")
        ) {
            return false
        }

        val fullLower = urlString.lowercase(Locale.ROOT)
        for (rule in snapshot.urlRules) {
            if (rule.hostSuffix != null && !hostMatchesSuffix(host, rule.hostSuffix)) {
                continue
            }
            if (rule.requiredFragments.all { fullLower.contains(it) }) {
                return true
            }
        }
        return false
    }

    private fun parseLines(
        lines: Sequence<String>,
        blockedHosts: MutableSet<String>,
        allowedHosts: MutableSet<String>,
        urlRules: MutableList<UrlPatternRule>,
        urlRuleDedup: MutableSet<String>,
        cosmeticSelectors: MutableSet<String>
    ) {
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith('!') || line.startsWith("[Adblock")) continue

            // 1. Cosmetic rules (##) scoped to YouTube
            val cosmeticIdx = line.indexOf("##")
            if (cosmeticIdx >= 0) {
                parseCosmeticRule(line, cosmeticIdx, cosmeticSelectors)
                continue
            }
            if (line.contains("#@#") || line.contains("#?#") || line.contains("#$#")) continue

            // 2. Exception rules (@@)
            val isException = line.startsWith("@@")
            val body = if (isException) line.substring(2) else line

            // 3. Split rule pattern and $options
            val dollarIdx = body.indexOf('$')
            val pattern = if (dollarIdx >= 0) body.substring(0, dollarIdx) else body
            val options = if (dollarIdx >= 0) body.substring(dollarIdx + 1) else ""

            if (options.isNotEmpty() && !optionsApplyToYoutube(options)) continue
            if (pattern.length < 4 || pattern.startsWith('/')) continue

            if (isException) {
                extractPureDomain(pattern)?.let { allowedHosts.add(it) }
                continue
            }

            // 4. Pure domain block: ||ad.example.com^
            val pureDomain = extractPureDomain(pattern)
            if (pureDomain != null) {
                if (!matchesHostSet(pureDomain, PROTECTED_HOSTS) &&
                    !matchesHostSet(pureDomain, CORE_YOUTUBE_HOSTS)
                ) {
                    blockedHosts.add(pureDomain)
                }
                continue
            }

            // 5. Path/URL rules relevant to YouTube & Google ad endpoints
            parseUrlRule(pattern)?.let { rule ->
                val key = "${rule.hostSuffix.orEmpty()}|${rule.requiredFragments.joinToString("*")}"
                if (urlRuleDedup.add(key)) {
                    urlRules.add(rule)
                }
            }
        }
    }

    private fun parseCosmeticRule(
        line: String,
        cosmeticIdx: Int,
        cosmeticSelectors: MutableSet<String>
    ) {
        // ponytail: cap cosmetic selectors at 250 to keep injected CSS fast on mobile WebView;
        // upgrade path: split dynamic MutationObserver rules if larger lists are needed.
        if (cosmeticSelectors.size >= MAX_COSMETIC_SELECTORS) return

        val domainsPart = line.substring(0, cosmeticIdx).trim().lowercase(Locale.ROOT)
        val selector = line.substring(cosmeticIdx + 2).trim()

        // Skip uBO scriptlets (+js), procedural pseudo-classes, and empty/unsafe selectors
        if (selector.isEmpty() ||
            selector.startsWith("+js") ||
            selector.contains(":has-text(") ||
            selector.contains(":upward(") ||
            selector.contains(":style(") ||
            selector.contains(":xpath(") ||
            selector.contains(":matches-") ||
            selector.contains(":-abp-")
        ) return

        // Only collect rules explicitly targeting youtube.com / m.youtube.com
        if (domainsPart.isEmpty()) return
        val domains = domainsPart.split(',').map { it.trim() }
        val targetsYoutube = domains.any {
            it == "youtube.com" || it == "m.youtube.com"
        } && domains.none {
            it == "~youtube.com" || it == "~m.youtube.com"
        }

        if (targetsYoutube) {
            cosmeticSelectors.add(selector)
        }
    }

    private fun optionsApplyToYoutube(optionsRaw: String): Boolean {
        val parts = optionsRaw.lowercase(Locale.ROOT).split(',')
        for (part in parts) {
            // Skip uBO/AdGuard modifiers that rewrite responses rather than block them
            if (part.startsWith("replace=") ||
                part.startsWith("redirect=") ||
                part.startsWith("redirect-rule=") ||
                part.startsWith("removeparam=") ||
                part.startsWith("csp=") ||
                part == "badfilter" ||
                part == "popup" ||
                part == "document" ||
                part == "elemhide" ||
                part == "generichide"
            ) return false

            if (part.startsWith("domain=")) {
                val domainTokens = part.substring("domain=".length).split('|').filter { it.isNotEmpty() }
                val positives = domainTokens.filter { !it.startsWith('~') }
                val negatives = domainTokens.filter { it.startsWith('~') }.map { it.substring(1) }

                if (negatives.any { it == "youtube.com" || it == "m.youtube.com" }) {
                    return false
                }
                if (positives.isNotEmpty() &&
                    positives.none { it == "youtube.com" || it == "m.youtube.com" }
                ) {
                    return false
                }
            }
        }
        return true
    }

    private fun extractPureDomain(pattern: String): String? {
        if (!pattern.startsWith("||")) return null
        val trimmed = pattern.substring(2)
        val clean = when {
            trimmed.endsWith("^") -> trimmed.dropLast(1)
            !trimmed.contains('/') && !trimmed.contains('*') && !trimmed.contains('?') -> trimmed
            else -> return null
        }.lowercase(Locale.ROOT)

        if (clean.isEmpty() || clean.contains('/') || clean.contains('*') || clean.contains('^')) {
            return null
        }
        if (!clean.contains('.') || clean.any { !it.isLetterOrDigit() && it != '.' && it != '-' }) {
            return null
        }
        return clean
    }

    private fun parseUrlRule(pattern: String): UrlPatternRule? {
        if (!pattern.startsWith("||")) return null
        val withoutPrefix = pattern.substring(2).lowercase(Locale.ROOT)
        val slashIdx = withoutPrefix.indexOf('/')
        if (slashIdx <= 0) return null

        val host = withoutPrefix.substring(0, slashIdx)
        if (host.contains('*') || !host.contains('.')) return null

        // Only keep path rules scoped to YouTube / Google ad hosts to keep per-request scan O(small)
        val relevantHost = host == "youtube.com" ||
            host.endsWith(".youtube.com") ||
            host == "googlevideo.com" ||
            host.endsWith(".googlevideo.com") ||
            host.endsWith("doubleclick.net") ||
            host.endsWith("googlesyndication.com") ||
            host.endsWith("googleadservices.com")
        if (!relevantHost) return null

        val pathPart = withoutPrefix.substring(slashIdx).replace("^", "")
        val fragments = pathPart.split('*').filter { it.length >= 2 }
        if (fragments.isEmpty()) return null

        // Guard against overly broad rules that would break normal watch/video playback
        if (fragments.size == 1 && fragments[0] in DANGEROUS_BROAD_FRAGMENTS) return null

        return UrlPatternRule(hostSuffix = host, requiredFragments = fragments)
    }

    private fun isRelevantFilterLine(rawLine: String): Boolean {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith('!') || line.startsWith("[Adblock")) return false
        if (line.startsWith("||") && !line.contains('/')) return true
        if (line.startsWith("@@||") && !line.contains('/')) return true
        val lower = line.lowercase(Locale.ROOT)
        return lower.contains("youtube.com") ||
            lower.contains("googlevideo.com") ||
            lower.contains("doubleclick.net") ||
            lower.contains("googlesyndication.com") ||
            lower.contains("googleadservices.com")
    }

    private fun extractHostFast(urlString: String): String? {
        val schemeIdx = urlString.indexOf("://")
        if (schemeIdx < 0) return null
        val start = schemeIdx + 3
        if (start >= urlString.length) return null
        var end = start
        while (end < urlString.length) {
            val c = urlString[end]
            if (c == '/' || c == '?' || c == '#' || c == ':') break
            end++
        }
        if (end <= start) return null
        return urlString.substring(start, end).lowercase(Locale.ROOT)
    }

    companion object {
        private const val MAX_COSMETIC_SELECTORS = 250

        private val PROTECTED_HOSTS = setOf(
            "accounts.google.com",
            "accounts.youtube.com",
            "myaccount.google.com",
            "apis.google.com",
            "ssl.gstatic.com",
            "www.gstatic.com",
            "fonts.googleapis.com",
            "fonts.gstatic.com",
            "i.ytimg.com",
            "i9.ytimg.com",
            "s.ytimg.com",
            "yt3.ggpht.com",
            "yt4.ggpht.com",
            "yt3.googleusercontent.com",
            "lh3.googleusercontent.com",
            "lh4.googleusercontent.com",
            "lh5.googleusercontent.com",
            "lh6.googleusercontent.com",
            "media.tenor.com",
            "c.tenor.com",
            "tenor.googleapis.com",
            "media.giphy.com",
            "giphy.com"
        )

        private val CORE_YOUTUBE_HOSTS = setOf(
            "youtube.com",
            "m.youtube.com",
            "www.youtube.com",
            "music.youtube.com",
            "youtu.be",
            "googlevideo.com"
        )

        private val DANGEROUS_BROAD_FRAGMENTS = setOf(
            "/watch", "/watch?", "/youtubei/v1/player", "/youtubei/v1/next",
            "/youtubei/v1/browse", "/youtubei/v1/get_watch", "/videoplayback"
        )

        internal fun matchesHostSet(host: String, set: Set<String>): Boolean {
            if (set.isEmpty()) return false
            var current = host
            while (true) {
                if (set.contains(current)) return true
                val dot = current.indexOf('.')
                if (dot < 0 || dot == current.length - 1) return false
                current = current.substring(dot + 1)
            }
        }

        internal fun hostMatchesSuffix(host: String, suffix: String): Boolean {
            return host == suffix || host.endsWith(".$suffix")
        }
    }
}

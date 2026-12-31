package com.velotube.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdblockEngineTest {

    private val sampleRules = """
        ! Sample uBlock Origin + AdGuard rules
        ||doubleclick.net^
        ||googlesyndication.com^
        ||adservice.google.com^
        @@||allowed-analytics.doubleclick.net^
        ||youtube.com/pagead/
        ||youtube.com/api/stats/ads
        ||googlevideo.com/initplayback?*oad=
        ||youtube.com/get_video${'$'}media,redirect=noopmp4-1s,domain=games2rule.com
        ||youtube.com/youtubei/v1/player?${'$'}xhr,1p,replace=/"adPlacements"/"no_ads"/
        m.youtube.com##ytm-promoted-sparkles-web-renderer
        youtube.com##ad-slot-renderer
        m.youtube.com##+js(set, ytInitialPlayerResponse.adPlacements, undefined)
        other-site.com##.unrelated-banner
    """.trimIndent()

    @Test
    fun blocksAdDomainsAndSubdomains() {
        val engine = AdblockEngine()
        engine.loadFromStrings(sampleRules)

        assertTrue(engine.shouldBlock("https://doubleclick.net/pixel"))
        assertTrue(engine.shouldBlock("https://googleads.g.doubleclick.net/pagead/id"))
        assertTrue(engine.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(engine.shouldBlock("https://adservice.google.com/adsid/integrator.js"))
    }

    @Test
    fun respectsExceptionRulesAndProtectsGoogleLogin() {
        val engine = AdblockEngine()
        engine.loadFromStrings(
            sampleRules,
            "||accounts.google.com^",
            "||i.ytimg.com^",
            "||m.youtube.com^"
        )

        assertFalse(engine.shouldBlock("https://allowed-analytics.doubleclick.net/ping"))
        assertFalse(engine.shouldBlock("https://accounts.google.com/v3/signin/identifier"))
        assertFalse(engine.shouldBlock("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"))
        assertFalse(engine.shouldBlock("https://m.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun blocksYoutubeAdEndpointsWithoutBreakingPlayback() {
        val engine = AdblockEngine()
        engine.loadFromStrings(sampleRules)

        assertTrue(engine.shouldBlock("https://m.youtube.com/pagead/adview?ai=123"))
        assertTrue(engine.shouldBlock("https://www.youtube.com/api/stats/ads?ver=2"))
        assertTrue(engine.shouldBlock("https://rr1---sn.googlevideo.com/initplayback?source=youtube&oad=1"))

        // Normal player/video endpoints and replace=/foreign-domain rules must NOT be network-blocked
        assertFalse(engine.shouldBlock("https://m.youtube.com/youtubei/v1/player?prettyPrint=false"))
        assertFalse(engine.shouldBlock("https://www.youtube.com/get_video?video_id=abc"))
        assertFalse(engine.shouldBlock("https://rr1---sn.googlevideo.com/videoplayback?id=abc"))
    }

    @Test
    fun extractsOnlyValidYoutubeCosmeticCssSelectors() {
        val engine = AdblockEngine()
        val snap = engine.loadFromStrings(sampleRules)

        assertTrue(snap.cosmeticSelectors.contains("ytm-promoted-sparkles-web-renderer"))
        assertTrue(snap.cosmeticSelectors.contains("ad-slot-renderer"))
        assertFalse(snap.cosmeticSelectors.any { it.startsWith("+js") })
        assertFalse(snap.cosmeticSelectors.contains(".unrelated-banner"))
        assertTrue(snap.cosmeticCss.contains("display: none !important"))
    }

    @Test
    fun protectsCommentGifCdnHosts() {
        val engine = AdblockEngine()
        engine.loadFromStrings(
            sampleRules,
            "||media.tenor.com^",
            "||tenor.googleapis.com^",
            "||media.giphy.com^",
            "||yt4.ggpht.com^"
        )

        assertFalse(engine.shouldBlock("https://media.tenor.com/abc123/reaction.gif"))
        assertFalse(engine.shouldBlock("https://c.tenor.com/xyz/funny.webp"))
        assertFalse(engine.shouldBlock("https://tenor.googleapis.com/v2/posts"))
        assertFalse(engine.shouldBlock("https://media.giphy.com/media/123/giphy.gif"))
        assertFalse(engine.shouldBlock("https://yt4.ggpht.com/gif-proxy/item"))
    }
}

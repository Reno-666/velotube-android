package com.velotube.app

import android.content.Context

enum class FilterSource(
    val label: String,
    val subtitle: String,
    val urls: List<String>
) {
    COMBINED(
        label = "uBlock + AdGuard",
        subtitle = "Best YouTube & mobile coverage",
        urls = listOf(
            "https://ublockorigin.github.io/uAssets/filters/filters.txt",
            "https://filters.adtidy.org/extension/ublock/filters/11.txt",
            "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt"
        )
    ),
    UBLOCK(
        label = "uBlock Origin",
        subtitle = "uAssets official filter list",
        urls = listOf(
            "https://ublockorigin.github.io/uAssets/filters/filters.txt"
        )
    ),
    ADGUARD(
        label = "AdGuard",
        subtitle = "AdGuard Mobile + DNS filters",
        urls = listOf(
            "https://filters.adtidy.org/extension/ublock/filters/11.txt",
            "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt"
        )
    )
}

data class VeloSettings(
    val adBlockEnabled: Boolean = true,
    val filterSource: FilterSource = FilterSource.COMBINED,
    val cinematicGlassTheme: Boolean = true,
    val hideShorts: Boolean = true,
    val hideBanners: Boolean = true,
    val backgroundPlay: Boolean = true,
    val autoPipOnLeave: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val lastFilterUpdateMs: Long = 0L
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("velotube_prefs", Context.MODE_PRIVATE)

    fun load(): VeloSettings {
        val sourceName = prefs.getString("filter_source", FilterSource.COMBINED.name)
        val source = FilterSource.entries.firstOrNull { it.name == sourceName } ?: FilterSource.COMBINED
        return VeloSettings(
            adBlockEnabled = prefs.getBoolean("ad_block", true),
            filterSource = source,
            cinematicGlassTheme = prefs.getBoolean("cinematic_glass", true),
            hideShorts = prefs.getBoolean("hide_shorts", true),
            hideBanners = prefs.getBoolean("hide_banners", true),
            backgroundPlay = prefs.getBoolean("bg_play", true),
            autoPipOnLeave = prefs.getBoolean("auto_pip", false),
            playbackSpeed = prefs.getFloat("speed", 1.0f).coerceIn(0.25f, 3.0f),
            lastFilterUpdateMs = prefs.getLong("last_filter_update", 0L)
        )
    }

    fun save(settings: VeloSettings) {
        prefs.edit()
            .putBoolean("ad_block", settings.adBlockEnabled)
            .putString("filter_source", settings.filterSource.name)
            .putBoolean("cinematic_glass", settings.cinematicGlassTheme)
            .putBoolean("hide_shorts", settings.hideShorts)
            .putBoolean("hide_banners", settings.hideBanners)
            .putBoolean("bg_play", settings.backgroundPlay)
            .putBoolean("auto_pip", settings.autoPipOnLeave)
            .putFloat("speed", settings.playbackSpeed)
            .putLong("last_filter_update", settings.lastFilterUpdateMs)
            .apply()
    }
}

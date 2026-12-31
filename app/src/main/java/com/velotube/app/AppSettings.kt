package com.velotube.app

import android.content.Context

enum class FilterSource(
    val label: String,
    val subtitle: String,
    val urls: List<String>
) {
    COMBINED(
        label = "uBlock + AdGuard",
        subtitle = "Độ phủ quảng cáo YouTube & di động tốt nhất",
        urls = listOf(
            "https://ublockorigin.github.io/uAssets/filters/filters.txt",
            "https://filters.adtidy.org/extension/ublock/filters/11.txt",
            "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt"
        )
    ),
    UBLOCK(
        label = "uBlock Origin",
        subtitle = "Danh sách luật chính thức từ uAssets",
        urls = listOf(
            "https://ublockorigin.github.io/uAssets/filters/filters.txt"
        )
    ),
    ADGUARD(
        label = "AdGuard",
        subtitle = "Bộ lọc AdGuard Mobile + DNS",
        urls = listOf(
            "https://filters.adtidy.org/extension/ublock/filters/11.txt",
            "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt"
        )
    )
}

enum class VeloThemePreset(val label: String, val jsValue: String) {
    AURORA("Aurora Tím Hồng", "aurora"),
    CRIMSON("Crimson OLED", "crimson"),
    OCEAN("Ocean Cyan", "ocean")
}

enum class VideoQuality(val label: String, val jsValue: String) {
    AUTO("Tự động", "auto"),
    BEST("Cao nhất", "best"),
    Q_1080P("1080p", "hd1080"),
    Q_720P("720p", "hd720"),
    Q_480P("480p", "large"),
    Q_360P("360p", "medium");

    fun next(): VideoQuality {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class AspectRatioMode(val label: String, val jsValue: String) {
    FIT("Vừa khung", "fit"),
    FILL("Lấp đầy", "fill"),
    STRETCH("Kéo giãn", "stretch");

    fun next(): AspectRatioMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Tắt", null),
    MIN_15("15p", 15),
    MIN_30("30p", 30),
    MIN_45("45p", 45),
    MIN_60("60p", 60),
    END_OF_VIDEO("Hết video", 0);

    fun next(): SleepTimerOption {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class VeloSettings(
    val adBlockEnabled: Boolean = true,
    val filterSource: FilterSource = FilterSource.COMBINED,
    val cinematicGlassTheme: Boolean = true,
    val themePreset: VeloThemePreset = VeloThemePreset.AURORA,
    val hideShorts: Boolean = false,
    val hideBanners: Boolean = true,
    val backgroundPlay: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val videoQuality: VideoQuality = VideoQuality.Q_1080P,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val lastFilterUpdateMs: Long = 0L
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("velotube_prefs", Context.MODE_PRIVATE)

    fun load(): VeloSettings {
        val sourceName = prefs.getString("filter_source", FilterSource.COMBINED.name)
        val source = FilterSource.entries.firstOrNull { it.name == sourceName } ?: FilterSource.COMBINED
        val presetName = prefs.getString("theme_preset", VeloThemePreset.AURORA.name)
        val preset = VeloThemePreset.entries.firstOrNull { it.name == presetName } ?: VeloThemePreset.AURORA
        val aspectName = prefs.getString("aspect_ratio", AspectRatioMode.FIT.name)
        val aspect = AspectRatioMode.entries.firstOrNull { it.name == aspectName } ?: AspectRatioMode.FIT
        val qualityName = prefs.getString("video_quality", VideoQuality.Q_1080P.name)
        val quality = VideoQuality.entries.firstOrNull { it.name == qualityName } ?: VideoQuality.Q_1080P
        return VeloSettings(
            adBlockEnabled = prefs.getBoolean("ad_block", true),
            filterSource = source,
            cinematicGlassTheme = prefs.getBoolean("cinematic_glass", true),
            themePreset = preset,
            hideShorts = prefs.getBoolean("hide_shorts_v2", false),
            hideBanners = prefs.getBoolean("hide_banners", true),
            backgroundPlay = prefs.getBoolean("bg_play", true),
            playbackSpeed = prefs.getFloat("speed", 1.0f).coerceIn(0.25f, 3.0f),
            videoQuality = quality,
            aspectRatioMode = aspect,
            lastFilterUpdateMs = prefs.getLong("last_filter_update", 0L)
        )
    }

    fun save(settings: VeloSettings) {
        prefs.edit()
            .putBoolean("ad_block", settings.adBlockEnabled)
            .putString("filter_source", settings.filterSource.name)
            .putBoolean("cinematic_glass", settings.cinematicGlassTheme)
            .putString("theme_preset", settings.themePreset.name)
            .putBoolean("hide_shorts_v2", settings.hideShorts)
            .putBoolean("hide_banners", settings.hideBanners)
            .putBoolean("bg_play", settings.backgroundPlay)
            .putFloat("speed", settings.playbackSpeed)
            .putString("video_quality", settings.videoQuality.name)
            .putString("aspect_ratio", settings.aspectRatioMode.name)
            .putLong("last_filter_update", settings.lastFilterUpdateMs)
            .apply()
    }
}

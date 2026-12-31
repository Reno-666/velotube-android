package com.velotube.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velotube.app.AspectRatioMode
import com.velotube.app.FilterSource
import com.velotube.app.NavTab
import com.velotube.app.SleepTimerOption
import com.velotube.app.VeloSettings
import com.velotube.app.VeloThemePreset
import com.velotube.app.VideoQuality
import java.util.Locale

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f)

fun formatSpeed(speed: Float): String {
    return if (speed % 1f == 0f) {
        String.format(Locale.US, "%.1fx", speed)
    } else {
        String.format(Locale.US, "%sx", speed.toString().trimEnd('0').trimEnd('.'))
    }
}

/**
 * Floating Aurora Capsule navigation & control dock (100% Vietnamese).
 * Adapts dynamically to the active VeloThemePreset (Aurora / Crimson / Ocean).
 */
@Composable
fun GlassBottomDock(
    activeTab: NavTab?,
    settings: VeloSettings,
    blockedCount: Int,
    sleepTimerOption: SleepTimerOption,
    sleepRemainingSec: Long,
    onSelectTab: (NavTab) -> Unit,
    onControlsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVeloPalette.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvasBg)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        shape = RoundedCornerShape(28.dp),
        color = palette.glassDock,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    palette.accentSecondary.copy(alpha = 0.36f),
                    palette.accentPrimary.copy(alpha = 0.74f),
                    palette.accentSecondary.copy(alpha = 0.36f)
                )
            )
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionItem(
                icon = VeloIcons.Home,
                label = NavTab.HOME.label,
                enabled = true,
                active = activeTab == NavTab.HOME,
                activeColor = palette.accentHighlight,
                indicatorBrush = Brush.horizontalGradient(listOf(palette.accentPrimary, palette.accentSecondary)),
                onClick = { onSelectTab(NavTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            if (!settings.hideShorts) {
                DockActionItem(
                    icon = VeloIcons.Shorts,
                    label = NavTab.SHORTS.label,
                    enabled = true,
                    active = activeTab == NavTab.SHORTS,
                    activeColor = palette.accentHighlight,
                    indicatorBrush = Brush.horizontalGradient(listOf(palette.accentPrimary, palette.accentSecondary)),
                    onClick = { onSelectTab(NavTab.SHORTS) },
                    modifier = Modifier.weight(1f)
                )
            }
            DockActionItem(
                icon = VeloIcons.Subscriptions,
                label = NavTab.SUBS.label,
                enabled = true,
                active = activeTab == NavTab.SUBS,
                activeColor = palette.accentHighlight,
                indicatorBrush = Brush.horizontalGradient(listOf(palette.accentPrimary, palette.accentSecondary)),
                onClick = { onSelectTab(NavTab.SUBS) },
                modifier = Modifier.weight(1f)
            )
            DockActionItem(
                icon = VeloIcons.You,
                label = NavTab.YOU.label,
                enabled = true,
                active = activeTab == NavTab.YOU,
                activeColor = palette.accentHighlight,
                indicatorBrush = Brush.horizontalGradient(listOf(palette.accentPrimary, palette.accentSecondary)),
                onClick = { onSelectTab(NavTab.YOU) },
                modifier = Modifier.weight(1f)
            )
            val shieldLabel = when {
                sleepTimerOption == SleepTimerOption.END_OF_VIDEO -> "Hết video"
                sleepTimerOption != SleepTimerOption.OFF && sleepRemainingSec > 0 -> formatCountdown(sleepRemainingSec)
                settings.playbackSpeed != 1.0f -> formatSpeed(settings.playbackSpeed)
                settings.adBlockEnabled && blockedCount > 0 -> "$blockedCount"
                else -> "Khiên"
            }
            val shieldAccent = when {
                sleepTimerOption != SleepTimerOption.OFF -> VeloColors.AmberWarn
                settings.adBlockEnabled -> VeloColors.EmeraldShield
                else -> palette.accentHighlight
            }
            DockActionItem(
                icon = if (settings.adBlockEnabled) VeloIcons.Shield else VeloIcons.ShieldOff,
                label = shieldLabel,
                enabled = true,
                active = settings.adBlockEnabled || sleepTimerOption != SleepTimerOption.OFF || settings.playbackSpeed != 1.0f,
                activeColor = shieldAccent,
                indicatorBrush = Brush.horizontalGradient(listOf(shieldAccent, shieldAccent.copy(alpha = 0.7f))),
                onClick = onControlsClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    activeColor: Color,
    indicatorBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVeloPalette.current
    val contentTint = when {
        !enabled -> VeloColors.TextMuted
        active -> activeColor
        else -> VeloColors.TextSecondary
    }
    val activeBg = Brush.linearGradient(
        listOf(
            activeColor.copy(alpha = 0.20f),
            palette.accentSecondary.copy(alpha = 0.12f)
        )
    )

    Column(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (active) Modifier.background(activeBg)
                else Modifier
            )
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(top = 6.dp, bottom = 5.dp, start = 2.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(3.dp)
                .clip(CircleShape)
                .then(
                    if (active) Modifier.background(indicatorBrush)
                    else Modifier
                )
        )
    }
}

/**
 * Vietnamese Frosted-Glass Control Sheet for VeloTube Studio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeloControlSheet(
    settings: VeloSettings,
    blockedCount: Int,
    loadedRulesCount: Int,
    isRefreshingFilters: Boolean,
    filterStatusMessage: String?,
    sleepTimerOption: SleepTimerOption,
    sleepRemainingSec: Long,
    onDismiss: () -> Unit,
    onUpdateSettings: (VeloSettings) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onRefreshFilters: () -> Unit,
    onReloadPage: () -> Unit
) {
    val palette = LocalVeloPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceCard,
        contentColor = VeloColors.TextPrimary,
        scrimColor = Color(0xC202030A),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with VeloTube Prism Emblem
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(palette.accentPrimary, palette.accentSecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = VeloIcons.Sparkles,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bảng điều khiển VeloTube",
                        style = MaterialTheme.typography.titleMedium,
                        color = VeloColors.TextPrimary
                    )
                    Text(
                        text = if (settings.adBlockEnabled) {
                            "Đang bảo vệ • Đã chặn $blockedCount • $loadedRulesCount luật lọc"
                        } else {
                            "Đang tạm dừng • $loadedRulesCount luật lọc"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (settings.adBlockEnabled) VeloColors.EmeraldShield else VeloColors.TextMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = VeloIcons.Close,
                        contentDescription = "Đóng bảng điều khiển",
                        tint = VeloColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Section 1: Giao diện & Bảng màu VeloTube Studio (elevated right to top for quick customization!)
            SheetSectionCard(title = "Giao diện VeloTube Studio") {
                Text(
                    text = "Bảng màu chủ đề",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VeloThemePreset.entries.forEach { preset ->
                        ThemePresetChip(
                            preset = preset,
                            selected = settings.themePreset == preset,
                            onClick = { onUpdateSettings(settings.copy(themePreset = preset)) }
                        )
                    }
                }
                HorizontalDivider(color = palette.glassBorder)
                SettingToggleRow(
                    icon = VeloIcons.Sparkles,
                    iconTint = palette.accentHighlight,
                    title = "Phong cách VeloTube Studio",
                    subtitle = "Thanh tiêu đề VeloTube, thẻ video viền sáng nổi khối, bảng màu sống động",
                    checked = settings.cinematicGlassTheme,
                    onCheckedChange = { onUpdateSettings(settings.copy(cinematicGlassTheme = it)) }
                )
                HorizontalDivider(color = palette.glassBorder)
                SettingToggleRow(
                    icon = VeloIcons.EyeOff,
                    iconTint = VeloColors.TextSecondary,
                    title = "Ẩn YouTube Shorts",
                    subtitle = "Ẩn tab Shorts ở thanh dưới và mục Shorts trên trang chủ",
                    checked = settings.hideShorts,
                    onCheckedChange = { onUpdateSettings(settings.copy(hideShorts = it)) }
                )
                HorizontalDivider(color = palette.glassBorder)
                SettingToggleRow(
                    icon = VeloIcons.EyeOff,
                    iconTint = VeloColors.TextSecondary,
                    title = "Ẩn banner & nút mở app",
                    subtitle = "Ẩn lời mời tải ứng dụng YouTube, Premium & cửa hàng",
                    checked = settings.hideBanners,
                    onCheckedChange = { onUpdateSettings(settings.copy(hideBanners = it)) }
                )
            }

            // Section 2: Tốc độ phát
            SheetSectionCard(title = "Tốc độ phát") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SPEED_OPTIONS.forEach { speed ->
                        val isSelected = kotlin.math.abs(settings.playbackSpeed - speed) < 0.01f
                        SelectablePill(
                            text = formatSpeed(speed),
                            selected = isSelected,
                            onClick = { onUpdateSettings(settings.copy(playbackSpeed = speed)) }
                        )
                    }
                }
            }

            // Section 3: Ép độ phân giải (Video & Shorts)
            SheetSectionCard(title = "Ép độ phân giải (Video & Shorts)") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoQuality.entries.forEach { q ->
                        SelectablePill(
                            text = q.label,
                            selected = settings.videoQuality == q,
                            onClick = { onUpdateSettings(settings.copy(videoQuality = q)) }
                        )
                    }
                }
                Text(
                    text = "Tự động khóa độ nét cao cho cả video thường và YouTube Shorts (ưu tiên mức cao nhất tương ứng nếu video không có mức chọn).",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextMuted
                )
            }

            // Section 4: Hẹn giờ tắt & Tỉ lệ màn hình
            SheetSectionCard(
                title = when {
                    sleepTimerOption == SleepTimerOption.END_OF_VIDEO -> "Hẹn giờ tắt • Dừng khi hết video"
                    sleepTimerOption != SleepTimerOption.OFF && sleepRemainingSec > 0 ->
                        "Hẹn giờ tắt • Còn ${formatCountdown(sleepRemainingSec)}"
                    else -> "Hẹn giờ tắt"
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SleepTimerOption.entries.forEach { opt ->
                        SelectablePill(
                            text = opt.label,
                            selected = sleepTimerOption == opt,
                            onClick = { onSelectSleepTimer(opt) }
                        )
                    }
                }

                HorizontalDivider(color = palette.glassBorder)

                Text(
                    text = "Tỉ lệ màn hình (toàn màn hình)",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AspectRatioMode.entries.forEach { mode ->
                        SelectablePill(
                            text = mode.label,
                            selected = settings.aspectRatioMode == mode,
                            onClick = { onUpdateSettings(settings.copy(aspectRatioMode = mode)) }
                        )
                    }
                }
            }

            // Section 5: Chặn quảng cáo (uBlock Origin + AdGuard)
            SheetSectionCard(title = "Chặn quảng cáo") {
                SettingToggleRow(
                    icon = VeloIcons.Shield,
                    iconTint = if (settings.adBlockEnabled) VeloColors.EmeraldShield else VeloColors.TextMuted,
                    title = "Chặn quảng cáo YouTube",
                    subtitle = "Lọc mạng + cắt quảng cáo trong player + tự bỏ qua",
                    checked = settings.adBlockEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(adBlockEnabled = it)) }
                )

                HorizontalDivider(color = palette.glassBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterSource.entries.forEach { source ->
                        SelectablePill(
                            text = source.label,
                            selected = settings.filterSource == source,
                            onClick = { onUpdateSettings(settings.copy(filterSource = source)) }
                        )
                    }
                }

                Button(
                    onClick = onRefreshFilters,
                    enabled = !isRefreshingFilters,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.surfaceElevated,
                        contentColor = VeloColors.TextPrimary
                    ),
                    border = BorderStroke(1.dp, palette.dockBorderGlow),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    if (isRefreshingFilters) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.accentHighlight
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Đang cập nhật bộ lọc...")
                    } else {
                        Icon(
                            imageVector = VeloIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Cập nhật bộ lọc uBlock / AdGuard")
                    }
                }

                if (!filterStatusMessage.isNullOrBlank()) {
                    Text(
                        text = filterStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloColors.TextSecondary
                    )
                }
            }

            // Section 6: Phát nhạc nền & Tải lại
            SheetSectionCard(title = "Phát nhạc nền") {
                SettingToggleRow(
                    icon = VeloIcons.Headphones,
                    iconTint = palette.accentHighlight,
                    title = "Phát âm thanh nền",
                    subtitle = "Tiếp tục nghe khi tắt màn hình hoặc chuyển sang ứng dụng khác",
                    checked = settings.backgroundPlay,
                    onCheckedChange = { onUpdateSettings(settings.copy(backgroundPlay = it)) }
                )
                HorizontalDivider(color = palette.glassBorder)

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onReloadPage()
                    },
                    border = BorderStroke(1.dp, palette.glassBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = VeloIcons.Refresh,
                        contentDescription = null,
                        tint = VeloColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Tải lại trang", color = VeloColors.TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun ThemePresetChip(
    preset: VeloThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val activePalette = LocalVeloPalette.current
    val preview = VeloColors.paletteFor(preset)
    val swatchBrush = Brush.linearGradient(listOf(preview.accentPrimary, preview.accentSecondary))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) preview.accentPrimary.copy(alpha = 0.22f) else activePalette.surfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            brush = if (selected) swatchBrush else Brush.linearGradient(listOf(activePalette.glassBorder, activePalette.glassBorder))
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatchBrush)
            )
            Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else VeloColors.TextPrimary
            )
        }
    }
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalVeloPalette.current
    val pillBrush = Brush.linearGradient(listOf(palette.accentPrimary, palette.accentSecondary))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color.Transparent else palette.surfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) palette.accentHighlight else palette.glassBorder
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (selected) Modifier.background(pillBrush)
                else Modifier
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else VeloColors.TextPrimary
            )
        }
    }
}

@Composable
private fun SheetSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalVeloPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = VeloColors.TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surfaceElevated.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalVeloPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.surfaceCard),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = VeloColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VeloColors.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accentPrimary,
                uncheckedThumbColor = VeloColors.TextSecondary,
                uncheckedTrackColor = palette.surfaceCard,
                uncheckedBorderColor = palette.glassBorder
            )
        )
    }
}

@Composable
fun OfflineErrorOverlay(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVeloPalette.current
    Box(
        modifier = modifier
            .background(palette.canvasBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surfaceCard,
            border = BorderStroke(1.dp, palette.glassBorder),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = VeloIcons.WifiOff,
                    contentDescription = null,
                    tint = palette.accentHighlight,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Mất kết nối mạng",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloColors.TextPrimary
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloColors.TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Thử lại")
                }
            }
        }
    }
}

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velotube.app.AspectRatioMode
import com.velotube.app.FilterSource
import com.velotube.app.NavTab
import com.velotube.app.SleepTimerOption
import com.velotube.app.VeloSettings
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
 * Single unified Liquid-Glass bottom navigation & control dock (100% Vietnamese).
 * Shows: Trang chủ • Shorts • Đăng ký • Bạn • Khiên (swaps Shorts -> PiP when Hide Shorts is on).
 */
@Composable
fun GlassBottomDock(
    activeTab: NavTab?,
    settings: VeloSettings,
    blockedCount: Int,
    sleepTimerOption: SleepTimerOption,
    sleepRemainingSec: Long,
    onSelectTab: (NavTab) -> Unit,
    onPipClick: () -> Unit,
    onControlsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(VeloColors.OledBlack)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        color = VeloColors.GlassDock,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0x28FFFFFF),
                    Color(0x55E11D48),
                    Color(0x28FFFFFF)
                )
            )
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockActionItem(
                icon = VeloIcons.Home,
                label = NavTab.HOME.label,
                enabled = true,
                active = activeTab == NavTab.HOME,
                activeColor = VeloColors.RoseHighlight,
                onClick = { onSelectTab(NavTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            if (!settings.hideShorts) {
                DockActionItem(
                    icon = VeloIcons.Shorts,
                    label = NavTab.SHORTS.label,
                    enabled = true,
                    active = activeTab == NavTab.SHORTS,
                    activeColor = VeloColors.RoseHighlight,
                    onClick = { onSelectTab(NavTab.SHORTS) },
                    modifier = Modifier.weight(1f)
                )
            }
            DockActionItem(
                icon = VeloIcons.Subscriptions,
                label = NavTab.SUBS.label,
                enabled = true,
                active = activeTab == NavTab.SUBS,
                activeColor = VeloColors.RoseHighlight,
                onClick = { onSelectTab(NavTab.SUBS) },
                modifier = Modifier.weight(1f)
            )
            DockActionItem(
                icon = VeloIcons.You,
                label = NavTab.YOU.label,
                enabled = true,
                active = activeTab == NavTab.YOU,
                activeColor = VeloColors.RoseHighlight,
                onClick = { onSelectTab(NavTab.YOU) },
                modifier = Modifier.weight(1f)
            )
            if (settings.hideShorts) {
                DockActionItem(
                    icon = VeloIcons.Pip,
                    label = "PiP",
                    enabled = true,
                    active = false,
                    activeColor = VeloColors.RoseHighlight,
                    onClick = onPipClick,
                    modifier = Modifier.weight(1f)
                )
            }
            val shieldLabel = when {
                sleepTimerOption == SleepTimerOption.END_OF_VIDEO -> "Hết video"
                sleepTimerOption != SleepTimerOption.OFF && sleepRemainingSec > 0 -> formatCountdown(sleepRemainingSec)
                settings.playbackSpeed != 1.0f -> formatSpeed(settings.playbackSpeed)
                settings.adBlockEnabled && blockedCount > 0 -> "$blockedCount"
                else -> "Khiên"
            }
            DockActionItem(
                icon = if (settings.adBlockEnabled) VeloIcons.Shield else VeloIcons.ShieldOff,
                label = shieldLabel,
                enabled = true,
                active = settings.adBlockEnabled || sleepTimerOption != SleepTimerOption.OFF || settings.playbackSpeed != 1.0f,
                activeColor = when {
                    sleepTimerOption != SleepTimerOption.OFF -> VeloColors.AmberWarn
                    settings.adBlockEnabled -> VeloColors.EmeraldShield
                    else -> VeloColors.RoseHighlight
                },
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentTint = when {
        !enabled -> VeloColors.TextMuted
        active -> activeColor
        else -> VeloColors.TextPrimary
    }

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) activeColor.copy(alpha = 0.12f) else Color.Transparent)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(vertical = 6.dp, horizontal = 2.dp),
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
            style = MaterialTheme.typography.labelSmall,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Vietnamese Frosted-Glass Control Sheet for VeloTube.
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
    onEnterPip: () -> Unit,
    onReloadPage: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeloColors.SurfaceCard,
        contentColor = VeloColors.TextPrimary,
        scrimColor = Color(0xB8000000),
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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

            // Section 1: Tốc độ phát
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

            // Section 2: Hẹn giờ tắt & Tỉ lệ màn hình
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

                HorizontalDivider(color = VeloColors.GlassBorder)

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

            // Section 3: Chặn quảng cáo (uBlock Origin + AdGuard)
            SheetSectionCard(title = "Chặn quảng cáo") {
                SettingToggleRow(
                    icon = VeloIcons.Shield,
                    iconTint = if (settings.adBlockEnabled) VeloColors.EmeraldShield else VeloColors.TextMuted,
                    title = "Chặn quảng cáo YouTube",
                    subtitle = "Lọc mạng + cắt quảng cáo trong player + tự bỏ qua",
                    checked = settings.adBlockEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(adBlockEnabled = it)) }
                )

                HorizontalDivider(color = VeloColors.GlassBorder)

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
                        containerColor = VeloColors.SurfaceElevated,
                        contentColor = VeloColors.TextPrimary
                    ),
                    border = BorderStroke(1.dp, VeloColors.IndigoBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    if (isRefreshingFilters) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = VeloColors.RoseHighlight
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

            // Section 4: Giao diện VeloTube
            SheetSectionCard(title = "Giao diện VeloTube") {
                SettingToggleRow(
                    icon = VeloIcons.Sparkles,
                    iconTint = VeloColors.RoseHighlight,
                    title = "Phong cách VeloTube Cinema",
                    subtitle = "Nền OLED sâu, thẻ video kính nổi, nhãn thời lượng mờ kính",
                    checked = settings.cinematicGlassTheme,
                    onCheckedChange = { onUpdateSettings(settings.copy(cinematicGlassTheme = it)) }
                )
                HorizontalDivider(color = VeloColors.GlassBorder)
                SettingToggleRow(
                    icon = VeloIcons.EyeOff,
                    iconTint = VeloColors.TextSecondary,
                    title = "Ẩn YouTube Shorts",
                    subtitle = "Ẩn tab Shorts ở thanh dưới và mục Shorts trên trang chủ",
                    checked = settings.hideShorts,
                    onCheckedChange = { onUpdateSettings(settings.copy(hideShorts = it)) }
                )
                HorizontalDivider(color = VeloColors.GlassBorder)
                SettingToggleRow(
                    icon = VeloIcons.EyeOff,
                    iconTint = VeloColors.TextSecondary,
                    title = "Ẩn banner & nút mở app",
                    subtitle = "Ẩn lời mời tải ứng dụng YouTube, Premium & cửa hàng",
                    checked = settings.hideBanners,
                    onCheckedChange = { onUpdateSettings(settings.copy(hideBanners = it)) }
                )
            }

            // Section 5: Phát nhạc & Cửa sổ
            SheetSectionCard(title = "Phát nhạc & cửa sổ") {
                SettingToggleRow(
                    icon = VeloIcons.Headphones,
                    iconTint = VeloColors.RoseHighlight,
                    title = "Phát âm thanh nền",
                    subtitle = "Tiếp tục nghe khi tắt màn hình hoặc chuyển sang ứng dụng khác",
                    checked = settings.backgroundPlay,
                    onCheckedChange = { onUpdateSettings(settings.copy(backgroundPlay = it)) }
                )
                HorizontalDivider(color = VeloColors.GlassBorder)
                SettingToggleRow(
                    icon = VeloIcons.Pip,
                    iconTint = VeloColors.TextSecondary,
                    title = "Tự động thu nhỏ (PiP)",
                    subtitle = "Tự mở cửa sổ nổi khi thoát ra màn hình chính lúc đang phát",
                    checked = settings.autoPipOnLeave,
                    onCheckedChange = { onUpdateSettings(settings.copy(autoPipOnLeave = it)) }
                )
                HorizontalDivider(color = VeloColors.GlassBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onEnterPip()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VeloColors.CrimsonAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = VeloIcons.Pip,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Thu nhỏ PiP")
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onReloadPage()
                        },
                        border = BorderStroke(1.dp, VeloColors.GlassBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = VeloIcons.Refresh,
                            contentDescription = null,
                            tint = VeloColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Tải lại", color = VeloColors.TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) VeloColors.CrimsonAccent else VeloColors.SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) VeloColors.RoseHighlight else VeloColors.GlassBorder
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = VeloColors.TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = VeloColors.SurfaceElevated.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, VeloColors.GlassBorder),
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
                .size(36.dp)
                .clip(CircleShape)
                .background(VeloColors.SurfaceCard),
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
                checkedTrackColor = VeloColors.CrimsonAccent,
                uncheckedThumbColor = VeloColors.TextSecondary,
                uncheckedTrackColor = VeloColors.SurfaceCard,
                uncheckedBorderColor = VeloColors.GlassBorder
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
    Box(
        modifier = modifier
            .background(VeloColors.OledBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = VeloColors.SurfaceCard,
            border = BorderStroke(1.dp, VeloColors.GlassBorder),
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
                    tint = VeloColors.RoseHighlight,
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
                        containerColor = VeloColors.CrimsonAccent,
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

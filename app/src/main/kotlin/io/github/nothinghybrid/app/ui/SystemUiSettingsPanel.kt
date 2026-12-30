package io.github.nothinghybrid.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nothinghybrid.app.ui.theme.NothingBorder
import io.github.nothinghybrid.app.ui.theme.NothingRed
import io.github.nothinghybrid.app.ui.theme.NothingTextMuted
import io.github.nothinghybrid.app.ui.theme.NothingTextPrimary
import io.github.nothinghybrid.core.ClockStyle
import io.github.nothinghybrid.core.StatusBarIconSlot
import io.github.nothinghybrid.core.SystemUiConfig
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemUiSettingsPanel(
    config: SystemUiConfig,
    onUpdate: ((SystemUiConfig) -> SystemUiConfig) -> Unit,
) {
    val qsRatio = 100 - config.splitShadeNotifRatioPercent

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Split Shade Swipe Ratio
        NothingSurfaceCard {
            Text(
                text = "SPLIT SHADE SWIPE RATIO",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(config.splitShadeNotifRatioPercent.toFloat())
                        .height(10.dp)
                        .background(Color(0xFF3A3A3C)),
                )
                Box(
                    modifier = Modifier
                        .weight(qsRatio.toFloat())
                        .height(10.dp)
                        .background(NothingRed),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("NOTIF ${config.splitShadeNotifRatioPercent}%", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = NothingTextMuted)
                Text("QS ${qsRatio}%", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = NothingRed)
            }
            Slider(
                value = config.splitShadeNotifRatioPercent.toFloat(),
                onValueChange = { onUpdate { c -> c.copy(splitShadeNotifRatioPercent = it.roundToInt()) } },
                valueRange = SystemUiConfig.MIN_SPLIT_RATIO_PCT.toFloat()..SystemUiConfig.MAX_SPLIT_RATIO_PCT.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = NothingRed,
                    inactiveTrackColor = Color(0xFF2B2B2B),
                ),
            )
            SysUiSwitchRow(
                title = "Smooth Horizontal Shade Switch",
                checked = config.splitShadeSwipePolish,
                onCheckedChange = { onUpdate { c -> c.copy(splitShadeSwipePolish = it) } },
            )
        }

        // Status Bar Icons
        NothingSurfaceCard {
            Text(
                text = "HIDDEN STATUS BAR ICONS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StatusBarIconSlot.entries.forEach { slot ->
                    val hidden = slot.slot in config.hiddenIconSlots
                    FilterChip(
                        selected = hidden,
                        onClick = {
                            onUpdate { c ->
                                val next = if (hidden) c.hiddenIconSlots - slot.slot else c.hiddenIconSlots + slot.slot
                                c.copy(hiddenIconSlots = next)
                            }
                        },
                        border = BorderStroke(1.dp, if (hidden) NothingRed else NothingBorder),
                        label = { Text(slot.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NothingRed,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF141414),
                            labelColor = NothingTextMuted,
                        ),
                    )
                }
            }
            SysUiSwitchRow(
                title = "Nothing Earbud Bluetooth Glyph",
                checked = config.nothingEarbudIcon,
                onCheckedChange = { onUpdate { c -> c.copy(nothingEarbudIcon = it) } },
            )
        }

        // Hybrid Clock & Mono Notification Icons
        NothingSurfaceCard {
            Text(
                text = "CLOCK & NOTIFICATION THEME",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(6.dp))
            SysUiSwitchRow(
                title = "Enable Ndot / Geist Hybrid Clock",
                checked = config.hybridClockEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(hybridClockEnabled = it) } },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ClockStyle.entries) { style ->
                    val selected = config.clockStyle == style
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { c -> c.copy(clockStyle = style) } },
                        border = BorderStroke(1.dp, if (selected) NothingRed else NothingBorder),
                        label = { Text(style.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NothingRed,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF141414),
                            labelColor = NothingTextMuted,
                        ),
                    )
                }
            }
            SysUiSwitchRow(
                title = "Show Seconds in Status Clock",
                checked = config.clockShowSeconds,
                onCheckedChange = { onUpdate { c -> c.copy(clockShowSeconds = it) } },
            )
            SysUiSwitchRow(
                title = "Monochrome Notification Icons",
                checked = config.monoNotifIconsEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(monoNotifIconsEnabled = it) } },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mono Icon Contrast", color = NothingTextMuted, fontSize = 12.sp)
                Text("${config.monoNotifContrastPercent}%", fontFamily = FontFamily.Monospace, color = NothingTextPrimary, fontSize = 12.sp)
            }
            Slider(
                value = config.monoNotifContrastPercent.toFloat(),
                onValueChange = { onUpdate { c -> c.copy(monoNotifContrastPercent = it.roundToInt()) } },
                valueRange = 80f..160f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = NothingRed,
                    inactiveTrackColor = Color(0xFF2B2B2B),
                ),
            )
            SysUiSwitchRow(
                title = "Show Shortcut in Android Settings",
                checked = config.settingsShortcutEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(settingsShortcutEnabled = it) } },
            )
        }
    }
}

@Composable
private fun SysUiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(title, color = NothingTextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NothingRed,
                uncheckedTrackColor = Color(0xFF2B2B2B),
            ),
        )
    }
}

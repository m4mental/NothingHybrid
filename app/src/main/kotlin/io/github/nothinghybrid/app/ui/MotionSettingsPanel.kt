package io.github.nothinghybrid.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nothinghybrid.app.ui.theme.NothingBorder
import io.github.nothinghybrid.app.ui.theme.NothingRed
import io.github.nothinghybrid.app.ui.theme.NothingTextMuted
import io.github.nothinghybrid.app.ui.theme.NothingTextPrimary
import io.github.nothinghybrid.core.BlurPreset
import io.github.nothinghybrid.core.MotionConfig
import io.github.nothinghybrid.core.MotionMath
import kotlin.math.roundToInt

@Composable
fun MotionSettingsPanel(
    config: MotionConfig,
    onUpdate: ((MotionConfig) -> MotionConfig) -> Unit,
) {
    val effectiveBlur = MotionMath.effectiveBlurRadius(config.blurRadiusPx, config.thermalSafeBlur)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Corner Radius & Motion
        NothingSurfaceCard {
            Text(
                text = "PHONE (2A) CORNER RADIUS & MOTION",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            MotionSwitchRow(
                title = "Override Corner Radius (system_server)",
                checked = config.cornerRadiusOverrideEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(cornerRadiusOverrideEnabled = it) } },
            )
            MotionSlider(
                label = "Bezel Radius (dp)",
                valueText = "${config.cornerRadiusDp} dp",
                value = config.cornerRadiusDp.toFloat(),
                range = MotionConfig.MIN_CORNER_DP.toFloat()..MotionConfig.MAX_CORNER_DP.toFloat(),
                onValueChange = { onUpdate { c -> c.copy(cornerRadiusDp = it.roundToInt()) } },
            )
            MotionSlider(
                label = "Animation Speed Target",
                valueText = "${config.animationSpeedPercent}%",
                value = config.animationSpeedPercent.toFloat(),
                range = MotionConfig.MIN_ANIM_SPEED_PCT.toFloat()..MotionConfig.MAX_ANIM_SPEED_PCT.toFloat(),
                onValueChange = { onUpdate { c -> c.copy(animationSpeedPercent = it.roundToInt()) } },
            )
            Text(
                text = "Tip: Reboot required after toggling system_server corner radius hook.",
                fontSize = 11.sp,
                color = NothingTextMuted,
            )
        }

        // Blur & Lucent Glass
        NothingSurfaceCard {
            Text(
                text = "REAL BLUR & LUCENT GLASS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            MotionSwitchRow(
                title = "Override Cross-Window Blur",
                checked = config.blurOverrideEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(blurOverrideEnabled = it) } },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BlurPreset.entries) { preset ->
                    val selected = config.blurPreset == preset
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdate { c ->
                                c.copy(
                                    blurPreset = preset,
                                    blurRadiusPx = preset.radiusPx,
                                    lucentAlphaPercent = preset.lucentAlphaPercent,
                                )
                            }
                        },
                        border = BorderStroke(1.dp, if (selected) NothingRed else NothingBorder),
                        label = { Text(preset.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NothingRed,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF141414),
                            labelColor = NothingTextMuted,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            MotionSlider(
                label = "Blur Radius (effective: ${effectiveBlur}px)",
                valueText = "${config.blurRadiusPx} px",
                value = config.blurRadiusPx.toFloat(),
                range = 0f..MotionConfig.MAX_BLUR_RADIUS_PX.toFloat(),
                onValueChange = { onUpdate { c -> c.copy(blurRadiusPx = it.roundToInt()) } },
            )
            MotionSlider(
                label = "Lucent Panel Opacity",
                valueText = "${config.lucentAlphaPercent}%",
                value = config.lucentAlphaPercent.toFloat(),
                range = MotionConfig.MIN_LUCENT_ALPHA_PCT.toFloat()..100f,
                onValueChange = { onUpdate { c -> c.copy(lucentAlphaPercent = it.roundToInt()) } },
            )
            MotionSwitchRow(
                title = "Thermal-Safe Cap (${MotionConfig.THERMAL_SAFE_BLUR_CAP_PX}px max)",
                checked = config.thermalSafeBlur,
                onCheckedChange = { onUpdate { c -> c.copy(thermalSafeBlur = it) } },
            )
        }

        // Recents Pill Extras
        NothingSurfaceCard {
            Text(
                text = "RECENTS PILL EXTRAS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(6.dp))
            MotionSwitchRow(
                title = "Show Live RAM Bar",
                checked = config.recentsRamBarEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(recentsRamBarEnabled = it) } },
            )
            MotionSwitchRow(
                title = "Lock / Pin App in Pill Menu",
                checked = config.recentsPillLockEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(recentsPillLockEnabled = it) } },
            )
            MotionSwitchRow(
                title = "Quick Kill All Action",
                checked = config.recentsKillAllEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(recentsKillAllEnabled = it) } },
            )
        }
    }
}

@Composable
private fun MotionSwitchRow(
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

@Composable
private fun MotionSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = NothingTextMuted, fontSize = 12.sp)
            Text(valueText, fontFamily = FontFamily.Monospace, color = NothingTextPrimary, fontSize = 12.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = NothingRed,
                inactiveTrackColor = Color(0xFF2B2B2B),
            ),
        )
    }
}

package io.github.nothinghybrid.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import io.github.nothinghybrid.core.ExtrasConfig
import io.github.nothinghybrid.core.RefreshHz
import kotlin.math.roundToInt

@Composable
fun ExtrasSettingsPanel(
    config: ExtrasConfig,
    onUpdate: ((ExtrasConfig) -> ExtrasConfig) -> Unit,
    onAddRefreshRule: (packageName: String, hz: Int) -> Unit,
    onRemoveRefreshRule: (packageName: String) -> Unit,
) {
    var rulePackage by remember { mutableStateOf("") }
    var ruleHz by remember { mutableIntStateOf(RefreshHz.HZ_60.hz) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Updates -> Glyph Bridge
        NothingSurfaceCard {
            Text(
                text = "LIVE UPDATES → GLYPH BRIDGE",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(6.dp))
            ExtrasSwitchRow(
                title = "Enable Glyph Progress Bridge",
                checked = config.glyphBridgeEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(glyphBridgeEnabled = it) } },
            )
            ExtrasSwitchRow(
                title = "Mirror Progress Notifications",
                checked = config.glyphMirrorProgress,
                onCheckedChange = { onUpdate { c -> c.copy(glyphMirrorProgress = it) } },
            )
            ExtrasSwitchRow(
                title = "Mirror Charging Progress",
                checked = config.glyphMirrorCharging,
                onCheckedChange = { onUpdate { c -> c.copy(glyphMirrorCharging = it) } },
            )
            ExtrasSlider(
                label = "Max Brightness",
                valueText = "${config.glyphMaxBrightnessPercent}%",
                value = config.glyphMaxBrightnessPercent.toFloat(),
                range = 10f..100f,
                onValueChange = { onUpdate { c -> c.copy(glyphMaxBrightnessPercent = it.roundToInt()) } },
            )
            ExtrasSwitchRow(
                title = "Quiet Hours (${config.glyphQuietStartHour}:00 – ${config.glyphQuietEndHour}:00)",
                checked = config.glyphQuietHoursEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(glyphQuietHoursEnabled = it) } },
            )
            ExtrasSlider(
                label = "Quiet Start Hour",
                valueText = "${config.glyphQuietStartHour}:00",
                value = config.glyphQuietStartHour.toFloat(),
                range = 0f..23f,
                onValueChange = { onUpdate { c -> c.copy(glyphQuietStartHour = it.roundToInt()) } },
            )
            ExtrasSlider(
                label = "Quiet End Hour",
                valueText = "${config.glyphQuietEndHour}:00",
                value = config.glyphQuietEndHour.toFloat(),
                range = 0f..23f,
                onValueChange = { onUpdate { c -> c.copy(glyphQuietEndHour = it.roundToInt()) } },
            )
        }

        // Per-App Refresh Rate & Away Time Focus
        NothingSurfaceCard {
            Text(
                text = "REFRESH RATE & AWAY TIME FOCUS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(6.dp))
            ExtrasSwitchRow(
                title = "Enable Refresh Rate Overrides",
                checked = config.refreshOverrideEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(refreshOverrideEnabled = it) } },
            )
            ExtrasSwitchRow(
                title = "Away Time Focus Mode Active",
                checked = config.awayTimeFocusActive,
                onCheckedChange = { onUpdate { c -> c.copy(awayTimeFocusActive = it) } },
            )
            Text("Focus Target Hz", color = NothingTextMuted, fontSize = 12.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(RefreshHz.entries) { option ->
                    val selected = config.awayTimeTargetHz == option.hz
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { c -> c.copy(awayTimeTargetHz = option.hz) } },
                        border = BorderStroke(1.dp, if (selected) NothingRed else NothingBorder),
                        label = { Text(option.label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NothingRed,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF141414),
                            labelColor = NothingTextMuted,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = rulePackage,
                    onValueChange = { rulePackage = it },
                    label = { Text("Package name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        onAddRefreshRule(rulePackage, ruleHz)
                        rulePackage = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NothingRed),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("ADD", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(RefreshHz.entries) { option ->
                    val selected = ruleHz == option.hz
                    FilterChip(
                        selected = selected,
                        onClick = { ruleHz = option.hz },
                        border = BorderStroke(1.dp, if (selected) NothingRed else NothingBorder),
                        label = { Text("Rule: ${option.label}", fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NothingRed,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF141414),
                            labelColor = NothingTextMuted,
                        ),
                    )
                }
            }
            config.refreshRules.forEach { rule ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    Text(
                        text = "${rule.packageName}  →  ${rule.targetHz} Hz",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = NothingTextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onRemoveRefreshRule(rule.packageName) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove rule",
                            tint = NothingTextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtrasSwitchRow(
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
private fun ExtrasSlider(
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

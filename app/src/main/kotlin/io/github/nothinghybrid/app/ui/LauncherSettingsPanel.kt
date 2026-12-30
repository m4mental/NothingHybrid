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
import io.github.nothinghybrid.core.GestureAction
import io.github.nothinghybrid.core.LandscapeMode
import io.github.nothinghybrid.core.LauncherConfig
import kotlin.math.roundToInt

@Composable
fun LauncherSettingsPanel(
    config: LauncherConfig,
    onUpdate: ((LauncherConfig) -> LauncherConfig) -> Unit,
    onAddFolder: (title: String, emoji: String) -> Unit,
    onRemoveFolder: (id: String) -> Unit,
) {
    var folderName by remember { mutableStateOf("") }
    var folderEmoji by remember { mutableStateOf("✦") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Grid & Icons
        NothingSurfaceCard {
            Text(
                text = "GRID, LABELS & ICONS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            InlineSwitchRow(
                title = "Override Grid Dimensions",
                checked = config.gridOverrideEnabled,
                onCheckedChange = { onUpdate { c -> c.copy(gridOverrideEnabled = it) } },
            )
            LabeledSlider(
                label = "Rows",
                valueText = "${config.gridRows}",
                value = config.gridRows.toFloat(),
                range = LauncherConfig.MIN_GRID.toFloat()..LauncherConfig.MAX_GRID.toFloat(),
                steps = 2,
                onValueChange = { onUpdate { c -> c.copy(gridRows = it.roundToInt()) } },
            )
            LabeledSlider(
                label = "Columns",
                valueText = "${config.gridCols}",
                value = config.gridCols.toFloat(),
                range = LauncherConfig.MIN_GRID.toFloat()..LauncherConfig.MAX_GRID.toFloat(),
                steps = 2,
                onValueChange = { onUpdate { c -> c.copy(gridCols = it.roundToInt()) } },
            )
            LabeledSlider(
                label = "Icon Scale",
                valueText = "${config.iconScalePercent}%",
                value = config.iconScalePercent.toFloat(),
                range = LauncherConfig.MIN_ICON_SCALE.toFloat()..LauncherConfig.MAX_ICON_SCALE.toFloat(),
                steps = 9,
                onValueChange = { onUpdate { c -> c.copy(iconScalePercent = it.roundToInt()) } },
            )
            InlineSwitchRow(
                title = "Hide Home Labels Only",
                checked = config.hideHomeLabels,
                onCheckedChange = { onUpdate { c -> c.copy(hideHomeLabels = it) } },
            )
            InlineSwitchRow(
                title = "Hide Drawer Labels",
                checked = config.hideDrawerLabels,
                onCheckedChange = { onUpdate { c -> c.copy(hideDrawerLabels = it) } },
            )
        }

        // Gestures & Orientation
        NothingSurfaceCard {
            Text(
                text = "GESTURES & ORIENTATION",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            Text("Double-Tap Action", color = NothingTextPrimary, fontSize = 13.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GestureAction.entries) { action ->
                    ChoiceChip(
                        label = action.label,
                        selected = config.doubleTapAction == action,
                        onClick = { onUpdate { c -> c.copy(doubleTapAction = action) } },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Swipe-Down Action", color = NothingTextPrimary, fontSize = 13.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(GestureAction.entries) { action ->
                    ChoiceChip(
                        label = action.label,
                        selected = config.swipeDownAction == action,
                        onClick = { onUpdate { c -> c.copy(swipeDownAction = action) } },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Orientation Mode", color = NothingTextPrimary, fontSize = 13.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LandscapeMode.entries) { mode ->
                    ChoiceChip(
                        label = mode.label,
                        selected = config.landscapeMode == mode,
                        onClick = { onUpdate { c -> c.copy(landscapeMode = mode) } },
                    )
                }
            }
        }

        // Monochrome Tint Tuning
        NothingSurfaceCard {
            Text(
                text = "MONOCHROME ICON FILTER",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(6.dp))
            InlineSwitchRow(
                title = "Force Tint All Launcher Icons",
                checked = config.monoForceAllIcons,
                onCheckedChange = { onUpdate { c -> c.copy(monoForceAllIcons = it) } },
            )
            LabeledSlider(
                label = "Saturation",
                valueText = "${config.monoSaturationPercent}%",
                value = config.monoSaturationPercent.toFloat(),
                range = 0f..100f,
                steps = 9,
                onValueChange = { onUpdate { c -> c.copy(monoSaturationPercent = it.roundToInt()) } },
            )
            LabeledSlider(
                label = "Contrast",
                valueText = "${config.monoContrastPercent}%",
                value = config.monoContrastPercent.toFloat(),
                range = 80f..160f,
                steps = 15,
                onValueChange = { onUpdate { c -> c.copy(monoContrastPercent = it.roundToInt()) } },
            )
        }

        // Custom Drawer Folders Manager
        NothingSurfaceCard {
            Text(
                text = "CUSTOM DRAWER FOLDERS (${config.drawerFolders.size})",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = folderEmoji,
                    onValueChange = { folderEmoji = it.take(2) },
                    label = { Text("Icon", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.width(68.dp),
                )
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        onAddFolder(folderName, folderEmoji)
                        folderName = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NothingRed),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("ADD", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
            if (config.drawerFolders.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                config.drawerFolders.forEach { folder ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = "${folder.coverEmoji}  ${folder.title}",
                            color = NothingTextPrimary,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRemoveFolder(folder.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove folder",
                                tint = NothingTextMuted,
                            )
                        }
                    }
                }
            }
            InlineSwitchRow(
                title = "Widget Stack Dot Indicator",
                checked = config.widgetStackShowDots,
                onCheckedChange = { onUpdate { c -> c.copy(widgetStackShowDots = it) } },
            )
        }
    }
}

@Composable
private fun InlineSwitchRow(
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
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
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
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = NothingRed,
                inactiveTrackColor = Color(0xFF2B2B2B),
            ),
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        border = BorderStroke(1.dp, if (selected) NothingRed else NothingBorder),
        label = { Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = NothingRed,
            selectedLabelColor = Color.White,
            containerColor = Color(0xFF141414),
            labelColor = NothingTextMuted,
        ),
    )
}

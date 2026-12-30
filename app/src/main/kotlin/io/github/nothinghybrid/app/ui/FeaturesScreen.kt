package io.github.nothinghybrid.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import io.github.nothinghybrid.app.ConfigUiState
import io.github.nothinghybrid.app.ui.theme.NothingAmber
import io.github.nothinghybrid.app.ui.theme.NothingGreen
import io.github.nothinghybrid.app.ui.theme.NothingRed
import io.github.nothinghybrid.app.ui.theme.NothingTextMuted
import io.github.nothinghybrid.app.ui.theme.NothingTextPrimary
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.FeatureCategory

@Composable
fun FeaturesScreen(
    modifier: Modifier = Modifier,
    config: ConfigUiState,
    onCategoryToggle: (FeatureCategory, Boolean) -> Unit,
    onFeatureToggle: (String, Boolean) -> Unit,
    onLauncherConfigUpdate: ((io.github.nothinghybrid.core.LauncherConfig) -> io.github.nothinghybrid.core.LauncherConfig) -> Unit,
    onMotionConfigUpdate: ((io.github.nothinghybrid.core.MotionConfig) -> io.github.nothinghybrid.core.MotionConfig) -> Unit,
    onSystemUiConfigUpdate: ((io.github.nothinghybrid.core.SystemUiConfig) -> io.github.nothinghybrid.core.SystemUiConfig) -> Unit,
    onExtrasConfigUpdate: ((io.github.nothinghybrid.core.ExtrasConfig) -> io.github.nothinghybrid.core.ExtrasConfig) -> Unit,
    onAddDrawerFolder: (String, String) -> Unit,
    onRemoveDrawerFolder: (String) -> Unit,
    onAddRefreshRule: (String, Int) -> Unit,
    onRemoveRefreshRule: (String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(FeatureCategory.LAUNCHER) }
    val categoryEnabled = config.categoryEnabled[selectedCategory] ?: selectedCategory.defaultEnabled
    val features = FeatureCatalog.byCategory(selectedCategory)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "TWEAKS",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 2.sp,
                color = NothingTextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FeatureCategory.entries) { category ->
                    val selected = category == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category.id.uppercase(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NothingRed,
                            selectedLabelColor = Color.White,
                            containerColor = Color(0xFF141414),
                            labelColor = NothingTextMuted,
                        ),
                    )
                }
            }
        }

        item {
            NothingSurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(selectedCategory.title, color = NothingTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(selectedCategory.subtitle, color = NothingTextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = categoryEnabled,
                        onCheckedChange = { onCategoryToggle(selectedCategory, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NothingRed,
                            uncheckedTrackColor = Color(0xFF2B2B2B),
                        ),
                    )
                }
            }
        }

        if (selectedCategory == FeatureCategory.LAUNCHER) {
            item {
                LauncherSettingsPanel(
                    config = config.launcherConfig,
                    onUpdate = onLauncherConfigUpdate,
                    onAddFolder = onAddDrawerFolder,
                    onRemoveFolder = onRemoveDrawerFolder,
                )
            }
        }

        if (selectedCategory == FeatureCategory.RECENTS) {
            item {
                MotionSettingsPanel(
                    config = config.motionConfig,
                    onUpdate = onMotionConfigUpdate,
                )
            }
        }

        if (selectedCategory == FeatureCategory.SYSTEM_UI) {
            item {
                SystemUiSettingsPanel(
                    config = config.systemUiConfig,
                    onUpdate = onSystemUiConfigUpdate,
                )
            }
        }

        if (selectedCategory == FeatureCategory.EXTRAS) {
            item {
                ExtrasSettingsPanel(
                    config = config.extrasConfig,
                    onUpdate = onExtrasConfigUpdate,
                    onAddRefreshRule = onAddRefreshRule,
                    onRemoveRefreshRule = onRemoveRefreshRule,
                )
            }
        }

        items(features, key = { it.id }) { spec ->
            val enabled = config.featureEnabled[spec.id] ?: spec.defaultEnabled
            NothingSurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(spec.title, color = NothingTextPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(spec.description, color = NothingTextMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${if (spec.isLiveNow) "LIVE" else "PENDING MAPPING"} · ${spec.phase.label} · ${spec.inspiration}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = if (spec.isLiveNow) NothingGreen else NothingAmber,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onFeatureToggle(spec.id, it) },
                        enabled = config.masterEnabled && categoryEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NothingRed,
                            uncheckedTrackColor = Color(0xFF2B2B2B),
                        ),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

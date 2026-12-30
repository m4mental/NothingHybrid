package io.github.nothinghybrid.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nothinghybrid.app.ConfigUiState
import io.github.nothinghybrid.app.FrameworkUiState
import io.github.nothinghybrid.app.ShellHelper
import io.github.nothinghybrid.app.ui.theme.NothingBorder
import io.github.nothinghybrid.app.ui.theme.NothingCard
import io.github.nothinghybrid.app.ui.theme.NothingGreen
import io.github.nothinghybrid.app.ui.theme.NothingRed
import io.github.nothinghybrid.app.ui.theme.NothingTextMuted
import io.github.nothinghybrid.app.ui.theme.NothingTextPrimary
import io.github.nothinghybrid.core.FeatureCatalog
import io.github.nothinghybrid.core.FeatureCategory
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    framework: FrameworkUiState,
    config: ConfigUiState,
    onMasterToggle: (Boolean) -> Unit,
    onRequestScopes: () -> Unit,
    onOpenTweaks: () -> Unit,
    onLog: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "NOTHING HYBRID",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 2.sp,
                color = NothingTextPrimary,
            )
            Text(
                text = "PHONE (2A) · NOS 5.0 · API 101/102",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = NothingTextMuted,
            )
            Spacer(Modifier.height(8.dp))
        }

        // Framework connection card
        item {
            NothingSurfaceCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (framework.connected) NothingGreen else NothingRed),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (framework.connected) {
                                "${framework.frameworkName} · API ${framework.apiVersion}"
                            } else {
                                framework.frameworkName
                            },
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = NothingTextPrimary,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = "${framework.statusNote} · ${config.lastSyncNote}",
                            color = NothingTextMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
                if (framework.connected && framework.scopes.size < 4) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRequestScopes,
                        colors = ButtonDefaults.buttonColors(containerColor = NothingRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("REQUEST RECOMMENDED SCOPES", fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                }
            }
        }

        // Master switch card
        item {
            NothingSurfaceCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Master Switch",
                            color = NothingTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = if (config.masterEnabled) "Hooks allowed per category toggle" else "All hooks paused globally",
                            color = NothingTextMuted,
                            fontSize = 12.sp,
                        )
                    }
                    Switch(
                        checked = config.masterEnabled,
                        onCheckedChange = onMasterToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NothingRed,
                            uncheckedTrackColor = Color(0xFF2B2B2B),
                        ),
                    )
                }
            }
        }

        // Quick root restart actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val res = ShellHelper.restartLauncher()
                            onLog("Restart Launcher: ${res.output}")
                        }
                    },
                    border = BorderStroke(1.dp, NothingBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("RESTART LAUNCHER", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = NothingTextPrimary)
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val res = ShellHelper.restartSystemUi()
                            onLog("Restart SystemUI: ${res.output}")
                        }
                    },
                    border = BorderStroke(1.dp, NothingBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("RESTART SYSUI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = NothingTextPrimary)
                }
            }
        }

        // Category summary
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "MODULES",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                letterSpacing = 1.5.sp,
                color = NothingTextMuted,
            )
        }

        items(FeatureCategory.entries) { category ->
            val items = FeatureCatalog.byCategory(category)
            val liveCount = items.count { it.isLiveNow }
            val enabled = config.categoryEnabled[category] ?: category.defaultEnabled
            NothingSurfaceCard(modifier = Modifier.clickable { onOpenTweaks() }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(category.title, color = NothingTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(category.subtitle, color = NothingTextMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SCOPE: ${category.primaryScope}  ·  ${items.size} hooks ($liveCount live)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = NothingTextMuted,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (enabled) "ON" else "OFF",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (enabled) NothingGreen else NothingTextMuted,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun NothingSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        color = NothingCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NothingBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

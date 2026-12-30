package io.github.nothinghybrid.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import io.github.nothinghybrid.app.ui.DashboardScreen
import io.github.nothinghybrid.app.ui.FeaturesScreen
import io.github.nothinghybrid.app.ui.HealthScreen
import io.github.nothinghybrid.app.ui.theme.NothingBlack
import io.github.nothinghybrid.app.ui.theme.NothingCard
import io.github.nothinghybrid.app.ui.theme.NothingHybridTheme
import io.github.nothinghybrid.app.ui.theme.NothingRed
import io.github.nothinghybrid.app.ui.theme.NothingTextMuted

private enum class AppTab(val label: String) {
    DASHBOARD("HOME"),
    FEATURES("TWEAKS"),
    HEALTH("HEALTH"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as NothingHybridApp
        app.registerXposedServiceListener()

        setContent {
            NothingHybridTheme {
                NothingHybridRoot(app = app)
            }
        }
    }
}

@Composable
private fun NothingHybridRoot(app: NothingHybridApp) {
    val framework by app.frameworkState.collectAsState()
    val config by app.configState.collectAsState()
    val logs by app.actionLogs.collectAsState()
    var activeTab by remember { mutableStateOf(AppTab.DASHBOARD) }

    Scaffold(
        containerColor = NothingBlack,
        bottomBar = {
            NavigationBar(
                containerColor = NothingCard,
                contentColor = Color.White,
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val icon = when (tab) {
                        AppTab.DASHBOARD -> Icons.Outlined.Dashboard
                        AppTab.FEATURES -> Icons.Outlined.Tune
                        AppTab.HEALTH -> Icons.Outlined.HealthAndSafety
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NothingRed,
                            selectedTextColor = Color.White,
                            unselectedIconColor = NothingTextMuted,
                            unselectedTextColor = NothingTextMuted,
                            indicatorColor = Color(0xFF1F1F1F),
                        ),
                    )
                }
            }
        },
    ) { padding ->
        when (activeTab) {
            AppTab.DASHBOARD -> DashboardScreen(
                modifier = Modifier.padding(padding),
                framework = framework,
                config = config,
                onMasterToggle = app::setMasterEnabled,
                onRequestScopes = app::requestRecommendedScopes,
                onOpenTweaks = { activeTab = AppTab.FEATURES },
                onLog = app::appendLog,
            )

            AppTab.FEATURES -> FeaturesScreen(
                modifier = Modifier.padding(padding),
                config = config,
                onCategoryToggle = app::setCategoryEnabled,
                onFeatureToggle = app::setFeatureEnabled,
                onLauncherConfigUpdate = app::updateLauncherConfig,
                onMotionConfigUpdate = app::updateMotionConfig,
                onSystemUiConfigUpdate = app::updateSystemUiConfig,
                onExtrasConfigUpdate = app::updateExtrasConfig,
                onAddDrawerFolder = app::addDrawerFolder,
                onRemoveDrawerFolder = app::removeDrawerFolder,
                onAddRefreshRule = app::addRefreshRule,
                onRemoveRefreshRule = app::removeRefreshRule,
            )

            AppTab.HEALTH -> HealthScreen(
                modifier = Modifier.padding(padding),
                framework = framework,
                logs = logs,
                onResetCrashGuard = app::resetCrashGuard,
                onExportBackup = app::exportBackupJson,
                onImportBackup = app::importBackupJson,
                onLog = app::appendLog,
            )
        }
    }
}

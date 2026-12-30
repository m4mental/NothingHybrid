package io.github.nothinghybrid.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nothinghybrid.app.FrameworkUiState
import io.github.nothinghybrid.app.ui.theme.NothingBorder
import io.github.nothinghybrid.app.ui.theme.NothingGreen
import io.github.nothinghybrid.app.ui.theme.NothingTextMuted
import io.github.nothinghybrid.app.ui.theme.NothingTextPrimary
import io.github.nothinghybrid.core.Scopes

@Composable
fun HealthScreen(
    modifier: Modifier = Modifier,
    framework: FrameworkUiState,
    logs: List<String>,
    onResetCrashGuard: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "HOOK HEALTH",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 2.sp,
                color = NothingTextPrimary,
            )
            Text(
                text = "CrashGuard & live diagnostic notes",
                color = NothingTextMuted,
                fontSize = 12.sp,
            )
        }

        items(Scopes.ALL) { target ->
            val scoped = target in framework.scopes
            NothingSurfaceCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = target,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = NothingTextPrimary,
                        )
                        Text(
                            text = if (scoped) "Enabled in Vector/LSPosed 2" else "Not yet enabled in scope",
                            fontSize = 11.sp,
                            color = if (scoped) NothingGreen else NothingTextMuted,
                        )
                    }
                    OutlinedButton(
                        onClick = { onResetCrashGuard(target) },
                        border = BorderStroke(1.dp, NothingBorder),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("RESET", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = NothingTextPrimary)
                    }
                }
            }
        }

        item {
            NothingSurfaceCard {
                Text(
                    text = "RECOVERY CHEATSHEET",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = NothingTextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "adb logcat -s NothingHybrid\nadb shell am force-stop com.nothing.launcher",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = NothingTextMuted,
                )
            }
        }

        item {
            NothingSurfaceCard {
                Text(
                    text = "APP EVENT LOG",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = NothingTextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                if (logs.isEmpty()) {
                    Text(
                        text = "No events yet.",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = NothingTextMuted,
                    )
                } else {
                    logs.reversed().forEach { line ->
                        Text(
                            text = line,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = NothingTextMuted,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

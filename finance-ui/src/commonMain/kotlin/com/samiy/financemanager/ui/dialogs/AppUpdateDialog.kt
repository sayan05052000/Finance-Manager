package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.AuroraDialogHeader
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.model.UiUpdateInfo
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUpdateDialog(
    update: UiUpdateInfo,
    currentVersion: String,
    updateProgress: Int?,
    updateStatusMessage: String?,
    updateError: String?,
    onInstallUpdate: (UiUpdateInfo) -> Unit,
    onOpenFallbackUrl: (String) -> Unit,
    onSnooze: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isDownloading = updateProgress != null

    AdaptiveDialogSheet(
        onDismissRequest = { if (!isDownloading) onSnooze() },
        maxWidth = 460.dp,
        maxHeight = 620.dp,
        dismissOnBackPress = !isDownloading,
        dismissOnClickOutside = !isDownloading
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.SystemUpdate,
                title = "New Update Available",
                subtitle = "Installed: v$currentVersion → Ready: v${update.latestVersion}",
                gradientColors = listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFF7C3AED)),
                trailing = {
                    PillChip(
                        label = if (isDownloading) "Downloading" else "v${update.latestVersion}",
                        textColor = Color.White,
                        containerColor = Color.White.copy(alpha = 0.22f),
                        borderColor = Color.White.copy(alpha = 0.36f)
                    )
                },
                onClose = if (!isDownloading) onSnooze else null
            )
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

                if (update.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.bgCardSecondary,
                        border = BorderStroke(0.8.dp, p.borderLuminous)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("What's New", color = p.mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(update.releaseNotes, color = p.textSecondary, fontSize = 12.5.sp)
                        }
                    }
                }

                if (isDownloading) {
                    val frac = if (updateProgress in 0..100) updateProgress / 100f else 0.35f
                    AnimatedLinearProgressBar(
                        progress = frac,
                        color = p.accentCyan,
                        trackColor = p.bgPill,
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                    Text(
                        updateStatusMessage?.takeIf { it.isNotBlank() }
                            ?: if (updateProgress in 0..100) "Downloading update… $updateProgress%" else "Downloading update…",
                        color = p.mint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (!updateStatusMessage.isNullOrBlank()) {
                    Text(updateStatusMessage, color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                if (!updateError.isNullOrBlank()) {
                    Text(updateError, color = p.rose, fontSize = 12.sp)
                }

                if (update.isWindows) {
                    Text(
                        "If Windows shows 'Windows protected your PC', click More info → Run anyway.",
                        color = p.textMuted,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.height(2.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isDownloading) {
                        OutlinedButton(
                            onClick = onSnooze,
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text("Later", color = p.textMuted, fontSize = 12.sp)
                        }
                    }
                    if (!updateError.isNullOrBlank() && update.fallbackUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenFallbackUrl(update.fallbackUrl) },
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text("Open Download Page", color = p.sky, fontSize = 12.sp)
                        }
                    }
                    Button(
                        enabled = !isDownloading,
                        onClick = { onInstallUpdate(update) },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(
                            if (isDownloading) "Downloading…" else "Update Now",
                            color = p.onColor(p.accentCyan),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

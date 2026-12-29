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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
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

    Dialog(
        onDismissRequest = { if (!isDownloading) onSnooze() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading
        )
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.3.dp, p.accentCyan),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f)
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.greenBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(FinMngrIcons.SystemUpdate, null, tint = p.accentCyan, modifier = Modifier.size(21.dp))
                        }
                        Column {
                            Text(
                                "New Update Available",
                                color = p.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Installed: v$currentVersion → Ready: v${update.latestVersion}",
                                color = p.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    PillChip(
                        label = if (isDownloading) "Downloading" else "v${update.latestVersion}",
                        textColor = p.onAccent,
                        containerColor = p.accentCyan
                    )
                }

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
                            color = p.onAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

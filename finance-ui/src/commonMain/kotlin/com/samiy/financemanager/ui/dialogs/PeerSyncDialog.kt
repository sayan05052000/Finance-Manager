package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.AppPinSecurity
import com.samiy.financemanager.core.PeerDiscoveryInfo
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeerSyncDialog(
    localIps: List<String>,
    hostPort: Int,
    pairingCode: String,
    hasPin: Boolean,
    isAuthenticatedSession: Boolean,
    signedInEmail: String = "",
    sheetSyncEnabled: Boolean = true,
    driveSyncEnabled: Boolean = true,
    onToggleDriveSync: ((Boolean) -> Unit)? = null,
    onSyncGoogleDrive: (suspend () -> Result<String>)? = null,
    onOpenGoogleSetup: (() -> Unit)? = null,
    onRefreshPairingCode: () -> Unit,
    onDiscoverPeers: suspend () -> List<PeerDiscoveryInfo>,
    onIsPeerPaired: (deviceId: String) -> Boolean,
    onSyncWithPeer: suspend (hostIp: String, port: Int, pairingCode: String?) -> Result<String>,
    onOpenChangePin: () -> Unit,
    onLockNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var driveSyncing by remember { mutableStateOf(false) }
    var peers by remember { mutableStateOf<List<PeerDiscoveryInfo>>(emptyList()) }
    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf(PeerSyncProtocol.DEFAULT_TCP_PORT.toString()) }
    var codeInput by remember { mutableStateOf("") }
    var selectedPeer by remember { mutableStateOf<PeerDiscoveryInfo?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    fun scanLan() {
        if (scanning) return
        scope.launch {
            scanning = true
            statusText = null
            val found = runCatching { onDiscoverPeers() }.getOrDefault(emptyList())
            peers = found
            if (found.isNotEmpty() && selectedPeer == null) {
                selectedPeer = found.first()
                manualIp = found.first().hostIp
                manualPort = found.first().port.toString()
            }
            scanning = false
        }
    }

    LaunchedEffect(Unit) { scanLan() }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 540.dp, maxHeight = 720.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0284C7), Color(0xFF4F46E5), Color(0xFF0D9488)),
                            start = Offset.Zero,
                            end = Offset(920f, 220f)
                        )
                    )
            ) {
                DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.88f)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.20f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(FinMngrIcons.Devices, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wi-Fi Sync & Security", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "Direct Android ↔ Windows sync & optional Drive backup",
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (isAuthenticatedSession) {
                        Spacer(Modifier.width(8.dp))
                        PillChip(
                            label = "Lock",
                            textColor = Color.White,
                            containerColor = Color.White.copy(alpha = 0.22f),
                            borderColor = Color.White.copy(alpha = 0.36f),
                            onClick = {
                                onDismiss()
                                onLockNow()
                            }
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(18.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCard(tone = CardTone.EMERALD, contentPadding = 12.dp) {
                        Text(
                            "Google Drive Sync (Same Account Only)",
                            color = p.mint,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (signedInEmail.isNotBlank()) "Signed-in account: $signedInEmail"
                            else "Not signed in to a Google account",
                            color = p.textPrimary,
                            fontSize = 12.sp
                        )
                        Text(
                            if (sheetSyncEnabled) "Google Sheet Sync: Enabled (${signedInEmail.ifBlank { "Owner" }})"
                            else if (driveSyncEnabled) "Google Sheet Sync: Disabled — Google Drive Sync is ON (optional)."
                            else "Google Drive Sync: Off (optional) — data stays local or synced via LAN.",
                            color = if (sheetSyncEnabled || driveSyncEnabled) p.textMuted else p.amber,
                            fontSize = 11.sp
                        )
                        if (!sheetSyncEnabled && onToggleDriveSync != null) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Google Drive Backup & Sync",
                                    color = p.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = driveSyncEnabled,
                                    onCheckedChange = onToggleDriveSync,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = p.onColor(p.mint),
                                        checkedTrackColor = p.mint
                                    )
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onSyncGoogleDrive != null && (sheetSyncEnabled || driveSyncEnabled)) {
                                Button(
                                    enabled = !driveSyncing && !syncing,
                                    onClick = {
                                        scope.launch {
                                            driveSyncing = true
                                            statusText = null
                                            val res = onSyncGoogleDrive()
                                            driveSyncing = false
                                            res.onSuccess { msg ->
                                                statusIsError = false
                                                statusText = msg
                                            }.onFailure { err ->
                                                statusIsError = true
                                                statusText = err.message ?: "Google Drive sync failed"
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = p.mint)
                                ) {
                                    if (driveSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = p.onColor(p.mint))
                                        Spacer(Modifier.width(6.dp))
                                    } else {
                                        Icon(FinMngrIcons.CloudSync, null, tint = p.onColor(p.mint), modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(if (driveSyncing) "Syncing Drive…" else "Sync via Google Drive", color = p.onColor(p.mint), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (onOpenGoogleSetup != null) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenGoogleSetup()
                                    },
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Text("Account / Drive Setup", color = p.textPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (isAuthenticatedSession) {
                        GlassCard(tone = CardTone.SKY, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("This Device (Ready for Incoming Sync)", color = p.sky, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                IconButton(onClick = onRefreshPairingCode, modifier = Modifier.size(28.dp)) {
                                    Icon(FinMngrIcons.Refresh, "New Pairing Code", tint = p.sky, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Address: ${localIps.joinToString(", ").ifBlank { "Connect to Wi-Fi / Hotspot" }} : $hostPort",
                                color = p.textPrimary,
                                fontSize = 12.sp
                            )
                            Text(
                                "Pairing Code: ${pairingCode.ifBlank { "—" }}",
                                color = p.mint,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nearby Devices on Wi-Fi", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        PillChip(
                            label = if (scanning) "Scanning…" else "Scan LAN",
                            textColor = p.accentCyan,
                            containerColor = p.accentBg,
                            onClick = { scanLan() }
                        )
                    }

                    if (peers.isEmpty() && !scanning) {
                        Text(
                            "No peers auto-discovered yet. Ensure both devices are on the same Wi-Fi/hotspot or enter the peer IP below.",
                            color = p.textMuted,
                            fontSize = 11.5.sp
                        )
                    } else {
                        peers.forEach { peer ->
                            val isSelected = selectedPeer?.deviceId == peer.deviceId
                            val isPaired = onIsPeerPaired(peer.deviceId)
                            GlassCard(
                                tone = if (isSelected) CardTone.EMERALD else CardTone.NEUTRAL,
                                contentPadding = 10.dp,
                                onClick = {
                                    selectedPeer = peer
                                    manualIp = peer.hostIp
                                    manualPort = peer.port.toString()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peer.deviceName.ifBlank { "FinMngr Peer" }, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${peer.hostIp}:${peer.port}", color = p.textMuted, fontSize = 11.sp)
                                    }
                                    PillChip(
                                        label = if (isPaired) "Paired ✓" else "Enter Code",
                                        textColor = if (isPaired) p.mint else p.amber,
                                        containerColor = if (isPaired) p.greenBg else p.amberBg
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ObsidianTextField("Peer IP Address", manualIp, { manualIp = it }, modifier = Modifier.weight(1.5f), placeholder = "192.168.1.x")
                        ObsidianTextField("Port", manualPort, { manualPort = it.filter { c -> c.isDigit() } }, modifier = Modifier.weight(0.8f), keyboardType = KeyboardType.Number)
                    }

                    val selectedPaired = selectedPeer?.let { onIsPeerPaired(it.deviceId) } == true
                    ObsidianTextField(
                        label = if (selectedPaired) "Pairing Code (Optional — Already Paired)" else "6-Digit Pairing Code (Shown on Peer)",
                        value = codeInput,
                        onValueChange = { codeInput = it.filter { c -> c.isDigit() }.take(6) },
                        placeholder = if (selectedPaired) "Leave blank for 1-tap sync" else "e.g. 482913",
                        keyboardType = KeyboardType.Number
                    )

                    if (!statusText.isNullOrBlank()) {
                        Text(
                            statusText!!,
                            color = if (statusIsError) p.rose else p.mint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (isAuthenticatedSession) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenChangePin()
                                },
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Icon(FinMngrIcons.VpnKey, null, tint = p.amber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (hasPin) "Change Shared PIN" else "Set Shared PIN", color = p.textPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !syncing && manualIp.isNotBlank(),
                        onClick = {
                            val parsedPort = manualPort.trim().toIntOrNull()
                            if (manualPort.isNotBlank() && (parsedPort == null || parsedPort !in 1..65535)) {
                                statusIsError = true
                                statusText = "Enter a valid port (1–65535)"
                                return@Button
                            }
                            scope.launch {
                                syncing = true
                                statusText = null
                                val port = parsedPort ?: PeerSyncProtocol.DEFAULT_TCP_PORT
                                val res = onSyncWithPeer(manualIp.trim(), port, codeInput.trim().takeIf { it.isNotEmpty() })
                                syncing = false
                                res.onSuccess { msg ->
                                    statusIsError = false
                                    statusText = msg
                                    codeInput = ""
                                }.onFailure { err ->
                                    statusIsError = true
                                    statusText = err.message ?: "Peer sync failed"
                                }
                            }
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        if (syncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = p.onColor(p.accentCyan))
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(FinMngrIcons.Sync, null, tint = p.onColor(p.accentCyan), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (syncing) "Syncing…" else "Sync With Peer", color = p.onColor(p.accentCyan), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

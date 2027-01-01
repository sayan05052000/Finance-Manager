package com.samiy.financemanager.ui
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformTooltip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.components.tourAnchor
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiUpdateInfo
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.tabAccent
import com.samiy.financemanager.ui.theme.tabAccentBg

@Composable
internal fun FinMngrTopBar(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean,
    authLabel: String,
    compactHeader: Boolean,
    hasPin: Boolean,
    sheetSyncEnabled: Boolean,
    driveSyncEnabled: Boolean = true,
    allowVitalTableManagement: Boolean,
    onSyncClick: () -> Unit,
    onPeerSyncClick: () -> Unit,
    onCategoriesClick: () -> Unit,
    onLockClick: () -> Unit,
    onQueueClick: () -> Unit,
    onCyclePillClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onThemeClick: () -> Unit,
    onOpenThemesClick: () -> Unit = onThemeClick,
    onAssistantClick: () -> Unit = {},
    onOpenGuideClick: () -> Unit = {},
    onStartTourClick: () -> Unit = {},
    availableUpdate: UiUpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    onInstallUpdateClick: (UiUpdateInfo) -> Unit = {},
    onCheckForUpdateClick: () -> Unit = {},
    showCycleStrip: Boolean = true,
    showInlineCyclePill: Boolean = false,
    activeTab: FinMngrTab = FinMngrTab.OVERVIEW,
    showWideHeader: Boolean = false,
    onAuthClick: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val themePreset = FinMngrThemeTokens.preset
    val cyc = snapshot.currentCycle
    val spendFrac = if (cyc.budget > 0) (cyc.totalSpend / cyc.budget).toFloat().coerceIn(0f, 1f) else 0f
    val animHeaderStart by animateColorAsState(p.headerStart, tween(240), label = "hdr_start")
    val animHeaderEnd by animateColorAsState(p.headerEnd, tween(240), label = "hdr_end")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(animHeaderStart, animHeaderEnd)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .then(
                    if (showWideHeader) Modifier.height(58.dp).padding(horizontal = 24.dp)
                    else Modifier.padding(horizontal = if (compactHeader) 12.dp else 18.dp, vertical = 10.dp)
                ),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (showWideHeader) {
                        val activeCol = tabAccent(activeTab, p)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tabAccentBg(activeTab, p)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tabIcon(activeTab),
                                    contentDescription = null,
                                    tint = activeCol,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = when (activeTab) {
                                    FinMngrTab.ACCOUNTS -> "Accounts & Planning"
                                    else -> activeTab.label
                                },
                                color = p.textPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showInlineCyclePill) {
                            val pillTint = if (cyc.remainder < 0) p.rose else p.textSecondary
                            val shortMonth = cyc.cycleMonth.substringBefore(' ').take(3).ifBlank { "Cycle" }
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (cyc.remainder < 0) p.redBg else p.bgCardSecondary,
                                modifier = Modifier
                                    .tourAnchor(TourTarget.CYCLE_STRIP)
                                    .clip(RoundedCornerShape(100.dp))
                                    .platformHandPointer()
                                    .clickable(onClick = onCyclePillClick)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(if (cyc.remainder < 0) p.rose else p.accentCyan)
                                    )
                                    TnumText(
                                        text = "$shortMonth · ${cyc.daysLeft}d left · ${FinMngrFormat.formatCompactInr(cyc.canSpendPerDay, privacyMasked)}/d",
                                        color = pillTint,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    } else {
                        FinMngrBrandMark(size = 32.dp)
                        Column {
                            Text("FinMngr", color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            if (activeTab == FinMngrTab.OVERVIEW) {
                                val shortMonth = cyc.cycleMonth.substringBefore(' ').take(3).ifBlank { "Cycle" }
                                Text(
                                    text = "$shortMonth · ${cyc.daysLeft}d left",
                                    color = p.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            } else {
                                TnumText(
                                    text = FinMngrFormat.formatInr(snapshot.estimatedNetWorth, privacyMasked, 0),
                                    color = p.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (showWideHeader && sheetSyncEnabled && snapshot.pendingQueueCount > 0) {
                        PlatformTooltip("${snapshot.pendingQueueCount} unsynced edits waiting to upload") {
                            PillChip(
                                label = "${snapshot.pendingQueueCount} pending",
                                textColor = p.amber,
                                containerColor = p.amberBg,
                                dotColor = p.amber,
                                minTouchHeight = 34.dp,
                                onClick = onQueueClick
                            )
                        }
                    }
                    if (isSyncing && (sheetSyncEnabled || driveSyncEnabled)) {
                        Box(modifier = Modifier.padding(horizontal = 2.dp)) {
                            SyncSpinningIcon(isSyncing = true, p = p)
                        }
                    }
                    val chatShape = RoundedCornerShape(100.dp)
                    PlatformTooltip("Private Offline Chat Assistant (100% Local)") {
                        Surface(
                            shape = chatShape,
                            color = Color.Transparent,
                            border = BorderStroke(0.85.dp, p.accentCyan.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .tourAnchor(TourTarget.CHAT_BUTTON)
                                .height(34.dp)
                                .clip(chatShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            p.accentBg,
                                            if (p.isDark) p.purpleBg else p.blueBg
                                        )
                                    )
                                )
                                .platformHandPointer()
                                .clickable(onClick = onAssistantClick)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = if (compactHeader) 11.dp else 13.dp)
                            ) {
                                Icon(
                                    imageVector = FinMngrIcons.AutoAwesome,
                                    contentDescription = "Offline Chat Assistant",
                                    tint = p.accentCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Ask",
                                    color = p.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    val guideShape = RoundedCornerShape(100.dp)
                    PlatformTooltip("User Guide & Interactive Tour") {
                        Surface(
                            shape = guideShape,
                            color = p.bgCardSecondary,
                            modifier = Modifier
                                .tourAnchor(TourTarget.GUIDE_BUTTON)
                                .height(34.dp)
                                .clip(guideShape)
                                .platformHandPointer()
                                .clickable(onClick = onOpenGuideClick)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (compactHeader) 0.dp else 5.dp),
                                modifier = Modifier.padding(horizontal = if (compactHeader) 9.dp else 12.dp)
                            ) {
                                Icon(
                                    imageVector = FinMngrIcons.MenuBook,
                                    contentDescription = "User Guide & Tour",
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                if (!compactHeader) {
                                    Text(
                                        text = "Guide",
                                        color = p.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    PlatformTooltip("Switch Theme (${themePreset.label})") {
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(0.85.dp, p.violet.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .size(34.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(p.purpleBg, p.blueBg)
                                    )
                                )
                                .platformHandPointer()
                                .clickable(onClick = onOpenThemesClick)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = FinMngrIcons.Palette,
                                    contentDescription = "Switch Theme",
                                    tint = if (p.isDark) Color(0xFFD6C2FF) else p.violet,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    val iconBtnSize = 34.dp
                    var overflowOpen by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.tourAnchor(TourTarget.MENU_BUTTON)) {
                        PlatformTooltip("More actions & settings") {
                            IconButton(
                                onClick = { overflowOpen = true },
                                modifier = Modifier.size(iconBtnSize).platformHandPointer()
                            ) {
                                Box {
                                    Icon(
                                        imageVector = FinMngrIcons.MoreVert,
                                        contentDescription = "More tools",
                                        tint = p.textSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (availableUpdate != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(7.dp)
                                                .clip(androidx.compose.foundation.shape.CircleShape)
                                                .background(p.accentCyan)
                                        )
                                    }
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = overflowOpen,
                            onDismissRequest = { overflowOpen = false },
                            containerColor = p.bgCard
                        ) {
                            if (availableUpdate != null) {
                                DropdownMenuItem(
                                    text = { Text("Update to v${availableUpdate.latestVersion}", color = p.accentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(FinMngrIcons.SystemUpdate, null, tint = p.accentCyan, modifier = Modifier.size(18.dp)) },
                                    onClick = { overflowOpen = false; onInstallUpdateClick(availableUpdate) }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(if (isCheckingUpdate) "Checking updates…" else "Check for Updates", color = p.textPrimary, fontSize = 13.sp) },
                                    leadingIcon = { Icon(FinMngrIcons.SystemUpdate, null, tint = p.mint, modifier = Modifier.size(18.dp)) },
                                    onClick = { overflowOpen = false; onCheckForUpdateClick() }
                                )
                            }
                            if (sheetSyncEnabled || driveSyncEnabled) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (sheetSyncEnabled) "Sync Sheet & Drive" else "Sync Google Drive",
                                            color = p.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = { SyncSpinningIcon(isSyncing = isSyncing, p = p) },
                                    onClick = { overflowOpen = false; onSyncClick() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Drive & Wi-Fi Sync", color = p.textPrimary, fontSize = 13.sp) },
                                leadingIcon = { Icon(FinMngrIcons.Devices, null, tint = p.sky, modifier = Modifier.size(18.dp)) },
                                onClick = { overflowOpen = false; onPeerSyncClick() }
                            )
                            HorizontalDivider(
                                color = p.border,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            DropdownMenuItem(
                                text = { Text(if (privacyMasked) "Show Balances" else "Hide Balances", color = p.textPrimary, fontSize = 13.sp) },
                                leadingIcon = {
                                    Icon(
                                        if (privacyMasked) FinMngrIcons.VisibilityOff else FinMngrIcons.Visibility,
                                        null,
                                        tint = if (privacyMasked) p.amber else p.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = { overflowOpen = false; onPrivacyClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (allowVitalTableManagement) "Categories & Setup" else "Manage Categories", color = p.textPrimary, fontSize = 13.sp) },
                                leadingIcon = { Icon(FinMngrIcons.Category, null, tint = p.accentCyan, modifier = Modifier.size(18.dp)) },
                                onClick = { overflowOpen = false; onCategoriesClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (hasPin) "Lock App" else "Set Security PIN", color = if (hasPin) p.textPrimary else p.amber, fontSize = 13.sp) },
                                leadingIcon = { Icon(FinMngrIcons.Lock, null, tint = if (hasPin) p.textSecondary else p.amber, modifier = Modifier.size(18.dp)) },
                                onClick = { overflowOpen = false; onLockClick() }
                            )
                            HorizontalDivider(
                                color = p.border,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            DropdownMenuItem(
                                text = { Text("Themes (${themePreset.label})", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(FinMngrIcons.Palette, null, tint = p.accentCyan, modifier = Modifier.size(18.dp)) },
                                onClick = { overflowOpen = false; onOpenThemesClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (p.isDark) "Quick Switch: Light" else "Quick Switch: Dark", color = p.textSecondary, fontSize = 13.sp) },
                                leadingIcon = { Icon(FinMngrIcons.Brightness6, null, tint = p.textSecondary, modifier = Modifier.size(18.dp)) },
                                onClick = { overflowOpen = false; onThemeClick() }
                            )
                            DropdownMenuItem(
                                text = { Text("Interactive App Tour", color = p.violet, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(FinMngrIcons.Explore, null, tint = p.violet, modifier = Modifier.size(18.dp)) },
                                onClick = { overflowOpen = false; onStartTourClick() }
                            )
                        }
                    }

                    val authShape = androidx.compose.foundation.shape.CircleShape
                    val displayAuth = if (compactHeader) {
                        val handle = authLabel.substringBefore('@').trim()
                        if (handle.isEmpty() || handle.equals("Sign In", true)) "?"
                        else handle.first().uppercaseChar().toString()
                    } else {
                        authLabel.substringBefore('@').ifBlank { authLabel }.take(12)
                    }
                    PlatformTooltip("Google Account, Drive Sync & Workspace ($authLabel)") {
                        Surface(
                            shape = if (compactHeader) authShape else RoundedCornerShape(100.dp),
                            color = p.accentBg,
                            modifier = Modifier
                                .tourAnchor(TourTarget.AUTH_BUTTON)
                                .then(if (compactHeader) Modifier.size(34.dp) else Modifier.height(34.dp))
                                .clip(if (compactHeader) authShape else RoundedCornerShape(100.dp))
                                .platformHandPointer()
                                .clickable(onClick = onAuthClick)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayAuth,
                                    color = p.accentCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (compactHeader) Modifier else Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showCycleStrip && !showInlineCyclePill,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                val stripShape = RoundedCornerShape(10.dp)
                Surface(
                    shape = stripShape,
                    color = p.bgCardSecondary,
                    modifier = Modifier.padding(top = 8.dp).tourAnchor(TourTarget.CYCLE_STRIP).fillMaxWidth().clip(stripShape).platformHandPointer().clickable(onClick = onCyclePillClick)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${cyc.cycleMonth.ifBlank { "Active Cycle" }} · ${cyc.daysLeft}d left",
                                color = p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TnumText(
                                text = "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 0)}/day",
                                color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        AnimatedLinearProgressBar(
                            progress = spendFrac,
                            color = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                            trackColor = p.bgPill,
                            modifier = Modifier.fillMaxWidth().height(2.5.dp)
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(p.border))
    }
}

@Composable
private fun FinMngrBrandMark(
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val shieldFillTop = if (p.isDark) Color(0xFF0B1419) else Color(0xFF0D2421)
    val shieldFillBottom = if (p.isDark) Color(0xFF0A2E25) else Color(0xFF0F3B31)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.06f)
                cubicTo(w * 0.67f, h * 0.075f, w * 0.82f, h * 0.13f, w * 0.90f, h * 0.21f)
                lineTo(w * 0.90f, h * 0.50f)
                cubicTo(w * 0.90f, h * 0.72f, w * 0.72f, h * 0.86f, w * 0.50f, h * 0.95f)
                cubicTo(w * 0.28f, h * 0.86f, w * 0.10f, h * 0.72f, w * 0.10f, h * 0.50f)
                lineTo(w * 0.10f, h * 0.21f)
                cubicTo(w * 0.18f, h * 0.13f, w * 0.33f, h * 0.075f, w * 0.50f, h * 0.06f)
                close()
            }
            drawPath(path = shield, color = shieldFillTop)
            clipPath(shield) {
                val facet = Path().apply {
                    moveTo(w * 0.10f, h * 0.74f)
                    lineTo(w * 0.90f, h * 0.22f)
                    lineTo(w * 0.90f, h * 0.96f)
                    lineTo(w * 0.10f, h * 0.96f)
                    close()
                }
                drawPath(path = facet, color = shieldFillBottom.copy(alpha = 0.92f))
            }
            drawPath(
                path = shield,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF10B981), Color(0xFF2DD4BF)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                style = Stroke(width = w * 0.065f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "₹",
            color = Color(0xFFE6FFF6),
            fontSize = (size.value * 0.48f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun SyncSpinningIcon(
    isSyncing: Boolean,
    p: com.samiy.financemanager.ui.theme.FinMngrPalette
) {
    if (isSyncing) {
        val rotation by rememberInfiniteTransition(label = "sync_spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sync_deg"
        )
        Icon(
            imageVector = FinMngrIcons.Sync,
            contentDescription = "Sync",
            tint = p.accentCyan,
            modifier = Modifier.size(19.dp).rotate(rotation)
        )
    } else {
        Icon(
            imageVector = FinMngrIcons.Sync,
            contentDescription = "Sync",
            tint = p.textSecondary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
internal fun MobileBottomBar(
    activeTab: FinMngrTab,
    holdingsEnabled: Boolean = true,
    upcomingDueCount: Int = 0,
    pendingQueueCount: Int = 0,
    onQuickAdd: () -> Unit = {},
    onSelectTab: (FinMngrTab) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val visibleTabs = remember(holdingsEnabled) {
        FinMngrTab.entries.filter { holdingsEnabled || it != FinMngrTab.HOLDINGS }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = p.bgCard.copy(alpha = 0.97f),
            border = BorderStroke(0.85.dp, p.borderLuminous),
            shadowElevation = 12.dp,
            modifier = Modifier.weight(1f).height(60.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleTabs.forEach { tab ->
                    val selected = tab == activeTab
                    val tColor = tabAccent(tab, p)
                    val tBg = tabAccentBg(tab, p)
                    val anchorMod = when (tab) {
                        FinMngrTab.OVERVIEW -> Modifier.tourAnchor(TourTarget.OVERVIEW_TAB)
                        FinMngrTab.CYCLE -> Modifier.tourAnchor(TourTarget.CYCLE_TAB)
                        FinMngrTab.HOLDINGS -> Modifier.tourAnchor(TourTarget.HOLDINGS_TAB)
                        FinMngrTab.LEDGER -> Modifier.tourAnchor(TourTarget.LEDGER_TAB)
                        FinMngrTab.ACCOUNTS -> Modifier.tourAnchor(TourTarget.ACCOUNTS_TAB)
                    }
                    val animBg by animateColorAsState(
                        targetValue = if (selected) tBg else Color.Transparent,
                        animationSpec = tween(durationMillis = 200),
                        label = "dock_bg_${tab.name}"
                    )
                    val animFg by animateColorAsState(
                        targetValue = if (selected) tColor else p.textMuted,
                        animationSpec = tween(durationMillis = 180),
                        label = "dock_fg_${tab.name}"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = anchorMod
                            .weight(1f)
                            .clip(RoundedCornerShape(100.dp))
                            .platformHandPointer()
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 5.dp, horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(animBg)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tabIcon(tab),
                                contentDescription = tab.label,
                                tint = animFg,
                                modifier = Modifier.size(18.dp)
                            )
                            val showDot = (tab == FinMngrTab.OVERVIEW && upcomingDueCount > 0) ||
                                (tab == FinMngrTab.LEDGER && pendingQueueCount > 0)
                            if (showDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(6.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(p.amber)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = animFg,
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .tourAnchor(TourTarget.ADD_BUTTON)
                .size(58.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Brush.linearGradient(listOf(p.accentCyan, p.sky, p.violet)))
                .platformHandPointer()
                .clickable(onClick = onQuickAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = FinMngrIcons.Add,
                contentDescription = "Quick Add",
                tint = p.onColor(p.accentCyan),
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
internal fun DesktopNavRail(
    activeTab: FinMngrTab,
    appVersion: String,
    allowVitalTableManagement: Boolean,
    holdingsEnabled: Boolean = true,
    expandedSidebar: Boolean = false,
    upcomingDueCount: Int = 0,
    pendingQueueCount: Int = 0,
    onSelectTab: (FinMngrTab) -> Unit,
    onQuickAdd: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenThemes: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenGuide: () -> Unit = {}
) {
    val p = FinMngrThemeTokens.palette
    val visibleTabs = remember(holdingsEnabled) {
        FinMngrTab.entries.filter { holdingsEnabled || it != FinMngrTab.HOLDINGS }
    }
    if (expandedSidebar) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(220.dp)
                    .background(p.bgSidebar),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 18.dp)
                ) {
                    FinMngrBrandMark(size = 32.dp)
                    Column {
                        Text(
                            "FinMngr",
                            color = p.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        )
                        Text(
                            "v$appVersion",
                            color = p.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(p.border))
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                Box(
                    modifier = Modifier
                        .tourAnchor(TourTarget.ADD_BUTTON)
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(p.accentCyan, p.sky, p.violet)))
                        .platformHandPointer()
                        .clickable(onClick = onQuickAdd),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(FinMngrIcons.Add, null, tint = p.onColor(p.accentCyan), modifier = Modifier.size(18.dp))
                        Text(
                            "Quick Add",
                            color = p.onColor(p.accentCyan),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "WORKSPACE",
                    color = p.textMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.85.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
                visibleTabs.forEachIndexed { idx, tab ->
                    val selected = tab == activeTab
                    val tColor = tabAccent(tab, p)
                    val tBg = tabAccentBg(tab, p)
                    val anchorMod = when (tab) {
                        FinMngrTab.OVERVIEW -> Modifier.tourAnchor(TourTarget.OVERVIEW_TAB)
                        FinMngrTab.CYCLE -> Modifier.tourAnchor(TourTarget.CYCLE_TAB)
                        FinMngrTab.HOLDINGS -> Modifier.tourAnchor(TourTarget.HOLDINGS_TAB)
                        FinMngrTab.LEDGER -> Modifier.tourAnchor(TourTarget.LEDGER_TAB)
                        FinMngrTab.ACCOUNTS -> Modifier.tourAnchor(TourTarget.ACCOUNTS_TAB)
                    }
                    val animBg by animateColorAsState(
                        targetValue = if (selected) tBg else Color.Transparent,
                        animationSpec = tween(180),
                        label = "side_bg_${tab.name}"
                    )
                    val animFg by animateColorAsState(
                        targetValue = if (selected) p.textPrimary else p.textSecondary,
                        animationSpec = tween(170),
                        label = "side_fg_${tab.name}"
                    )
                    PlatformTooltip("${tab.label} (Ctrl+${idx + 1})") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = anchorMod
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(animBg)
                            .platformHandPointer()
                            .clickable { onSelectTab(tab) }
                            .padding(start = 6.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (selected) tColor else Color.Transparent)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) tColor.copy(alpha = 0.18f) else p.bgCardSecondary.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                tabIcon(tab),
                                contentDescription = tab.label,
                                tint = if (selected) tColor else p.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (tab == FinMngrTab.ACCOUNTS) "Accounts" else tab.label,
                            color = animFg,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        val badgeCount = when {
                            tab == FinMngrTab.OVERVIEW && upcomingDueCount > 0 -> upcomingDueCount
                            tab == FinMngrTab.LEDGER && pendingQueueCount > 0 -> pendingQueueCount
                            else -> 0
                        }
                        if (badgeCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (tab == FinMngrTab.OVERVIEW) p.amberBg else p.blueBg
                            ) {
                                TnumText(
                                    text = "$badgeCount",
                                    color = if (tab == FinMngrTab.OVERVIEW) p.amber else p.sky,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "^${idx + 1}",
                                color = p.textMuted.copy(alpha = 0.55f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    }
                }
                Spacer(Modifier.weight(1f))
                HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .platformHandPointer()
                        .clickable(onClick = onOpenCommandPalette)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(FinMngrIcons.Search, "Command Palette", tint = p.textSecondary, modifier = Modifier.size(17.dp))
                        Text("Search", color = p.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = p.bgPill,
                        border = BorderStroke(0.6.dp, p.border)
                    ) {
                        Text(
                            "Ctrl+K",
                            color = p.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .platformHandPointer()
                        .clickable(onClick = onOpenCategories)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(FinMngrIcons.Category, "Manage Categories", tint = p.textMuted, modifier = Modifier.size(17.dp))
                    Text(
                        if (allowVitalTableManagement) "Categories & Setup" else "Categories",
                        color = p.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .platformHandPointer()
                        .clickable(onClick = onOpenThemes)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(FinMngrIcons.Palette, "Themes", tint = p.textMuted, modifier = Modifier.size(17.dp))
                    Text(
                        "Themes",
                        color = p.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                }
            }
            Box(modifier = Modifier.fillMaxHeight().width(0.8.dp).background(p.border))
        }
        return
    }
    Row(modifier = Modifier.fillMaxHeight()) {
        NavigationRail(
            containerColor = p.bgSidebar,
            modifier = Modifier.fillMaxHeight().width(86.dp),
            header = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)
                ) {
                    FinMngrBrandMark(size = 40.dp)
                    Spacer(Modifier.height(4.dp))
                    Text("v$appVersion", color = p.textMuted, fontSize = 10.sp)
                    Spacer(Modifier.height(10.dp))
                    PlatformTooltip("Quick Add (Ctrl+N)") {
                        SmallFloatingActionButton(
                            onClick = onQuickAdd,
                            containerColor = p.accentCyan,
                            contentColor = p.onColor(p.accentCyan),
                            shape = RoundedCornerShape(14.dp),
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                            modifier = Modifier.tourAnchor(TourTarget.ADD_BUTTON).platformHandPointer()
                        ) {
                            Icon(FinMngrIcons.Add, "Quick Add")
                        }
                    }
                }
            }
        ) {
            visibleTabs.forEach { tab ->
                val selected = tab == activeTab
                val anchorMod = when (tab) {
                    FinMngrTab.OVERVIEW -> Modifier.tourAnchor(TourTarget.OVERVIEW_TAB)
                    FinMngrTab.CYCLE -> Modifier.tourAnchor(TourTarget.CYCLE_TAB)
                    FinMngrTab.HOLDINGS -> Modifier.tourAnchor(TourTarget.HOLDINGS_TAB)
                    FinMngrTab.LEDGER -> Modifier.tourAnchor(TourTarget.LEDGER_TAB)
                    FinMngrTab.ACCOUNTS -> Modifier.tourAnchor(TourTarget.ACCOUNTS_TAB)
                }
                NavigationRailItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                    label = { Text(tab.label, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    modifier = anchorMod.platformHandPointer(),
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = p.accentCyan,
                        selectedTextColor = p.accentCyan,
                        indicatorColor = p.accentBg,
                        unselectedIconColor = p.textMuted,
                        unselectedTextColor = p.textMuted
                    )
                )
            }
            Spacer(Modifier.weight(1f))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Box(modifier = Modifier.width(34.dp).height(0.8.dp).background(p.border))
                Spacer(Modifier.height(4.dp))
                PlatformTooltip("Command Palette (Ctrl+K)") {
                    IconButton(onClick = onOpenCommandPalette, modifier = Modifier.platformHandPointer()) {
                        Icon(FinMngrIcons.Search, "Command Palette (Ctrl+K)", tint = p.textSecondary)
                    }
                }
                PlatformTooltip(if (allowVitalTableManagement) "Categories & Setup" else "Manage Categories") {
                    IconButton(onClick = onOpenCategories, modifier = Modifier.platformHandPointer()) {
                        Icon(FinMngrIcons.Category, "Manage Categories", tint = p.sky)
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(p.border))
    }
}

private fun tabIcon(tab: FinMngrTab) = when (tab) {
    FinMngrTab.OVERVIEW -> FinMngrIcons.Dashboard
    FinMngrTab.CYCLE -> FinMngrIcons.Schedule
    FinMngrTab.HOLDINGS -> FinMngrIcons.ShowChart
    FinMngrTab.LEDGER -> FinMngrIcons.ReceiptLong
    FinMngrTab.ACCOUNTS -> FinMngrIcons.AccountBalance
}

@Composable
internal fun UnauthorizedGate(
    title: String,
    reason: String,
    buttonText: String,
    onAction: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Box(modifier = Modifier.fillMaxSize().background(p.bgCanvas), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.padding(24.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(FinMngrIcons.Lock, null, tint = p.accentCyan, modifier = Modifier.size(42.dp))
                Text(title, color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                if (reason.isNotBlank()) {
                    Text(reason, color = p.textSecondary, fontSize = 13.sp)
                }
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                    modifier = Modifier.platformHandPointer()
                ) {
                    Text(buttonText, color = p.onAccent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

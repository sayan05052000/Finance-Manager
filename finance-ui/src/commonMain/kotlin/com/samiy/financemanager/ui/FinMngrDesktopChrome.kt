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

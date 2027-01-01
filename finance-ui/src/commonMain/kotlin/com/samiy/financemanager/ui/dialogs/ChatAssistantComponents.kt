package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.OfflineChatAction
import com.samiy.financemanager.core.OfflineChatContext
import com.samiy.financemanager.core.OfflineChatDraft
import com.samiy.financemanager.core.OfflineChatEngine
import com.samiy.financemanager.core.OfflineChatGoalSummary
import com.samiy.financemanager.core.OfflineChatHoldingSummary
import com.samiy.financemanager.core.OfflineChatPolicySummary
import com.samiy.financemanager.core.OfflineChatSipSummary
import com.samiy.financemanager.core.OfflineChatTxSummary
import com.samiy.financemanager.core.OfflineSourceOption
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.AccountDraft
import com.samiy.financemanager.ui.model.BudgetDraft
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.CategoryDraft
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.FinMngrUiActions
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.LoanDraft
import com.samiy.financemanager.ui.model.MfTxDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.screens.PlanningSection
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatDraftPreviewCard(
    draft: OfflineChatDraft,
    privacyMasked: Boolean,
    isSaved: Boolean,
    suggestedSources: List<OfflineSourceOption>,
    onPickSource: (OfflineSourceOption) -> Unit,
    onConfirmSave: () -> Unit,
    onEditInForm: () -> Unit,
    onDismissDraft: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val typeColor = when (draft.type) {
        "Income" -> p.mint
        "Do not Consider" -> p.sky
        else -> p.rose
    }
    val typeBg = when (draft.type) {
        "Income" -> p.greenBg
        "Do not Consider" -> p.blueBg
        else -> p.redBg
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.bgCard,
        border = BorderStroke(1.dp, if (isSaved) p.mint.copy(alpha = 0.55f) else p.borderLuminous),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillChip(
                        label = if (draft.type == "Do not Consider") "Transfer" else draft.type,
                        textColor = typeColor,
                        containerColor = typeBg
                    )
                    PillChip(
                        label = draft.subCategory,
                        textColor = p.textPrimary,
                        containerColor = p.bgPill
                    )
                }
                TnumText(
                    text = FinMngrFormat.formatInr(abs(draft.amount), privacyMasked),
                    color = typeColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (draft.hasDestination) {
                        "From ${draft.sourceDisplay} → ${draft.destinationDisplay}"
                    } else {
                        "Source: ${draft.sourceDisplay}"
                    },
                    color = if (draft.hasSource) p.textPrimary else p.amber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${draft.date} • Cycle ${draft.month}/${draft.year} • ${draft.description}",
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isSaved && suggestedSources.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggestedSources.forEach { opt ->
                        PillChip(
                            label = opt.label,
                            textColor = p.sky,
                            containerColor = p.blueBg,
                            borderColor = p.sky.copy(alpha = 0.4f),
                            onClick = { onPickSource(opt) }
                        )
                    }
                }
            }

            if (isSaved) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(FinMngrIcons.CheckCircle, contentDescription = null, tint = p.mint, modifier = Modifier.size(16.dp))
                    Text("Saved to ledger", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        enabled = draft.hasSource,
                        onClick = onConfirmSave,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text("Save", color = p.onColor(p.accentCyan), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onEditInForm,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Icon(FinMngrIcons.Edit, contentDescription = null, tint = p.sky, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit in Form", color = p.sky, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onDismissDraft,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Dismiss", color = p.textMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatActionConfirmCard(
    action: OfflineChatAction,
    isApplied: Boolean,
    onConfirm: () -> Unit,
    onDismissAction: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val accent = if (action.isDestructive) p.rose else p.mint
    val badgeBg = if (action.isDestructive) p.redBg else p.greenBg

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.bgCard,
        border = BorderStroke(1.dp, if (isApplied) p.mint.copy(alpha = 0.55f) else p.borderLuminous),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillChip(
                    label = action.badge,
                    textColor = accent,
                    containerColor = badgeBg
                )
            }
            Text(action.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            if (action.subtitle.isNotBlank()) {
                Text(action.subtitle, color = p.textSecondary, fontSize = 11.5.sp)
            }
            if (isApplied) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(FinMngrIcons.CheckCircle, contentDescription = null, tint = p.mint, modifier = Modifier.size(16.dp))
                    Text("Applied", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (action.isDestructive) p.rose else p.accentCyan
                        )
                    ) {
                        Text(
                            text = if (action.isDestructive) "Confirm Delete" else "Confirm",
                            color = if (action.isDestructive) p.onColor(p.rose) else p.onColor(p.accentCyan),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onDismissAction,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Dismiss", color = p.textMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

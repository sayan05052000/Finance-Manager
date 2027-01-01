package com.samiy.financemanager.ui.screens
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.MetricKpiCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.components.tourAnchor
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.VectorSparkles
import com.samiy.financemanager.ui.theme.creditCardGradient
import com.samiy.financemanager.ui.theme.entitySwatchColors
import com.samiy.financemanager.ui.theme.playfulSeriesColors
import kotlin.math.abs

@Composable
internal fun CreditCardChipBadge(cardName: String, accent: Color) {
    val (cardTop, cardBot) = creditCardGradient(cardName)
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(31.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(cardTop, cardBot)))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle metallic gold chip rectangle
            drawRoundRect(
                color = Color(0xFFE0BA63).copy(alpha = 0.88f),
                topLeft = Offset(size.width * 0.14f, size.height * 0.34f),
                size = Size(size.width * 0.24f, size.height * 0.30f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Dual overlapping contactless brand circles
            val r = size.height * 0.16f
            val cy = size.height * 0.68f
            drawCircle(color = accent.copy(alpha = 0.85f), radius = r, center = Offset(size.width * 0.72f, cy))
            drawCircle(color = Color.White.copy(alpha = 0.45f), radius = r, center = Offset(size.width * 0.82f, cy))
        }
    }
}

@Composable
internal fun CompactProgressRing(
    progress: Float,
    ringColor: Color,
    centerLabel: String,
    size: Dp
) {
    val p = FinMngrThemeTokens.palette
    val anim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "compact_ring"
    )
    val isComplete = progress >= 0.999f
    val pulseAlpha = if (isComplete) {
        val inf = rememberInfiniteTransition(label = "goal_pulse")
        inf.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "goal_pulse_alpha"
        ).value
    } else 0f
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.5.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            if (pulseAlpha > 0f) {
                drawCircle(
                    color = ringColor.copy(alpha = pulseAlpha),
                    radius = (this.size.minDimension / 2f)
                )
            }
            drawArc(
                color = p.bgPill,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (anim > 0.005f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = anim * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        TnumText(centerLabel, color = ringColor, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun SectionHeaderRow(
    title: String,
    trailingText: String? = null,
    trailingColor: Color? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actionModifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            modifier = Modifier.weight(1f)
        )
        if (trailingText != null) {
            TnumText(trailingText, trailingColor ?: p.mint, 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
        if (actionLabel != null && onAction != null) {
            PillChip(actionLabel, p.accentCyan, p.accentBg, modifier = actionModifier, minTouchHeight = 30.dp, onClick = onAction)
        }
    }
}

internal fun <T> androidx.compose.foundation.lazy.LazyListScope.adaptiveSectionItems(
    items: List<T>,
    keys: List<String>,
    contentType: String,
    isWide: Boolean,
    itemContent: @Composable (item: T, cardModifier: Modifier) -> Unit
) {
    if (!isWide) {
        itemsIndexed(
            items = items,
            key = { idx, _ -> keys[idx] },
            contentType = { _, _ -> contentType }
        ) { _, item ->
            itemContent(item, Modifier.animateItem())
        }
        return
    }
                        if (items.size == 1) {
                            item("single_${keys.first()}", contentType = contentType) {
                                itemContent(items.first(), Modifier.animateItem())
                            }
                            return
                        }
                        val pairCount = (items.size + 1) / 2
    items(
        count = pairCount,
        key = { rowIdx ->
            val firstIdx = rowIdx * 2
            val secondIdx = firstIdx + 1
            if (secondIdx < keys.size) "${keys[firstIdx]}|${keys[secondIdx]}" else keys[firstIdx]
        },
        contentType = { contentType }
    ) { rowIdx ->
        val firstIdx = rowIdx * 2
        val secondIdx = firstIdx + 1
        if (secondIdx < items.size) {
            Row(
                modifier = Modifier.animateItem().fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemContent(items[firstIdx], Modifier.weight(1f).fillMaxHeight())
                itemContent(items[secondIdx], Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Row(
                modifier = Modifier.animateItem().fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemContent(items[firstIdx], Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
